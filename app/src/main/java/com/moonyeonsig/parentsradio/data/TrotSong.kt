package com.moonyeonsig.parentsradio.data

import java.io.File

/**
 * 휴대폰에 저장된 노래(트로트) 한 곡.
 *
 * @param id 파일의 절대 경로 (곡을 구분하는 고유 값으로 쓴다)
 * @param file 실제 파일
 * @param title 파일 이름에서 뽑아낸 제목
 * @param artist 파일 이름에서 뽑아낸 가수 (없으면 빈 문자열)
 * @param fileName 원래 파일 이름 (확장자 포함)
 */
data class TrotSong(
    val id: String,
    val file: File,
    val title: String,
    val artist: String,
    val fileName: String
)

/** 저장된 전체 노래 현황 */
data class LibraryInfo(
    val count: Int = 0,
    val totalBytes: Long = 0L,
    val folderPath: String = ""
)
