package com.example.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopAppType
import com.example.model.DesktopIconSize
import com.example.model.DesktopSessionPhase
import com.example.model.DesktopSortMode
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.system.SystemLockController
import com.example.ui.apps.AppDrawerWindow
import com.example.ui.apps.CalculatorWindow
import com.example.ui.apps.CameraWindow
import com.example.ui.apps.DeskBrowserWindow
import com.example.ui.apps.FileExplorerWindow
import com.example.ui.apps.MediaViewerWindow
import com.example.ui.apps.NotepadWindow
import com.example.ui.apps.PaintStudioWindow
import com.example.ui.apps.PermissionsHubWindow
import com.example.ui.apps.RecycleBinWindow
import com.example.ui.apps.SettingsWindow
import com.example.ui.apps.SystemMonitorWindow
import com.example.ui.apps.TaskManagerWindow
import com.example.ui.apps.TerminalWindow
import com.example.ui.components.BootLockGateOverlay
import com.example.ui.components.CalendarFlyoutOverlay
import com.example.ui.components.ControlCenterOverlay
import com.example.ui.components.DesktopTaskbar
import com.example.ui.components.DesktopWallpaper
import com.example.ui.components.DesktopWindowFrame
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.FloatingPcMouse
import com.example.ui.components.HiddenTrayFlyout
import com.example.ui.components.InsideGuardNoticeDialog
import com.example.ui.components.MouseCursorOverlay
import com.example.ui.components.PcBootSplashScreen
import com.example.ui.components.ShutdownDialogAndOverlay
import com.example.ui.components.StartMenuOverlay
import com.example.ui.components.TaskViewOverlay
import com.example.ui.components.WidgetsFlyoutOverlay
import com.example.ui.components.Win11OobeWizard
import com.example.ui.components.Win11SignInScreen
import com.example.ui.components.appColorForType
import com.example.ui.components.appIconForType
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NightLightAmber
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel
import java.io.File
import kotlin.math.roundToInt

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
    onRequestShutdownExit: (switchLauncher: Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current

    val sessionPhase by viewModel.sessionPhase.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val isStartMenuOpen by viewModel.isStartMenuOpen.collectAsStateWithLifecycle()
    val isControlCenterOpen by viewModel.isControlCenterOpen.collectAsStateWithLifecycle()
    val isCalendarOpen by viewModel.isCalendarFlyoutOpen.collectAsStateWithLifecycle()
    val isTaskViewOpen by viewModel.isTaskViewOpen.collectAsStateWithLifecycle()
    val isWidgetsOpen by viewModel.isWidgetsOpen.collectAsStateWithLifecycle()
    val isHiddenTrayOpen by viewModel.isHiddenTrayOpen.collectAsStateWithLifecycle()
    val recommendedItems by viewModel.recommendedItems.collectAsStateWithLifecycle()
    val isShutdownDialogOpen by viewModel.isShutdownDialogOpen.collectAsStateWithLifecycle()
    val isShuttingDown by viewModel.isShuttingDown.collectAsStateWithLifecycle()
    val desktopSortMode by viewModel.desktopSortMode.collectAsStateWithLifecycle()
    val insideGuardNotice by viewModel.insideGuardNotice.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val currentDir by viewModel.currentDirectory.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val recycleEntries by viewModel.recycleEntries.collectAsStateWithLifecycle()
    val clipboardPath by viewModel.clipboardFilePath.collectAsStateWithLifecycle()
    val fileStatus by viewModel.fileStatusMessage.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val telemetryHistory by viewModel.telemetryHistory.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val browserTabs by viewModel.browserTabs.collectAsStateWithLifecycle()
    val activeBrowserTabId by viewModel.activeBrowserTabId.collectAsStateWithLifecycle()
    val notepadText by viewModel.notepadContent.collectAsStateWithLifecycle()
    val notepadPath by viewModel.notepadFilePath.collectAsStateWithLifecycle()
    val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()
    val hasAutoPromptedStartupPerms by viewModel.hasAutoPromptedStartupPerms.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.isFloatingMouseVisible) {
        if (!preferences.isFloatingMouseVisible) {
            viewModel.mouseController.updateTrackpadBounds(Rect.Zero)
        }
    }

    var showDesktopContextMenu by remember { mutableStateOf(false) }
    var contextMenuAnchorPx by remember { mutableStateOf(Offset(140f, 120f)) }
    var showDesktopNewFolderDialog by remember { mutableStateOf(false) }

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

    fun requestDefaultLauncherAction() {
        val intent = SystemLockController.openDefaultLauncherSettings(context)
        if (intent != null) {
            runCatching { settingsLauncher.launch(intent) }
                .onFailure {
                    runCatching {
                        settingsLauncher.launch(
                            SystemLockController.openHomeSettingsFallbackIntent()
                        )
                    }
                }
        }
    }

    fun openHomeSettingsFallbackAction() {
        runCatching {
            settingsLauncher.launch(SystemLockController.openHomeSettingsFallbackIntent())
        }
    }

    fun activateScreenPinningAction() {
        if (activity != null) {
            SystemLockController.startStrictLockTask(activity)
            viewModel.refreshSystemState()
        }
    }

    fun openPinningSecuritySettingsAction() {
        runCatching {
            settingsLauncher.launch(SystemLockController.openPinningSecuritySettingsIntent())
        }
    }

    // STRICT BACK BLOCK: Back button NEVER exits DeskDroid OS.
    BackHandler(enabled = true) {
        when {
            insideGuardNotice != null -> viewModel.dismissInsideGuardNotice()
            isShutdownDialogOpen -> viewModel.dismissShutdownPrompt()
            isStartMenuOpen || isControlCenterOpen || isCalendarOpen || isTaskViewOpen || isWidgetsOpen || isHiddenTrayOpen -> {
                viewModel.closeOverlays()
            }
            else -> Unit
        }
    }

    val shouldShowBootLockGate = preferences.requireMandatoryLockGate &&
        (!telemetry.isDefaultLauncher || !telemetry.isInLockTaskMode) &&
        !isShuttingDown &&
        sessionPhase != DesktopSessionPhase.BOOTING &&
        sessionPhase != DesktopSessionPhase.OOBE_SETUP

    val focusedWindow = remember(windows) {
        windows.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }
    }
    val sortedWindows = remember(windows) {
        windows.sortedBy { it.zIndex }
    }

    val desktopShortcuts = remember(installedApps, preferences.pinnedPackages, desktopSortMode) {
        val core = mutableListOf(
            DesktopShortcut("pc", "This PC", appType = DesktopAppType.FILE_EXPLORER),
            DesktopShortcut("recycle", "Recycle Bin", appType = DesktopAppType.RECYCLE_BIN),
            DesktopShortcut("browser", "Microsoft Edge", appType = DesktopAppType.BROWSER),
            DesktopShortcut("taskmgr", "Task Manager", appType = DesktopAppType.TASK_MANAGER),
            DesktopShortcut("paint", "Paint", appType = DesktopAppType.PAINT),
            DesktopShortcut("notepad", "Notepad", appType = DesktopAppType.NOTEPAD),
            DesktopShortcut("camera", "Camera", appType = DesktopAppType.CAMERA),
            DesktopShortcut("terminal", "Windows Terminal", appType = DesktopAppType.TERMINAL),
            DesktopShortcut("calc", "Calculator", appType = DesktopAppType.CALCULATOR),
            DesktopShortcut("apps", "All apps", appType = DesktopAppType.APP_DRAWER),
            DesktopShortcut("monitor", "System Info", appType = DesktopAppType.SYSTEM_MONITOR),
            DesktopShortcut("perms", "Windows Security", appType = DesktopAppType.PERMISSIONS_HUB),
            DesktopShortcut("settings", "Settings", appType = DesktopAppType.SETTINGS)
        )
        val pinned = preferences.pinnedPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }?.let { app ->
                DesktopShortcut("pin_$pkg", app.label, packageName = pkg)
            }
        }
        when (desktopSortMode) {
            DesktopSortMode.NAME -> (core + pinned).sortedBy { it.label.lowercase() }
            DesktopSortMode.TYPE -> core + pinned.sortedBy { it.label.lowercase() }
        }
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
        when (sessionPhase) {
            DesktopSessionPhase.BOOTING -> {
                PcBootSplashScreen()
            }

            DesktopSessionPhase.OOBE_SETUP -> {
                Win11OobeWizard(
                    permissions = permissions,
                    telemetry = telemetry,
                    requireMandatoryLockGate = preferences.requireMandatoryLockGate,
                    hasAutoPrompted = hasAutoPromptedStartupPerms,
                    onAutoPromptRuntimePermissions = {
                        viewModel.markStartupPermissionsPrompted()
                        requestAllRuntimePermissions()
                    },
                    onGrantAllRuntime = { requestAllRuntimePermissions() },
                    onActionPermission = { handlePermissionAction(it) },
                    onRequestDefaultLauncher = { requestDefaultLauncherAction() },
                    onOpenHomeSettingsFallback = { openHomeSettingsFallbackAction() },
                    onActivateScreenPinning = { activateScreenPinningAction() },
                    onOpenPinningSecuritySettings = { openPinningSecuritySettingsAction() },
                    onRefreshStatus = { viewModel.refreshSystemState() },
                    onFinishSetup = { viewModel.proceedFromOobe() },
                    onShutdownClick = { viewModel.openShutdownPrompt() }
                )
            }

            DesktopSessionPhase.SIGN_IN -> {
                Win11SignInScreen(
                    userName = preferences.pcUserName,
                    wallpaperVariant = preferences.wallpaperVariant,
                    telemetry = telemetry,
                    onSignIn = { viewModel.signInToDesktop() },
                    onRestart = { viewModel.restartPcSession() },
                    onShutdown = { viewModel.openShutdownPrompt() }
                )
            }

            DesktopSessionPhase.DESKTOP -> {
                DesktopWallpaper(variant = preferences.wallpaperVariant)

                Column(modifier = Modifier.fillMaxSize()) {
                    // Full-Bleed Windows 11 Pro Desktop Workspace (Zero Top Android Bar)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { viewModel.closeOverlays() },
                                    onLongPress = { offset ->
                                        contextMenuAnchorPx = offset
                                        showDesktopContextMenu = true
                                    }
                                )
                            }
                    ) {
                        val wsWidthDp = maxWidth.value
                        val wsHeightDp = maxHeight.value
                        viewModel.updateWorkspaceViewportDp(wsWidthDp, wsHeightDp)

                        // Left-Aligned Vertical Borderless Windows 11 Desktop Icon Columns
                        val cellDp = preferences.iconSize.cellDp
                        val iconBoxDp = preferences.iconSize.iconDp
                        val rowsPerColumn = ((wsHeightDp - 24f) / (cellDp + 10f)).toInt().coerceAtLeast(3)
                        val columns = remember(desktopShortcuts, rowsPerColumn) {
                            desktopShortcuts.chunked(rowsPerColumn)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            columns.forEach { colShortcuts ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    colShortcuts.forEach { shortcut ->
                                        val pinnedApp = shortcut.packageName?.let { pkg ->
                                            installedApps.firstOrNull { it.packageName == pkg }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(cellDp.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable {
                                                    viewModel.closeOverlays()
                                                    when {
                                                        shortcut.isShutdown -> viewModel.openShutdownPrompt()
                                                        shortcut.appType != null -> viewModel.openAppWindow(shortcut.appType)
                                                        shortcut.packageName != null -> viewModel.launchInstalledOrInsideApp(shortcut.packageName)
                                                    }
                                                }
                                                .padding(vertical = 4.dp, horizontal = 3.dp)
                                                .testTag("desktop_icon_${shortcut.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(iconBoxDp.dp)
                                            ) {
                                                when {
                                                    shortcut.isShutdown -> Icon(
                                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                                        contentDescription = shortcut.label,
                                                        tint = ShutdownRed,
                                                        modifier = Modifier.size((iconBoxDp * 0.72f).dp)
                                                    )
                                                    shortcut.appType != null -> Icon(
                                                        imageVector = appIconForType(shortcut.appType),
                                                        contentDescription = shortcut.label,
                                                        tint = appColorForType(shortcut.appType),
                                                        modifier = Modifier.size((iconBoxDp * 0.74f).dp)
                                                    )
                                                    else -> DrawableAppIcon(
                                                        drawable = pinnedApp?.icon,
                                                        contentDescription = shortcut.label,
                                                        modifier = Modifier.size((iconBoxDp * 0.76f).dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = shortcut.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    shadow = Shadow(
                                                        color = Color(0xE0000000),
                                                        offset = Offset(1f, 1.5f),
                                                        blurRadius = 4f
                                                    )
                                                ),
                                                color = IceWhite,
                                                maxLines = 2,
                                                lineHeight = 12.sp,
                                                textAlign = TextAlign.Center,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                            // Active Multi-Window Stack
                            sortedWindows.forEach { win ->
                                DesktopWindowFrame(
                                    window = win,
                                    isFocused = win.id == focusedWindow?.id,
                                    workspaceWidthDp = wsWidthDp,
                                    workspaceHeightDp = wsHeightDp,
                                    onFocus = { viewModel.focusWindow(win.id) },
                                    onMinimize = { viewModel.toggleMinimizeWindow(win.id) },
                                    onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                                    onSnapMode = { viewModel.setWindowSnapMode(win.id, it) },
                                    onClose = { viewModel.closeWindow(win.id) },
                                    onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                                    onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) }
                                ) {
                                    when (win.appType) {
                                        DesktopAppType.FILE_EXPLORER -> FileExplorerWindow(
                                            currentPath = currentDir,
                                            files = files,
                                            telemetry = telemetry,
                                            hasAllFilesPermission = SystemLockController.hasAllFilesAccess(context),
                                            clipboardPath = clipboardPath,
                                            statusMessage = fileStatus,
                                            onNavigateUp = { viewModel.navigateUpDirectory() },
                                            onRefresh = { viewModel.loadDirectory(currentDir) },
                                            onQuickLocation = { viewModel.navigateToQuickLocation(it) },
                                            onOpenRecycleBin = { viewModel.openAppWindow(DesktopAppType.RECYCLE_BIN) },
                                            onOpenItem = { viewModel.openFileItem(it) },
                                            onCreateFolder = { viewModel.createNewFolder(it) },
                                            onCreateTextFile = { viewModel.createNewTextFile(it) },
                                            onRenameItem = { item, name -> viewModel.renameFile(item, name) },
                                            onDeleteItem = { viewModel.moveFileToRecycleBin(it) },
                                            onCopyItem = { viewModel.copyFileToClipboard(it) },
                                            onCutItem = { viewModel.cutFileToClipboard(it) },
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
                                        DesktopAppType.RECYCLE_BIN -> RecycleBinWindow(
                                            entries = recycleEntries,
                                            onRestore = { viewModel.restoreRecycleEntry(it) },
                                            onDeleteForever = { viewModel.permanentlyDeleteRecycleEntry(it) },
                                            onEmptyBin = { viewModel.emptyRecycleBin() },
                                            onRefresh = { viewModel.refreshRecycleBin() }
                                        )
                                        DesktopAppType.BROWSER -> DeskBrowserWindow(
                                            tabs = browserTabs,
                                            activeTabId = activeBrowserTabId,
                                            webApps = viewModel.builtInWebApps,
                                            bookmarks = preferences.bookmarks,
                                            onSelectTab = { viewModel.selectBrowserTab(it) },
                                            onAddTab = { viewModel.addBrowserTab() },
                                            onCloseTab = { viewModel.closeBrowserTab(it) },
                                            onUpdateTab = { id, url, title, ua ->
                                                viewModel.updateBrowserTab(id, url, title, ua)
                                            },
                                            onAddBookmark = { title, url -> viewModel.addBrowserBookmark(title, url) }
                                        )
                                        DesktopAppType.TASK_MANAGER -> TaskManagerWindow(
                                            windows = windows,
                                            installedApps = installedApps,
                                            telemetry = telemetry,
                                            history = telemetryHistory,
                                            onFocusWindow = { viewModel.focusWindow(it) },
                                            onEndTaskWindow = { viewModel.closeWindow(it) }
                                        )
                                        DesktopAppType.PAINT -> PaintStudioWindow(
                                            photosDir = viewModel.getCapturedPhotosDir(),
                                            onSavedPng = { path ->
                                                val parent = File(path).parent
                                                if (parent == currentDir) viewModel.loadDirectory(currentDir)
                                            }
                                        )
                                        DesktopAppType.CAMERA -> CameraWindow(
                                            photosDir = viewModel.getCapturedPhotosDir(),
                                            onPhotoSaved = { path ->
                                                val parent = File(path).parent
                                                if (parent == currentDir) viewModel.loadDirectory(currentDir)
                                            }
                                        )
                                        DesktopAppType.APP_DRAWER -> AppDrawerWindow(
                                            apps = installedApps,
                                            isLoading = isLoadingApps,
                                            insideOnlyMode = preferences.insideOnlyMode,
                                            pinnedPackages = preferences.pinnedPackages,
                                            onRefresh = { viewModel.refreshInstalledApps() },
                                            onLaunchApp = { viewModel.launchInstalledOrInsideApp(it) },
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
                                            onNightLightChange = { viewModel.setNightLightEnabled(it) },
                                            onIconSizeChange = { viewModel.setIconSize(it) },
                                            onPcUserNameChange = { viewModel.setPcUserName(it) },
                                            onFloatingMouseVisibleChange = { viewModel.setFloatingMouseVisible(it) },
                                            onFloatingMouseLockedChange = { viewModel.setFloatingMouseLocked(it) },
                                            onFloatingMouseScaleChange = { viewModel.setFloatingMouseScale(it) },
                                            onFloatingMousePresetPosition = { x, y ->
                                                viewModel.setFloatingMousePosition(x, y)
                                            },
                                            onSensitivityChange = { viewModel.setTrackpadSensitivity(it) },
                                            onStrictLockToggle = { viewModel.setStrictLockOnStart(it) },
                                            onInsideOnlyToggle = { viewModel.setInsideOnlyMode(it) },
                                            onMandatoryGateToggle = { viewModel.setRequireMandatoryLockGate(it) },
                                            onSaveShutdownPin = { viewModel.setShutdownPin(it) },
                                            onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) }
                                        )
                                    }
                                }
                            }

                            // Cursor-Anchored Windows 11 Desktop Right-Click Context Menu
                            val maxAnchorX = with(density) { (wsWidthDp - 190f).coerceAtLeast(24f).dp.toPx() }
                            val maxAnchorY = with(density) { (wsHeightDp - 240f).coerceAtLeast(24f).dp.toPx() }
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = contextMenuAnchorPx.x.coerceIn(12f, maxAnchorX).roundToInt(),
                                            y = contextMenuAnchorPx.y.coerceIn(12f, maxAnchorY).roundToInt()
                                        )
                                    }
                                    .size(1.dp)
                            ) {
                                DropdownMenu(
                                    expanded = showDesktopContextMenu,
                                    onDismissRequest = { showDesktopContextMenu = false },
                                    modifier = Modifier.background(GlassElevated)
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            val nextSize = when (preferences.iconSize) {
                                                DesktopIconSize.SMALL -> "Medium"
                                                DesktopIconSize.MEDIUM -> "Large"
                                                DesktopIconSize.LARGE -> "Small"
                                            }
                                            Text("View: Switch to $nextSize icons")
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.ViewModule, contentDescription = null) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            val next = when (preferences.iconSize) {
                                                DesktopIconSize.SMALL -> DesktopIconSize.MEDIUM
                                                DesktopIconSize.MEDIUM -> DesktopIconSize.LARGE
                                                DesktopIconSize.LARGE -> DesktopIconSize.SMALL
                                            }
                                            viewModel.setIconSize(next)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val nextMode = if (desktopSortMode == DesktopSortMode.NAME) {
                                                DesktopSortMode.TYPE
                                            } else {
                                                DesktopSortMode.NAME
                                            }
                                            Text("Sort by: ${nextMode.label}")
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.SortByAlpha, contentDescription = null) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            val nextMode = if (desktopSortMode == DesktopSortMode.NAME) {
                                                DesktopSortMode.TYPE
                                            } else {
                                                DesktopSortMode.NAME
                                            }
                                            viewModel.setDesktopSortMode(nextMode)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Refresh") },
                                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            viewModel.refreshSystemState()
                                            viewModel.loadDirectory(currentDir)
                                            viewModel.refreshRecycleBin()
                                        }
                                    )
                                    HorizontalDivider(color = GlassBorder)
                                    DropdownMenuItem(
                                        text = { Text("New Folder") },
                                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmberWarning) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            showDesktopNewFolderDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("New Text Document") },
                                        leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = CyanAccent) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            viewModel.createNewNote()
                                            viewModel.openAppWindow(DesktopAppType.NOTEPAD)
                                        }
                                    )
                                    HorizontalDivider(color = GlassBorder)
                                    DropdownMenuItem(
                                        text = { Text("Open in Terminal") },
                                        leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            viewModel.openAppWindow(DesktopAppType.TERMINAL)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Personalize") },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            viewModel.openAppWindow(DesktopAppType.SETTINGS)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Shut down", color = ShutdownRed) },
                                        leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = ShutdownRed) },
                                        onClick = {
                                            showDesktopContextMenu = false
                                            viewModel.openShutdownPrompt()
                                        }
                                    )
                                }
                            }

                            // Floating Original PC Mouse Widget (Bottom-Right default, 5s hold to move, tiny lock button)
                            if (preferences.isFloatingMouseVisible) {
                                FloatingPcMouse(
                                    mouseController = viewModel.mouseController,
                                    workspaceWidthDp = wsWidthDp,
                                    workspaceHeightDp = wsHeightDp,
                                    scale = preferences.floatingMouseScale,
                                    xFraction = preferences.floatingMouseXFraction,
                                    yFraction = preferences.floatingMouseYFraction,
                                    isLocked = preferences.isFloatingMouseLocked,
                                    sensitivity = preferences.trackpadSensitivity,
                                    onPositionChanged = { xFrac, yFrac ->
                                        viewModel.setFloatingMousePosition(xFrac, yFrac)
                                    },
                                    onToggleLock = { viewModel.toggleFloatingMouseLocked() },
                                    onRightClickAction = {
                                        contextMenuAnchorPx = viewModel.mouseController.cursorPosition
                                        showDesktopContextMenu = true
                                    }
                                )
                            }

                            // Windows 11 Task View Multi-Window Switcher
                            TaskViewOverlay(
                                visible = isTaskViewOpen,
                                windows = windows,
                                onFocusWindow = { viewModel.focusWindow(it) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onDismiss = { viewModel.closeOverlays() }
                            )

                            // Bottom-Left Windows 11 Widgets Flyout
                            WidgetsFlyoutOverlay(
                                visible = isWidgetsOpen,
                                telemetry = telemetry,
                                onOpenTaskManager = { viewModel.openAppWindow(DesktopAppType.TASK_MANAGER) },
                                onOpenBrowser = { viewModel.openAppWindow(DesktopAppType.BROWSER) },
                                onOpenSettings = { viewModel.openAppWindow(DesktopAppType.SETTINGS) },
                                modifier = Modifier.align(Alignment.BottomStart)
                            )

                            // Centered Windows 11 Start Menu (Pinned + Recommended + Footer)
                            StartMenuOverlay(
                                visible = isStartMenuOpen,
                                installedApps = installedApps,
                                pinnedPackages = preferences.pinnedPackages,
                                recommendedItems = recommendedItems,
                                userName = preferences.pcUserName,
                                onDismiss = { viewModel.closeOverlays() },
                                onOpenBuiltInApp = { viewModel.openAppWindow(it) },
                                onOpenRecommended = { item ->
                                    viewModel.openAppWindow(item.appType, payload = item.payload, customTitle = item.title)
                                },
                                onLaunchInstalledApp = { viewModel.launchInstalledOrInsideApp(it) },
                                onTogglePinApp = { viewModel.togglePinPackage(it) },
                                onLockPc = { viewModel.lockPcScreen() },
                                onRestartPc = { viewModel.restartPcSession() },
                                onShutdownClick = { viewModel.openShutdownPrompt() },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )

                            // System Tray Hidden Icons Flyout (^)
                            HiddenTrayFlyout(
                                visible = isHiddenTrayOpen,
                                isMouseVisible = preferences.isFloatingMouseVisible,
                                isMouseLocked = preferences.isFloatingMouseLocked,
                                telemetry = telemetry,
                                onToggleMouseVisible = { viewModel.toggleFloatingMouseVisible() },
                                onToggleMouseLocked = { viewModel.toggleFloatingMouseLocked() },
                                onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) },
                                onShutdownClick = { viewModel.openShutdownPrompt() },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Action Center Quick Settings Flyout
                            ControlCenterOverlay(
                                visible = isControlCenterOpen,
                                preferences = preferences,
                                telemetry = telemetry,
                                isTrackpadVisible = preferences.isFloatingMouseVisible,
                                onOrientationChange = { viewModel.setOrientationPreference(it) },
                                onToggleNightLight = { viewModel.setNightLightEnabled(!preferences.nightLightEnabled) },
                                onToggleTrackpad = { viewModel.toggleFloatingMouseVisible() },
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
                                onOpenSettings = { viewModel.openAppWindow(DesktopAppType.SETTINGS) },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Calendar & Date Flyout
                            CalendarFlyoutOverlay(
                                visible = isCalendarOpen,
                                telemetry = telemetry,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                    }

                    // Exact 3-Zone Windows 11 Pro Taskbar
                    DesktopTaskbar(
                        windows = windows,
                        focusedWindowId = focusedWindow?.id,
                        telemetry = telemetry,
                        isStartMenuOpen = isStartMenuOpen,
                        isWidgetsOpen = isWidgetsOpen,
                        isHiddenTrayOpen = isHiddenTrayOpen,
                        isControlCenterOpen = isControlCenterOpen,
                        isCalendarOpen = isCalendarOpen,
                        isTaskViewOpen = isTaskViewOpen,
                        onWidgetsClick = { viewModel.toggleWidgetsFlyout() },
                        onStartClick = { viewModel.toggleStartMenu() },
                        onTaskViewClick = { viewModel.toggleTaskView() },
                        onQuickOpenApp = { viewModel.openAppWindow(it) },
                        onWindowPillClick = { win ->
                            if (win.id == focusedWindow?.id && !win.isMinimized) {
                                viewModel.toggleMinimizeWindow(win.id)
                            } else {
                                viewModel.focusWindow(win.id)
                            }
                        },
                        onMinimizeAllClick = { viewModel.minimizeAllWindows() },
                        onToggleHiddenTray = { viewModel.toggleHiddenTrayFlyout() },
                        onToggleControlCenter = { viewModel.toggleControlCenter() },
                        onToggleCalendar = { viewModel.toggleCalendarFlyout() }
                    )
                }

                // Warm Eye-Care Night Light Tint
                if (preferences.nightLightEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightLightAmber)
                    )
                }
            }
        }

        // Mandatory Lock Readiness Boot Gate (Default Home + Auto Screen Pinning)
        if (shouldShowBootLockGate) {
            BootLockGateOverlay(
                telemetry = telemetry,
                onRequestDefaultLauncher = { requestDefaultLauncherAction() },
                onOpenHomeSettingsFallback = { openHomeSettingsFallbackAction() },
                onActivateScreenPinning = { activateScreenPinningAction() },
                onOpenPinningSecuritySettings = { openPinningSecuritySettingsAction() },
                onRefreshStatus = { viewModel.refreshSystemState() },
                onShutdownClick = { viewModel.openShutdownPrompt() }
            )
        }

        if (showDesktopNewFolderDialog) {
            var folderName by remember { mutableStateOf("New Folder") }
            AlertDialog(
                onDismissRequest = { showDesktopNewFolderDialog = false },
                title = { Text("Create New Folder") },
                text = {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        label = { Text("Folder Name") }
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.createNewFolder(folderName)
                        showDesktopNewFolderDialog = false
                        viewModel.openAppWindow(DesktopAppType.FILE_EXPLORER)
                    }) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { showDesktopNewFolderDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Inside-Only Lock Notice Dialog
        InsideGuardNoticeDialog(
            message = insideGuardNotice,
            onOpenBrowser = {
                viewModel.dismissInsideGuardNotice()
                viewModel.openAppWindow(DesktopAppType.BROWSER)
            },
            onDismiss = { viewModel.dismissInsideGuardNotice() }
        )

        // Shutdown Confirmation & Sequence Overlay
        ShutdownDialogAndOverlay(
            isDialogOpen = isShutdownDialogOpen,
            isShuttingDown = isShuttingDown,
            isDefaultLauncher = telemetry.isDefaultLauncher,
            requiredPin = preferences.shutdownPin,
            onDismiss = { viewModel.dismissShutdownPrompt() },
            onConfirmShutdown = { switchLauncher ->
                viewModel.beginShutdownSequence {
                    onRequestShutdownExit(switchLauncher)
                }
            }
        )

        // Floating Virtual Mouse Pointer (always rendered on top, non-blocking)
        MouseCursorOverlay(mouseController = viewModel.mouseController)
    }
}
