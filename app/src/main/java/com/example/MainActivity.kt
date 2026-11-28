package com.example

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
                if (preferences.strictLockOnStart && SystemLockController.isDeviceOwner(this@MainActivity)) {
                    SystemLockController.startStrictLockTask(this@MainActivity)
                    viewModel.refreshSystemState()
                }
            }

            DeskDroidTheme {
                DesktopShellScreen(
                    viewModel = viewModel,
                    onRequestShutdownExit = {
                        SystemLockController.stopStrictLockTaskAndShutdown(this@MainActivity)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SystemLockController.applyImmersiveFullscreen(this)
        viewModel.refreshSystemState()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            SystemLockController.applyImmersiveFullscreen(this)
        }
    }
}
