package com.moonyeonsig.parentsradio.data

/**
 * 지상파 3사(KBS · MBC · SBS)의 실시간 라디오 채널 9개.
 *
 * 스트림 주소는 방송사가 공개한 온에어 API를 통해 재생 시점마다 새로 받아옵니다.
 * (토큰이 들어간 임시 주소라서 오래 저장해 두면 만료됩니다.)
 */
object RadioChannels {

    val all: List<RadioChannel> = listOf(
        RadioChannel(
            id = "kbs_1radio",
            name = "KBS 제1라디오",
            shortName = "제1라디오",
            broadcaster = Broadcaster.KBS,
            frequency = "97.3 MHz",
            api = StreamApi.KBS,
            apiCode = "21"
        ),
        RadioChannel(
            id = "kbs_2radio",
            name = "KBS 제2라디오 (해피FM)",
            shortName = "해피FM",
            broadcaster = Broadcaster.KBS,
            frequency = "106.1 MHz",
            api = StreamApi.KBS,
            apiCode = "22"
        ),
        RadioChannel(
            id = "kbs_classicfm",
            name = "KBS 클래식FM",
            shortName = "클래식FM",
            broadcaster = Broadcaster.KBS,
            frequency = "93.1 MHz",
            api = StreamApi.KBS,
            apiCode = "24"
        ),
        RadioChannel(
            id = "kbs_coolfm",
            name = "KBS 쿨FM",
            shortName = "쿨FM",
            broadcaster = Broadcaster.KBS,
            frequency = "89.1 MHz",
            api = StreamApi.KBS,
            apiCode = "25"
        ),
        RadioChannel(
            id = "mbc_sfm",
            name = "MBC 표준FM",
            shortName = "표준FM",
            broadcaster = Broadcaster.MBC,
            frequency = "95.9 MHz",
            api = StreamApi.MBC,
            apiCode = "sfm"
        ),
        RadioChannel(
            id = "mbc_mfm",
            name = "MBC FM4U",
            shortName = "FM4U",
            broadcaster = Broadcaster.MBC,
            frequency = "91.9 MHz",
            api = StreamApi.MBC,
            apiCode = "mfm"
        ),
        RadioChannel(
            id = "mbc_chm",
            name = "MBC 올댓뮤직",
            shortName = "올댓뮤직",
            broadcaster = Broadcaster.MBC,
            frequency = "인터넷 전용",
            api = StreamApi.MBC,
            apiCode = "chm"
        ),
        RadioChannel(
            id = "sbs_lovefm",
            name = "SBS 러브FM",
            shortName = "러브FM",
            broadcaster = Broadcaster.SBS,
            frequency = "103.5 MHz",
            api = StreamApi.SBS,
            apiCode = "lovepc/lovefm"
        ),
        RadioChannel(
            id = "sbs_powerfm",
            name = "SBS 파워FM",
            shortName = "파워FM",
            broadcaster = Broadcaster.SBS,
            frequency = "107.7 MHz",
            api = StreamApi.SBS,
            apiCode = "powerpc/powerfm"
        )
    )

    /** 아무것도 고르지 않았거나 저장된 채널이 없을 때 사용하는 기본 채널 */
    val defaultChannel: RadioChannel
        get() = all.first()

    fun findById(id: String?): RadioChannel? = all.firstOrNull { it.id == id }
}
