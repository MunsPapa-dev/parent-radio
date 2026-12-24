package com.moonyeonsig.parentsradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.data.RadioChannel
import com.moonyeonsig.parentsradio.data.RadioChannels
import com.moonyeonsig.parentsradio.playback.PlaybackStatus
import com.moonyeonsig.parentsradio.playback.RadioUiState
import com.moonyeonsig.parentsradio.ui.theme.RadioBlueDark
import com.moonyeonsig.parentsradio.ui.theme.RadioSuccessGreen

/** 서비스 상태를 구독해서 화면에 그려 주는 진입점 */
@Composable
fun RadioScreen(viewModel: RadioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RadioScreenContent(
        state = state,
        onPlayPauseClick = viewModel::onPlayPauseClick,
        onRetryClick = viewModel::onRetryClick,
        onChannelSelected = viewModel::onChannelSelected,
        onSleepTimerSelected = viewModel::onSleepTimerSelected
    )
}

/** 상태를 인자로 받는 순수 화면 (미리보기·테스트에 쓰기 쉽게 분리) */
@Composable
fun RadioScreenContent(
    state: RadioUiState,
    onPlayPauseClick: () -> Unit,
    onRetryClick: () -> Unit,
    onChannelSelected: (String) -> Unit,
    onSleepTimerSelected: (Int) -> Unit
) {
    val currentChannel = RadioChannels.findById(state.currentChannelId) ?: RadioChannels.defaultChannel

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppHeader()

            NowPlayingCard(
                channel = currentChannel,
                state = state,
                onPlayPauseClick = onPlayPauseClick,
                onRetryClick = onRetryClick
            )

            SleepTimerCard(
                state = state,
                onSleepTimerSelected = onSleepTimerSelected
            )

            ChannelSection(
                currentChannelId = currentChannel.id,
                status = state.status,
                onChannelSelected = onChannelSelected
            )

            Text(
                text = stringResource(R.string.footer_note),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun AppHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_radio),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp)
        )
        Column {
            Text(
                text = stringResource(R.string.app_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 큰 버튼에 들어갈 글자·아이콘·동작 정보 */
private data class PlayButtonSpec(
    val labelRes: Int,
    val iconRes: Int?,
    val showSpinner: Boolean,
    val enabled: Boolean,
    val isRetry: Boolean = false
)

@Composable
private fun NowPlayingCard(
    channel: RadioChannel,
    state: RadioUiState,
    onPlayPauseClick: () -> Unit,
    onRetryClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)

    val spec = when (state.status) {
        PlaybackStatus.PLAYING -> PlayButtonSpec(
            labelRes = R.string.action_pause,
            iconRes = R.drawable.ic_pause,
            showSpinner = false,
            enabled = true
        )
        PlaybackStatus.LOADING -> PlayButtonSpec(
            labelRes = R.string.action_loading,
            iconRes = null,
            showSpinner = true,
            enabled = false
        )
        PlaybackStatus.PAUSED -> PlayButtonSpec(
            labelRes = R.string.action_resume,
            iconRes = R.drawable.ic_play_arrow,
            showSpinner = false,
            enabled = true
        )
        PlaybackStatus.ERROR -> PlayButtonSpec(
            labelRes = R.string.action_retry,
            iconRes = R.drawable.ic_refresh,
            showSpinner = false,
            enabled = true,
            isRetry = true
        )
        PlaybackStatus.IDLE -> PlayButtonSpec(
            labelRes = R.string.action_listen,
            iconRes = R.drawable.ic_play_arrow,
            showSpinner = false,
            enabled = true
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.now_playing_label),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = channel.name,
            fontSize = 30.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(
                R.string.channel_meta,
                channel.broadcaster.displayName,
                channel.frequency
            ),
            fontSize = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PlaybackStatusView(state)

        Spacer(modifier = Modifier.heightIn(min = 2.dp))

        BigActionButton(
            text = stringResource(spec.labelRes),
            iconRes = spec.iconRes,
            showSpinner = spec.showSpinner,
            enabled = spec.enabled,
            onClick = if (spec.isRetry) onRetryClick else onPlayPauseClick
        )
    }
}

@Composable
private fun PlaybackStatusView(state: RadioUiState) {
    when (state.status) {
        PlaybackStatus.PLAYING -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(RadioSuccessGreen)
            )
            Text(
                text = stringResource(R.string.status_playing),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = RadioSuccessGreen
            )
        }

        PlaybackStatus.LOADING -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp
            )
            Text(
                text = stringResource(R.string.status_loading),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        PlaybackStatus.PAUSED -> Text(
            text = stringResource(R.string.status_paused),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PlaybackStatus.IDLE -> Text(
            text = stringResource(R.string.status_idle),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PlaybackStatus.ERROR -> {
            val message = state.errorMessage ?: stringResource(R.string.error_cannot_connect)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message,
                    fontSize = 19.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BigActionButton(
    text: String,
    iconRes: Int?,
    showSpinner: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        RadioBlueDark
    }
    val contentColor = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .clip(shape)
            .background(containerColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                color = contentColor,
                strokeWidth = 4.dp
            )
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(40.dp)
            )
        }
        if (showSpinner || iconRes != null) {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = text,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SleepTimerCard(
    state: RadioUiState,
    onSleepTimerSelected: (Int) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_bedtime),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.sleep_timer_title),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (state.sleepTimerMinutes > 0) {
                val remainingMinutes =
                    ((state.sleepTimerRemainingSeconds + 59) / 60).coerceAtLeast(1)
                Text(
                    text = stringResource(R.string.sleep_timer_remaining, remainingMinutes),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SleepOption(
                label = stringResource(R.string.sleep_timer_off),
                selected = state.sleepTimerMinutes == 0,
                onClick = { onSleepTimerSelected(0) },
                modifier = Modifier.weight(1f)
            )
            SleepOption(
                label = stringResource(R.string.sleep_timer_30),
                selected = state.sleepTimerMinutes == 30,
                onClick = { onSleepTimerSelected(30) },
                modifier = Modifier.weight(1f)
            )
            SleepOption(
                label = stringResource(R.string.sleep_timer_60),
                selected = state.sleepTimerMinutes == 60,
                onClick = { onSleepTimerSelected(60) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SleepOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(containerColor)
            .border(width = 2.dp, color = borderColor, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ChannelSection(
    currentChannelId: String,
    status: PlaybackStatus,
    onChannelSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.channel_section_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.channel_section_hint),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioChannels.all.chunked(2).forEach { rowChannels ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowChannels.forEach { channel ->
                        ChannelTile(
                            channel = channel,
                            selected = channel.id == currentChannelId,
                            playing = channel.id == currentChannelId &&
                                status == PlaybackStatus.PLAYING,
                            onClick = { onChannelSelected(channel.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowChannels.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelTile(
    channel: RadioChannel,
    selected: Boolean,
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (selected) 3.dp else 1.dp
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val titleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .background(containerColor)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = channel.broadcaster.displayName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = channel.frequency,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = subColor,
                maxLines = 1
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = channel.shortName,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                maxLines = 1
            )
            if (playing) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_play_arrow),
                    contentDescription = stringResource(R.string.status_playing),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
