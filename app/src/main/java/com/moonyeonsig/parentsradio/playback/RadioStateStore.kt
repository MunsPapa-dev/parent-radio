package com.moonyeonsig.parentsradio.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 재생 상태 */
enum class PlaybackStatus {
    /** 아직 재생 전 */
    IDLE,

    /** 방송 주소를 받아오거나 첫 소리를 버퍼링하는 중 */
    LOADING,

    /** 재생 중 */
    PLAYING,

    /** 사용자가 멈추었거나 취침 예약·오디오 포커스 상실로 멈춘 상태 */
    PAUSED,

    /** 연결/재생 오류 (errorMessage 참고) */
    ERROR
}

/** 지금 플레이어에 담겨 있는 내용: 라디오 방송인지, 저장된 곡(트로트)인지, 저장된 불경인지 */
enum class PlaybackMode {
    RADIO,
    TROT,
    BUDDHIST;

    /** 휴대폰에 저장된 곡(트로트 또는 불경)을 재생 중인지 여부 */
    val isStoredSong: Boolean
        get() = this == TROT || this == BUDDHIST
}

/**
 * 화면이 구독하는 라디오 상태.
 *
 * @param currentChannelId 지금 선택(또는 재생) 중인 채널 ID
 * @param status 재생 상태
 * @param errorMessage ERROR 일 때 화면에 보여 줄 한국어 안내
 * @param sleepTimerMinutes 선택한 취침 예약 (0 = 끄기, 30, 60)
 * @param sleepTimerRemainingSeconds 취침 예약까지 남은 시간(초)
 * @param mode 지금 플레이어가 라디오 방송을 재생 중인지, 저장된 트로트·불경을 재생 중인지
 * @param currentSongId 지금 듣는 곡(트로트 또는 불경)의 ID (파일 경로)
 * @param currentSongTitle 지금 듣는 노래 제목
 * @param currentSongArtist 지금 듣는 노래 가수
 * @param positionMs 지금 듣는 노래의 재생 위치(밀리초)
 * @param durationMs 지금 듣는 노래의 전체 길이(밀리초, 아직 모르면 0)
 * @param queueSize 노래 재생 목록의 전체 곡 수
 * @param queueIndex 재생 목록에서 지금 듣는 곡의 순번 (0부터)
 * @param shuffleEnabled 랜덤 재생으로 시작했는지 여부
 * @param repeatOne 1곡 반복재생 중인지 여부 (노래를 한 곡만 계속 되풀이)
 */
data class RadioUiState(
    val currentChannelId: String? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val errorMessage: String? = null,
    val sleepTimerMinutes: Int = 0,
    val sleepTimerRemainingSeconds: Int = 0,
    val mode: PlaybackMode = PlaybackMode.RADIO,
    val currentSongId: String? = null,
    val currentSongTitle: String? = null,
    val currentSongArtist: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queueSize: Int = 0,
    val queueIndex: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatOne: Boolean = false
)

/**
 * 서비스(재생 담당)와 화면(UI)이 같은 프로세스 안에서 상태를 공유하는 저장소.
 */
object RadioStateStore {

    private val _state = MutableStateFlow(RadioUiState())
    val state: StateFlow<RadioUiState> = _state.asStateFlow()

    fun update(transform: (RadioUiState) -> RadioUiState) {
        _state.update(transform)
    }
}
