package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.InstalledAppInfo
import com.example.model.OrientationPreference
import com.example.model.SystemTelemetry
import com.example.model.TrackpadSide
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed
import java.util.Locale

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    installedApps: List<InstalledAppInfo>,
    pinnedPackages: Set<String>,
    telemetry: SystemTelemetry,
    onDismiss: () -> Unit,
    onOpenBuiltInApp: (DesktopAppType) -> Unit,
    onLaunchInstalledApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onShutdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        var searchQuery by remember { mutableStateOf("") }
        val builtInApps = remember {
            listOf(
                DesktopAppType.FILE_EXPLORER,
                DesktopAppType.BROWSER,
                DesktopAppType.APP_DRAWER,
                DesktopAppType.NOTEPAD,
                DesktopAppType.SYSTEM_MONITOR,
                DesktopAppType.PERMISSIONS_HUB,
                DesktopAppType.CALCULATOR,
                DesktopAppType.TERMINAL,
                DesktopAppType.SETTINGS
            )
        }
        val filteredApps = remember(installedApps, searchQuery) {
            if (searchQuery.isBlank()) installedApps
            else installedApps.filter {
                it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassElevated,
            modifier = Modifier
                .padding(10.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(470.dp)
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .testTag("start_menu_overlay")
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search installed apps & desktop tools...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = CyanAccent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_menu_search")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "DESKDROID SUITE",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    items(builtInApps) { appType ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable { onOpenBuiltInApp(appType) }
                                .padding(8.dp)
                                .testTag("start_builtin_${appType.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = appIconForType(appType),
                                contentDescription = appType.defaultTitle,
                                tint = appColorForType(appType),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = appType.defaultTitle.substringBefore(" —"),
                                style = MaterialTheme.typography.bodySmall,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = GlassBorder)
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "INSTALLED ANDROID APPS (${filteredApps.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGray
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isPinned = app.packageName in pinnedPackages
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .clickable { onLaunchInstalledApp(app.packageName) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            DrawableAppIcon(
                                drawable = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onTogglePinApp(app.packageName) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (isPinned) "Unpin" else "Pin to Desktop",
                                    tint = if (isPinned) CyanAccent else CoolGray.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Open App",
                                tint = CoolGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = GlassBorder)
                Spacer(modifier = Modifier.height(8.dp))

                // Footer with User & Prominent Shutdown Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_deskdroid_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = telemetry.deviceModel.ifBlank { "DeskDroid PC" },
                                style = MaterialTheme.typography.titleSmall,
                                color = IceWhite,
                                maxLines = 1
                            )
                            Text(
                                text = if (telemetry.isDefaultLauncher) "Default Launcher Active" else "App Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (telemetry.isDefaultLauncher) EmeraldSuccess else CoolGray
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                onDismiss()
                                onOpenBuiltInApp(DesktopAppType.SETTINGS)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Desktop Settings",
                                tint = IceWhite
                            )
                        }

                        Button(
                            onClick = onShutdownClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShutdownRed,
                                contentColor = IceWhite
                            ),
                            modifier = Modifier.testTag("start_menu_shutdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shut Down")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    preferences: DesktopPreferencesState,
    telemetry: SystemTelemetry,
    onOrientationChange: (OrientationPreference) -> Unit,
    onTrackpadSideChange: (TrackpadSide) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToggleLockTask: () -> Unit,
    onOpenPermissionsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassElevated,
            modifier = Modifier
                .padding(10.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .testTag("control_center_overlay")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Quick Control Center",
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite
                    )
                    Text(
                        text = telemetry.ipAddress,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }

                // Orientation Switcher
                Column {
                    Text(
                        text = "Display Orientation",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrientationPreference.entries.forEach { opt ->
                            FilterChip(
                                selected = preferences.orientationPreference == opt,
                                onClick = { onOrientationChange(opt) },
                                label = {
                                    Text(
                                        text = when (opt) {
                                            OrientationPreference.AUTO -> "Auto"
                                            OrientationPreference.LANDSCAPE -> "Landscape"
                                            OrientationPreference.PORTRAIT -> "Portrait"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            )
                        }
                    }
                }

                // Trackpad Side & Speed
                Column {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Side Mouse Pad", style = MaterialTheme.typography.bodySmall, color = CoolGray)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TrackpadSide.entries.forEach { side ->
                                FilterChip(
                                    selected = preferences.trackpadSide == side,
                                    onClick = { onTrackpadSideChange(side) },
                                    label = { Text(side.label, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                        }
                    }
                    Text(
                        text = String.format(Locale.US, "Mouse Sensitivity: %.1fx", preferences.trackpadSensitivity),
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )
                    Slider(
                        value = preferences.trackpadSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.8f..3.0f
                    )
                }

                // Strict Lock Task Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (telemetry.isInLockTaskMode) EmeraldSuccess else CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Strict Screen Pinning Lock", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            Text(
                                text = if (telemetry.isInLockTaskMode) "Active (Only Shutdown exits)" else "Tap to lock navigation bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGray
                            )
                        }
                    }
                    Switch(
                        checked = telemetry.isInLockTaskMode,
                        onCheckedChange = { onToggleLockTask() }
                    )
                }

                // RAM Gauge
                val ramRatio = if (telemetry.ramTotalMb > 0) {
                    (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Column {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Memory (RAM)", style = MaterialTheme.typography.bodySmall, color = CoolGray)
                        Text(
                            "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { ramRatio },
                        color = CyanAccent,
                        trackColor = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )
                }

                OutlinedButton(
                    onClick = onOpenPermissionsHub,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open All Permissions & Kiosk Setup")
                }
            }
        }
    }
}

@Composable
fun ShutdownDialogAndOverlay(
    isDialogOpen: Boolean,
    isShuttingDown: Boolean,
    requiredPin: String,
    onDismiss: () -> Unit,
    onConfirmShutdown: () -> Unit
) {
    if (isDialogOpen) {
        var enteredPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB305080F))
                .clickable(enabled = true) {}
                .testTag("shutdown_dialog")
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassElevated,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .border(1.dp, ShutdownRed.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ShutdownRed.copy(alpha = 0.18f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = ShutdownRed,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Shut Down DeskDroid OS?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = IceWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "This will release the strict desktop lock and exit DeskDroid OS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolGray
                    )

                    if (requiredPin.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = enteredPin,
                            onValueChange = {
                                enteredPin = it
                                pinError = false
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text("Enter Shutdown PIN") },
                            isError = pinError,
                            supportingText = if (pinError) {
                                { Text("Incorrect PIN", color = ShutdownRed) }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shutdown_pin_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).testTag("shutdown_cancel_button")
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (requiredPin.isEmpty() || enteredPin == requiredPin) {
                                    onConfirmShutdown()
                                } else {
                                    pinError = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShutdownRed,
                                contentColor = IceWhite
                            ),
                            modifier = Modifier.weight(1f).testTag("shutdown_confirm_button")
                        ) {
                            Text("Shut Down")
                        }
                    }
                }
            }
        }
    }

    if (isShuttingDown) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianDeep)
                .testTag("shutting_down_screen")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = CyanAccent)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Shutting down DeskDroid OS...",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite
                )
            }
        }
    }
}
