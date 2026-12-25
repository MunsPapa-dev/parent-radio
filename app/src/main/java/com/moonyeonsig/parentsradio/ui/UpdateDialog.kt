package com.moonyeonsig.parentsradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.ui.theme.RadioSuccessGreen

/**
 * `업데이트 확인` 창.
 * - 최신 버전이면 "최신 버전(v1.1.0)을 사용 중입니다" 안내
 * - 새 버전이 있으면 릴리스 소식 + `업데이트 내려받기 및 설치` 버튼
 * - 내려받은 뒤에는 설치 화면으로 넘김 (권한이 없으면 설정 화면을 안내)
 */
@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogHeight = maxHeight
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.title,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    if (state.checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp
                        )
                        Text(
                            text = state.message,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    } else if (state.hasUpdate) {
                        Text(
                            text = state.message,
                            fontSize = 19.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        if (state.notes.isNotBlank()) {
                            val notesShape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(notesShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, notesShape)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = state.notes,
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (state.downloading) {
                            SeniorProgressBar(percent = state.progressPercent)
                            if (state.statusText.isNotBlank()) {
                                Text(
                                    text = state.statusText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (state.downloaded) {
                            if (state.statusText.isNotBlank()) {
                                Text(
                                    text = state.statusText,
                                    fontSize = 18.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (state.needsPermission) {
                                SeniorButton(
                                    text = "① 설정에서 허용하기",
                                    onClick = onOpenSettings,
                                    modifier = Modifier.fillMaxWidth(),
                                    minHeight = 68.dp,
                                    fontSize = 21.sp
                                )
                                SeniorButton(
                                    text = "② 허용했으면 설치하기",
                                    onClick = onInstall,
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    minHeight = 68.dp,
                                    fontSize = 21.sp
                                )
                            } else {
                                SeniorButton(
                                    text = "지금 설치하기",
                                    iconRes = R.drawable.ic_download,
                                    onClick = onInstall,
                                    modifier = Modifier.fillMaxWidth(),
                                    minHeight = 76.dp,
                                    fontSize = 23.sp
                                )
                            }
                        } else {
                            SeniorButton(
                                text = "업데이트 내려받기 및 설치",
                                iconRes = R.drawable.ic_download,
                                onClick = onDownload,
                                modifier = Modifier.fillMaxWidth(),
                                minHeight = 80.dp,
                                fontSize = 22.sp
                            )
                        }

                        if (state.errorMessage != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (!state.downloading) {
                            SeniorButton(
                                text = "나중에",
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                minHeight = 56.dp,
                                fontSize = 18.sp
                            )
                        }
                    } else {
                        if (state.errorMessage != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    fontSize = 19.sp,
                                    lineHeight = 27.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check),
                                contentDescription = null,
                                tint = RadioSuccessGreen,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = state.message,
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                        SeniorButton(
                            text = "확인",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 68.dp,
                            fontSize = 22.sp
                        )
                    }
                }
            }
        }
    }
}
