package com.moonyeonsig.parentsradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

/** 화면 맨 위의 두 탭 */
enum class AppTab { RADIO, TROT }

/**
 * `트로트(내 노래)` 탭 화면.
 * 저장된 노래 검색·가수 필터·전체 재생·랜덤 재생·곡 목록과 재생 조작을 보여 준다.
 */
@Composable
fun TrotTabContent(
    modifier: Modifier = Modifier,
    playback: RadioUiState,
    songs: List<TrotSong>,
    libraryInfo: LibraryInfo,
    query: String,
    artistFilter: String?,
    onQueryChange: (String) -> Unit,
    onArtistFilterChange: (String?) -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onSongClick: (TrotSong) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenDownload: () -> Unit,
    onSleepTimerSelected: (Int) -> Unit
) {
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
        EmptyTrotState(modifier = modifier, onOpenDownload = onOpenDownload)
        return
    }

    val isTrot = playback.mode == PlaybackMode.TROT
    val status = if (isTrot) playback.status else PlaybackStatus.IDLE
    val currentSongId = if (isTrot) playback.currentSongId else null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrotNowPlayingCard(
            playback = playback,
            isTrot = isTrot,
            status = status,
            onPlayPause = onPlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeekTo = onSeekTo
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SeniorButton(
                        text = "전체 재생",
                        iconRes = R.drawable.ic_play_arrow,
                        onClick = onPlayAll,
                        modifier = Modifier.weight(1f),
                        minHeight = 68.dp,
                        fontSize = 20.sp
                    )
                    SeniorButton(
                        text = "랜덤 재생",
                        iconRes = R.drawable.ic_shuffle,
                        onClick = onShufflePlay,
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        minHeight = 68.dp,
                        fontSize = 20.sp
                    )
                }
            }

            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("노래 제목이나 가수로 찾기", fontSize = 17.sp) },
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
                        text = "음악 내려받기",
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
                        text = "저장된 노래 ${libraryInfo.count}곡 · ${formatMegabytes(libraryInfo.totalBytes)} · 인터넷 없이 재생",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            item(key = "count") {
                Text(
                    text = if (filtered.size == songs.size) {
                        "전체 ${songs.size}곡"
                    } else {
                        "찾은 노래 ${filtered.size}곡 / 전체 ${songs.size}곡"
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
                        text = "찾는 노래가 없어요.\n검색어를 지우거나 '전체' 가수를 눌러 보세요.",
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
                    song = song,
                    playing = song.id == currentSongId,
                    playingStatus = status,
                    onClick = { onSongClick(song) }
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
}

/** 노래가 하나도 없을 때: 큰 `음악 내려받기` 버튼으로 안내 */
@Composable
private fun EmptyTrotState(modifier: Modifier, onOpenDownload: () -> Unit) {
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
            text = "아직 저장된 노래가 없어요",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = "가족이 트로트 음악을 한 번 넣어 두면\n부모님은 큰 버튼 하나로 평생 듣는 노래를 들을 수 있어요.\n인터넷 없이도 재생되고 휴대폰 데이터도 쓰지 않아요.",
            fontSize = 18.sp,
            lineHeight = 27.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        SeniorButton(
            text = "음악 내려받기",
            iconRes = R.drawable.ic_download,
            onClick = onOpenDownload,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 88.dp,
            fontSize = 25.sp
        )
        Text(
            text = "구글 드라이브 링크로 자동으로 받거나,\n휴대폰에 받아 둔 ZIP 파일을 그대로 넣을 수 있어요.",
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
    playback: RadioUiState,
    isTrot: Boolean,
    status: PlaybackStatus,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val hasSong = isTrot && playback.currentSongId != null
    val title = if (hasSong) playback.currentSongTitle ?: "노래 제목 없음" else "노래를 골라 주세요"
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
            text = "지금 듣는 노래",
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
                text = "가수 정보 없음",
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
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

@Composable
private fun TrotSongRow(
    song: TrotSong,
    playing: Boolean,
    playingStatus: PlaybackStatus,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bg = if (playing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val borderModifier = if (playing) {
        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    }
    val titleColor = if (playing) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val subColor = if (playing) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(bg)
            .then(borderModifier)
            .clickable(role = Role.Button, onClick = onClick)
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
                contentDescription = "지금 듣는 노래",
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
                text = song.artist.ifBlank { "가수 정보 없음" },
                fontSize = 16.sp,
                color = subColor,
                maxLines = 1
            )
        }
    }
}
