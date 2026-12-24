package com.moonyeonsig.parentsradio.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.data.LastChannelStore
import com.moonyeonsig.parentsradio.data.RadioChannels
import com.moonyeonsig.parentsradio.data.StreamResolveException
import com.moonyeonsig.parentsradio.data.StreamUrlResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 백그라운드 라디오 재생을 담당하는 MediaSessionService.
 *
 * - ExoPlayer(Media3) 로 HLS 라디오 스트림을 재생하고, MediaSession 을 서비스에 등록해
 *   알림창·잠금 화면·이어폰 버튼으로 재생/멈춤을 조절할 수 있게 합니다.
 * - 화면(MainActivity)은 startService 로 아래 ACTION 들을 보내고,
 *   진행 상태는 [RadioStateStore] 의 StateFlow 로 받아 갑니다.
 * - 오디오 포커스(전화 수신 등)는 ExoPlayer 가 처리하며,
 *   이어폰이 빠지면 setHandleAudioBecomingNoisy 로 자동 정지합니다.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private lateinit var lastChannelStore: LastChannelStore
    private lateinit var urlResolver: StreamUrlResolver

    /** 진행 중인 스트림 주소 조회 작업 */
    private var resolveJob: Job? = null

    /** 주소를 받아오는 중인 채널 ID (null 이 아니면 "연결 중" 상태를 유지) */
    private var resolvingChannelId: String? = null

    /** 진행 중인 취침 예약 작업 */
    private var sleepTimerJob: Job? = null

    private val playerListener = object : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                RadioStateStore.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        errorMessage = getString(R.string.error_stream_ended)
                    )
                }
            } else {
                refreshFromPlayer()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refreshFromPlayer()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            refreshFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            resolvingChannelId = null
            RadioStateStore.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    errorMessage = playbackErrorMessage(error)
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        lastChannelStore = LastChannelStore(this)
        urlResolver = StreamUrlResolver(this)

        // 알림 채널 이름을 한국어로 바꾸고 작은 아이콘을 라디오 모양으로 지정한다.
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.notification_channel_name)
            .build()
            .apply { setSmallIcon(R.drawable.ic_stat_radio) }
        setMediaNotificationProvider(notificationProvider)

        // 오디오 전용 음악 스트림: 오디오 포커스(전화 수신 시 자동 일시정지 등)를 ExoPlayer 가 직접 처리
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(StreamUrlResolver.USER_AGENT)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        exoPlayer.addListener(playerListener)
        player = exoPlayer

        val session = MediaSession.Builder(this, exoPlayer)
            .setId(SESSION_ID)
            .build()
        mediaSession = session
        // MediaController 가 연결되지 않아도 알림 표시·포그라운드 전환이 동작하도록 서비스에 직접 등록한다.
        addSession(session)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            when (intent.action) {
                ACTION_PLAY_CHANNEL -> intent.getStringExtra(EXTRA_CHANNEL_ID)?.let { playChannel(it) }
                ACTION_PAUSE -> pausePlayback()
                ACTION_RESUME -> resumePlayback()
                ACTION_SET_SLEEP_TIMER -> setSleepTimer(intent.getIntExtra(EXTRA_MINUTES, 0))
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        resolveJob?.cancel()
        resolveJob = null
        resolvingChannelId = null

        player?.let {
            it.removeListener(playerListener)
            it.release()
        }
        player = null
        mediaSession?.release()
        mediaSession = null
        serviceScope.cancel()

        // 서비스가 내려가면 화면은 "마지막 채널을 고른 대기 상태"로 돌아간다.
        val lastChannelId = lastChannelStore.lastChannelId
            ?.takeIf { RadioChannels.findById(it) != null }
            ?: RadioChannels.defaultChannel.id
        RadioStateStore.update { RadioUiState(currentChannelId = lastChannelId) }

        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // 재생 제어
    // ---------------------------------------------------------------------

    private fun playChannel(channelId: String) {
        val channel = RadioChannels.findById(channelId) ?: return
        val exoPlayer = player ?: return

        resolveJob?.cancel()
        resolveJob = null

        resolvingChannelId = channel.id
        lastChannelStore.lastChannelId = channel.id
        RadioStateStore.update {
            it.copy(
                currentChannelId = channel.id,
                status = PlaybackStatus.LOADING,
                errorMessage = null
            )
        }

        // 이전 방송 소리를 멈추고 새 방송 주소를 받아온다.
        exoPlayer.pause()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()

        resolveJob = serviceScope.launch {
            try {
                val streamUrl = urlResolver.resolve(channel)
                if (resolvingChannelId != channel.id) return@launch
                resolvingChannelId = null

                val mediaItem = MediaItem.Builder()
                    .setMediaId(channel.id)
                    .setUri(streamUrl)
                    .setMimeType(MimeTypes.APPLICATION_M3U8)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(channel.name)
                            .setArtist("${channel.broadcaster.displayName} · ${channel.frequency}")
                            .setAlbumTitle(getString(R.string.app_name))
                            .build()
                    )
                    .build()

                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.play()
                refreshFromPlayer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (resolvingChannelId == channel.id) {
                    resolvingChannelId = null
                    val message = (e as? StreamResolveException)?.message
                        ?: getString(R.string.error_cannot_connect)
                    RadioStateStore.update {
                        it.copy(status = PlaybackStatus.ERROR, errorMessage = message)
                    }
                }
            }
        }
    }

    private fun pausePlayback() {
        val exoPlayer = player ?: return

        // 주소를 받아오는 도중에 멈추면 조회를 취소한다.
        if (resolvingChannelId != null) {
            resolveJob?.cancel()
            resolveJob = null
            resolvingChannelId = null
            RadioStateStore.update { it.copy(status = PlaybackStatus.PAUSED) }
        }

        exoPlayer.pause()
        refreshFromPlayer()
    }

    private fun resumePlayback() {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        val channelId = state.currentChannelId ?: RadioChannels.defaultChannel.id

        val hasMedia = exoPlayer.currentMediaItem != null
        val mediaReady = exoPlayer.playbackState == Player.STATE_READY ||
            exoPlayer.playbackState == Player.STATE_BUFFERING

        if (state.status == PlaybackStatus.PAUSED && hasMedia && mediaReady) {
            if (exoPlayer.playbackState == Player.STATE_READY) {
                // 라이브 방송이므로 멈춘 동안 지난 부분을 따라가지 않고 현재 시점으로 맞춰 이어 듣는다.
                exoPlayer.seekToDefaultPosition()
            }
            exoPlayer.play()
            refreshFromPlayer()
        } else {
            // 이전 스트림이 없거나(앱을 다시 열었을 때 등) 토큰이 만료되었을 수 있으니 새로 받아온다.
            playChannel(channelId)
        }
    }

    /** 플레이어 상태를 보고 화면 상태를 최신으로 맞춘다. */
    private fun refreshFromPlayer() {
        val exoPlayer = player ?: return
        if (resolvingChannelId != null) return

        val current = RadioStateStore.state.value
        if (current.currentChannelId == null) return

        if (exoPlayer.playerError != null) {
            if (current.status != PlaybackStatus.ERROR) {
                RadioStateStore.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        errorMessage = getString(R.string.error_playback)
                    )
                }
            }
            return
        }
        // 주소 조회 단계에서 낸 오류 메시지는 다음 재생 시도 전까지 그대로 둔다.
        if (current.status == PlaybackStatus.ERROR) return

        val status = when {
            exoPlayer.isPlaying -> PlaybackStatus.PLAYING
            exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady -> PlaybackStatus.LOADING
            else -> PlaybackStatus.PAUSED
        }
        if (current.status != status || current.errorMessage != null) {
            RadioStateStore.update { it.copy(status = status, errorMessage = null) }
        }
    }

    private fun playbackErrorMessage(error: PlaybackException): String {
        val isNetworkError =
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        return if (isNetworkError) {
            getString(R.string.error_no_network)
        } else {
            getString(R.string.error_playback)
        }
    }

    // ---------------------------------------------------------------------
    // 취침 예약
    // ---------------------------------------------------------------------

    private fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (minutes <= 0) {
            RadioStateStore.update { it.copy(sleepTimerMinutes = 0, sleepTimerRemainingSeconds = 0) }
            return
        }

        RadioStateStore.update {
            it.copy(sleepTimerMinutes = minutes, sleepTimerRemainingSeconds = minutes * 60)
        }

        sleepTimerJob = serviceScope.launch {
            var remainingSeconds = minutes * 60
            while (isActive && remainingSeconds > 0) {
                delay(1_000L)
                remainingSeconds -= 1
                RadioStateStore.update { it.copy(sleepTimerRemainingSeconds = remainingSeconds) }
            }
            if (remainingSeconds <= 0) {
                sleepTimerJob = null
                RadioStateStore.update { it.copy(sleepTimerMinutes = 0, sleepTimerRemainingSeconds = 0) }
                // 시간이 되면 소리만 멈춘다. (앱은 그대로 두어 다음 날 아침 버튼 한 번으로 다시 듣기 쉽게)
                player?.let { exoPlayer ->
                    exoPlayer.pause()
                    refreshFromPlayer()
                }
            }
        }
    }

    companion object {
        const val ACTION_PLAY_CHANNEL = "com.moonyeonsig.parentsradio.action.PLAY_CHANNEL"
        const val ACTION_PAUSE = "com.moonyeonsig.parentsradio.action.PAUSE"
        const val ACTION_RESUME = "com.moonyeonsig.parentsradio.action.RESUME"
        const val ACTION_SET_SLEEP_TIMER = "com.moonyeonsig.parentsradio.action.SET_SLEEP_TIMER"

        const val EXTRA_CHANNEL_ID = "com.moonyeonsig.parentsradio.extra.CHANNEL_ID"
        const val EXTRA_MINUTES = "com.moonyeonsig.parentsradio.extra.MINUTES"

        private const val SESSION_ID = "parents_radio"
    }
}
