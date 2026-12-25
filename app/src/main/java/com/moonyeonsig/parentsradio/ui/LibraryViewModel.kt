package com.moonyeonsig.parentsradio.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moonyeonsig.parentsradio.data.LibraryInfo
import com.moonyeonsig.parentsradio.data.LibraryKind
import com.moonyeonsig.parentsradio.data.LibraryPreferencesStore
import com.moonyeonsig.parentsradio.data.MusicDownloadException
import com.moonyeonsig.parentsradio.data.MusicDownloader
import com.moonyeonsig.parentsradio.data.MusicLibrary
import com.moonyeonsig.parentsradio.data.MusicPack
import com.moonyeonsig.parentsradio.data.MusicPackStore
import com.moonyeonsig.parentsradio.data.MusicZipException
import com.moonyeonsig.parentsradio.data.MusicZipExtractor
import com.moonyeonsig.parentsradio.data.TrotSong
import com.moonyeonsig.parentsradio.playback.PlaybackMode
import com.moonyeonsig.parentsradio.playback.PlaybackStatus
import com.moonyeonsig.parentsradio.playback.RadioPlaybackService
import com.moonyeonsig.parentsradio.playback.RadioStateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 음악 내려받기 창의 진행 상태 */
data class DownloadUiState(
    val visible: Boolean = false,
    val packs: List<MusicPack> = emptyList(),
    val isBusy: Boolean = false,
    val progressPercent: Int? = null,
    val statusText: String = "",
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

/**
 * 저장된 곡 보관함 탭(`트로트` · `불경`)과 내려받기 창을 담당한다.
 *
 * 보관함 종류([kind])마다 저장 폴더·설정·음악팩 주소가 완전히 따로 있어서,
 * 트로트 100곡과 애창곡 설정은 불경 탭을 추가해도 그대로 남는다.
 *
 * - 저장된 노래 목록 검색·가수(스님) 필터
 * - 애창곡(즐겨찾기) · 듣지 않기 설정과 노래 삭제 (노래를 꾹 눌렀을 때)
 * - 노래 재생 명령을 [RadioPlaybackService] 에 전달 (백그라운드·잠금화면 조작·전화 일시정지는 서비스가 처리)
 * - 구글 드라이브/ZIP 주소 자동 다운로드와 휴대폰 ZIP 파일 불러오기
 */
open class LibraryViewModel(
    application: Application,
    val kind: LibraryKind
) : AndroidViewModel(application) {

    val labels: LibraryLabels = labelsFor(kind)

    /** 이 보관함의 곡이 재생 중일 때의 플레이어 모드 */
    val playbackMode: PlaybackMode =
        if (kind == LibraryKind.BUDDHIST) PlaybackMode.BUDDHIST else PlaybackMode.TROT

    private val library = MusicLibrary(application, kind)
    private val packStore = MusicPackStore(application, kind)
    private val downloader = MusicDownloader(application)
    private val extractor = MusicZipExtractor()
    private val prefs = LibraryPreferencesStore(application, kind)

    private val _songs = MutableStateFlow<List<TrotSong>>(emptyList())
    val songs: StateFlow<List<TrotSong>> = _songs.asStateFlow()

    private val _libraryInfo = MutableStateFlow(LibraryInfo())
    val libraryInfo: StateFlow<LibraryInfo> = _libraryInfo.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _artistFilter = MutableStateFlow<String?>(null)
    val artistFilter: StateFlow<String?> = _artistFilter.asStateFlow()

    /** 애창곡(즐겨찾기)으로 등록한 노래 ID (파일 절대 경로) */
    private val _favoriteIds = MutableStateFlow<Set<String>>(prefs.favoriteIds())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    /** 듣지 않기로 설정한 노래 ID (파일 절대 경로) */
    private val _hiddenIds = MutableStateFlow<Set<String>>(prefs.hiddenIds())
    val hiddenIds: StateFlow<Set<String>> = _hiddenIds.asStateFlow()

    /** 화면 위에 잠깐 보여 주는 안내 문구 */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _downloadState = MutableStateFlow(DownloadUiState())
    val downloadState: StateFlow<DownloadUiState> = _downloadState.asStateFlow()

    private val app: Application
        get() = getApplication<Application>()

    private var lastThrottleMs = 0L
    private var messageJob: Job? = null

    init {
        _downloadState.update { it.copy(packs = packStore.load()) }
        refreshLibrary()
    }

    // ---------------------------------------------------------------------
    // 목록·검색·필터
    // ---------------------------------------------------------------------

    fun refreshLibrary() {
        viewModelScope.launch { rescan() }
    }

    private suspend fun rescan() {
        val result = withContext(Dispatchers.IO) {
            val list = library.scan()
            val info = LibraryInfo(
                count = list.size,
                totalBytes = library.totalBytes(),
                folderPath = library.musicDir.absolutePath
            )
            // 이미 사라진 파일의 애창곡·듣지 않기 기록은 정리한다.
            val staleIds = (prefs.favoriteIds() + prefs.hiddenIds()).filter { id -> !File(id).exists() }
            staleIds.forEach { prefs.removeSong(it) }
            list to info
        }
        _songs.value = result.first
        _libraryInfo.value = result.second
        _favoriteIds.value = prefs.favoriteIds()
        _hiddenIds.value = prefs.hiddenIds()
        val currentFilter = _artistFilter.value
        if (currentFilter != null && result.first.none { it.artist == currentFilter }) {
            _artistFilter.value = null
        }
    }

    /** 화면 위에 안내 문구를 잠깐(4초) 보여 준다. */
    private fun showMessage(text: String) {
        _message.value = text
        messageJob?.cancel()
        messageJob = viewModelScope.launch {
            delay(4_000L)
            if (_message.value == text) _message.value = null
        }
    }

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun onArtistFilterChange(artist: String?) {
        _artistFilter.value = artist
    }

    private fun filteredSongs(): List<TrotSong> {
        val query = _searchQuery.value.trim().lowercase()
        val artist = _artistFilter.value
        return _songs.value.filter { song ->
            val artistMatches = artist == null || song.artist == artist
            val queryMatches = query.isEmpty() ||
                song.title.lowercase().contains(query) ||
                song.artist.lowercase().contains(query)
            artistMatches && queryMatches
        }
    }

    /** 지금 검색·가수 필터에 보이는 곡 중에서 재생할 수 있는 곡 (듣지 않기 제외) */
    private fun playableSongs(): List<TrotSong> = filteredSongs().filter { it.id !in _hiddenIds.value }

    /** 저장된 전체 곡 중에서 재생할 수 있는 곡 (듣지 않기 제외) */
    private fun allPlayableSongs(): List<TrotSong> = _songs.value.filter { it.id !in _hiddenIds.value }

    /** 애창곡 중 재생할 수 있는 곡 (듣지 않기 제외, 저장된 순서 그대로) */
    private fun favoriteSongs(): List<TrotSong> {
        val favorites = _favoriteIds.value
        val hidden = _hiddenIds.value
        return _songs.value.filter { it.id in favorites && it.id !in hidden }
    }

    // ---------------------------------------------------------------------
    // 노래 재생
    // ---------------------------------------------------------------------

    fun onPlayAll() {
        val list = playableSongs()
        if (list.isEmpty()) {
            showMessage(if (_songs.value.isEmpty()) labels.noSongsMessage else labels.noPlayableMessage)
            return
        }
        playQueue(list, 0, false, false)
    }

    fun onShufflePlay() {
        val list = playableSongs()
        if (list.isEmpty()) {
            showMessage(if (_songs.value.isEmpty()) labels.noSongsMessage else labels.noPlayableMessage)
            return
        }
        playQueue(list.shuffled(), 0, true, false)
    }

    /** `애창곡`/`즐겨찾기` 버튼: 등록한 곡만 모아서 재생한다. */
    fun onPlayFavorites() {
        val list = favoriteSongs()
        if (list.isEmpty()) {
            showMessage(
                if (_favoriteIds.value.isEmpty()) {
                    labels.noFavoritesMessage
                } else {
                    labels.favoritesAllHiddenMessage
                }
            )
            return
        }
        playQueue(list, 0, false, false)
        showMessage(labels.favoritesPlayingMessage(list.size))
    }

    fun onSongClick(song: TrotSong) {
        if (song.id in _hiddenIds.value) {
            showMessage(labels.hiddenSongClickMessage)
            return
        }
        val visible = playableSongs()
        val queue = if (visible.any { it.id == song.id }) visible else allPlayableSongs()
        if (queue.isEmpty()) {
            showMessage(labels.noPlayableMessage)
            return
        }
        val index = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val state = RadioStateStore.state.value

        if (state.mode == playbackMode && state.currentSongId == song.id) {
            when (state.status) {
                PlaybackStatus.PLAYING, PlaybackStatus.LOADING ->
                    sendServiceAction(RadioPlaybackService.ACTION_PAUSE)

                PlaybackStatus.PAUSED ->
                    sendServiceAction(RadioPlaybackService.ACTION_RESUME)

                PlaybackStatus.IDLE, PlaybackStatus.ERROR ->
                    playQueue(queue, index, false, state.repeatOne)
            }
        } else {
            playQueue(queue, index, false, state.mode == playbackMode && state.repeatOne)
        }
    }

    /** 크게 보이는 재생/멈춤 버튼 */
    fun onPlayPause() {
        val state = RadioStateStore.state.value

        if (state.mode != playbackMode) {
            val list = playableSongs().ifEmpty { allPlayableSongs() }
            if (list.isEmpty()) return
            val index = list.indexOfFirst { it.id == state.currentSongId }.let { if (it >= 0) it else 0 }
            playQueue(list, index, false, false)
            return
        }

        when (state.status) {
            PlaybackStatus.PLAYING, PlaybackStatus.LOADING ->
                sendServiceAction(RadioPlaybackService.ACTION_PAUSE)

            PlaybackStatus.PAUSED ->
                sendServiceAction(RadioPlaybackService.ACTION_RESUME)

            PlaybackStatus.IDLE, PlaybackStatus.ERROR -> {
                val list = playableSongs().ifEmpty { allPlayableSongs() }
                if (list.isEmpty()) return
                val index = list.indexOfFirst { it.id == state.currentSongId }.let { if (it >= 0) it else 0 }
                playQueue(list, index, false, state.repeatOne)
            }
        }
    }

    // ---------------------------------------------------------------------
    // 노래를 꾹 눌렀을 때: 애창곡(즐겨찾기) · 1곡 반복 · 듣지 않기 · 삭제
    // ---------------------------------------------------------------------

    /** 애창곡(즐겨찾기) 등록/해제 */
    fun onToggleFavorite(song: TrotSong) {
        val nowFavorite = song.id !in _favoriteIds.value
        prefs.setFavorite(song.id, nowFavorite)
        _favoriteIds.value = prefs.favoriteIds()
        showMessage(if (nowFavorite) labels.favoriteAddedMessage else labels.favoriteRemovedMessage)
    }

    /** 듣지 않기 / 다시 듣기 — 파일은 지우지 않고 재생만 되지 않게 한다. */
    fun onToggleHidden(song: TrotSong) {
        val nowHidden = song.id !in _hiddenIds.value
        prefs.setHidden(song.id, nowHidden)
        _hiddenIds.value = prefs.hiddenIds()
        if (nowHidden) {
            // 지금 재생 목록에 들어 있으면 바로 빼서 그 노래가 이어서 재생되지 않게 한다.
            sendServiceAction(RadioPlaybackService.ACTION_TROT_REMOVE_SONG) {
                putExtra(RadioPlaybackService.EXTRA_SONG_ID, song.id)
            }
            showMessage("듣지 않기로 설정했어요.\n목록에 남아 있고 재생만 되지 않아요.")
        } else {
            showMessage("다시 들을 수 있어요.")
        }
    }

    /** 이 노래를 1곡 반복재생으로 바로 재생한다. */
    fun onPlayRepeatOne(song: TrotSong) {
        if (song.id in _hiddenIds.value) {
            showMessage(labels.hiddenSongClickMessage)
            return
        }
        val visible = playableSongs()
        val queue = if (visible.any { it.id == song.id }) visible else allPlayableSongs()
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playQueue(queue, index, false, true)
        showMessage("🔁 1곡 반복재생을 시작했어요.")
    }

    /** 지금 듣는 노래의 1곡 반복재생 켜기/끄기 */
    fun onToggleRepeatOne() {
        val state = RadioStateStore.state.value
        if (state.mode != playbackMode || state.currentSongId == null) {
            showMessage(labels.playFirstMessage)
            return
        }
        val next = !state.repeatOne
        // 서비스가 반영하기 전에 화면이 잠깐 되돌아가지 않도록 먼저 반영한다.
        RadioStateStore.update { it.copy(repeatOne = next) }
        sendServiceAction(RadioPlaybackService.ACTION_TROT_SET_REPEAT_ONE) {
            putExtra(RadioPlaybackService.EXTRA_REPEAT_ONE, next)
        }
        showMessage(if (next) "🔁 1곡 반복을 켰어요." else "1곡 반복을 껐어요.")
    }

    /** 노래 파일을 휴대폰에서 완전히 지운다. (화면에서 확인을 받은 뒤에만 부른다) */
    fun onDeleteSong(song: TrotSong) {
        viewModelScope.launch {
            // 재생 중이거나 재생 목록에 들어 있으면 먼저 빼서 소리를 멈춘다.
            sendServiceAction(RadioPlaybackService.ACTION_TROT_REMOVE_SONG) {
                putExtra(RadioPlaybackService.EXTRA_SONG_ID, song.id)
            }
            val deleted = withContext(Dispatchers.IO) {
                try {
                    val file = File(song.id)
                    !file.exists() || file.delete()
                } catch (e: Exception) {
                    false
                }
            }
            if (deleted) {
                prefs.removeSong(song.id)
                _favoriteIds.value = prefs.favoriteIds()
                _hiddenIds.value = prefs.hiddenIds()
                showMessage("🗑 '${song.title}' 삭제했어요.")
            } else {
                showMessage("파일을 삭제하지 못했어요.\n잠시 뒤 다시 시도해 주세요.")
            }
            rescan()
        }
    }

    fun onPrevious() {
        sendServiceAction(RadioPlaybackService.ACTION_TROT_PREVIOUS)
    }

    fun onNext() {
        sendServiceAction(RadioPlaybackService.ACTION_TROT_NEXT)
    }

    /** 진행 바에서 고른 위치로 지금 듣는 노래를 옮긴다. */
    fun onSeekTo(positionMs: Long) {
        val state = RadioStateStore.state.value
        if (state.mode == playbackMode && state.durationMs > 0L) {
            val target = positionMs.coerceIn(0L, state.durationMs)
            // 서비스가 처리하기 전에 화면이 잠깐 되돌아가지 않도록 먼저 반영한다.
            RadioStateStore.update { it.copy(positionMs = target) }
        }
        sendServiceAction(RadioPlaybackService.ACTION_TROT_SEEK) {
            putExtra(RadioPlaybackService.EXTRA_POSITION_MS, positionMs)
        }
    }

    private fun playQueue(queue: List<TrotSong>, startIndex: Int, shuffle: Boolean, repeatOne: Boolean) {
        if (queue.isEmpty()) return
        val ids = ArrayList<String>(queue.size)
        val titles = ArrayList<String>(queue.size)
        val artists = ArrayList<String>(queue.size)
        queue.forEach { song ->
            ids.add(song.id)
            titles.add(song.title)
            artists.add(song.artist)
        }
        val index = startIndex.coerceIn(0, queue.size - 1)
        sendServiceAction(RadioPlaybackService.ACTION_PLAY_TROT) {
            putStringArrayListExtra(RadioPlaybackService.EXTRA_TROT_IDS, ids)
            putStringArrayListExtra(RadioPlaybackService.EXTRA_TROT_TITLES, titles)
            putStringArrayListExtra(RadioPlaybackService.EXTRA_TROT_ARTISTS, artists)
            putExtra(RadioPlaybackService.EXTRA_TROT_INDEX, index)
            putExtra(RadioPlaybackService.EXTRA_TROT_SHUFFLE, shuffle)
            putExtra(RadioPlaybackService.EXTRA_TROT_REPEAT_ONE, repeatOne)
            // 같은 재생 기능을 트로트와 불경이 함께 쓰므로, 어느 보관함인지 알려 준다.
            putExtra(RadioPlaybackService.EXTRA_LIBRARY_KIND, kind.name)
        }
    }

    private fun sendServiceAction(action: String, configure: Intent.() -> Unit = {}) {
        val context = getApplication<Application>()
        val intent = Intent(context, RadioPlaybackService::class.java).setAction(action).apply(configure)
        context.startService(intent)
    }

    // ---------------------------------------------------------------------
    // 음악 내려받기 창
    // ---------------------------------------------------------------------

    fun openDownloadDialog() {
        _downloadState.update { it.copy(visible = true, errorMessage = null, infoMessage = null) }
    }

    fun closeDownloadDialog() {
        if (_downloadState.value.isBusy) return
        _downloadState.update { it.copy(visible = false) }
    }

    fun clearDownloadMessages() {
        _downloadState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun addPack(title: String, url: String): Boolean {
        val cleanUrl = url.trim()
        if (!isValidUrl(cleanUrl)) {
            _downloadState.update {
                it.copy(
                    errorMessage = "주소가 올바르지 않아요.\nhttps:// 로 시작하는 주소를 넣어 주세요.",
                    infoMessage = null
                )
            }
            return false
        }
        val pack = MusicPack(
            id = "pack_${System.currentTimeMillis()}",
            title = title.trim().ifBlank { labels.defaultPackTitle(_downloadState.value.packs.size + 1) },
            url = cleanUrl
        )
        val newPacks = _downloadState.value.packs + pack
        packStore.save(newPacks)
        _downloadState.update { it.copy(packs = newPacks, errorMessage = null, infoMessage = null) }
        return true
    }

    fun updatePack(id: String, title: String, url: String): Boolean {
        val cleanUrl = url.trim()
        if (!isValidUrl(cleanUrl)) {
            _downloadState.update {
                it.copy(
                    errorMessage = "주소가 올바르지 않아요.\nhttps:// 로 시작하는 주소를 넣어 주세요.",
                    infoMessage = null
                )
            }
            return false
        }
        val newPacks = _downloadState.value.packs.map { pack ->
            if (pack.id == id) {
                pack.copy(title = title.trim().ifBlank { pack.title }, url = cleanUrl)
            } else {
                pack
            }
        }
        packStore.save(newPacks)
        _downloadState.update { it.copy(packs = newPacks, errorMessage = null, infoMessage = null) }
        return true
    }

    fun deletePack(id: String) {
        if (_downloadState.value.isBusy) return
        val newPacks = _downloadState.value.packs.filterNot { it.id == id }
        packStore.save(newPacks)
        _downloadState.update { it.copy(packs = newPacks, errorMessage = null, infoMessage = null) }
    }

    fun downloadPack(packId: String) {
        if (_downloadState.value.isBusy) return
        val pack = _downloadState.value.packs.firstOrNull { it.id == packId } ?: return
        runPackTask(listOf(pack))
    }

    fun downloadAllPacks() {
        if (_downloadState.value.isBusy) return
        val packs = _downloadState.value.packs
        if (packs.isEmpty()) {
            _downloadState.update {
                it.copy(
                    errorMessage = labels.noPacksRegisteredMessage,
                    infoMessage = null
                )
            }
            return
        }
        runPackTask(packs)
    }

    private fun runPackTask(packs: List<MusicPack>) {
        viewModelScope.launch {
            _downloadState.update {
                it.copy(
                    isBusy = true,
                    progressPercent = null,
                    statusText = "내려받기를 준비하고 있어요...",
                    errorMessage = null,
                    infoMessage = null
                )
            }
            var addedSongs = 0
            val failedTitles = ArrayList<String>()
            var lastError: String? = null

            for (pack in packs) {
                _downloadState.update {
                    it.copy(statusText = "${pack.title} 내려받는 중...", progressPercent = null)
                }
                try {
                    addedSongs += downloadAndExtract(pack)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failedTitles.add(pack.title)
                    lastError = friendlyMessage(e)
                }
            }

            rescan()

            if (addedSongs == 0 && failedTitles.isNotEmpty()) {
                _downloadState.update {
                    it.copy(
                        isBusy = false,
                        progressPercent = null,
                        statusText = "",
                        infoMessage = null,
                        errorMessage = lastError ?: "내려받지 못했어요.\n주소와 공유 설정을 확인해 주세요."
                    )
                }
            } else {
                val successText = if (addedSongs > 0) "완료! ${addedSongs}곡을 추가했어요." else ""
                val failText = if (failedTitles.isNotEmpty()) "실패: ${failedTitles.joinToString(", ")}" else ""
                val info = listOf(successText, failText).filter { it.isNotBlank() }.joinToString("\n")
                _downloadState.update {
                    it.copy(
                        isBusy = false,
                        progressPercent = if (addedSongs > 0) 100 else null,
                        statusText = "",
                        infoMessage = info.ifBlank { null },
                        errorMessage = if (failedTitles.isNotEmpty()) lastError else null
                    )
                }
            }
        }
    }

    private suspend fun downloadAndExtract(pack: MusicPack): Int {
        // 트로트와 불경이 같은 임시 파일 이름을 쓰지 않도록 보관함 이름을 붙인다.
        val temp = File(app.cacheDir, "music_pack_download_${kind.name.lowercase()}.zip")
        if (temp.exists()) temp.delete()
        try {
            withContext(Dispatchers.IO) {
                downloader.downloadToFile(pack.url, temp) { progress ->
                    val percent = progress.percent
                    val now = SystemClock.elapsedRealtime()
                    if (percent != null) {
                        _downloadState.update {
                            it.copy(progressPercent = percent, statusText = "다운로드 중... $percent%")
                        }
                    } else if (now - lastThrottleMs > 400L) {
                        lastThrottleMs = now
                        _downloadState.update {
                            it.copy(progressPercent = null, statusText = "다운로드 중...")
                        }
                    }
                }
            }
            _downloadState.update { it.copy(progressPercent = 0, statusText = "압축 푸는 중...") }
            val result = withContext(Dispatchers.IO) {
                extractor.extract(temp, library.musicDir) { done, total ->
                    val percent = if (total > 0) (done * 100 / total).coerceIn(0, 100) else null
                    _downloadState.update {
                        it.copy(progressPercent = percent, statusText = "압축 푸는 중... ${done}/${total}곡")
                    }
                }
            }
            return result.extractedCount
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    /** 휴대폰에서 고른 ZIP 파일(Uri)을 바로 보관함에 풀어 넣는다. */
    fun importZip(uri: Uri) {
        if (_downloadState.value.isBusy) return
        viewModelScope.launch {
            _downloadState.update {
                it.copy(
                    isBusy = true,
                    progressPercent = null,
                    statusText = "ZIP 파일을 읽고 있어요...",
                    errorMessage = null,
                    infoMessage = null
                )
            }
            val temp = File(app.cacheDir, "music_pack_import_${kind.name.lowercase()}.zip")
            try {
                if (temp.exists()) temp.delete()
                withContext(Dispatchers.IO) {
                    downloader.copyUriToFile(uri, temp) { copied, total ->
                        val now = SystemClock.elapsedRealtime()
                        if (total > 0L) {
                            val percent = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                            if (percent != _downloadState.value.progressPercent) {
                                _downloadState.update {
                                    it.copy(
                                        progressPercent = percent,
                                        statusText = "ZIP 파일 불러오는 중... $percent%"
                                    )
                                }
                            }
                        } else if (now - lastThrottleMs > 400L) {
                            lastThrottleMs = now
                            _downloadState.update { it.copy(statusText = "ZIP 파일 불러오는 중...") }
                        }
                    }
                }
                _downloadState.update { it.copy(progressPercent = 0, statusText = "압축 푸는 중...") }
                val result = withContext(Dispatchers.IO) {
                    extractor.extract(temp, library.musicDir) { done, total ->
                        val percent = if (total > 0) (done * 100 / total).coerceIn(0, 100) else null
                        _downloadState.update {
                            it.copy(progressPercent = percent, statusText = "압축 푸는 중... ${done}/${total}곡")
                        }
                    }
                }
                rescan()
                val message = if (result.extractedCount > 0) {
                    "완료! ${result.extractedCount}곡을 추가했어요."
                } else {
                    labels.nothingAddedMessage
                }
                _downloadState.update {
                    it.copy(
                        isBusy = false,
                        progressPercent = if (result.extractedCount > 0) 100 else null,
                        statusText = "",
                        infoMessage = message
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _downloadState.update {
                    it.copy(
                        isBusy = false,
                        progressPercent = null,
                        statusText = "",
                        errorMessage = friendlyMessage(e)
                    )
                }
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
    }

    /** 저장된 노래를 모두 지운다. (화면에서 확인을 받은 뒤에만 부른다) */
    fun deleteAllSongs() {
        if (_downloadState.value.isBusy) return
        viewModelScope.launch {
            // 재생 목록에 남아 있는 곡을 먼저 모두 빼서 지운 파일을 이어서 재생하려다 오류가 나지 않게 한다.
            if (RadioStateStore.state.value.mode == playbackMode) {
                _songs.value.forEach { song ->
                    sendServiceAction(RadioPlaybackService.ACTION_TROT_REMOVE_SONG) {
                        putExtra(RadioPlaybackService.EXTRA_SONG_ID, song.id)
                    }
                }
            }
            val count = withContext(Dispatchers.IO) { library.deleteAll() }
            prefs.clear()
            _favoriteIds.value = prefs.favoriteIds()
            _hiddenIds.value = prefs.hiddenIds()
            rescan()
            _downloadState.update {
                it.copy(progressPercent = null, statusText = "", infoMessage = "${count}곡을 모두 지웠어요.")
            }
        }
    }

    private fun isValidUrl(url: String): Boolean =
        (url.startsWith("https://") || url.startsWith("http://")) && url.length > 10 && !url.contains(' ')

    private fun friendlyMessage(e: Throwable): String = when (e) {
        is MusicDownloadException -> e.message ?: "내려받지 못했어요.\n잠시 뒤 다시 시도해 주세요."
        is MusicZipException -> e.message ?: "압축 파일을 풀지 못했어요."
        else -> "내려받지 못했어요.\n인터넷 연결을 확인하고 다시 시도해 주세요."
    }
}

/** `트로트(내 노래)` 탭 ViewModel (저장 폴더 · 설정 이름은 v1.2.0 그대로) */
class TrotViewModel(application: Application) : LibraryViewModel(application, LibraryKind.TROT)

/** `불경` 탭 ViewModel (트로트와 완전히 따로 저장) */
class BuddhistViewModel(application: Application) : LibraryViewModel(application, LibraryKind.BUDDHIST)
