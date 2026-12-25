package com.moonyeonsig.parentsradio.data

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** 압축 파일을 풀지 못했을 때 사용자에게 보여 줄 한국어 메시지를 담은 오류 */
class MusicZipException(message: String) : Exception(message)

/** 압축 풀기 결과 */
data class ZipExtractResult(
    val extractedCount: Int,
    val skippedCount: Int
)

/**
 * 음악 ZIP 파일을 안전하게 풀어서 보관함 폴더에 넣는다.
 *
 * - Zip Slip 공격 방지: 풀어낼 경로가 보관함 폴더 밖이면 건너뛴다.
 * - 한글 파일 이름: UTF-8 로 먼저 읽고, 글자가 깨지면 EUC-KR(CP949) 로 다시 읽는다.
 * - `__MACOSX` 폴더나 숨김 파일(`._...`), 음악이 아닌 파일은 건너뛴다.
 * - 같은 이름의 파일이 있으면 새 파일로 덮어쓴다.
 */
class MusicZipExtractor {

    fun extract(
        zipFile: File,
        musicDir: File,
        onProgress: (done: Int, total: Int) -> Unit
    ): ZipExtractResult {
        if (!zipFile.exists() || zipFile.length() <= 0L) {
            throw MusicZipException("압축 파일이 비어 있어요.")
        }
        if (!musicDir.exists()) musicDir.mkdirs()

        val zip = openZip(zipFile)
            ?: throw MusicZipException("압축 파일이 올바르지 않거나 손상되었어요.")

        zip.use { zf ->
            val audioEntries = ArrayList<ZipEntry>()
            val enumeration = zf.entries()
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                if (entry.isDirectory) continue
                if (isIgnoredPath(entry.name)) continue
                if (!MusicLibrary.isAudioFileName(entry.name)) continue
                audioEntries.add(entry)
            }

            if (audioEntries.isEmpty()) {
                throw MusicZipException("압축 파일 안에 음악 파일(m4a, mp3 등)이 없어요.")
            }

            val total = audioEntries.size
            onProgress(0, total)

            val canonicalDir = musicDir.canonicalPath + File.separator
            var extracted = 0
            var skipped = 0
            var done = 0

            for (entry in audioEntries) {
                done++
                val normalizedName = entry.name.replace('\\', '/')
                val baseName = normalizedName.substringAfterLast('/').trim()

                if (baseName.isBlank() || baseName == "." || baseName == ".." ||
                    baseName.contains('/') || MusicLibrary.isHiddenName(baseName) ||
                    !MusicLibrary.isAudioFileName(baseName)
                ) {
                    skipped++
                } else {
                    val target = File(musicDir, baseName)
                    val canonicalTarget = try {
                        target.canonicalPath
                    } catch (e: Exception) {
                        ""
                    }

                    // Zip Slip 방지: 보관함 폴더 밖으로 벗어나는 경로는 쓰지 않는다.
                    if (canonicalTarget.isEmpty() || !canonicalTarget.startsWith(canonicalDir)) {
                        skipped++
                    } else {
                        val part = File(musicDir, ".$baseName.part")
                        try {
                            zf.getInputStream(entry).use { input ->
                                FileOutputStream(part).use { out ->
                                    input.copyTo(out)
                                }
                            }
                            if (target.exists()) target.delete()
                            if (!part.renameTo(target)) {
                                part.copyTo(target, overwrite = true)
                                part.delete()
                            }
                            extracted++
                        } catch (e: Exception) {
                            part.delete()
                            throw MusicZipException("압축을 푸는 도중 오류가 났어요. ($baseName)")
                        }
                    }
                }
                onProgress(done, total)
            }
            return ZipExtractResult(extractedCount = extracted, skippedCount = skipped)
        }
    }

    /** UTF-8 로 먼저 열고, 이름이 깨지면 EUC-KR(CP949) 로 다시 연다. */
    private fun openZip(file: File): ZipFile? {
        return try {
            val opened = ZipFile(file, Charsets.UTF_8)
            try {
                if (!hasBrokenNames(opened)) return opened
                runCatching { opened.close() }
                ZipFile(file, Charset.forName("EUC-KR"))
            } catch (e: Exception) {
                runCatching { opened.close() }
                throw e
            }
        } catch (e: Exception) {
            try {
                ZipFile(file, Charset.forName("EUC-KR"))
            } catch (e2: Exception) {
                null
            }
        }
    }

    private fun hasBrokenNames(zf: ZipFile): Boolean {
        val enumeration = zf.entries()
        while (enumeration.hasMoreElements()) {
            val name = enumeration.nextElement().name
            if (name.contains('\uFFFD')) return true
        }
        return false
    }

    private fun isIgnoredPath(name: String): Boolean {
        val normalized = name.replace('\\', '/')
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty()) return true
        return segments.any { seg ->
            seg.equals("__MACOSX", ignoreCase = true) || seg.startsWith(".")
        }
    }
}
