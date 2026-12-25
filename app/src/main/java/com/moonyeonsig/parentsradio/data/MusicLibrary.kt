package com.moonyeonsig.parentsradio.data

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * 휴대폰 안의 노래 보관함.
 *
 * 앱만의 외부 저장소 폴더(`Android/data/<패키지>/files/Music/<보관함 폴더>`)를 쓴다.
 * 보관함 폴더 이름은 [LibraryKind] 가 정한다. (트로트 `우리집라디오`, 불경 `우리집불경`)
 * 이 폴더는 Android 10~15 어디에서나 저장소 권한 없이 읽고 쓸 수 있고,
 * 인터넷 없이(데이터 0MB) 재생된다.
 */
class MusicLibrary(
    context: Context,
    private val kind: LibraryKind = LibraryKind.TROT
) {

    private val appContext = context.applicationContext

    val musicDir: File by lazy {
        val base = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        val dir = if (base != null) {
            File(base, kind.folderName)
        } else {
            File(appContext.filesDir, if (kind == LibraryKind.TROT) "music" else "music_${kind.name.lowercase()}")
        }
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    /** 보관함 폴더 안의 노래 파일을 모두 찾아 목록으로 돌려준다. (하위 폴더 포함) */
    fun scan(): List<TrotSong> {
        val dir = musicDir
        if (!dir.exists()) return emptyList()
        val files = ArrayList<File>()
        try {
            dir.walkTopDown().forEach { file ->
                if (file.isFile && isAudioFileName(file.name) && !isHiddenName(file.name)) {
                    files.add(file)
                }
            }
        } catch (e: Exception) {
            // 폴더를 읽다가 잠깐 오류가 나면 지금까지 찾은 것만 보여 준다.
        }
        return files
            .sortedWith(
                compareBy<File>(
                    { it.parentFile?.path ?: "" },
                    { leadingTrackNumber(it.name) },
                    { it.name.lowercase() }
                )
            )
            .map { file ->
                val (title, artist) = parseFileName(file.nameWithoutExtension)
                TrotSong(
                    id = file.absolutePath,
                    file = file,
                    title = title,
                    artist = artist,
                    fileName = file.name
                )
            }
    }

    /** 저장된 노래 파일 전체 크기(바이트) */
    fun totalBytes(): Long {
        val dir = musicDir
        if (!dir.exists()) return 0L
        var total = 0L
        try {
            dir.walkTopDown().forEach { file ->
                if (file.isFile && isAudioFileName(file.name) && !isHiddenName(file.name)) {
                    total += file.length()
                }
            }
        } catch (e: Exception) {
            // 무시
        }
        return total
    }

    /** 저장된 노래를 모두 지운다. 지운 곡 수를 돌려준다. */
    fun deleteAll(): Int {
        val dir = musicDir
        if (!dir.exists()) return 0
        var count = 0
        try {
            dir.walkBottomUp().forEach { file ->
                if (file == dir) return@forEach
                if (file.isFile) {
                    if (isAudioFileName(file.name) && !isHiddenName(file.name)) count++
                    file.delete()
                } else {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            // 무시
        }
        if (!dir.exists()) dir.mkdirs()
        return count
    }

    companion object {
        private val AUDIO_EXTENSIONS = setOf("m4a", "mp3", "aac", "ogg", "flac", "wav")

        private val TRACK_PREFIX_REGEX = Regex("^\\d{1,3}\\s*[._\\-)\\s]\\s*")

        fun isAudioFileName(name: String): Boolean {
            val ext = name.substringAfterLast('.', "").lowercase()
            return AUDIO_EXTENSIONS.contains(ext)
        }

        fun isHiddenName(name: String): Boolean = name.startsWith(".")

        private fun leadingTrackNumber(name: String): Int =
            Regex("^\\s*(\\d{1,3})").find(name)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE

        /**
         * 파일 이름(확장자 제외)에서 제목과 가수를 뽑아낸다.
         *
         * 예)
         * - `01_홍시-나훈아`        → 제목 "홍시", 가수 "나훈아"
         * - `01. 갈색추억-이루네`   → 제목 "갈색추억", 가수 "이루네"
         * - `제목-가수`            → 제목 "제목", 가수 "가수"
         * - `홍시`                → 제목 "홍시", 가수 ""
         */
        fun parseFileName(nameWithoutExtension: String): Pair<String, String> {
            var s = nameWithoutExtension.trim()
            val stripped = TRACK_PREFIX_REGEX.replace(s, "")
            if (stripped.isNotBlank()) s = stripped
            val dashIndex = s.indexOf('-')
            if (dashIndex > 0) {
                val title = s.substring(0, dashIndex).trim()
                val artist = s.substring(dashIndex + 1).trim()
                if (title.isNotBlank()) return title to artist
            }
            return s.trim() to ""
        }
    }
}
