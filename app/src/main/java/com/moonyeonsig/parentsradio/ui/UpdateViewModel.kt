package com.moonyeonsig.parentsradio.ui

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moonyeonsig.parentsradio.BuildConfig
import com.moonyeonsig.parentsradio.data.MusicDownloader
import com.moonyeonsig.parentsradio.data.UpdateCheckResult
import com.moonyeonsig.parentsradio.data.UpdateChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 인앱 `업데이트 확인` 창의 상태 */
data class UpdateUiState(
    val visible: Boolean = false,
    val checking: Boolean = false,
    val title: String = "업데이트 확인",
    val message: String = "",
    val notes: String = "",
    val hasUpdate: Boolean = false,
    val apkUrl: String = "",
    val downloading: Boolean = false,
    val progressPercent: Int? = null,
    val statusText: String = "",
    val errorMessage: String? = null,
    val downloaded: Boolean = false,
    val needsPermission: Boolean = false
)

/**
 * 인앱 업데이트 확인: GitHub 공개 릴리스 API 와 비교해 새 버전이 있으면
 * APK 를 내려받아 휴대폰 설치 화면으로 넘긴다.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val checker = UpdateChecker()
    private val downloader = MusicDownloader(application)

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val app: Application
        get() = getApplication<Application>()

    private var lastThrottleMs = 0L

    fun checkForUpdate() {
        val current = _uiState.value
        if (current.checking || current.downloading) return
        _uiState.value = UpdateUiState(
            visible = true,
            checking = true,
            title = "업데이트 확인",
            message = "최신 버전을 확인하고 있어요…"
        )
        viewModelScope.launch {
            when (val result = checker.checkLatest(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpToDate -> {
                    _uiState.value = UpdateUiState(
                        visible = true,
                        title = "업데이트 확인",
                        message = "최신 버전(v${result.currentVersion})을 사용 중입니다."
                    )
                }

                is UpdateCheckResult.Available -> {
                    _uiState.value = UpdateUiState(
                        visible = true,
                        title = "새 버전이 나왔어요",
                        hasUpdate = true,
                        apkUrl = result.info.apkUrl,
                        message = "지금 버전 v${BuildConfig.VERSION_NAME} → 새 버전 ${result.info.tagName}",
                        notes = result.info.releaseNotes.trim()
                    )
                }

                is UpdateCheckResult.Failed -> {
                    _uiState.value = UpdateUiState(
                        visible = true,
                        title = "업데이트 확인",
                        message = result.message,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun dismiss() {
        if (_uiState.value.downloading) return
        _uiState.value = UpdateUiState()
    }

    fun downloadUpdate() {
        val state = _uiState.value
        if (state.downloading || state.apkUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloading = true,
                    errorMessage = null,
                    statusText = "내려받는 중...",
                    progressPercent = 0
                )
            }
            val dest = updateApkFile()
            try {
                if (dest.exists()) dest.delete()
                withContext(Dispatchers.IO) {
                    downloader.downloadToFile(state.apkUrl, dest) { progress ->
                        val percent = progress.percent
                        val now = SystemClock.elapsedRealtime()
                        if (percent != null) {
                            if (percent != _uiState.value.progressPercent) {
                                _uiState.update {
                                    it.copy(progressPercent = percent, statusText = "내려받는 중... $percent%")
                                }
                            }
                        } else if (now - lastThrottleMs > 400L) {
                            lastThrottleMs = now
                            _uiState.update { it.copy(statusText = "내려받는 중...") }
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        downloading = false,
                        downloaded = true,
                        progressPercent = 100,
                        statusText = "내려받기 완료! 이제 설치할 수 있어요."
                    )
                }
                startInstall()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        downloading = false,
                        progressPercent = null,
                        statusText = "",
                        errorMessage = e.message ?: "업데이트를 내려받지 못했어요.\n인터넷 연결을 확인해 주세요."
                    )
                }
            }
        }
    }

    /** 내려받은 APK 를 설치 화면으로 넘긴다. 권한이 없으면 설정 화면을 안내한다. */
    fun startInstall() {
        val file = updateApkFile()
        if (!file.exists()) {
            _uiState.update {
                it.copy(
                    downloaded = false,
                    statusText = "",
                    errorMessage = "업데이트 파일이 없어요.\n다시 내려받아 주세요."
                )
            }
            return
        }
        if (!canInstallUnknownApps()) {
            _uiState.update {
                it.copy(
                    needsPermission = true,
                    errorMessage = null,
                    statusText = "설치를 위해 '출처를 알 수 없는 앱 설치'를 허용해 주세요.\n설정 화면에서 '이 출처 허용'을 켠 뒤 돌아와서 설치 버튼을 눌러 주세요."
                )
            }
            openInstallPermissionSettings()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
            intent.clipData = ClipData.newRawUri("update.apk", uri)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
            _uiState.update {
                it.copy(
                    needsPermission = false,
                    errorMessage = null,
                    statusText = "설치 화면이 열렸어요.\n'업데이트'를 눌러 주세요."
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorMessage = "설치 화면을 열 수 없어요.\n잠시 뒤 다시 시도해 주세요.")
            }
        }
    }

    /** 휴대폰 설정의 '알 수 없는 앱 설치 허용' 화면을 연다. */
    fun openInstallPermissionSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    errorMessage = "설정 화면을 열 수 없어요.\n휴대폰 설정 > 앱 > 우리집 라디오 > 알 수 없는 앱 설치를 허용해 주세요."
                )
            }
        }
    }

    /** 설정 화면에서 돌아왔을 때 권한이 허용됐는지 다시 확인해 안내를 맞춘다. */
    fun refreshPermissionState() {
        val state = _uiState.value
        if (!state.visible || !state.downloaded) return
        if (state.needsPermission && canInstallUnknownApps()) {
            _uiState.update {
                it.copy(
                    needsPermission = false,
                    statusText = "이제 설치 버튼을 누르면 설치 화면이 열려요."
                )
            }
        }
    }

    private fun canInstallUnknownApps(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            app.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    private fun updateApkFile(): File {
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: app.filesDir
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "update.apk")
    }
}
