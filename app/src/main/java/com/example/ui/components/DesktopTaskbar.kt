package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DesktopAppType
import com.example.model.DesktopWindow
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassTaskbar
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinControlFill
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
    isWidgetsOpen: Boolean,
    isHiddenTrayOpen: Boolean,
    isControlCenterOpen: Boolean,
    isCalendarOpen: Boolean,
    isTaskViewOpen: Boolean,
    onWidgetsClick: () -> Unit,
    onStartClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onQuickOpenApp: (DesktopAppType) -> Unit,
    onWindowPillClick: (DesktopWindow) -> Unit,
    onMinimizeAllClick: () -> Unit,
    onToggleHiddenTray: () -> Unit,
    onToggleControlCenter: () -> Unit,
    onToggleCalendar: () -> Unit,
    onOpenClipboard: () -> Unit = {},
    onVolumeAreaBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp)
        ) {
            // LEFT ZONE: Authentic Windows 11 Widgets Tile
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .height(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isWidgetsOpen) WinControlFill else Color.Transparent)
                    .clickable(onClick = onWidgetsClick)
                    .padding(horizontal = 8.dp)
                    .testTag("taskbar_widgets_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Widgets",
                    tint = AmberWarning,
                    modifier = Modifier.size(16.dp)
                )
                Column {
                    Text(
                        text = "${telemetry.cpuPercent.toInt()}% CPU",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = IceWhite
                    )
                    Text(
                        text = "Widgets",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = CoolGray
                    )
                }
            }

            // CENTER ZONE: Start + Search + Task View + Pinned & Active Windows
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 112.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                // Start Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isStartMenuOpen) WinControlFill else Color.Transparent)
                        .clickable(onClick = onStartClick)
                        .testTag("taskbar_start_button")
                ) {
                    Win11StartLogo(modifier = Modifier.size(18.dp))
                }

                // Windows 11 Search Box
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .width(126.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF2B2B2B))
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onStartClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_search_pill")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = IceWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                }

                // Task View
                Win11TaskbarIcon(
                    isActive = isTaskViewOpen,
                    isOpen = isTaskViewOpen,
                    onClick = onTaskViewClick,
                    testTag = "taskbar_task_view"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DynamicFeed,
                        contentDescription = "Task View",
                        tint = if (isTaskViewOpen) CyanAccent else IceWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Pinned Core Windows 11 Apps
                val pinnedBuiltIns = remember {
                    listOf(
                        DesktopAppType.FILE_EXPLORER,
                        DesktopAppType.BROWSER,
                        DesktopAppType.NOTEPAD,
                        DesktopAppType.PAINT,
                        DesktopAppType.TERMINAL,
                        DesktopAppType.SETTINGS
                    )
                }
                pinnedBuiltIns.forEach { type ->
                    val matchingWin = windows.firstOrNull { it.appType == type }
                    val isOpen = matchingWin != null
                    val isActive = matchingWin != null && matchingWin.id == focusedWindowId && !matchingWin.isMinimized
                    Win11TaskbarIcon(
                        isActive = isActive,
                        isOpen = isOpen,
                        onClick = {
                            if (matchingWin != null) onWindowPillClick(matchingWin)
                            else onQuickOpenApp(type)
                        },
                        testTag = "taskbar_pinned_${type.name.lowercase()}"
                    ) {
                        Icon(
                            imageVector = appIconForType(type),
                            contentDescription = type.defaultTitle,
                            tint = appColorForType(type),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Active Non-Pinned Windows
                windows.filterNot { it.appType in pinnedBuiltIns }.forEach { win ->
                    val isActive = win.id == focusedWindowId && !win.isMinimized
                    Win11TaskbarIcon(
                        isActive = isActive,
                        isOpen = true,
                        onClick = { onWindowPillClick(win) },
                        testTag = "taskbar_win_${win.id}"
                    ) {
                        Icon(
                            imageVector = appIconForType(win.appType),
                            contentDescription = win.title,
                            tint = appColorForType(win.appType),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // RIGHT ZONE: Windows 11 System Tray (^ Chevron | Quick Settings | Clock/Date | Show Desktop)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                // Hidden Icons Chevron (^)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp, 34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isHiddenTrayOpen) WinControlFill else Color.Transparent)
                        .clickable(onClick = onToggleHiddenTray)
                        .testTag("taskbar_hidden_tray_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Show hidden icons",
                        tint = IceWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Quick Clipboard History (Win + V)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp, 34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenClipboard)
                        .testTag("taskbar_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Clipboard History",
                        tint = CyanAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Unified Quick Settings Pill (Wi-Fi + Sound + Battery)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isControlCenterOpen) WinControlFill else Color.Transparent)
                        .onGloballyPositioned { coords ->
                            onVolumeAreaBoundsChanged(coords.boundsInRoot())
                        }
                        .clickable(onClick = onToggleControlCenter)
                        .padding(horizontal = 6.dp)
                        .testTag("taskbar_control_center")
                ) {
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = IceWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Sound",
                        tint = IceWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery ${telemetry.batteryPercent}%",
                        tint = if (telemetry.batteryPercent <= 20) ShutdownRed else IceWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Clock & Date -> Calendar & Notification Flyout
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isCalendarOpen) WinControlFill else Color.Transparent)
                        .clickable(onClick = onToggleCalendar)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("taskbar_clock_button")
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = IceWhite
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = CoolGray
                    )
                }

                // Far-Right Show Desktop Sliver
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .padding(vertical = 9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(onClick = onMinimizeAllClick)
                        .testTag("taskbar_show_desktop")
                )
            }
        }
    }
}

@Composable
private fun Win11TaskbarIcon(
    isActive: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    testTag: String,
    iconContent: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) WinControlFill else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        iconContent()
        if (isOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(if (isActive) 16.dp else 6.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (isActive) CyanAccent else CoolGray)
            )
        }
    }
}
