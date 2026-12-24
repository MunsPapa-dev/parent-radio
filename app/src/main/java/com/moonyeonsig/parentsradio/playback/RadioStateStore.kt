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

/**
 * 화면이 구독하는 라디오 상태.
 *
 * @param currentChannelId 지금 선택(또는 재생) 중인 채널 ID
 * @param status 재생 상태
 * @param errorMessage ERROR 일 때 화면에 보여 줄 한국어 안내
 * @param sleepTimerMinutes 선택한 취침 예약 (0 = 끄기, 30, 60)
 * @param sleepTimerRemainingSeconds 취침 예약까지 남은 시간(초)
 */
data class RadioUiState(
    val currentChannelId: String? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val errorMessage: String? = null,
    val sleepTimerMinutes: Int = 0,
    val sleepTimerRemainingSeconds: Int = 0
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
