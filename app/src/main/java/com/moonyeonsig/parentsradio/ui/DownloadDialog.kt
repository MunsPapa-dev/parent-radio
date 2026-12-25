package com.moonyeonsig.parentsradio.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moonyeonsig.parentsradio.R
import com.moonyeonsig.parentsradio.data.LibraryInfo
import com.moonyeonsig.parentsradio.data.MusicPack

/**
 * `음악 내려받기` 창.
 *
 * ① 등록해 둔 음악팩(구글 드라이브 링크 / ZIP 주소)에서 버튼 한 번으로 자동 다운로드
 * ② 휴대폰에 받아 둔 ZIP 파일 골라서 추가
 * ③ 저장된 곡 수·용량 확인과 (확인을 거친) 전체 삭제
 */
@Composable
fun MusicDownloadDialog(
    state: DownloadUiState,
    libraryInfo: LibraryInfo,
    onDismiss: () -> Unit,
    onAddPack: (String, String) -> Boolean,
    onUpdatePack: (String, String, String) -> Boolean,
    onDeletePack: (String) -> Unit,
    onDownloadPack: (String) -> Unit,
    onDownloadAll: () -> Unit,
    onImportZip: (Uri) -> Unit,
    onDeleteAllSongs: () -> Unit,
    onClearMessages: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var editingPackId by remember { mutableStateOf<String?>(null) }
    var formTitle by remember { mutableStateOf("") }
    var formUrl by remember { mutableStateOf("") }
    var confirmDeletePackId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportZip(uri)
    }

    Dialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "음악 내려받기",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        SeniorButton(
                            text = "닫기",
                            onClick = onDismiss,
                            enabled = !state.isBusy,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            minHeight = 48.dp,
                            fontSize = 17.sp
                        )
                    }

                    if (state.isBusy || state.progressPercent != null || state.statusText.isNotBlank()) {
                        val boxShape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(boxShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, boxShape)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.statusText.isNotBlank()) {
                                Text(
                                    text = state.statusText,
                                    fontSize = 19.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SeniorProgressBar(percent = state.progressPercent)
                        }
                    }

                    state.errorMessage?.let { message ->
                        MessageBanner(text = message, isError = true)
                    }
                    state.infoMessage?.let { message ->
                        MessageBanner(text = message, isError = false)
                    }

                    // ① 자동 다운로드
                    Text(
                        text = "① 자동으로 내려받기 (음악팩)",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.packs.isEmpty()) {
                        Text(
                            text = "아직 등록된 음악팩 주소가 없어요.\n가족이 아래에서 구글 드라이브 링크를 한 번 등록해 두면, 여기에서 큰 버튼 하나로 내려받을 수 있어요.",
                            fontSize = 17.sp,
                            lineHeight = 25.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.packs.forEach { pack ->
                            PackCard(
                                pack = pack,
                                enabled = !state.isBusy,
                                isEditing = editingPackId == pack.id,
                                confirmDelete = confirmDeletePackId == pack.id,
                                onDownload = { onDownloadPack(pack.id) },
                                onStartEdit = {
                                    editingPackId = pack.id
                                    showAddForm = false
                                    confirmDeletePackId = null
                                    formTitle = pack.title
                                    formUrl = pack.url
                                    onClearMessages()
                                },
                                onAskDelete = { confirmDeletePackId = pack.id },
                                onCancelDelete = { confirmDeletePackId = null },
                                onConfirmDelete = {
                                    confirmDeletePackId = null
                                    if (editingPackId == pack.id) editingPackId = null
                                    onDeletePack(pack.id)
                                }
                            )
                        }
                        SeniorButton(
                            text = "모두 내려받기",
                            iconRes = R.drawable.ic_download,
                            onClick = {
                                confirmDeletePackId = null
                                onDownloadAll()
                            },
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 74.dp,
                            fontSize = 23.sp
                        )
                    }

                    if (editingPackId != null) {
                        PackForm(
                            title = formTitle,
                            url = formUrl,
                            onTitleChange = { formTitle = it },
                            onUrlChange = { formUrl = it },
                            saveLabel = "저장",
                            onSave = {
                                val id = editingPackId
                                if (id != null && onUpdatePack(id, formTitle, formUrl)) {
                                    editingPackId = null
                                    formTitle = ""
                                    formUrl = ""
                                }
                            },
                            onCancel = {
                                editingPackId = null
                                formTitle = ""
                                formUrl = ""
                                onClearMessages()
                            }
                        )
                    } else if (showAddForm) {
                        PackForm(
                            title = formTitle,
                            url = formUrl,
                            onTitleChange = { formTitle = it },
                            onUrlChange = { formUrl = it },
                            saveLabel = "추가하기",
                            onSave = {
                                if (onAddPack(formTitle, formUrl)) {
                                    showAddForm = false
                                    formTitle = ""
                                    formUrl = ""
                                }
                            },
                            onCancel = {
                                showAddForm = false
                                formTitle = ""
                                formUrl = ""
                                onClearMessages()
                            }
                        )
                    } else {
                        SeniorButton(
                            text = "＋ 음악팩 주소 추가하기",
                            onClick = {
                                showAddForm = true
                                confirmDeletePackId = null
                                formTitle = ""
                                formUrl = ""
                                onClearMessages()
                            },
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary,
                            minHeight = 62.dp,
                            fontSize = 19.sp
                        )
                    }

                    // ② ZIP 파일에서 추가
                    Text(
                        text = "② 휴대폰에 받아 둔 ZIP 파일에서 추가",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SeniorButton(
                        text = "ZIP 파일에서 추가",
                        iconRes = R.drawable.ic_download,
                        onClick = {
                            onClearMessages()
                            zipPicker.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        minHeight = 70.dp,
                        fontSize = 21.sp
                    )
                    Text(
                        text = "가족이 미리 받아 둔 음악 ZIP 파일을 고르면 바로 저장하고 목록에 나타나요.",
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // ③ 저장된 음악 관리
                    Text(
                        text = "③ 저장된 음악 관리",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "지금 저장된 노래: ${libraryInfo.count}곡 · ${formatMegabytes(libraryInfo.totalBytes)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (libraryInfo.count > 0) {
                        if (confirmDeleteAll) {
                            val confirmShape = RoundedCornerShape(16.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(confirmShape)
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "정말 저장된 노래를 모두 지울까요?\n지우면 다시 내려받아야 들을 수 있어요.",
                                    fontSize = 18.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SeniorButton(
                                        text = "취소",
                                        onClick = { confirmDeleteAll = false },
                                        enabled = !state.isBusy,
                                        modifier = Modifier.weight(1f),
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        minHeight = 58.dp,
                                        fontSize = 18.sp
                                    )
                                    SeniorButton(
                                        text = "예, 모두 지우기",
                                        onClick = {
                                            confirmDeleteAll = false
                                            onDeleteAllSongs()
                                        },
                                        enabled = !state.isBusy,
                                        modifier = Modifier.weight(1.4f),
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                        minHeight = 58.dp,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        } else {
                            SeniorButton(
                                text = "전체 삭제",
                                iconRes = R.drawable.ic_delete,
                                onClick = { confirmDeleteAll = true },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.error,
                                borderColor = MaterialTheme.colorScheme.error,
                                minHeight = 62.dp,
                                fontSize = 19.sp
                            )
                        }
                    }

                    Text(
                        text = "노래는 이 휴대폰 안에만 저장돼요.\n인터넷 없이 재생되고 휴대폰 데이터(0 MB)를 쓰지 않아요.",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBanner(text: String, isError: Boolean) {
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer else Color(0xFFE6F4EA)
    val fg = if (isError) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF1B5E20)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

@Composable
private fun PackCard(
    pack: MusicPack,
    enabled: Boolean,
    isEditing: Boolean,
    confirmDelete: Boolean,
    onDownload: () -> Unit,
    onStartEdit: () -> Unit,
    onAskDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isEditing) 2.dp else 1.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(borderWidth, borderColor, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = pack.title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = pack.url,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        if (confirmDelete) {
            Text(
                text = "이 음악팩 주소를 지울까요?\n(이미 내려받은 노래는 그대로 남아 있어요.)",
                fontSize = 17.sp,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeniorButton(
                    text = "취소",
                    onClick = onCancelDelete,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    minHeight = 58.dp,
                    fontSize = 18.sp
                )
                SeniorButton(
                    text = "지우기",
                    onClick = onConfirmDelete,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    minHeight = 58.dp,
                    fontSize = 18.sp
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeniorButton(
                    text = "받기",
                    iconRes = R.drawable.ic_download,
                    onClick = onDownload,
                    enabled = enabled,
                    modifier = Modifier.weight(1.2f),
                    minHeight = 58.dp,
                    fontSize = 19.sp
                )
                SeniorButton(
                    text = "수정",
                    onClick = onStartEdit,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    minHeight = 58.dp,
                    fontSize = 18.sp
                )
                SeniorButton(
                    text = "삭제",
                    onClick = onAskDelete,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error,
                    minHeight = 58.dp,
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
private fun PackForm(
    title: String,
    url: String,
    onTitleChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    saveLabel: String,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.primary, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "음악팩 주소 입력",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("이름 (예: 트로트 100곡)", fontSize = 15.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = TextStyle(fontSize = 18.sp)
        )
        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("구글 드라이브 링크 또는 ZIP 주소", fontSize = 15.sp) },
            placeholder = { Text("https://drive.google.com/...", fontSize = 15.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = TextStyle(fontSize = 16.sp)
        )
        Text(
            text = "구글 드라이브 공유 링크를 그대로 붙여넣어도 됩니다.\n(공유 설정을 '링크가 있는 모든 사용자'로 해 주세요.)",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeniorButton(
                text = "취소",
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                minHeight = 58.dp,
                fontSize = 18.sp
            )
            SeniorButton(
                text = saveLabel,
                onClick = onSave,
                modifier = Modifier.weight(1.2f),
                minHeight = 58.dp,
                fontSize = 19.sp
            )
        }
    }
}
