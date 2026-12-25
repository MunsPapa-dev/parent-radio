package com.moonyeonsig.parentsradio.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.moonyeonsig.parentsradio.data.LastChannelStore
import com.moonyeonsig.parentsradio.data.RadioChannels
import com.moonyeonsig.parentsradio.playback.PlaybackMode
import com.moonyeonsig.parentsradio.playback.PlaybackStatus
import com.moonyeonsig.parentsradio.playback.RadioPlaybackService
import com.moonyeonsig.parentsradio.playback.RadioStateStore
import com.moonyeonsig.parentsradio.playback.RadioUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * 화면의 버튼 동작을 MediaSessionService([RadioPlaybackService])에 전달하고,
 * 서비스가 갱신하는 [RadioStateStore] 상태를 화면에 그대로 노출합니다.
 */
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val lastChannelStore = LastChannelStore(application)

    val uiState: StateFlow<RadioUiState> = RadioStateStore.state

    init {
        // 서비스가 살아 있지 않아 상태가 비어 있으면, 마지막으로 들은 채널을 불러와 선택해 둔다.
        if (RadioStateStore.state.value.currentChannelId == null) {
            val savedChannel = RadioChannels.findById(lastChannelStore.lastChannelId)
                ?: RadioChannels.defaultChannel
            RadioStateStore.update { it.copy(currentChannelId = savedChannel.id) }
        }
    }

    /** 큰 재생/멈춤 버튼 */
    fun onPlayPauseClick() {
        val state = RadioStateStore.state.value

        // 지금 노래(트로트)를 듣고 있었다면 라디오 듣기 버튼은 선택된 채널 방송을 새로 튼다.
        if (state.mode != PlaybackMode.RADIO) {
            playChannel(state.currentChannelId ?: RadioChannels.defaultChannel.id)
            return
        }

        when (state.status) {
            PlaybackStatus.PLAYING, PlaybackStatus.LOADING ->
                sendAction(RadioPlaybackService.ACTION_PAUSE)

            PlaybackStatus.PAUSED ->
                sendAction(RadioPlaybackService.ACTION_RESUME)

            PlaybackStatus.IDLE, PlaybackStatus.ERROR ->
                playChannel(state.currentChannelId ?: RadioChannels.defaultChannel.id)
        }
    }

    /** 오류 화면의 "다시 시도" 버튼 */
    fun onRetryClick() {
        val state = RadioStateStore.state.value
        if (state.mode != PlaybackMode.RADIO) return
        val channelId = state.currentChannelId
            ?: RadioChannels.defaultChannel.id
        playChannel(channelId)
    }

    /** 채널 타일을 눌렀을 때 */
    fun onChannelSelected(channelId: String) {
        val state = RadioStateStore.state.value
        val alreadyActive = state.mode == PlaybackMode.RADIO &&
            state.currentChannelId == channelId &&
            (state.status == PlaybackStatus.PLAYING || state.status == PlaybackStatus.LOADING)
        if (alreadyActive) return
        playChannel(channelId)
    }

    /** 취침 예약 선택 (0 = 끄기, 30, 60) */
    fun onSleepTimerSelected(minutes: Int) {
        sendAction(RadioPlaybackService.ACTION_SET_SLEEP_TIMER) {
            putExtra(RadioPlaybackService.EXTRA_MINUTES, minutes)
        }
    }

    private fun playChannel(channelId: String) {
        sendAction(RadioPlaybackService.ACTION_PLAY_CHANNEL) {
            putExtra(RadioPlaybackService.EXTRA_CHANNEL_ID, channelId)
        }
    }

    private fun sendAction(action: String, configure: Intent.() -> Unit = {}) {
        val context = getApplication<Application>()
        val intent = Intent(context, RadioPlaybackService::class.java).setAction(action).apply(configure)
        context.startService(intent)
    }
}
