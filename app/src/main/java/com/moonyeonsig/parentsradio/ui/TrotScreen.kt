package com.moonyeonsig.parentsradio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.data.LibraryInfo
import com.moonyeonsig.parentsradio.data.TrotSong
import com.moonyeonsig.parentsradio.playback.PlaybackMode
import com.moonyeonsig.parentsradio.playback.PlaybackStatus
import com.moonyeonsig.parentsradio.playback.RadioUiState
import com.moonyeonsig.parentsradio.ui.theme.RadioAmber
import com.moonyeonsig.parentsradio.ui.theme.RadioOnAmber

/** 화면 맨 위의 탭: 라디오 | 트로트 | 불경 */
enum class AppTab { RADIO, TROT, BUDDHIST }

/**
 * 저장된 곡 보관함 탭 화면 (`트로트` 탭과 `불경` 탭이 함께 쓴다).
 * 저장된 노래 검색·가수(스님) 필터·전체 재생·랜덤 재생·애창곡(즐겨찾기) 재생·곡 목록과 재생 조작을 보여 준다.
 * 노래를 꾹 누르면 애창곡(즐겨찾기) · 1곡 반복 · 듣지 않기 · 삭제 메뉴가 열린다.
 *
 * @param labels 탭에 맞는 안내 문구 (트로트: 애창곡·음악팩 / 불경: 즐겨찾기·불경팩)
 * @param playbackMode 이 보관함의 곡이 재생 중일 때의 플레이어 모드 (TROT 또는 BUDDHIST)
 */
