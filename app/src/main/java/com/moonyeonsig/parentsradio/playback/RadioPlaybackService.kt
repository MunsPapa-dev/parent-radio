package com.moonyeonsig.parentsradio.playback

import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.data.LastChannelStore
import com.moonyeonsig.parentsradio.data.LibraryKind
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
import java.io.File

/**
 * 백그라운드 라디오·노래 재생을 담당하는 MediaSessionService.
 *
 * - ExoPlayer(Media3) 로 HLS 라디오 스트림과 휴대폰에 저장된 곡(트로트·불경)을 재생하고,
 *   MediaSession 을 서비스에 등록해 알림창·잠금 화면·이어폰 버튼으로 재생/멈춤을 조절할 수 있게 합니다.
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

    /** 노래 재생 위치를 주기적으로 화면에 알려 주는 작업 */
    private var positionJob: Job? = null

    private val playerListener = object : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            val current = RadioStateStore.state.value
            if (playbackState == Player.STATE_ENDED && !current.mode.isStoredSong) {
                // 라디오는 실시간 방송이라 끝나면 연결이 끊긴 것 → 오류 안내
                RadioStateStore.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        errorMessage = getString(R.string.error_stream_ended)
                    )
                }
            } else if (playbackState == Player.STATE_ENDED && current.mode.isStoredSong) {
                // 노래 목록의 마지막 곡까지 다 들었음 → 멈춘 상태 (오류 아님)
                refreshFromPlayer()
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

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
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

        // 라디오 방송은 http(s) 주소를, 휴대폰에 저장된 노래(트로트)는 file:// 주소를 쓴다.
        // DefaultHttpDataSource 는 http(s) 만 다루므로, file:// 과 content:// 까지 처리하는
        // DefaultDataSource 로 감싸서 두 가지 모두 재생되게 한다.
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(StreamUrlResolver.USER_AGENT)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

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

        startPositionUpdates()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            when (intent.action) {
                ACTION_PLAY_CHANNEL -> intent.getStringExtra(EXTRA_CHANNEL_ID)?.let { playChannel(it) }
                ACTION_PAUSE -> pausePlayback()
                ACTION_RESUME -> resumePlayback()
                ACTION_SET_SLEEP_TIMER -> setSleepTimer(intent.getIntExtra(EXTRA_MINUTES, 0))
                ACTION_PLAY_TROT -> handlePlayTrot(intent)
                ACTION_TROT_NEXT -> skipToNext()
                ACTION_TROT_PREVIOUS -> skipToPrevious()
                ACTION_TROT_SEEK -> seekTrotTo(intent.getLongExtra(EXTRA_POSITION_MS, 0L))
                ACTION_TROT_SET_REPEAT_ONE -> setTrotRepeatOne(intent.getBooleanExtra(EXTRA_REPEAT_ONE, false))
                ACTION_TROT_REMOVE_SONG -> intent.getStringExtra(EXTRA_SONG_ID)?.let { removeTrotSong(it) }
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
        positionJob?.cancel()
        positionJob = null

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
    // 라디오 재생 제어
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
                mode = PlaybackMode.RADIO,
                status = PlaybackStatus.LOADING,
                errorMessage = null,
                currentSongId = null,
                currentSongTitle = null,
                currentSongArtist = null,
                positionMs = 0L,
                durationMs = 0L,
                queueSize = 0,
                queueIndex = 0,
                shuffleEnabled = false,
                repeatOne = false
            )
        }

        // 이전 방송·노래 소리를 멈추고 새 방송 주소를 받아온다.
        exoPlayer.pause()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        // 라디오는 실시간 방송이므로 1곡 반복재생을 끈다.
        exoPlayer.repeatMode = Player.REPEAT_MODE_OFF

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

        // 저장된 노래(트로트·불경)는 멈춘 자리에서 그대로 이어 듣는다.
        if (state.mode.isStoredSong) {
            if (exoPlayer.currentMediaItem != null) {
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    // 목록 끝까지 다 들은 뒤 다시 재생 → 첫 곡부터
                    exoPlayer.seekTo(0, 0L)
                }
                exoPlayer.prepare()
                exoPlayer.play()
                refreshFromPlayer()
            }
            return
        }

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

    // ---------------------------------------------------------------------
    // 저장된 곡(트로트·불경) 재생 제어
    // ---------------------------------------------------------------------

    private fun handlePlayTrot(intent: Intent) {
        val ids = intent.getStringArrayListExtra(EXTRA_TROT_IDS) ?: return
        val titles = intent.getStringArrayListExtra(EXTRA_TROT_TITLES) ?: arrayListOf()
        val artists = intent.getStringArrayListExtra(EXTRA_TROT_ARTISTS) ?: arrayListOf()
        val startIndex = intent.getIntExtra(EXTRA_TROT_INDEX, 0)
        val shuffle = intent.getBooleanExtra(EXTRA_TROT_SHUFFLE, false)
        val repeatOne = intent.getBooleanExtra(EXTRA_TROT_REPEAT_ONE, false)
        // 보관함 종류(트로트/불경)를 알려 주지 않는 예전 요청은 트로트로 본다.
        val kind = intent.getStringExtra(EXTRA_LIBRARY_KIND)
            ?.let { name -> runCatching { LibraryKind.valueOf(name) }.getOrNull() }
            ?: LibraryKind.TROT
        playTrot(ids, titles, artists, startIndex, shuffle, repeatOne, kind)
    }

    private fun playTrot(
        ids: ArrayList<String>,
        titles: ArrayList<String>,
        artists: ArrayList<String>,
        startIndex: Int,
        shuffle: Boolean,
        repeatOne: Boolean,
        kind: LibraryKind
    ) {
        val exoPlayer = player ?: return
        val count = ids.size
        if (count == 0) return

        resolveJob?.cancel()
        resolveJob = null
        resolvingChannelId = null

        val mode = if (kind == LibraryKind.BUDDHIST) PlaybackMode.BUDDHIST else PlaybackMode.TROT
        val albumTitle = if (kind == LibraryKind.BUDDHIST) {
            getString(R.string.album_title_buddhist)
        } else {
            getString(R.string.app_name)
        }

        val index = startIndex.coerceIn(0, count - 1)
        val items = ArrayList<MediaItem>(count)
        for (i in 0 until count) {
            val path = ids[i]
            val title = titles.getOrNull(i)?.takeIf { it.isNotBlank() } ?: File(path).name
            val artist = artists.getOrNull(i).orEmpty()
            items.add(
                MediaItem.Builder()
                    .setMediaId(path)
                    .setUri(Uri.fromFile(File(path)))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(artist)
                            .setAlbumTitle(albumTitle)
                            .build()
                    )
                    .build()
            )
        }

        // 이전 라디오·노래를 멈추고 정리한 뒤 새 재생 목록을 넣는다.
        exoPlayer.pause()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        // 1곡 반복재생이면 이 노래만 계속 되풀이하고, 아니면 목록 순서대로 이어서 든다.
        exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF

        val first = items[index]
        RadioStateStore.update {
            it.copy(
                mode = mode,
                status = PlaybackStatus.LOADING,
                errorMessage = null,
                currentSongId = first.mediaId,
                currentSongTitle = first.mediaMetadata.title?.toString(),
                currentSongArtist = first.mediaMetadata.artist?.toString(),
                positionMs = 0L,
                durationMs = 0L,
                queueSize = count,
                queueIndex = index,
                shuffleEnabled = shuffle,
                repeatOne = repeatOne
            )
        }

        exoPlayer.setMediaItems(items, index, 0L)
        exoPlayer.prepare()
        exoPlayer.play()
        refreshFromPlayer()
    }

    private fun skipToNext() {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        if (!state.mode.isStoredSong) return
        if (exoPlayer.mediaItemCount == 0) return
        val wasActive = state.status == PlaybackStatus.PLAYING || state.status == PlaybackStatus.LOADING ||
            exoPlayer.playbackState == Player.STATE_ENDED
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
        } else {
            // 마지막 곡이면 처음 곡으로 돌아간다.
            exoPlayer.seekTo(0, 0L)
        }
        if (wasActive) exoPlayer.play()
        refreshFromPlayer()
    }

    private fun skipToPrevious() {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        if (!state.mode.isStoredSong) return
        if (exoPlayer.mediaItemCount == 0) return
        val wasActive = state.status == PlaybackStatus.PLAYING || state.status == PlaybackStatus.LOADING ||
            exoPlayer.playbackState == Player.STATE_ENDED
        if (exoPlayer.currentPosition > 3_000L) {
            // 3초 넘게 들었으면 지금 곡을 처음부터
            exoPlayer.seekTo(0L)
        } else if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
        } else {
            exoPlayer.seekTo(exoPlayer.mediaItemCount - 1, 0L)
        }
        if (wasActive) exoPlayer.play()
        refreshFromPlayer()
    }

    /** 지금 듣는 노래를 사용자가 고른 위치(밀리초)로 옮긴다. */
    private fun seekTrotTo(positionMs: Long) {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        if (!state.mode.isStoredSong) return
        val duration = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: state.durationMs
        if (duration <= 0L) return
        val target = positionMs.coerceIn(0L, duration)
        exoPlayer.seekTo(target)
        // 플레이어 위치가 바로 반영되기 전에 화면이 잠깐 되돌아가지 않도록 즉시 알려 준다.
        RadioStateStore.update { it.copy(positionMs = target) }
    }

    /** 1곡 반복재생을 켜거나 끈다. */
    private fun setTrotRepeatOne(repeatOne: Boolean) {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        if (!state.mode.isStoredSong) return
        exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        RadioStateStore.update { it.copy(repeatOne = repeatOne) }
        refreshFromPlayer()
    }

    /**
     * 재생 목록에서 노래 한 곡을 뺀다. (삭제했거나 '듣지 않기'로 설정했을 때)
     * 지금 듣던 곡이면 다음 곡으로 넘어가고, 목록에 남은 곡이 없으면 조용히 멈춘다.
     */
    private fun removeTrotSong(songId: String) {
        val exoPlayer = player ?: return
        val state = RadioStateStore.state.value
        if (!state.mode.isStoredSong) return

        var index = -1
        for (i in 0 until exoPlayer.mediaItemCount) {
            if (exoPlayer.getMediaItemAt(i).mediaId == songId) {
                index = i
                break
            }
        }
        if (index < 0) return

        exoPlayer.removeMediaItem(index)
        if (exoPlayer.mediaItemCount == 0) {
            // 마지막 남은 곡이었다면 깨끗하게 멈춘다.
            exoPlayer.stop()
            RadioStateStore.update {
                it.copy(
                    status = PlaybackStatus.IDLE,
                    errorMessage = null,
                    currentSongId = null,
                    currentSongTitle = null,
                    currentSongArtist = null,
                    positionMs = 0L,
                    durationMs = 0L,
                    queueSize = 0,
                    queueIndex = 0
                )
            }
        } else {
            refreshFromPlayer()
        }
    }

    /** 노래 재생 중에는 0.5초마다 재생 위치와 길이를 갱신해 진행 막대를 움직인다. */
    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = serviceScope.launch {
            while (isActive) {
                delay(500L)
                val exoPlayer = player ?: continue
                val state = RadioStateStore.state.value
                if (!state.mode.isStoredSong) continue
                val duration = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: state.durationMs
                val position = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (state.positionMs != position || state.durationMs != duration) {
                    RadioStateStore.update { it.copy(positionMs = position, durationMs = duration) }
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // 플레이어 상태 → 화면 상태
    // ---------------------------------------------------------------------

    /** 플레이어 상태를 보고 화면 상태를 최신으로 맞춘다. */
    private fun refreshFromPlayer() {
        val exoPlayer = player ?: return
        if (resolvingChannelId != null) return

        val current = RadioStateStore.state.value

        if (current.mode.isStoredSong) {
            refreshFromTrotPlayer(exoPlayer, current)
            return
        }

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

    private fun refreshFromTrotPlayer(exoPlayer: ExoPlayer, current: RadioUiState) {
        val repeatOne = exoPlayer.repeatMode == Player.REPEAT_MODE_ONE
        if (exoPlayer.mediaItemCount == 0 && exoPlayer.playerError == null) {
            // 재생 목록이 비었음 (듣던 곡이 지워지거나 듣지 않기로 빠진 경우)
            val cleared = current.copy(
                status = PlaybackStatus.IDLE,
                errorMessage = null,
                currentSongId = null,
                currentSongTitle = null,
                currentSongArtist = null,
                positionMs = 0L,
                durationMs = 0L,
                queueIndex = 0,
                queueSize = 0,
                repeatOne = repeatOne
            )
            if (cleared != current) {
                RadioStateStore.update { cleared }
            }
            return
        }
        val mediaItem = exoPlayer.currentMediaItem
        val songId = mediaItem?.mediaId ?: current.currentSongId
        val title = mediaItem?.mediaMetadata?.title?.toString() ?: current.currentSongTitle
        val artist = mediaItem?.mediaMetadata?.artist?.toString() ?: current.currentSongArtist
        val hasError = exoPlayer.playerError != null
        val status = when {
            hasError -> PlaybackStatus.ERROR
            exoPlayer.playbackState == Player.STATE_ENDED -> PlaybackStatus.PAUSED
            exoPlayer.isPlaying -> PlaybackStatus.PLAYING
            exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady -> PlaybackStatus.LOADING
            else -> PlaybackStatus.PAUSED
        }
        val errorMessage = if (hasError) {
            if (current.mode == PlaybackMode.BUDDHIST) {
                getString(R.string.error_buddhist_playback)
            } else {
                getString(R.string.error_trot_playback)
            }
        } else {
            null
        }
        val duration = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: current.durationMs
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        val index = exoPlayer.currentMediaItemIndex.coerceAtLeast(0)
        val size = exoPlayer.mediaItemCount

        val updated = current.copy(
            status = status,
            errorMessage = errorMessage,
            currentSongId = songId,
            currentSongTitle = title,
            currentSongArtist = artist,
            positionMs = position,
            durationMs = duration,
            queueIndex = index,
            queueSize = size,
            repeatOne = repeatOne
        )
        if (updated != current) {
            RadioStateStore.update { updated }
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
        const val ACTION_PLAY_TROT = "com.moonyeonsig.parentsradio.action.PLAY_TROT"
        const val ACTION_TROT_NEXT = "com.moonyeonsig.parentsradio.action.TROT_NEXT"
        const val ACTION_TROT_PREVIOUS = "com.moonyeonsig.parentsradio.action.TROT_PREVIOUS"
        const val ACTION_TROT_SEEK = "com.moonyeonsig.parentsradio.action.TROT_SEEK"
        const val ACTION_TROT_SET_REPEAT_ONE = "com.moonyeonsig.parentsradio.action.TROT_SET_REPEAT_ONE"
        const val ACTION_TROT_REMOVE_SONG = "com.moonyeonsig.parentsradio.action.TROT_REMOVE_SONG"

        const val EXTRA_CHANNEL_ID = "com.moonyeonsig.parentsradio.extra.CHANNEL_ID"
        const val EXTRA_MINUTES = "com.moonyeonsig.parentsradio.extra.MINUTES"
        const val EXTRA_TROT_IDS = "com.moonyeonsig.parentsradio.extra.TROT_IDS"
        const val EXTRA_TROT_TITLES = "com.moonyeonsig.parentsradio.extra.TROT_TITLES"
        const val EXTRA_TROT_ARTISTS = "com.moonyeonsig.parentsradio.extra.TROT_ARTISTS"
        const val EXTRA_TROT_INDEX = "com.moonyeonsig.parentsradio.extra.TROT_INDEX"
        const val EXTRA_TROT_SHUFFLE = "com.moonyeonsig.parentsradio.extra.TROT_SHUFFLE"
        const val EXTRA_POSITION_MS = "com.moonyeonsig.parentsradio.extra.POSITION_MS"
        const val EXTRA_TROT_REPEAT_ONE = "com.moonyeonsig.parentsradio.extra.TROT_REPEAT_ONE"
        const val EXTRA_LIBRARY_KIND = "com.moonyeonsig.parentsradio.extra.LIBRARY_KIND"
        const val EXTRA_REPEAT_ONE = "com.moonyeonsig.parentsradio.extra.REPEAT_ONE"
        const val EXTRA_SONG_ID = "com.moonyeonsig.parentsradio.extra.SONG_ID"

        private const val SESSION_ID = "parents_radio"
    }
}
