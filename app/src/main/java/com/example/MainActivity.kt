package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.SystemLockController
import com.example.ui.DesktopShellScreen
import com.example.ui.theme.DeskDroidTheme
import com.example.viewmodel.DeskDroidViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DeskDroidViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SystemLockController.applyImmersiveFullscreen(this)

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.orientationPreference) {
                SystemLockController.applyOrientationPreference(
                    this@MainActivity,
                    preferences.orientationPreference
                )
            }

            LaunchedEffect(preferences.strictLockOnStart) {
                if (preferences.strictLockOnStart &&
                    !viewModel.isShuttingDown.value &&
                    !viewModel.isShutdownInProgress.value &&
                    (SystemLockController.isDeviceOwner(this@MainActivity) ||
                        SystemLockController.isDefaultHomeLauncher(this@MainActivity))
                ) {
                    SystemLockController.startStrictLockTask(this@MainActivity)
                    viewModel.refreshSystemState()
                }
            }

            DeskDroidTheme {
                DesktopShellScreen(
                    viewModel = viewModel,
                    onRequestShutdownExit = { mode ->
                        SystemLockController.executeReliableShutdownExit(this@MainActivity, mode)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.onActivityForegrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onActivityForegrounded()
    }

    override fun onResume() {
        super.onResume()
        SystemLockController.applyImmersiveFullscreen(this)
        if (viewModel.preferences.value.strictLockOnStart &&
            SystemLockController.isDefaultHomeLauncher(this) &&
            !SystemLockController.isInLockTaskMode(this) &&
            !viewModel.shouldSuppressAutoLock()
        ) {
            SystemLockController.startStrictLockTask(this)
        }
        viewModel.refreshSystemState()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onActivityStopped()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            SystemLockController.applyImmersiveFullscreen(this)
            viewModel.refreshSystemState()
        }
    }
}
