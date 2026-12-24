package com.moonyeonsig.parentsradio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.moonyeonsig.parentsradio.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 스트림 주소를 받아오지 못했을 때 던지는 예외 (message 는 사용자에게 보여 줄 한국어 안내) */
class StreamResolveException(
    message: String,
    val isNetworkProblem: Boolean
) : Exception(message)

/**
 * 방송사 온에어 API 로 지금 재생할 수 있는 HLS(.m3u8) 주소를 새로 받아옵니다.
 *
 * - KBS: GET https://cfpwwwapi.kbs.co.kr/api/v1/landing/live/channel_code/{code}
 *        → JSON 의 channel_item[0].service_url (구버전 응답 channel.item 도 함께 지원)
 * - MBC: GET https://sminiplay.imbc.com/aacplay.ashx?agent=webapp&channel={code}
 *        → 평문으로 .m3u8 주소 반환
 * - SBS: GET https://apis.sbs.co.kr/play-api/1.0/livestream/{path}?protocol=hls&ssl=Y
 *        → 평문으로 .m3u8 주소 반환
 *
 * 외부 라이브러리 없이 표준 HttpURLConnection + org.json 만 사용합니다.
 */
class StreamUrlResolver(private val context: Context) {

    suspend fun resolve(channel: RadioChannel): String = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) {
            throw StreamResolveException(
                message = context.getString(R.string.error_no_network),
                isNetworkProblem = true
            )
        }
        val endpoint = endpointFor(channel)
        val body = httpGet(endpoint)
        when (channel.api) {
            StreamApi.KBS -> parseKbsResponse(body)
            StreamApi.MBC, StreamApi.SBS -> parsePlainTextResponse(body)
        }
    }

    private fun endpointFor(channel: RadioChannel): String = when (channel.api) {
        StreamApi.KBS ->
            "https://cfpwwwapi.kbs.co.kr/api/v1/landing/live/channel_code/${channel.apiCode}"

        StreamApi.MBC ->
            "https://sminiplay.imbc.com/aacplay.ashx?agent=webapp&channel=${channel.apiCode}"

        StreamApi.SBS ->
            "https://apis.sbs.co.kr/play-api/1.0/livestream/${channel.apiCode}?protocol=hls&ssl=Y"
    }

    private fun isNetworkConnected(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun httpGet(url: String): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Accept-Language", "ko-KR,ko;q=0.9")
                setRequestProperty("Connection", "close")
            }
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw StreamResolveException(
                    message = context.getString(R.string.error_cannot_connect),
                    isNetworkProblem = false
                )
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (text.isBlank()) {
                throw StreamResolveException(
                    message = context.getString(R.string.error_cannot_connect),
                    isNetworkProblem = false
                )
            }
            return text
        } catch (e: StreamResolveException) {
            throw e
        } catch (e: IOException) {
            // UnknownHostException, ConnectException, SocketTimeoutException 등은 모두 IOException
            throw StreamResolveException(
                message = context.getString(R.string.error_no_network),
                isNetworkProblem = true
            )
        } catch (e: Exception) {
            throw StreamResolveException(
                message = context.getString(R.string.error_cannot_connect),
                isNetworkProblem = false
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseKbsResponse(body: String): String {
        val json = try {
            JSONObject(body)
        } catch (e: Exception) {
            throw StreamResolveException(
                message = context.getString(R.string.error_cannot_connect),
                isNetworkProblem = false
            )
        }

        // 정상 응답: 최상위 channel_item 배열
        val fromChannelItem = json.optJSONArray("channel_item")
            ?.optJSONObject(0)
            ?.optString("service_url")

        // 혹시 응답 구조가 바뀌었을 때를 위한 예비 경로: channel.item (배열 또는 객체)
        val channel = json.optJSONObject("channel")
        val fromLegacyArray = channel
            ?.optJSONArray("item")
            ?.optJSONObject(0)
            ?.optString("service_url")
        val fromLegacyObject = channel
            ?.optJSONObject("item")
            ?.optString("service_url")

        val candidates: List<String?> = listOf(
            fromChannelItem,
            fromLegacyArray,
            fromLegacyObject
        )
        val url = candidates.firstOrNull { it != null && it.startsWith("http") && it.isNotBlank() }
            ?: throw StreamResolveException(
                message = context.getString(R.string.error_cannot_connect),
                isNetworkProblem = false
            )
        return url.trim()
    }

    private fun parsePlainTextResponse(body: String): String {
        val cleaned = body.trim().trim('"').trim('\'').trim()
        val url = cleaned
            .lineSequence()
            .map { it.trim().trim('"').trim('\'') }
            .firstOrNull { it.startsWith("https://") || it.startsWith("http://") }
            ?: throw StreamResolveException(
                message = context.getString(R.string.error_cannot_connect),
                isNetworkProblem = false
            )
        return url
    }

    companion object {
        /** 방송사 API 와 CDN 이 모두 허용하는 표준 모바일 브라우저 UA */
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000
    }
}
