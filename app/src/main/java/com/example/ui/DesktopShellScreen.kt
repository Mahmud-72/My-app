package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopAppType
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.TrackpadSide
import com.example.system.SystemLockController
import com.example.ui.apps.AppDrawerWindow
import com.example.ui.apps.CalculatorWindow
import com.example.ui.apps.DeskBrowserWindow
import com.example.ui.apps.FileExplorerWindow
import com.example.ui.apps.MediaViewerWindow
import com.example.ui.apps.NotepadWindow
import com.example.ui.apps.PermissionsHubWindow
import com.example.ui.apps.SettingsWindow
import com.example.ui.apps.SystemMonitorWindow
import com.example.ui.apps.TerminalWindow
import com.example.ui.components.ControlCenterOverlay
import com.example.ui.components.DesktopTaskbar
import com.example.ui.components.DesktopWallpaper
import com.example.ui.components.DesktopWindowFrame
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.MouseCursorOverlay
import com.example.ui.components.ShutdownDialogAndOverlay
import com.example.ui.components.SideTrackpadStrip
import com.example.ui.components.StartMenuOverlay
import com.example.ui.components.appColorForType
import com.example.ui.components.appIconForType
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel

private data class DesktopShortcut(
    val id: String,
    val label: String,
    val appType: DesktopAppType? = null,
    val packageName: String? = null,
    val isShutdown: Boolean = false
)

