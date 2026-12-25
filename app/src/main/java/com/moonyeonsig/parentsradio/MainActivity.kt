package com.moonyeonsig.parentsradio

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.moonyeonsig.parentsradio.ui.BuddhistViewModel
import com.moonyeonsig.parentsradio.ui.RadioScreen
import com.moonyeonsig.parentsradio.ui.RadioViewModel
import com.moonyeonsig.parentsradio.ui.TrotViewModel
import com.moonyeonsig.parentsradio.ui.UpdateViewModel
import com.moonyeonsig.parentsradio.ui.theme.ParentsRadioTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RadioViewModel by viewModels()
    private val trotViewModel: TrotViewModel by viewModels()
    private val buddhistViewModel: BuddhistViewModel by viewModels()
    private val updateViewModel: UpdateViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            // 알림 권한을 허용하지 않아도 라디오 재생은 그대로 동작합니다.
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        requestNotificationPermissionIfNeeded()

        setContent {
            ParentsRadioTheme {
                RadioScreen(
                    viewModel = viewModel,
                    trotViewModel = trotViewModel,
                    buddhistViewModel = buddhistViewModel,
                    updateViewModel = updateViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // '알 수 없는 앱 설치' 설정 화면에서 돌아왔을 때 권한 상태를 다시 확인한다.
        updateViewModel.refreshPermissionState()
    }

    /** Android 13 이상에서는 잠금 화면·알림창 조작을 위해 알림 권한을 한 번 여쭙는다. */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
