package com.moonyeonsig.parentsradio.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 내려받기·압축 풀기 중 사용자에게 보여 줄 한국어 메시지를 담은 오류 */
class MusicDownloadException(message: String) : Exception(message)

/** 구글 드라이브 공유 링크를 ZIP 직접 내려받기 주소로 바꾼다. */
object GoogleDriveLink {

    private val FILE_PATH_REGEX = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""")
    private val ID_PARAM_REGEX = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")

    /** 주소에서 구글 드라이브 파일 ID 를 찾는다. 드라이브 주소가 아니면 null */
    fun extractFileId(rawUrl: String): String? {
        val url = rawUrl.trim()
        if (!url.contains("google.com")) return null
        FILE_PATH_REGEX.find(url)?.let { return it.groupValues[1] }
        if (url.contains("/uc") || url.contains("/open") || url.contains("/download") || url.contains("usercontent")) {
            ID_PARAM_REGEX.find(url)?.let { return it.groupValues[1] }
        }
        return null
    }

    /** 구글 드라이브 공유 링크면 바로 내려받을 수 있는 주소로, 아니면 원래 주소를 그대로 돌려준다. */
    fun toDirectUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val id = extractFileId(trimmed) ?: return trimmed
        return "https://drive.google.com/uc?export=download&id=$id"
    }
}

/**
 * 구글 드라이브 확인 페이지 / 직접 ZIP 주소 / GitHub 릴리스 파일을 실제 파일로 내려받는다.
 *
 * - 리다이렉트와 쿠키를 직접 따라가며, 구글 드라이브의 "바이러스 검사 확인" HTML 페이지가 나오면
 *   그 안의 숨은 값을 읽어 `confirm`/`uuid` 토큰을 붙여 다시 요청한다.
 * - 외부 라이브러리 없이 HttpURLConnection 만 사용한다.
 */
class MusicDownloader(private val context: Context) {

    data class Progress(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val percent: Int?
    )

    suspend fun downloadToFile(
        rawUrl: String,
        dest: File,
        onProgress: (Progress) -> Unit
    ): Unit = withContext(Dispatchers.IO) {
        val startUrl = GoogleDriveLink.toDirectUrl(rawUrl)
        var url: String = try {
            URL(startUrl).toString()
        } catch (e: Exception) {
            throw MusicDownloadException("주소가 올바르지 않아요. https:// 로 시작하는 주소를 넣어 주세요.")
        }

        val cookies = HashMap<String, String>()
        var hops = 0

        while (hops < MAX_HOPS) {
            hops++
            val conn: HttpURLConnection = try {
                openConnection(url, cookies)
            } catch (e: IOException) {
                throw MusicDownloadException("인터넷에 연결할 수 없어요.\n와이파이나 데이터가 켜져 있는지 확인해 주세요.")
            }

            var nextUrl: String? = null
            var finished = false
            try {
                val code: Int = try {
                    conn.responseCode
                } catch (e: IOException) {
                    throw MusicDownloadException("인터넷에 연결할 수 없어요.\n와이파이나 데이터가 켜져 있는지 확인해 주세요.")
                }
                collectCookies(conn, cookies)

                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    if (location.isNullOrBlank()) {
                        throw MusicDownloadException("내려받기 주소를 찾을 수 없어요. 주소를 다시 확인해 주세요.")
                    }
                    nextUrl = try {
                        URL(URL(url), location).toString()
                    } catch (e: Exception) {
                        throw MusicDownloadException("내려받기 주소가 올바르지 않아요.")
                    }
                } else {
                    if (code == 404) {
                        throw MusicDownloadException("파일을 찾을 수 없어요. 주소가 바뀌었는지 확인해 주세요.")
                    }
                    if (code == 401 || code == 403) {
                        throw MusicDownloadException("이 파일을 내려받을 권한이 없어요.\n구글 드라이브 공유 설정을 '링크가 있는 모든 사용자'로 바꿔 주세요.")
                    }
                    if (code !in 200..299) {
                        throw MusicDownloadException("내려받지 못했어요. (오류 $code)\n잠시 뒤 다시 시도해 주세요.")
                    }

                    val contentType = conn.contentType ?: ""

                    // 구글 드라이브: "바이러스 검사를 할 수 없음" 확인 페이지가 HTML 로 내려온다.
                    if (contentType.contains("text/html", ignoreCase = true)) {
                        val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        nextUrl = DriveConfirmForm.parse(html, url)
                            ?: throw MusicDownloadException(
                                "내려받기 링크가 올바르지 않아요.\n구글 드라이브 공유 설정(링크가 있는 모든 사용자)을 확인해 주세요."
                            )
                    } else if (contentType.startsWith("text/", ignoreCase = true)) {
                        throw MusicDownloadException("파일 대신 안내 페이지가 내려왔어요. 주소와 공유 설정을 확인해 주세요.")
                    } else {
                        val total = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                        var downloaded = 0L
                        var lastPercent = Int.MIN_VALUE
                        var lastReportedBytes = 0L
                        val buffer = ByteArray(64 * 1024)

                        dest.parentFile?.mkdirs()
                        try {
                            conn.inputStream.use { input ->
                                FileOutputStream(dest).use { out ->
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        out.write(buffer, 0, read)
                                        downloaded += read
                                        val percent = if (total > 0L) {
                                            ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                        } else {
                                            null
                                        }
                                        val shouldReport = if (percent != null) {
                                            percent != lastPercent
                                        } else {
                                            downloaded - lastReportedBytes >= 256 * 1024
                                        }
                                        if (shouldReport) {
                                            if (percent != null) lastPercent = percent
                                            lastReportedBytes = downloaded
                                            onProgress(Progress(downloaded, total, percent))
                                        }
                                    }
                                }
                            }
                        } catch (e: IOException) {
                            dest.delete()
                            throw MusicDownloadException("내려받는 도중 연결이 끊겼어요.\n잠시 뒤 다시 시도해 주세요.")
                        }

                        if (downloaded <= 0L) {
                            dest.delete()
                            throw MusicDownloadException("빈 파일이 내려왔어요. 주소를 다시 확인해 주세요.")
                        }
                        onProgress(Progress(downloaded, if (total > 0L) total else downloaded, 100))
                        finished = true
                    }
                }
            } finally {
                runCatching { conn.disconnect() }
            }

            if (finished) return@withContext
            if (nextUrl == null) {
                throw MusicDownloadException("내려받기 주소를 따라가지 못했어요. 주소를 다시 확인해 주세요.")
            }
            url = nextUrl
        }
        throw MusicDownloadException("내려받기 주소를 따라가지 못했어요. 주소를 다시 확인해 주세요.")
    }

    /** 휴대폰에서 고른 ZIP 파일(Uri)을 앱의 임시 파일로 복사한다. */
    fun copyUriToFile(uri: Uri, dest: File, onProgress: (Long, Long) -> Unit) {
        val resolver = context.contentResolver
        var total = -1L
        try {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) total = cursor.getLong(index)
                }
            }
        } catch (e: Exception) {
            // 크기를 모르면 진행률 없이 복사만 한다.
        }

        val input = resolver.openInputStream(uri)
            ?: throw MusicDownloadException("선택한 파일을 열 수 없어요. 다른 파일을 골라 주세요.")
        dest.parentFile?.mkdirs()
        try {
            input.use { inp ->
                FileOutputStream(dest).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = inp.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        copied += read
                        onProgress(copied, total)
                    }
                }
            }
        } catch (e: IOException) {
            dest.delete()
            throw MusicDownloadException("선택한 파일을 읽지 못했어요. 다시 시도해 주세요.")
        }
        if (dest.length() <= 0L) {
            dest.delete()
            throw MusicDownloadException("선택한 파일이 비어 있어요.")
        }
    }

    private fun openConnection(url: String, cookies: Map<String, String>): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", StreamUrlResolver.USER_AGENT)
        conn.setRequestProperty("Accept", "*/*")
        conn.setRequestProperty("Accept-Language", "ko-KR,ko;q=0.9,en;q=0.8")
        if (cookies.isNotEmpty()) {
            conn.setRequestProperty("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
        }
        return conn
    }

    private fun collectCookies(conn: HttpURLConnection, cookies: MutableMap<String, String>) {
        val fields = conn.headerFields ?: return
        for ((key, values) in fields) {
            if (key == null || values == null) continue
            if (!key.equals("Set-Cookie", ignoreCase = true)) continue
            for (raw in values) {
                val first = raw.substringBefore(';')
                val eq = first.indexOf('=')
                if (eq > 0) {
                    val name = first.substring(0, eq).trim()
                    val value = first.substring(eq + 1).trim()
                    if (name.isNotEmpty()) cookies[name] = value
                }
            }
        }
    }

    companion object {
        private const val MAX_HOPS = 8
    }
}

/**
 * 구글 드라이브 확인 페이지(HTML)에서 "계속 내려받기" 폼을 찾아 실제 내려받기 주소를 만든다.
 */
object DriveConfirmForm {

    private val FORM_ACTION_REGEX = Regex("<form[^>]*action=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val INPUT_TAG_REGEX = Regex("<input[^>]*>", RegexOption.IGNORE_CASE)
    private val NAME_REGEX = Regex("name=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val VALUE_REGEX = Regex("value=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
    private val HREF_REGEX = Regex("href=\"(https?://[^\"]*(?:confirm|download)[^\"]*)\"", RegexOption.IGNORE_CASE)

    fun parse(html: String, baseUrl: String): String? {
        val actionRaw = FORM_ACTION_REGEX.find(html)?.groupValues?.get(1)
        if (actionRaw != null) {
            val action = actionRaw.replace("&amp;", "&")
            val params = ArrayList<Pair<String, String>>()
            for (match in INPUT_TAG_REGEX.findAll(html)) {
                val tag = match.value
                val name = NAME_REGEX.find(tag)?.groupValues?.get(1) ?: continue
                val value = VALUE_REGEX.find(tag)?.groupValues?.get(1)?.replace("&amp;", "&") ?: ""
                if (name.equals("submit", ignoreCase = true)) continue
                params.add(name to value)
            }
            val looksLikeDownload = action.contains("download", ignoreCase = true) ||
                params.any { it.first == "confirm" || it.first == "uuid" || it.first == "id" }
            if (looksLikeDownload) {
                val absoluteAction = try {
                    URL(URL(baseUrl), action).toString()
                } catch (e: Exception) {
                    action
                }
                if (params.isEmpty()) return absoluteAction
                val query = params.joinToString("&") { (k, v) ->
                    "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                }
                return if (absoluteAction.contains('?')) "$absoluteAction&$query" else "$absoluteAction?$query"
            }
        }
        return HREF_REGEX.find(html)?.groupValues?.get(1)?.replace("&amp;", "&")
    }
}