@Composable
fun DesktopShellScreen(
    viewModel: DeskDroidViewModel,
    onRequestShutdownExit: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val isStartMenuOpen by viewModel.isStartMenuOpen.collectAsStateWithLifecycle()
    val isControlCenterOpen by viewModel.isControlCenterOpen.collectAsStateWithLifecycle()
    val isShutdownDialogOpen by viewModel.isShutdownDialogOpen.collectAsStateWithLifecycle()
    val isShuttingDown by viewModel.isShuttingDown.collectAsStateWithLifecycle()
    val isTrackpadVisible by viewModel.isTrackpadVisible.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val currentDir by viewModel.currentDirectory.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val clipboardPath by viewModel.clipboardFilePath.collectAsStateWithLifecycle()
    val fileStatus by viewModel.fileStatusMessage.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val browserUrl by viewModel.browserUrl.collectAsStateWithLifecycle()
    val isDesktopUa by viewModel.isDesktopUserAgent.collectAsStateWithLifecycle()
    val notepadText by viewModel.notepadContent.collectAsStateWithLifecycle()
    val notepadPath by viewModel.notepadFilePath.collectAsStateWithLifecycle()
    val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()

    var showDesktopContextMenu by remember { mutableStateOf(false) }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemState()
        viewModel.loadDirectory(currentDir)
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemState()
        viewModel.loadDirectory(currentDir)
    }

    fun requestAllRuntimePermissions() {
        val perms = buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.toTypedArray()
        runtimePermLauncher.launch(perms)
    }

    fun handlePermissionAction(item: PermissionStatusItem) {
        when (item.actionType) {
            PermissionActionType.RUNTIME_PERMISSION -> {
                if (item.manifestPermissions.isNotEmpty()) {
                    runtimePermLauncher.launch(item.manifestPermissions.toTypedArray())
                }
            }
            PermissionActionType.ALL_FILES_ACCESS -> {
                val intent = SystemLockController.openAllFilesAccessIntent(context)
                runCatching { settingsLauncher.launch(intent) }
            }
            PermissionActionType.WRITE_SETTINGS -> {
                val intent = SystemLockController.openWriteSettingsIntent(context)
                runCatching { settingsLauncher.launch(intent) }
            }
            PermissionActionType.DEFAULT_LAUNCHER -> {
                val intent = SystemLockController.openDefaultLauncherSettings(context)
                if (intent != null) {
                    runCatching { settingsLauncher.launch(intent) }
                }
            }
            PermissionActionType.SCREEN_PINNING_LOCK -> {
                if (activity != null) {
                    if (SystemLockController.isInLockTaskMode(context)) {
                        // Only Shutdown exits LockTask; keep lock active unless shutting down
                        viewModel.openShutdownPrompt()
                    } else {
                        SystemLockController.startStrictLockTask(activity)
                        viewModel.refreshSystemState()
                    }
                }
            }
            PermissionActionType.DEVICE_OWNER_GUIDE -> Unit
        }
    }

    // STRICT BACK BLOCK: Back button NEVER exits DeskDroid OS.
    BackHandler(enabled = true) {
        when {
            isShutdownDialogOpen -> viewModel.dismissShutdownPrompt()
            isStartMenuOpen || isControlCenterOpen -> viewModel.closeOverlays()
            else -> {
                // Keep user strictly inside DeskDroid OS
            }
        }
    }

    val focusedWindow = remember(windows) {
        windows.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }
    }
    val sortedWindows = remember(windows) {
        windows.sortedBy { it.zIndex }
    }

    val desktopShortcuts = remember(installedApps, preferences.pinnedPackages) {
        val base = mutableListOf(
            DesktopShortcut("pc", "This PC", appType = DesktopAppType.FILE_EXPLORER),
            DesktopShortcut("browser", "DeskBrowser", appType = DesktopAppType.BROWSER),
            DesktopShortcut("apps", "All Apps", appType = DesktopAppType.APP_DRAWER),
            DesktopShortcut("notepad", "Notepad", appType = DesktopAppType.NOTEPAD),
            DesktopShortcut("calc", "Calculator", appType = DesktopAppType.CALCULATOR),
            DesktopShortcut("terminal", "Console", appType = DesktopAppType.TERMINAL),
            DesktopShortcut("monitor", "Sys Monitor", appType = DesktopAppType.SYSTEM_MONITOR),
            DesktopShortcut("perms", "Permissions", appType = DesktopAppType.PERMISSIONS_HUB),
            DesktopShortcut("settings", "Settings", appType = DesktopAppType.SETTINGS)
        )
        // Add Chrome shortcut automatically if installed
        installedApps.firstOrNull { it.packageName == "com.android.chrome" }?.let { chrome ->
            base.add(
                DesktopShortcut(
                    id = "pin_${chrome.packageName}",
                    label = chrome.label,
                    packageName = chrome.packageName
                )
            )
        }
        // Add user-pinned apps
        preferences.pinnedPackages.forEach { pkg ->
            if (pkg != "com.android.chrome") {
                installedApps.firstOrNull { it.packageName == pkg }?.let { app ->
                    base.add(DesktopShortcut("pin_$pkg", app.label, packageName = pkg))
                }
            }
        }
        base.add(DesktopShortcut("shutdown_pc", "Shut Down", isShutdown = true))
        base
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewModel.mouseController.updateScreenSize(
                    size.width.toFloat(),
                    size.height.toFloat()
                )
            }
    ) {
        // Wallpaper
        DesktopWallpaper(variant = preferences.wallpaperVariant)

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Thin Desktop Status Strip (respects camera notch / status bar)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x660F1522))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (telemetry.isInLockTaskMode) EmeraldSuccess else CyanAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (telemetry.isInLockTaskMode) {
                            "DeskDroid OS • Shutdown-Locked"
                        } else {
                            "DeskDroid OS • Back Locked"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite
                    )
                }

                if (!telemetry.isDefaultLauncher || !SystemLockController.hasAllFilesAccess(context)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberWarning.copy(alpha = 0.22f))
                            .border(1.dp, AmberWarning.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("setup_banner_chip")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Setup Permissions",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                    }
                }
            }

            // Main Workspace Area + Side Trackpad Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isTrackpadVisible && preferences.trackpadSide == TrackpadSide.LEFT) {
                    SideTrackpadStrip(
                        mouseController = viewModel.mouseController,
                        side = TrackpadSide.LEFT,
                        sensitivity = preferences.trackpadSensitivity,
                        isExpanded = true,
                        onToggleExpanded = { viewModel.toggleTrackpadVisible() },
                        onRightClickAction = { showDesktopContextMenu = true }
                    )
                } else if (!isTrackpadVisible && preferences.trackpadSide == TrackpadSide.LEFT) {
                    SideTrackpadStrip(
                        mouseController = viewModel.mouseController,
                        side = TrackpadSide.LEFT,
                        sensitivity = preferences.trackpadSensitivity,
                        isExpanded = false,
                        onToggleExpanded = { viewModel.toggleTrackpadVisible() },
                        onRightClickAction = { showDesktopContextMenu = true }
                    )
                }

                // Desktop Workspace Canvas + Floating Multi-Window Stack
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { viewModel.closeOverlays() },
                                onLongPress = { showDesktopContextMenu = true }
                            )
                        }
                ) {
                    val wsWidthDp = maxWidth.value
                    val wsHeightDp = maxHeight.value
                    viewModel.updateWorkspaceViewportDp(wsWidthDp, wsHeightDp)

                    // Desktop Icons Grid
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 86.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(desktopShortcuts, key = { it.id }) { shortcut ->
                            val pinnedApp = shortcut.packageName?.let { pkg ->
                                installedApps.firstOrNull { it.packageName == pkg }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.closeOverlays()
                                        when {
                                            shortcut.isShutdown -> viewModel.openShutdownPrompt()
                                            shortcut.appType != null -> viewModel.openAppWindow(shortcut.appType)
                                            shortcut.packageName != null -> viewModel.launchExternalApp(shortcut.packageName)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("desktop_icon_${shortcut.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (shortcut.isShutdown) ShutdownRed.copy(alpha = 0.2f)
                                            else Color(0x88161D2B)
                                        )
                                        .border(
                                            1.dp,
                                            if (shortcut.isShutdown) ShutdownRed.copy(alpha = 0.55f) else GlassBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    when {
                                        shortcut.isShutdown -> Icon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = shortcut.label,
                                            tint = ShutdownRed,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        shortcut.appType != null -> Icon(
                                            imageVector = appIconForType(shortcut.appType),
                                            contentDescription = shortcut.label,
                                            tint = appColorForType(shortcut.appType),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        else -> DrawableAppIcon(
                                            drawable = pinnedApp?.icon,
                                            contentDescription = shortcut.label,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceWhite,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Active Windows Stack
                    sortedWindows.forEach { win ->
                        DesktopWindowFrame(
                            window = win,
                            isFocused = win.id == focusedWindow?.id,
                            workspaceWidthDp = wsWidthDp,
                            workspaceHeightDp = wsHeightDp,
                            onFocus = { viewModel.focusWindow(win.id) },
                            onMinimize = { viewModel.toggleMinimizeWindow(win.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                            onClose = { viewModel.closeWindow(win.id) },
                            onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                            onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) }
                        ) {
                            when (win.appType) {
                                DesktopAppType.FILE_EXPLORER -> FileExplorerWindow(
                                    currentPath = currentDir,
                                    files = files,
                                    hasAllFilesPermission = SystemLockController.hasAllFilesAccess(context),
                                    clipboardPath = clipboardPath,
                                    statusMessage = fileStatus,
                                    onNavigateUp = { viewModel.navigateUpDirectory() },
                                    onRefresh = { viewModel.loadDirectory(currentDir) },
                                    onQuickLocation = { viewModel.navigateToQuickLocation(it) },
                                    onOpenItem = { viewModel.openFileItem(it) },
                                    onCreateFolder = { viewModel.createNewFolder(it) },
                                    onRenameItem = { item, name -> viewModel.renameFile(item, name) },
                                    onDeleteItem = { viewModel.deleteFile(it) },
                                    onCopyItem = { viewModel.copyFileToClipboard(it) },
                                    onPasteHere = { viewModel.pasteClipboardHere() },
                                    onRequestStoragePermission = {
                                        runCatching {
                                            settingsLauncher.launch(
                                                SystemLockController.openAllFilesAccessIntent(context)
                                            )
                                        }
                                    },
                                    onClearStatus = { viewModel.clearFileStatusMessage() }
                                )
                                DesktopAppType.BROWSER -> DeskBrowserWindow(
                                    initialUrl = browserUrl,
                                    isDesktopMode = isDesktopUa,
                                    bookmarks = preferences.bookmarks,
                                    onUrlSubmitted = { viewModel.setBrowserUrl(it) },
                                    onToggleDesktopMode = { viewModel.toggleDesktopUserAgent() },
                                    onAddBookmark = { title, url -> viewModel.addBrowserBookmark(title, url) },
                                    onLaunchExternalChrome = {
                                        if (!viewModel.launchExternalApp("com.android.chrome")) {
                                            viewModel.openAppWindow(DesktopAppType.APP_DRAWER)
                                        }
                                    }
                                )
                                DesktopAppType.APP_DRAWER -> AppDrawerWindow(
                                    apps = installedApps,
                                    isLoading = isLoadingApps,
                                    pinnedPackages = preferences.pinnedPackages,
                                    onRefresh = { viewModel.refreshInstalledApps() },
                                    onLaunchApp = { viewModel.launchExternalApp(it) },
                                    onTogglePin = { viewModel.togglePinPackage(it) },
                                    onOpenAppInfo = { viewModel.openAppInfo(it) }
                                )
                                DesktopAppType.NOTEPAD -> NotepadWindow(
                                    text = notepadText,
                                    currentFilePath = notepadPath,
                                    onTextChange = { viewModel.updateNotepadText(it) },
                                    onNewNote = { viewModel.createNewNote() },
                                    onSave = { viewModel.saveCurrentNote(it) }
                                )
                                DesktopAppType.SYSTEM_MONITOR -> SystemMonitorWindow(
                                    telemetry = telemetry,
                                    installedAppCount = installedApps.size,
                                    onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) }
                                )
                                DesktopAppType.PERMISSIONS_HUB -> PermissionsHubWindow(
                                    permissions = permissions,
                                    onGrantAllRuntime = { requestAllRuntimePermissions() },
                                    onActionPermission = { handlePermissionAction(it) },
                                    onRefresh = { viewModel.refreshSystemState() }
                                )
                                DesktopAppType.MEDIA_VIEWER -> MediaViewerWindow(
                                    filePath = win.payload
                                )
                                DesktopAppType.CALCULATOR -> CalculatorWindow()
                                DesktopAppType.TERMINAL -> TerminalWindow(
                                    lines = terminalLines,
                                    onExecuteCommand = { viewModel.runTerminalCommand(it) }
                                )
                                DesktopAppType.SETTINGS -> SettingsWindow(
                                    preferences = preferences,
                                    onWallpaperChange = { viewModel.setWallpaperVariant(it) },
                                    onOrientationChange = { viewModel.setOrientationPreference(it) },
                                    onTrackpadSideChange = { viewModel.setTrackpadSide(it) },
                                    onSensitivityChange = { viewModel.setTrackpadSensitivity(it) },
                                    onStrictLockToggle = { viewModel.setStrictLockOnStart(it) },
                                    onSaveShutdownPin = { viewModel.setShutdownPin(it) },
                                    onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) }
                                )
                            }
                        }
                    }

                    // Desktop Right-Click Context Menu
                    DropdownMenu(
                        expanded = showDesktopContextMenu,
                        onDismissRequest = { showDesktopContextMenu = false },
                        modifier = Modifier.background(GlassElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open File Explorer") },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.openAppWindow(DesktopAppType.FILE_EXPLORER)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open DeskBrowser") },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.openAppWindow(DesktopAppType.BROWSER)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Minimize All Windows") },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.minimizeAllWindows()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Permissions & Lock Mode") },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Desktop Settings") },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.openAppWindow(DesktopAppType.SETTINGS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Shut Down DeskDroid OS", color = ShutdownRed) },
                            onClick = {
                                showDesktopContextMenu = false
                                viewModel.openShutdownPrompt()
                            }
                        )
                    }

                    // Start Menu Overlay (anchored bottom-left above taskbar)
                    StartMenuOverlay(
                        visible = isStartMenuOpen,
                        installedApps = installedApps,
                        pinnedPackages = preferences.pinnedPackages,
                        telemetry = telemetry,
                        onDismiss = { viewModel.closeOverlays() },
                        onOpenBuiltInApp = { viewModel.openAppWindow(it) },
                        onLaunchInstalledApp = { viewModel.launchExternalApp(it) },
                        onTogglePinApp = { viewModel.togglePinPackage(it) },
                        onShutdownClick = { viewModel.openShutdownPrompt() },
                        modifier = Modifier.align(Alignment.BottomStart)
                    )

                    // Quick Control Center Overlay (anchored bottom-right above taskbar)
                    ControlCenterOverlay(
                        visible = isControlCenterOpen,
                        preferences = preferences,
                        telemetry = telemetry,
                        onOrientationChange = { viewModel.setOrientationPreference(it) },
                        onTrackpadSideChange = { viewModel.setTrackpadSide(it) },
                        onSensitivityChange = { viewModel.setTrackpadSensitivity(it) },
                        onToggleLockTask = {
                            if (activity != null) {
                                if (SystemLockController.isInLockTaskMode(context)) {
                                    viewModel.openShutdownPrompt()
                                } else {
                                    SystemLockController.startStrictLockTask(activity)
                                    viewModel.refreshSystemState()
                                }
                            }
                        },
                        onOpenPermissionsHub = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) },
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }

                if (preferences.trackpadSide == TrackpadSide.RIGHT) {
                    SideTrackpadStrip(
                        mouseController = viewModel.mouseController,
                        side = TrackpadSide.RIGHT,
                        sensitivity = preferences.trackpadSensitivity,
                        isExpanded = isTrackpadVisible,
                        onToggleExpanded = { viewModel.toggleTrackpadVisible() },
                        onRightClickAction = { showDesktopContextMenu = true }
                    )
                }
            }

            // Glassmorphic Bottom Taskbar
            DesktopTaskbar(
                windows = windows,
                focusedWindowId = focusedWindow?.id,
                telemetry = telemetry,
                isStartMenuOpen = isStartMenuOpen,
                isControlCenterOpen = isControlCenterOpen,
                isTrackpadVisible = isTrackpadVisible,
                onStartClick = { viewModel.toggleStartMenu() },
                onQuickOpenApp = { viewModel.openAppWindow(it) },
                onWindowPillClick = { win ->
                    if (win.id == focusedWindow?.id && !win.isMinimized) {
                        viewModel.toggleMinimizeWindow(win.id)
                    } else {
                        viewModel.focusWindow(win.id)
                    }
                },
                onMinimizeAllClick = { viewModel.minimizeAllWindows() },
                onToggleTrackpad = { viewModel.toggleTrackpadVisible() },
                onToggleControlCenter = { viewModel.toggleControlCenter() },
                onShutdownClick = { viewModel.openShutdownPrompt() }
            )
        }

        // Shutdown Confirmation & Sequence Overlay
        ShutdownDialogAndOverlay(
            isDialogOpen = isShutdownDialogOpen,
            isShuttingDown = isShuttingDown,
            requiredPin = preferences.shutdownPin,
            onDismiss = { viewModel.dismissShutdownPrompt() },
            onConfirmShutdown = {
                viewModel.beginShutdownSequence {
                    onRequestShutdownExit()
                }
            }
        )

        // Floating Virtual Mouse Pointer (always rendered on top, non-blocking)
        MouseCursorOverlay(mouseController = viewModel.mouseController)
    }
}
