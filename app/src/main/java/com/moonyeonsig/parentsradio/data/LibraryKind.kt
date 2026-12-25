package com.moonyeonsig.parentsradio.data

/**
 * 휴대폰에 저장해서 인터넷 없이 듣는 보관함의 종류.
 *
 * 종류마다 저장 폴더와 SharedPreferences 파일 이름이 서로 달라서,
 * 트로트 100곡과 그 설정(애창곡·듣지 않기·음악팩 주소)은 불경 탭을 추가해도
 * 전혀 건드려지지 않고 그대로 남는다.
 *
 * @param folderName 앱 전용 음악 폴더(`Music/`) 안에 만들 하위 폴더 이름
 * @param preferencesName 애창곡·듣지 않기 설정을 저장하는 SharedPreferences 파일 이름
 * @param packPreferencesName 음악팩(구글 드라이브 링크) 주소를 저장하는 SharedPreferences 파일 이름
 */
enum class LibraryKind(
    val folderName: String,
    val preferencesName: String,
    val packPreferencesName: String
) {
    /** 트로트(내 노래) 탭 — v1.2.0 까지 쓰던 폴더·설정 이름을 그대로 쓴다. */
    TROT(
        folderName = "우리집라디오",
        preferencesName = "trot_preferences",
        packPreferencesName = "parents_radio_music_packs"
    ),

    /** 불경 탭 — 트로트와 완전히 따로 저장한다. */
    BUDDHIST(
        folderName = "우리집불경",
        preferencesName = "buddhist_preferences",
        packPreferencesName = "parents_radio_buddhist_music_packs"
    )
}
