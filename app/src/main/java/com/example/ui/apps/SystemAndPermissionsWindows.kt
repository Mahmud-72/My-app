package com.example.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DesktopIconSize
import com.example.model.DesktopPreferencesState
import com.example.model.OrientationPreference
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.SystemTelemetry
import com.example.system.SystemLockController
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11ToggleRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill
import com.example.ui.theme.WinSubtleFill
import java.util.Locale

@Composable
fun SystemMonitorWindow(
    telemetry: SystemTelemetry,
    installedAppCount: Int,
    onOpenPermissions: () -> Unit
) {
    val ramRatio = if (telemetry.ramTotalMb > 0) {
        (telemetry.ramUsedMb.toFloat() / telemetry.ramTotalMb.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val storageRatio = if (telemetry.storageTotalGb > 0f) {
        (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
    } else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(telemetry.deviceModel, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text(telemetry.androidVersion, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
            }
            Win11FluentButton(
                text = "Permissions",
                isPrimary = false,
                icon = Icons.Rounded.Security,
                onClick = onOpenPermissions
            )
        }

        TelemetryCard(
            title = "Memory (RAM)",
            value = "${telemetry.ramUsedMb} MB / ${telemetry.ramTotalMb} MB",
            progress = ramRatio,
            accent = CyanAccent,
            icon = Icons.Rounded.Memory
        )

        TelemetryCard(
            title = "Internal Storage",
            value = String.format(Locale.US, "%.1f GB / %.1f GB", telemetry.storageUsedGb, telemetry.storageTotalGb),
            progress = storageRatio,
            accent = AmberWarning,
            icon = Icons.Rounded.Storage
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(WinControlFill)
                .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            SpecRow("OS Edition", "DeskDroid OS • Windows 11 Pro")
            SpecRow("Battery", "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "On Battery"})")
            SpecRow("CPU Utilization", "${telemetry.cpuPercent.toInt()}%")
            SpecRow("Network", "${telemetry.networkLabel} (${telemetry.ipAddress})")
            SpecRow("Installed Apps", "$installedAppCount packages indexed")
            SpecRow("Default Launcher", if (telemetry.isDefaultLauncher) "Yes (Active)" else "No")
            SpecRow("Screen Lock Mode", if (telemetry.isInLockTaskMode) "Locked (Shutdown Only)" else "Standard")
            SpecRow("Device Owner Kiosk", if (telemetry.isDeviceOwner) "Enabled" else "Not Provisioned")
        }
    }
}

@Composable
private fun TelemetryCard(
    title: String,
    value: String,
    progress: Float,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WinControlFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(6.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
            }
            Text(value, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = Color(0xFF1A1A1A),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CoolGray)
        Text(value, style = MaterialTheme.typography.labelSmall, color = IceWhite)
    }
}

@Composable
fun PermissionsHubWindow(
    permissions: List<PermissionStatusItem>,
    onGrantAllRuntime: () -> Unit,
    onOpenPhoneAppPermissions: () -> Unit,
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var showAdbDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("System Permissions & Lock Control", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text(
                    "Releases pinning lock automatically and opens real phone permissions & settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGray
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win11FluentButton(
                    text = "Phone Settings",
                    isPrimary = false,
                    onClick = onOpenPhoneAppPermissions,
                    testTag = "perms_open_phone_settings_button"
                )
                Win11FluentButton(
                    text = "Allow Runtime",
                    isPrimary = true,
                    onClick = onGrantAllRuntime,
                    testTag = "perms_grant_all_button"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(permissions, key = { it.id }) { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(WinControlFill)
                        .border(
                            1.dp,
                            if (item.isCritical && !item.isGranted) AmberWarning.copy(alpha = 0.5f) else GlassBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = if (item.isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.isGranted) EmeraldSuccess else AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = CoolGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Win11FluentButton(
                        text = when {
                            item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE -> "ADB Guide"
                            item.isGranted -> "Settings"
                            else -> "Enable"
                        },
                        isPrimary = !item.isGranted && item.actionType != PermissionActionType.DEVICE_OWNER_GUIDE,
                        onClick = {
                            if (item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE) {
                                showAdbDialog = true
                            } else {
                                onActionPermission(item)
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Win11FluentButton(
            text = "Refresh Permission Status",
            isPrimary = false,
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showAdbDialog) {
        val adbCmd = remember { SystemLockController.getDeviceOwnerAdbCommand(context) }
        AlertDialog(
            onDismissRequest = { showAdbDialog = false },
            title = { Text("100% Unbreakable Kiosk Mode (ADB)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Android OS restricts standard apps from blocking the hardware Power button or Screen Pinning exit gesture. To make DeskDroid OS 100% unbreakable so ONLY the Shutdown button exits, run this ADB command once from a PC:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(ObsidianDeep)
                            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = adbCmd,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("ADB Command", adbCmd))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ADB Command", tint = IceWhite)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showAdbDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
fun SettingsWindow(
    preferences: DesktopPreferencesState,
    onWallpaperChange: (Int) -> Unit,
    onOrientationChange: (OrientationPreference) -> Unit,
    onNightLightChange: (Boolean) -> Unit,
    onIconSizeChange: (DesktopIconSize) -> Unit,
    onPcUserNameChange: (String) -> Unit,
    onFloatingMouseVisibleChange: (Boolean) -> Unit,
    onFloatingMouseLockedChange: (Boolean) -> Unit,
    onFloatingMouseScaleChange: (Float) -> Unit,
    onFloatingMousePresetPosition: (Float, Float) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onStrictLockToggle: (Boolean) -> Unit,
    onInsideOnlyToggle: (Boolean) -> Unit,
    onMandatoryGateToggle: (Boolean) -> Unit,
    onSaveShutdownPin: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPhoneAppPermissions: () -> Unit
) {
    var selectedSection by remember { mutableStateOf(0) } // 0=System, 1=Bluetooth & mouse, 2=Personalization, 3=Privacy & security
    var pinDraft by remember(preferences.shutdownPin) { mutableStateOf(preferences.shutdownPin) }
    var userNameDraft by remember(preferences.pcUserName) { mutableStateOf(preferences.pcUserName) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .testTag("win11_settings_window")
    ) {
        // Left Win11 Settings Category Rail
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .width(156.dp)
                .fillMaxHeight()
                .background(WinSubtleFill)
                .padding(8.dp)
        ) {
            listOf(
                0 to ("System" to Icons.Rounded.LaptopWindows),
                1 to ("Bluetooth & mouse" to Icons.Rounded.Mouse),
                2 to ("Personalization" to Icons.Rounded.Brush),
                3 to ("Privacy & security" to Icons.Rounded.Security)
            ).forEach { (idx, pair) ->
                val (label, icon) = pair
                val active = selectedSection == idx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) WinControlFill else Color.Transparent)
                        .clickable { selectedSection = idx }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    if (active) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .background(CyanAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(icon, contentDescription = null, tint = if (active) CyanAccent else CoolGray, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    Text("Display & Orientation", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        OrientationPreference.entries.forEach { opt ->
                            Win11PivotTab(
                                selected = preferences.orientationPreference == opt,
                                label = opt.label,
                                onClick = { onOrientationChange(opt) }
                            )
                        }
                    }

                    Win11ToggleRow(
                        title = "Night Light (Eye Care)",
                        subtitle = "Reduces blue light on your Windows 11 desktop",
                        checked = preferences.nightLightEnabled,
                        onCheckedChange = onNightLightChange
                    )

                    Text("PC Account Name", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = userNameDraft,
                            onValueChange = { userNameDraft = it },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Apply",
                            isPrimary = true,
                            onClick = { onPcUserNameChange(userNameDraft) }
                        )
                    }

                    Win11FluentButton(
                        text = "Manage Permissions & Default Launcher",
                        isPrimary = false,
                        onClick = onOpenPermissions,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Win11FluentButton(
                        text = "Open Phone App Permissions Settings",
                        isPrimary = true,
                        onClick = onOpenPhoneAppPermissions,
                        testTag = "settings_open_android_perms_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                1 -> {
                    Text("Original Floating PC Mouse", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text(
                        "Hold the mouse for 5 seconds (when unlocked) to drag it anywhere on screen. Tap the tiny lock icon on the mouse to pin it in place.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGray
                    )

                    Win11ToggleRow(
                        title = "Show Floating PC Mouse",
                        subtitle = "Displays the bottom-right interactive PC mouse controller",
                        checked = preferences.isFloatingMouseVisible,
                        onCheckedChange = onFloatingMouseVisibleChange
                    )

                    Win11ToggleRow(
                        title = "Lock Mouse Screen Position",
                        subtitle = "Prevents moving the mouse until unlocked via the tiny lock icon",
                        checked = preferences.isFloatingMouseLocked,
                        onCheckedChange = onFloatingMouseLockedChange
                    )

                    Text(
                        text = String.format(Locale.US, "Mouse Size: %.2fx", preferences.floatingMouseScale),
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(0.75f to "Small", 1.0f to "Standard", 1.35f to "Large").forEach { (sc, lbl) ->
                            Win11PivotTab(
                                selected = kotlin.math.abs(preferences.floatingMouseScale - sc) < 0.08f,
                                label = lbl,
                                onClick = { onFloatingMouseScaleChange(sc) }
                            )
                        }
                    }
                    Slider(
                        value = preferences.floatingMouseScale,
                        onValueChange = onFloatingMouseScaleChange,
                        valueRange = 0.65f..1.65f,
                        modifier = Modifier.testTag("settings_mouse_size_slider")
                    )

                    Text(
                        text = String.format(Locale.US, "Pointer Sensitivity: %.1fx", preferences.trackpadSensitivity),
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhite
                    )
                    Slider(
                        value = preferences.trackpadSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.8f..3.0f
                    )

                    Text("Quick Dock Position", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Win11FluentButton(
                            text = "Bottom-Right",
                            isPrimary = false,
                            onClick = { onFloatingMousePresetPosition(0.96f, 0.92f) }
                        )
                        Win11FluentButton(
                            text = "Bottom-Left",
                            isPrimary = false,
                            onClick = { onFloatingMousePresetPosition(0.04f, 0.92f) }
                        )
                        Win11FluentButton(
                            text = "Top-Right",
                            isPrimary = false,
                            onClick = { onFloatingMousePresetPosition(0.96f, 0.08f) }
                        )
                        Win11FluentButton(
                            text = "Center",
                            isPrimary = false,
                            onClick = { onFloatingMousePresetPosition(0.50f, 0.50f) }
                        )
                    }
                }
                2 -> {
                    Text("Windows 11 Wallpaper", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(0 to "Win11 Bloom", 1 to "Aurora Obsidian", 2 to "Cyber Grid").forEach { (idx, name) ->
                            Win11PivotTab(
                                selected = preferences.wallpaperVariant == idx,
                                label = name,
                                onClick = { onWallpaperChange(idx) }
                            )
                        }
                    }

                    Text("Desktop Icon Size", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        DesktopIconSize.entries.forEach { sz ->
                            Win11PivotTab(
                                selected = preferences.iconSize == sz,
                                label = sz.label,
                                onClick = { onIconSizeChange(sz) }
                            )
                        }
                    }
                }
                else -> {
                    Text("Windows Security & Kiosk Lock", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Win11ToggleRow(
                        title = "Inside-Only Lock Mode",
                        subtitle = "Keeps all web & tools inside DeskDroid windows and blocks external app exits",
                        checked = preferences.insideOnlyMode,
                        onCheckedChange = onInsideOnlyToggle
                    )
                    Win11ToggleRow(
                        title = "Mandatory Boot Lock Gate",
                        subtitle = "Requires Default Home Launcher + Screen Pinning before unlocking desktop",
                        checked = preferences.requireMandatoryLockGate,
                        onCheckedChange = onMandatoryGateToggle
                    )
                    Win11ToggleRow(
                        title = "Auto-Lock Screen Pinning on Launch",
                        subtitle = "Automatically engages Lock Task when DeskDroid OS opens",
                        checked = preferences.strictLockOnStart,
                        onCheckedChange = onStrictLockToggle
                    )

                    Text("Shutdown Security PIN (Optional)", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = pinDraft,
                            onValueChange = { pinDraft = it },
                            singleLine = true,
                            placeholder = { Text("Leave empty for no PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Save",
                            isPrimary = true,
                            onClick = { onSaveShutdownPin(pinDraft) }
                        )
                    }
                }
            }
        }
    }
}
