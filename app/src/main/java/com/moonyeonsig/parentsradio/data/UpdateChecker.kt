package com.moonyeonsig.parentsradio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 최신 릴리스 정보 */
data class UpdateInfo(
    val tagName: String,
    val version: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val htmlUrl: String
)

/** 업데이트 확인 결과 */
sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Available(val info: UpdateInfo) : UpdateCheckResult()
    data class Failed(val message: String) : UpdateCheckResult()
}

/** "v1.2.0" 과 "1.1.0" 처럼 버전을 숫자 단위로 비교한다. */
object VersionCompare {

    fun normalize(version: String): String =
        version.trim().removePrefix("v").removePrefix("V")

    private fun parse(version: String): List<Int> =
        normalize(version)
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }

    /** latest 가 current 보다 새 버전이면 true */
    fun isNewer(latest: String, current: String): Boolean {
        val a = parse(latest)
        val b = parse(current)
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

/**
 * GitHub 공개 API 로 최신 릴리스를 확인한다. (로그인·토큰 불필요)
 * https://api.github.com/repos/MunsPapa-dev/parent-radio/releases/latest
 */
class UpdateChecker {

    suspend fun checkLatest(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val connection: HttpURLConnection = try {
            (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ParentsRadio-Android/${VersionCompare.normalize(currentVersion)}")
                setRequestProperty("Accept", "application/vnd.github+json")
            }
        } catch (e: IOException) {
            return@withContext UpdateCheckResult.Failed("인터넷에 연결할 수 없어요.\n와이파이나 데이터가 켜져 있는지 확인해 주세요.")
        } catch (e: Exception) {
            return@withContext UpdateCheckResult.Failed("업데이트를 확인하지 못했어요.\n잠시 뒤 다시 시도해 주세요.")
        }

        try {
            val code = connection.responseCode
            when {
                code == 404 -> UpdateCheckResult.UpToDate(currentVersion)
                code == 403 || code == 429 -> UpdateCheckResult.Failed(
                    "지금은 업데이트를 확인할 수 없어요.\n잠시 뒤 다시 시도해 주세요."
                )
                code !in 200..299 -> UpdateCheckResult.Failed(
                    "업데이트 정보를 받아오지 못했어요. (오류 $code)\n잠시 뒤 다시 시도해 주세요."
                )
                else -> parseResponse(
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() },
                    currentVersion
                )
            }
        } catch (e: IOException) {
            UpdateCheckResult.Failed("인터넷에 연결할 수 없어요.\n와이파이나 데이터가 켜져 있는지 확인해 주세요.")
        } catch (e: Exception) {
            UpdateCheckResult.Failed("업데이트를 확인하지 못했어요.\n잠시 뒤 다시 시도해 주세요.")
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    private fun parseResponse(body: String, currentVersion: String): UpdateCheckResult {
        return try {
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            if (tag.isEmpty()) {
                return UpdateCheckResult.Failed("업데이트 정보를 읽을 수 없어요.")
            }
            val version = VersionCompare.normalize(tag)
            if (!VersionCompare.isNewer(version, currentVersion)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }

            var apkUrl = ""
            var fallbackUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (!name.endsWith(".apk", ignoreCase = true) || !url.startsWith("http")) continue
                    if (name.equals("app-debug.apk", ignoreCase = true)) {
                        apkUrl = url
                        break
                    }
                    if (fallbackUrl.isEmpty()) fallbackUrl = url
                }
            }
            if (apkUrl.isEmpty()) apkUrl = fallbackUrl
            if (apkUrl.isEmpty()) {
                return UpdateCheckResult.Failed("새 버전($tag)이 있지만 설치 파일(APK)을 찾을 수 없어요.")
            }

            UpdateCheckResult.Available(
                UpdateInfo(
                    tagName = tag,
                    version = version,
                    releaseName = json.optString("name"),
                    releaseNotes = json.optString("body"),
                    apkUrl = apkUrl,
                    htmlUrl = json.optString("html_url")
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Failed("업데이트 정보를 읽을 수 없어요.\n잠시 뒤 다시 시도해 주세요.")
        }
    }

    companion object {
        const val LATEST_RELEASE_API =
            "https://api.github.com/repos/MunsPapa-dev/parent-radio/releases/latest"
    }
}
