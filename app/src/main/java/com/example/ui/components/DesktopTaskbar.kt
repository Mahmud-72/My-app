package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DesktopAppType
import com.example.model.DesktopWindow
import com.example.model.SystemTelemetry
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassTaskbar
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DesktopTaskbar(
    windows: List<DesktopWindow>,
    focusedWindowId: String?,
    telemetry: SystemTelemetry,
    isStartMenuOpen: Boolean,
    isControlCenterOpen: Boolean,
    isTrackpadVisible: Boolean,
    onStartClick: () -> Unit,
    onQuickOpenApp: (DesktopAppType) -> Unit,
    onWindowPillClick: (DesktopWindow) -> Unit,
    onMinimizeAllClick: () -> Unit,
    onToggleTrackpad: () -> Unit,
    onToggleControlCenter: () -> Unit,
    onShutdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(5000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GlassTaskbar)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GlassBorder)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 8.dp)
        ) {
            // Left: Start Button + Quick Launch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isStartMenuOpen) CyanAccent.copy(alpha = 0.24f)
                            else GlassElevated
                        )
                        .border(
                            1.dp,
                            if (isStartMenuOpen) CyanAccent else GlassBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onStartClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_start_button")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_deskdroid_logo),
                        contentDescription = "Start Menu",
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start",
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite
                    )
                }

                // Quick Pinned System Tools
                TaskbarQuickIcon(
                    appType = DesktopAppType.FILE_EXPLORER,
                    testTag = "taskbar_quick_files",
                    onClick = { onQuickOpenApp(DesktopAppType.FILE_EXPLORER) }
                )
                TaskbarQuickIcon(
                    appType = DesktopAppType.BROWSER,
                    testTag = "taskbar_quick_browser",
                    onClick = { onQuickOpenApp(DesktopAppType.BROWSER) }
                )
                TaskbarQuickIcon(
                    appType = DesktopAppType.APP_DRAWER,
                    testTag = "taskbar_quick_apps",
                    onClick = { onQuickOpenApp(DesktopAppType.APP_DRAWER) }
                )
            }

            // Center: Running Window Tabs
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                windows.forEach { win ->
                    val isActive = win.id == focusedWindowId && !win.isMinimized
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isActive) CyanAccent.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                1.dp,
                                if (isActive) CyanAccent.copy(alpha = 0.65f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onWindowPillClick(win) }
                            .padding(horizontal = 10.dp)
                            .testTag("taskbar_win_${win.id}")
                    ) {
                        Icon(
                            imageVector = appIconForType(win.appType),
                            contentDescription = null,
                            tint = appColorForType(win.appType),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = win.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isActive) IceWhite else CoolGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(74.dp)
                        )
                    }
                }
            }

            // Right: System Tray + Mouse Pad Toggle + Shutdown Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Trackpad Toggle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isTrackpadVisible) CyanAccent.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .clickable(onClick = onToggleTrackpad)
                        .testTag("taskbar_trackpad_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mouse,
                        contentDescription = "Toggle Mouse Trackpad",
                        tint = if (isTrackpadVisible) CyanAccent else CoolGray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Control Center & Telemetry Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isControlCenterOpen) CyanAccent.copy(alpha = 0.2f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .clickable(onClick = onToggleControlCenter)
                        .padding(horizontal = 8.dp)
                        .testTag("taskbar_control_center")
                ) {
                    if (telemetry.isInLockTaskMode) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = if (telemetry.isWifiConnected) CyanAccent else CoolGray,
                        modifier = Modifier.size(15.dp)
                    )
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery ${telemetry.batteryPercent}%",
                        tint = if (telemetry.batteryPercent <= 20) ShutdownRed else EmeraldSuccess,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGray
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Control Center",
                        tint = CoolGray,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Show Desktop
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable(onClick = onMinimizeAllClick)
                        .testTag("taskbar_show_desktop")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DesktopWindows,
                        contentDescription = "Show Desktop",
                        tint = CoolGray,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Dedicated Shutdown Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(ShutdownRed.copy(alpha = 0.22f))
                        .border(1.dp, ShutdownRed.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onShutdownClick)
                        .padding(horizontal = 8.dp)
                        .testTag("taskbar_shutdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Shut Down",
                        tint = ShutdownRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarQuickIcon(
    appType: DesktopAppType,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = appIconForType(appType),
            contentDescription = appType.defaultTitle,
            tint = appColorForType(appType),
            modifier = Modifier.size(20.dp)
        )
    }
}