@Composable
fun LibraryTabContent(
    modifier: Modifier = Modifier,
    labels: LibraryLabels,
    playbackMode: PlaybackMode,
    playback: RadioUiState,
    songs: List<TrotSong>,
    libraryInfo: LibraryInfo,
    query: String,
    artistFilter: String?,
    favoriteIds: Set<String>,
    hiddenIds: Set<String>,
    message: String?,
    onQueryChange: (String) -> Unit,
    onArtistFilterChange: (String?) -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayFavorites: () -> Unit,
    onSongClick: (TrotSong) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleRepeatOne: () -> Unit,
    onToggleFavorite: (TrotSong) -> Unit,
    onPlayRepeatOne: (TrotSong) -> Unit,
    onToggleHidden: (TrotSong) -> Unit,
    onDeleteSong: (TrotSong) -> Unit,
    onOpenDownload: () -> Unit,
    onSleepTimerSelected: (Int) -> Unit
) {
    // 꾹 눌러 연 메뉴 / 삭제 확인 창
    var menuSongId by remember { mutableStateOf<String?>(null) }
    var deleteSongId by remember { mutableStateOf<String?>(null) }

    val artists = remember(songs) {
        songs.map { it.artist }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }
    val effectiveArtist = artistFilter?.takeIf { artists.contains(it) }
    val filtered = remember(songs, query, effectiveArtist) {
        val q = query.trim().lowercase()
        songs.filter { song ->
            val artistOk = effectiveArtist == null || song.artist == effectiveArtist
            val queryOk = q.isEmpty() ||
                song.title.lowercase().contains(q) ||
                song.artist.lowercase().contains(q)
            artistOk && queryOk
        }
    }

    if (songs.isEmpty()) {
        EmptyTrotState(modifier = modifier, labels = labels, onOpenDownload = onOpenDownload)
        return
    }

    // 다른 보관함(예: 불경 탭에서 트로트)의 곡이 재생 중이면 이 탭은 대기 상태로 보여 준다.
    val isMine = playback.mode == playbackMode
    val status = if (isMine) playback.status else PlaybackStatus.IDLE
    val currentSongId = if (isMine) playback.currentSongId else null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrotNowPlayingCard(
            labels = labels,
            playback = playback,
            isMine = isMine,
            status = status,
            onPlayPause = onPlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeekTo = onSeekTo,
            onToggleRepeatOne = onToggleRepeatOne
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrotPlayOptionButton(
                        label = "전체 재생",
                        iconRes = R.drawable.ic_play_arrow,
                        onClick = onPlayAll,
                        modifier = Modifier.weight(1f)
                    )
                    TrotPlayOptionButton(
                        label = "랜덤 재생",
                        iconRes = R.drawable.ic_shuffle,
                        onClick = onShufflePlay,
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                    TrotPlayOptionButton(
                        label = labels.favoriteButton,
                        iconRes = R.drawable.ic_star,
                        onClick = onPlayFavorites,
                        modifier = Modifier.weight(1f),
                        containerColor = RadioAmber,
                        contentColor = RadioOnAmber
                    )
                }
            }

            if (message != null) {
                item(key = "message") {
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = message,
                            fontSize = 18.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(labels.searchPlaceholder, fontSize = 17.sp) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = TextStyle(fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface)
                )
            }

            if (artists.isNotEmpty()) {
                item(key = "artists") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArtistChip(
                            label = "전체",
                            selected = effectiveArtist == null,
                            onClick = { onArtistFilterChange(null) }
                        )
                        artists.forEach { artist ->
                            ArtistChip(
                                label = artist,
                                selected = effectiveArtist == artist,
                                onClick = { onArtistFilterChange(artist) }
                            )
                        }
                    }
                }
            }

            item(key = "download") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeniorButton(
                        text = labels.downloadButton,
                        iconRes = R.drawable.ic_download,
                        onClick = onOpenDownload,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        minHeight = 70.dp,
                        fontSize = 22.sp
                    )
                    Text(
                        text = labels.savedSummary(libraryInfo.count, formatMegabytes(libraryInfo.totalBytes)),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            item(key = "hint") {
                Text(
                    text = labels.hint,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                )
            }

            item(key = "count") {
                Text(
                    text = if (filtered.size == songs.size) {
                        labels.countAll(songs.size)
                    } else {
                        labels.countFiltered(filtered.size, songs.size)
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }

            if (filtered.isEmpty()) {
                item(key = "empty_filter") {
                    Text(
                        text = labels.emptyFilter,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
            }

            items(filtered, key = { it.id }) { song ->
                TrotSongRow(
                    labels = labels,
                    song = song,
                    playing = song.id == currentSongId,
                    playingStatus = status,
                    isFavorite = song.id in favoriteIds,
                    isHidden = song.id in hiddenIds,
                    onClick = { onSongClick(song) },
                    onLongClick = { menuSongId = song.id }
                )
            }

            item(key = "sleep") {
                SleepTimerCard(
                    state = playback,
                    onSleepTimerSelected = onSleepTimerSelected
                )
            }
        }
    }

    val menuSong = songs.firstOrNull { it.id == menuSongId }
    if (menuSong != null) {
        val repeatOneOnCurrent = playback.mode == playbackMode &&
            playback.currentSongId == menuSong.id && playback.repeatOne
        SongActionDialog(
            labels = labels,
            song = menuSong,
            isFavorite = menuSong.id in favoriteIds,
            isHidden = menuSong.id in hiddenIds,
            isRepeatOneOnCurrent = repeatOneOnCurrent,
            onDismiss = { menuSongId = null },
            onToggleFavorite = {
                menuSongId = null
                onToggleFavorite(menuSong)
            },
            onRepeatAction = {
                menuSongId = null
                if (repeatOneOnCurrent) {
                    onToggleRepeatOne()
                } else {
                    onPlayRepeatOne(menuSong)
                }
            },
            onToggleHidden = {
                menuSongId = null
                onToggleHidden(menuSong)
            },
            onDeleteRequest = {
                menuSongId = null
                deleteSongId = menuSong.id
            }
        )
    }

    val deleteSong = songs.firstOrNull { it.id == deleteSongId }
    if (deleteSong != null) {
        ConfirmDeleteDialog(
            song = deleteSong,
            onDismiss = { deleteSongId = null },
            onConfirm = {
                deleteSongId = null
                onDeleteSong(deleteSong)
            }
        )
    }
}

/** 노래가 하나도 없을 때: 큰 `음악 내려받기`/`불경 내려받기` 버튼으로 안내 */
@Composable
private fun EmptyTrotState(modifier: Modifier, labels: LibraryLabels, onOpenDownload: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Icon(
            painter = painterResource(id = R.drawable.ic_music_note),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Text(
            text = labels.emptyTitle,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = labels.emptyBody,
            fontSize = 18.sp,
            lineHeight = 27.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        SeniorButton(
            text = labels.downloadButton,
            iconRes = R.drawable.ic_download,
            onClick = onOpenDownload,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 88.dp,
            fontSize = 25.sp
        )
        Text(
            text = labels.emptyHint,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** 지금 듣는 노래 + 이전 / 재생·멈춤 / 다음 버튼 (위에 고정) */
@Composable
private fun TrotNowPlayingCard(
    labels: LibraryLabels,
    playback: RadioUiState,
    isMine: Boolean,
    status: PlaybackStatus,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleRepeatOne: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val hasSong = isMine && playback.currentSongId != null
    val title = if (hasSong) playback.currentSongTitle ?: labels.noTitle else labels.pickPrompt
    val artist = if (hasSong) playback.currentSongArtist.orEmpty() else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = labels.nowPlayingLabel,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = title,
            fontSize = 25.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        if (artist.isNotBlank()) {
            Text(
                text = artist,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        } else if (hasSong) {
            Text(
                text = labels.artistUnknown,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        if (hasSong && playback.repeatOne) {
            val badgeShape = RoundedCornerShape(14.dp)
            Text(
                text = "🔁 1곡 반복 중 · 누르면 끄기",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                modifier = Modifier
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(2.dp, MaterialTheme.colorScheme.primary, badgeShape)
                    .clickable(role = Role.Button, onClick = onToggleRepeatOne)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        TrotProgressRow(
            songId = if (hasSong) playback.currentSongId else null,
            positionMs = if (hasSong) playback.positionMs else 0L,
            durationMs = if (hasSong) playback.durationMs else 0L,
            onSeekTo = onSeekTo
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrotControlButton(
                iconRes = R.drawable.ic_skip_previous,
                label = "이전",
                enabled = hasSong,
                onClick = onPrevious,
                modifier = Modifier.weight(1f)
            )
            TrotPlayPauseButton(
                status = status,
                onClick = onPlayPause,
                modifier = Modifier.weight(1.3f)
            )
            TrotControlButton(
                iconRes = R.drawable.ic_skip_next,
                label = "다음",
                enabled = hasSong,
                onClick = onNext,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrotProgressRow(
    songId: String?,
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit
) {
    val enabled = durationMs > 0L
    // 손가락으로 끌고 있는 동안에는 주기적으로 오는 재생 위치를 무시하고 미리보기 위치를 보여 준다.
    var isDragging by remember(songId) { mutableStateOf(false) }
    var dragPositionMs by remember(songId) { mutableFloatStateOf(0f) }

    val shownPositionMs = if (isDragging) dragPositionMs.toLong() else positionMs
    val sliderValue = if (enabled) shownPositionMs.coerceIn(0L, durationMs).toFloat() else 0f
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
        disabledThumbColor = MaterialTheme.colorScheme.outline,
        disabledActiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
        disabledInactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = formatPlayTime(shownPositionMs),
            fontSize = 16.sp,
            fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Medium,
            color = if (isDragging) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Slider(
            value = sliderValue,
            onValueChange = { value ->
                isDragging = true
                dragPositionMs = value
            },
            modifier = Modifier.weight(1f),
            enabled = enabled,
            onValueChangeFinished = {
                val target = dragPositionMs.toLong().coerceIn(0L, durationMs)
                isDragging = false
                onSeekTo(target)
            },
            colors = colors,
            thumb = {
                // 부모님이 손가락으로 잡기 쉽게 큰 동그란 손잡이(30dp)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                        .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
            },
            valueRange = 0f..(if (enabled) durationMs.toFloat() else 1f)
        )
        Text(
            text = if (enabled) formatPlayTime(durationMs) else "--:--",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TrotPlayPauseButton(
    status: PlaybackStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (status) {
        PlaybackStatus.PLAYING -> "멈추기"
        PlaybackStatus.LOADING -> "여는 중"
        PlaybackStatus.PAUSED -> "재생"
        PlaybackStatus.ERROR -> "다시 시도"
        PlaybackStatus.IDLE -> "재생"
    }
    val iconRes = when (status) {
        PlaybackStatus.PLAYING -> R.drawable.ic_pause
        PlaybackStatus.ERROR -> R.drawable.ic_refresh
        PlaybackStatus.LOADING -> null
        PlaybackStatus.PAUSED -> R.drawable.ic_play_arrow
        PlaybackStatus.IDLE -> R.drawable.ic_play_arrow
    }
    SeniorButton(
        text = label,
        iconRes = iconRes,
        showSpinner = status == PlaybackStatus.LOADING,
        onClick = onClick,
        modifier = modifier,
        minHeight = 68.dp,
        fontSize = 21.sp
    )
}

@Composable
private fun TrotControlButton(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val bg = MaterialTheme.colorScheme.surfaceVariant
    val fg = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun ArtistChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderModifier = if (selected) {
        Modifier
    } else {
        Modifier.border(2.dp, MaterialTheme.colorScheme.outline, shape)
    }
    Box(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(bg)
            .then(borderModifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrotSongRow(
    labels: LibraryLabels,
    song: TrotSong,
    playing: Boolean,
    playingStatus: PlaybackStatus,
    isFavorite: Boolean,
    isHidden: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        playing -> MaterialTheme.colorScheme.primaryContainer
        isHidden -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    val borderModifier = when {
        playing -> Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
        isHidden -> Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
        else -> Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    }
    val titleColor = when {
        playing -> MaterialTheme.colorScheme.onPrimaryContainer
        isHidden -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (playing) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(bg)
            .then(borderModifier)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = labels.longPressLabel,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (playing) {
            Icon(
                painter = painterResource(
                    id = if (playingStatus == PlaybackStatus.PLAYING) {
                        R.drawable.ic_play_arrow
                    } else {
                        R.drawable.ic_music_note
                    }
                ),
                contentDescription = labels.nowPlayingLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = song.title,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 2
            )
            Text(
                text = song.artist.ifBlank { labels.artistUnknown },
                fontSize = 16.sp,
                color = subColor,
                maxLines = 1
            )
            if (isFavorite || isHidden) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFavorite) {
                        SongBadge(
                            text = labels.favoriteBadge,
                            containerColor = RadioAmber,
                            contentColor = RadioOnAmber
                        )
                    }
                    if (isHidden) {
                        SongBadge(
                            text = "듣지 않기",
                            containerColor = MaterialTheme.colorScheme.outlineVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** 노래 목록의 작은 꼬리표 (애창곡 · 듣지 않기) */
@Composable
private fun SongBadge(text: String, containerColor: Color, contentColor: Color) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = contentColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** 전체 재생 · 랜덤 재생 · 애창곡 버튼 (아이콘 위, 글자 아래의 큰 세로형 버튼) */
@Composable
private fun TrotPlayOptionButton(
    label: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(shape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}

/** 노래를 꾹 눌렀을 때 뜨는 큰 메뉴 창 */
@Composable
private fun SongActionDialog(
    labels: LibraryLabels,
    song: TrotSong,
    isFavorite: Boolean,
    isHidden: Boolean,
    isRepeatOneOnCurrent: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRepeatAction: () -> Unit,
    onToggleHidden: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = song.title,
                    fontSize = 23.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                Text(
                    text = song.artist.ifBlank { labels.artistUnknown },
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DialogActionButton(
                    label = if (isFavorite) labels.favoriteRemove else labels.favoriteAdd,
                    containerColor = if (isFavorite) MaterialTheme.colorScheme.surfaceVariant else RadioAmber,
                    contentColor = if (isFavorite) MaterialTheme.colorScheme.onSurface else RadioOnAmber,
                    onClick = onToggleFavorite
                )
                DialogActionButton(
                    label = if (isRepeatOneOnCurrent) "🔁 1곡 반복 끄기" else "🔁 1곡 반복재생",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onRepeatAction
                )
                DialogActionButton(
                    label = if (isHidden) "🔊 다시 듣기" else "🙈 듣지 않기",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onToggleHidden
                )
                DialogActionButton(
                    label = "🗑 삭제",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = onDeleteRequest
                )
                DialogActionButton(
                    label = "닫기",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    borderColor = MaterialTheme.colorScheme.outline,
                    onClick = onDismiss
                )
            }
        },
        confirmButton = {}
    )
}

/** 삭제하기 전에 한 번 더 묻는 확인 창 */
@Composable
private fun ConfirmDeleteDialog(
    song: TrotSong,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "정말 삭제할까요?",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "'${song.title}'",
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                Text(
                    text = "파일이 휴대폰에서 완전히 삭제됩니다.\n되돌릴 수 없어요. 정말 삭제할까요?",
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                DialogActionButton(
                    label = "🗑 삭제",
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    onClick = onConfirm
                )
                DialogActionButton(
                    label = "취소",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onDismiss
                )
            }
        },
        confirmButton = {}
    )
}

/** 메뉴 창 안의 큰 버튼 */
@Composable
private fun DialogActionButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    borderColor: Color? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val borderModifier = if (borderColor != null) Modifier.border(2.dp, borderColor, shape) else Modifier
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(shape)
            .background(containerColor)
            .then(borderModifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}
