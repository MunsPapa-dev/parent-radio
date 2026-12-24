package com.moonyeonsig.parentsradio.data

/** 방송사 */
enum class Broadcaster(val displayName: String) {
    KBS("KBS"),
    MBC("MBC"),
    SBS("SBS")
}

/** 방송사별 실시간 스트림 주소 조회 API 종류 */
enum class StreamApi {
    KBS,
    MBC,
    SBS
}

/**
 * 라디오 채널 하나를 나타냅니다.
 *
 * @param id 앱 내부에서 채널을 구분하는 고정 ID
 * @param name 화면에 크게 표시되는 채널 이름
 * @param shortName 채널 선택 타일에서 사용하는 짧은 이름
 * @param broadcaster 방송사
 * @param frequency 참고용 주파수 (서울·수도권 기준, 인터넷 전용 채널은 "인터넷 전용")
 * @param api 스트림 주소를 받아올 때 사용하는 API 종류
 * @param apiCode 방송사 API 에 넘기는 채널 코드
 */
data class RadioChannel(
    val id: String,
    val name: String,
    val shortName: String,
    val broadcaster: Broadcaster,
    val frequency: String,
    val api: StreamApi,
    val apiCode: String
)
