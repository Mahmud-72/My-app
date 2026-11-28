package com.example.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.DesktopPreferencesState
import com.example.model.OrientationPreference
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.SystemTelemetry
import com.example.model.TrackpadSide
import com.example.system.SystemLockController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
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
            OutlinedButton(onClick = onOpenPermissions) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Permissions")
            }
        }

        // RAM Card
        TelemetryCard(
            title = "Memory (RAM)",
            value = "${telemetry.ramUsedMb} MB / ${telemetry.ramTotalMb} MB",
            progress = ramRatio,
            accent = CyanAccent,
            icon = Icons.Rounded.Memory
        )

        // Storage Card
        TelemetryCard(
            title = "Internal Storage",
            value = String.format(Locale.US, "%.1f GB / %.1f GB", telemetry.storageUsedGb, telemetry.storageTotalGb),
            progress = storageRatio,
            accent = AmberWarning,
            icon = Icons.Rounded.Storage
        )

        // Grid Specs
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            SpecRow("Battery", "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "On Battery"})")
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
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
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
            trackColor = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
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
    onActionPermission: (PermissionStatusItem) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var showAdbDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                    "Grant full phone permissions and lock mode here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGray
                )
            }
            Button(
                onClick = onGrantAllRuntime,
                modifier = Modifier.testTag("perms_grant_all_button")
            ) {
                Text("Grant Runtime")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(permissions, key = { it.id }) { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(
                            1.dp,
                            if (item.isCritical && !item.isGranted) AmberWarning.copy(alpha = 0.5f) else GlassBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = if (item.isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.isGranted) EmeraldSuccess else AmberWarning,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = CoolGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE) {
                                showAdbDialog = true
                            } else {
                                onActionPermission(item)
                            }
                        }
                    ) {
                        Text(
                            text = when {
                                item.actionType == PermissionActionType.DEVICE_OWNER_GUIDE -> "ADB Guide"
                                item.isGranted -> "Active"
                                else -> "Enable"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh Permission Status")
        }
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianDeep)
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
    onTrackpadSideChange: (TrackpadSide) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onStrictLockToggle: (Boolean) -> Unit,
    onSaveShutdownPin: (String) -> Unit,
    onOpenPermissions: () -> Unit
) {
    var pinDraft by remember(preferences.shutdownPin) { mutableStateOf(preferences.shutdownPin) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Text("Desktop Appearance", style = MaterialTheme.typography.titleMedium, color = IceWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Aurora Obsidian", 1 to "Cyber Grid", 2 to "Midnight Slate").forEach { (idx, name) ->
                FilterChip(
                    selected = preferences.wallpaperVariant == idx,
                    onClick = { onWallpaperChange(idx) },
                    label = { Text(name, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        Text("Display Orientation (Portrait / Landscape)", style = MaterialTheme.typography.titleMedium, color = IceWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrientationPreference.entries.forEach { opt ->
                FilterChip(
                    selected = preferences.orientationPreference == opt,
                    onClick = { onOrientationChange(opt) },
                    label = { Text(opt.label, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        Text("Side Edge Virtual Mouse Pad", style = MaterialTheme.typography.titleMedium, color = IceWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackpadSide.entries.forEach { side ->
                FilterChip(
                    selected = preferences.trackpadSide == side,
                    onClick = { onTrackpadSideChange(side) },
                    label = { Text(side.label, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }
        Text(
            text = String.format(Locale.US, "Pointer Sensitivity: %.1fx", preferences.trackpadSensitivity),
            style = MaterialTheme.typography.bodySmall,
            color = CoolGray
        )
        Slider(
            value = preferences.trackpadSensitivity,
            onValueChange = onSensitivityChange,
            valueRange = 0.8f..3.0f
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Lock Screen Pinning on Launch", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                Text("Automatically engages Lock Task when DeskDroid OS opens", style = MaterialTheme.typography.bodySmall, color = CoolGray)
            }
            Switch(
                checked = preferences.strictLockOnStart,
                onCheckedChange = onStrictLockToggle
            )
        }

        Text("Shutdown Security PIN (Optional)", style = MaterialTheme.typography.titleMedium, color = IceWhite)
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
            Button(
                onClick = { onSaveShutdownPin(pinDraft) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianDeep)
            ) {
                Text("Save")
            }
        }

        OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth()) {
            Text("Manage All System Permissions & Default Launcher")
        }
    }
}
