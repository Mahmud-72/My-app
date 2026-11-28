package com.example.viewmodel

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DesktopPreferencesRepository
import com.example.data.SystemRepository
import com.example.model.BrowserBookmark
import com.example.model.BrowserTab
import com.example.model.DesktopAppType
import com.example.model.DesktopIconSize
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopSessionPhase
import com.example.model.DesktopSortMode
import com.example.model.DesktopWindow
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.InstalledAppInfo
import com.example.model.OrientationPreference
import com.example.model.PermissionStatusItem
import com.example.model.RecentActivityItem
import com.example.model.RecycleBinEntry
import com.example.model.SystemTelemetry
import com.example.model.TelemetrySample
import com.example.model.TerminalLine
import com.example.model.TrackpadSide
import com.example.model.WebAppShortcut
import com.example.model.WindowSnapMode
import com.example.system.SystemLockController
import com.example.system.VirtualMouseController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DeskDroidViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = DesktopPreferencesRepository(application)
    private val systemRepo = SystemRepository(application)

    val mouseController = VirtualMouseController()

    val preferences: StateFlow<DesktopPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DesktopPreferencesState()
    )

    private val _sessionPhase = MutableStateFlow(DesktopSessionPhase.BOOTING)
    val sessionPhase: StateFlow<DesktopSessionPhase> = _sessionPhase.asStateFlow()

    private val _hasAutoPromptedStartupPerms = MutableStateFlow(false)
    val hasAutoPromptedStartupPerms: StateFlow<Boolean> = _hasAutoPromptedStartupPerms.asStateFlow()

    private val _windows = MutableStateFlow<List<DesktopWindow>>(emptyList())
    val windows: StateFlow<List<DesktopWindow>> = _windows.asStateFlow()

    private val _isStartMenuOpen = MutableStateFlow(false)
    val isStartMenuOpen: StateFlow<Boolean> = _isStartMenuOpen.asStateFlow()

    private val _isControlCenterOpen = MutableStateFlow(false)
    val isControlCenterOpen: StateFlow<Boolean> = _isControlCenterOpen.asStateFlow()

    private val _isCalendarFlyoutOpen = MutableStateFlow(false)
    val isCalendarFlyoutOpen: StateFlow<Boolean> = _isCalendarFlyoutOpen.asStateFlow()

    private val _isTaskViewOpen = MutableStateFlow(false)
    val isTaskViewOpen: StateFlow<Boolean> = _isTaskViewOpen.asStateFlow()

    private val _isWidgetsOpen = MutableStateFlow(false)
    val isWidgetsOpen: StateFlow<Boolean> = _isWidgetsOpen.asStateFlow()

    private val _isHiddenTrayOpen = MutableStateFlow(false)
    val isHiddenTrayOpen: StateFlow<Boolean> = _isHiddenTrayOpen.asStateFlow()

    private val _recommendedItems = MutableStateFlow(
        listOf(
            RecentActivityItem(
                id = "rec_this_pc",
                title = "This PC & Internal Storage",
                subtitle = "Recently accessed",
                appType = DesktopAppType.FILE_EXPLORER
            ),
            RecentActivityItem(
                id = "rec_edge",
                title = "Microsoft Edge",
                subtitle = "Desktop Browser • Ready",
                appType = DesktopAppType.BROWSER
            ),
            RecentActivityItem(
                id = "rec_notepad",
                title = "DeskDroid Notes",
                subtitle = "Pinned workspace note",
                appType = DesktopAppType.NOTEPAD
            ),
            RecentActivityItem(
                id = "rec_settings",
                title = "Mouse & Personalization",
                subtitle = "Windows 11 Settings",
                appType = DesktopAppType.SETTINGS
            )
        )
    )
    val recommendedItems: StateFlow<List<RecentActivityItem>> = _recommendedItems.asStateFlow()

    private val _isShutdownDialogOpen = MutableStateFlow(false)
    val isShutdownDialogOpen: StateFlow<Boolean> = _isShutdownDialogOpen.asStateFlow()

    private val _isShuttingDown = MutableStateFlow(false)
    val isShuttingDown: StateFlow<Boolean> = _isShuttingDown.asStateFlow()

    private val _isTrackpadVisible = MutableStateFlow(true)
    val isTrackpadVisible: StateFlow<Boolean> = _isTrackpadVisible.asStateFlow()

    private val _desktopSortMode = MutableStateFlow(DesktopSortMode.NAME)
    val desktopSortMode: StateFlow<DesktopSortMode> = _desktopSortMode.asStateFlow()

    private val _insideGuardNotice = MutableStateFlow<String?>(null)
    val insideGuardNotice: StateFlow<String?> = _insideGuardNotice.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _currentDirectory = MutableStateFlow(systemRepo.getPrimaryStorageRoot().absolutePath)
    val currentDirectory: StateFlow<String> = _currentDirectory.asStateFlow()

    private val _files = MutableStateFlow<List<FileItemNode>>(emptyList())
    val files: StateFlow<List<FileItemNode>> = _files.asStateFlow()

    private val _recycleEntries = MutableStateFlow<List<RecycleBinEntry>>(emptyList())
    val recycleEntries: StateFlow<List<RecycleBinEntry>> = _recycleEntries.asStateFlow()

    private val _clipboardFilePath = MutableStateFlow<String?>(null)
    val clipboardFilePath: StateFlow<String?> = _clipboardFilePath.asStateFlow()

    private val _clipboardIsCut = MutableStateFlow(false)
    val clipboardIsCut: StateFlow<Boolean> = _clipboardIsCut.asStateFlow()

    private val _fileStatusMessage = MutableStateFlow<String?>(null)
    val fileStatusMessage: StateFlow<String?> = _fileStatusMessage.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _telemetryHistory = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val telemetryHistory: StateFlow<List<TelemetrySample>> = _telemetryHistory.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
    val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

    private val initialTab = BrowserTab(
        id = UUID.randomUUID().toString(),
        title = "Google",
        url = "https://www.google.com",
        isDesktopMode = true
    )
    private val _browserTabs = MutableStateFlow(listOf(initialTab))
    val browserTabs: StateFlow<List<BrowserTab>> = _browserTabs.asStateFlow()

    private val _activeBrowserTabId = MutableStateFlow(initialTab.id)
    val activeBrowserTabId: StateFlow<String> = _activeBrowserTabId.asStateFlow()

    val builtInWebApps = listOf(
        WebAppShortcut("google", "Google", "https://www.google.com", "Search"),
        WebAppShortcut("youtube", "YouTube", "https://www.youtube.com", "Video"),
        WebAppShortcut("whatsapp", "WhatsApp", "https://web.whatsapp.com", "Chat"),
        WebAppShortcut("facebook", "Facebook", "https://www.facebook.com", "Social"),
        WebAppShortcut("gmail", "Gmail", "https://mail.google.com", "Mail"),
        WebAppShortcut("maps", "Maps", "https://maps.google.com", "Maps"),
        WebAppShortcut("github", "GitHub", "https://github.com", "Dev"),
        WebAppShortcut("wiki", "Wikipedia", "https://en.wikipedia.org", "Info")
    )

    private val _notepadContent = MutableStateFlow(DesktopPreferencesState().notepadText)
    val notepadContent: StateFlow<String> = _notepadContent.asStateFlow()

    private val _notepadFilePath = MutableStateFlow("")
    val notepadFilePath: StateFlow<String> = _notepadFilePath.asStateFlow()

    private val _terminalLines = MutableStateFlow(
        listOf(
            TerminalLine("Microsoft-style DeskDroid OS [Version 11.0.22631]"),
            TerminalLine("(c) DeskDroid Workstation Shell. Type 'help' for commands.")
        )
    )
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    private var maxZIndex = 10
    private var lastViewportWidthDp = 760f
    private var lastViewportHeightDp = 380f

    init {
        refreshSystemState()
        refreshInstalledApps()
        loadDirectory(_currentDirectory.value)
        refreshRecycleBin()
        startBootSequence()

        viewModelScope.launch {
            preferences.collect { pref ->
                if (_notepadContent.value == DesktopPreferencesState().notepadText &&
                    pref.notepadText != DesktopPreferencesState().notepadText
                ) {
                    _notepadContent.value = pref.notepadText
                    _notepadFilePath.value = pref.notepadPath
                }
            }
        }

        viewModelScope.launch {
            while (isActive) {
                val t = systemRepo.collectTelemetry(_windows.value.count { !it.isMinimized })
                _telemetry.value = t
                val ramPct = if (t.ramTotalMb > 0L) {
                    (t.ramUsedMb.toFloat() / t.ramTotalMb.toFloat() * 100f).coerceIn(0f, 100f)
                } else 0f
                _telemetryHistory.update { list ->
                    (list + TelemetrySample(t.cpuPercent, ramPct)).takeLast(30)
                }
                _permissions.value = SystemLockController.buildPermissionList(getApplication())
                delay(1200L)
            }
        }
    }

    private fun startBootSequence() {
        viewModelScope.launch {
            _sessionPhase.value = DesktopSessionPhase.BOOTING
            delay(1200L)
            val perms = SystemLockController.buildPermissionList(getApplication())
            _permissions.value = perms
            val t = systemRepo.collectTelemetry(0)
            _telemetry.value = t

            val missingAnyRuntimeOrStorage = perms.any {
                !it.isGranted && it.actionType != com.example.model.PermissionActionType.DEVICE_OWNER_GUIDE &&
                    it.actionType != com.example.model.PermissionActionType.DEFAULT_LAUNCHER &&
                    it.actionType != com.example.model.PermissionActionType.SCREEN_PINNING_LOCK
            }
            val missingMandatoryLock = preferences.value.requireMandatoryLockGate &&
                (!t.isDefaultLauncher || !t.isInLockTaskMode)

            _sessionPhase.value = if (missingAnyRuntimeOrStorage || missingMandatoryLock) {
                DesktopSessionPhase.OOBE_SETUP
            } else {
                DesktopSessionPhase.SIGN_IN
            }
        }
    }

    fun markStartupPermissionsPrompted() {
        _hasAutoPromptedStartupPerms.value = true
    }

    fun proceedFromOobe() {
        _sessionPhase.value = DesktopSessionPhase.SIGN_IN
    }

    fun signInToDesktop() {
        _sessionPhase.value = DesktopSessionPhase.DESKTOP
    }

    fun lockPcScreen() {
        closeOverlays()
        _sessionPhase.value = DesktopSessionPhase.SIGN_IN
    }

    fun restartPcSession() {
        closeOverlays()
        _windows.value = emptyList()
        startBootSequence()
    }

    fun updateWorkspaceViewportDp(widthDp: Float, heightDp: Float) {
        lastViewportWidthDp = widthDp
        lastViewportHeightDp = heightDp
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            _telemetry.value = systemRepo.collectTelemetry(_windows.value.count { !it.isMinimized })
            _permissions.value = SystemLockController.buildPermissionList(getApplication())
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = systemRepo.loadInstalledApps()
            _isLoadingApps.value = false
        }
    }

    fun getWorkspaceRootPath(): String = systemRepo.getWorkspaceFallbackRoot().absolutePath
    fun getExternalRootPath(): String = systemRepo.getPrimaryStorageRoot().absolutePath

    fun openAppWindow(appType: DesktopAppType, payload: String? = null, customTitle: String? = null) {
        closeOverlays()

        val existing = _windows.value.firstOrNull {
            it.appType == appType && (payload == null || it.payload == payload)
        }
        if (existing != null && appType != DesktopAppType.MEDIA_VIEWER) {
            focusWindow(existing.id)
            return
        }

        val isLandscape = lastViewportWidthDp >= lastViewportHeightDp
        val defaultW = if (isLandscape) {
            (lastViewportWidthDp * 0.72f).coerceIn(420f, 840f)
        } else {
            (lastViewportWidthDp * 0.94f).coerceAtLeast(280f)
        }
        val defaultH = if (isLandscape) {
            (lastViewportHeightDp * 0.84f).coerceIn(280f, 620f)
        } else {
            (lastViewportHeightDp * 0.72f).coerceAtLeast(320f)
        }

        val offsetStep = (_windows.value.size % 5) * 16f
        val startX = if (isLandscape) (72f + offsetStep).coerceAtMost((lastViewportWidthDp - defaultW).coerceAtLeast(12f)) else 10f
        val startY = if (isLandscape) (14f + offsetStep) else (16f + offsetStep)

        maxZIndex += 1
        val newWindow = DesktopWindow(
            id = UUID.randomUUID().toString(),
            appType = appType,
            title = customTitle ?: appType.defaultTitle,
            xDp = startX,
            yDp = startY,
            widthDp = defaultW,
            heightDp = defaultH,
            isMinimized = false,
            snapMode = if (!isLandscape && appType == DesktopAppType.BROWSER) WindowSnapMode.MAXIMIZED else WindowSnapMode.FLOATING,
            zIndex = maxZIndex,
            payload = payload
        )
        _windows.update { it + newWindow }
        recordRecommended(
            title = customTitle ?: appType.defaultTitle,
            subtitle = if (payload != null) "Opened just now" else "Windows app • Just now",
            appType = appType,
            payload = payload
        )
    }

    private fun recordRecommended(
        title: String,
        subtitle: String,
        appType: DesktopAppType,
        payload: String? = null
    ) {
        val key = "${appType.name}_${payload ?: title}"
        _recommendedItems.update { current ->
            val filtered = current.filterNot { it.id == key }
            (listOf(RecentActivityItem(key, title, subtitle, appType, payload)) + filtered).take(6)
        }
    }

    fun focusWindow(windowId: String) {
        _isTaskViewOpen.value = false
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(isMinimized = false, zIndex = maxZIndex) else win
            }
        }
    }

    fun toggleMinimizeWindow(windowId: String) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(isMinimized = !win.isMinimized) else win
            }
        }
    }

    fun setWindowSnapMode(windowId: String, mode: WindowSnapMode) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(snapMode = mode, isMinimized = false, zIndex = maxZIndex) else win
            }
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) {
                    val next = if (win.snapMode == WindowSnapMode.MAXIMIZED) WindowSnapMode.FLOATING else WindowSnapMode.MAXIMIZED
                    win.copy(snapMode = next, isMinimized = false, zIndex = maxZIndex)
                } else win
            }
        }
    }

    fun closeWindow(windowId: String) {
        _windows.update { list -> list.filterNot { it.id == windowId } }
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && win.snapMode == WindowSnapMode.FLOATING) {
                    val maxX = (lastViewportWidthDp - 80f).coerceAtLeast(40f)
                    val maxY = (lastViewportHeightDp - 42f).coerceAtLeast(40f)
                    win.copy(
                        xDp = (win.xDp + deltaXDp).coerceIn(-win.widthDp + 100f, maxX),
                        yDp = (win.yDp + deltaYDp).coerceIn(0f, maxY)
                    )
                } else win
            }
        }
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && win.snapMode == WindowSnapMode.FLOATING) {
                    win.copy(
                        widthDp = (win.widthDp + deltaWDp).coerceIn(260f, lastViewportWidthDp),
                        heightDp = (win.heightDp + deltaHDp).coerceIn(220f, lastViewportHeightDp)
                    )
                } else win
            }
        }
    }

    fun minimizeAllWindows() {
        closeOverlays()
        _windows.update { list -> list.map { it.copy(isMinimized = true) } }
    }

    fun toggleStartMenu() {
        val next = !_isStartMenuOpen.value
        closeOverlays()
        _isStartMenuOpen.value = next
    }

    fun toggleControlCenter() {
        val next = !_isControlCenterOpen.value
        closeOverlays()
        _isControlCenterOpen.value = next
    }

    fun toggleCalendarFlyout() {
        val next = !_isCalendarFlyoutOpen.value
        closeOverlays()
        _isCalendarFlyoutOpen.value = next
    }

    fun toggleTaskView() {
        val next = !_isTaskViewOpen.value
        closeOverlays()
        _isTaskViewOpen.value = next
    }

    fun toggleWidgetsFlyout() {
        val next = !_isWidgetsOpen.value
        closeOverlays()
        _isWidgetsOpen.value = next
    }

    fun toggleHiddenTrayFlyout() {
        val next = !_isHiddenTrayOpen.value
        closeOverlays()
        _isHiddenTrayOpen.value = next
    }

    fun closeOverlays() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false
        _isCalendarFlyoutOpen.value = false
        _isTaskViewOpen.value = false
        _isWidgetsOpen.value = false
        _isHiddenTrayOpen.value = false
    }

    fun toggleTrackpadVisible() {
        toggleFloatingMouseVisible()
    }

    fun setDesktopSortMode(mode: DesktopSortMode) {
        _desktopSortMode.value = mode
    }

    fun openShutdownPrompt() {
        closeOverlays()
        _isShutdownDialogOpen.value = true
    }

    fun dismissShutdownPrompt() {
        _isShutdownDialogOpen.value = false
    }

    fun beginShutdownSequence(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isShutdownDialogOpen.value = false
            _isShuttingDown.value = true
            delay(750L)
            onComplete()
        }
    }

    fun dismissInsideGuardNotice() {
        _insideGuardNotice.value = null
    }

    fun launchInstalledOrInsideApp(packageName: String): Boolean {
        closeOverlays()
        val appLabel = _installedApps.value.firstOrNull { it.packageName == packageName }?.label ?: packageName
        val pkgLower = packageName.lowercase()

        if (preferences.value.insideOnlyMode) {
            when {
                pkgLower.contains("chrome") || pkgLower.contains("browser") ||
                    pkgLower.contains("firefox") || pkgLower.contains("opera") ||
                    pkgLower.contains("edge") -> {
                    openAppWindow(DesktopAppType.BROWSER)
                    return true
                }
                pkgLower.contains("youtube") -> {
                    openWebAppInBrowser("YouTube", "https://www.youtube.com")
                    return true
                }
                pkgLower.contains("whatsapp") -> {
                    openWebAppInBrowser("WhatsApp Web", "https://web.whatsapp.com")
                    return true
                }
                pkgLower.contains("facebook") -> {
                    openWebAppInBrowser("Facebook", "https://www.facebook.com")
                    return true
                }
                pkgLower.contains("instagram") -> {
                    openWebAppInBrowser("Instagram", "https://www.instagram.com")
                    return true
                }
                pkgLower.contains("gmail") || pkgLower.contains("email") -> {
                    openWebAppInBrowser("Gmail", "https://mail.google.com")
                    return true
                }
                pkgLower.contains("maps") -> {
                    openWebAppInBrowser("Google Maps", "https://maps.google.com")
                    return true
                }
                pkgLower.contains("camera") -> {
                    openAppWindow(DesktopAppType.CAMERA)
                    return true
                }
                pkgLower.contains("files") || pkgLower.contains("documentsui") -> {
                    openAppWindow(DesktopAppType.FILE_EXPLORER)
                    return true
                }
                pkgLower.contains("calculator") -> {
                    openAppWindow(DesktopAppType.CALCULATOR)
                    return true
                }
                pkgLower.contains("notes") || pkgLower.contains("keep") -> {
                    openAppWindow(DesktopAppType.NOTEPAD)
                    return true
                }
                pkgLower.contains("settings") -> {
                    openAppWindow(DesktopAppType.SETTINGS)
                    return true
                }
                else -> {
                    _insideGuardNotice.value =
                        "Inside-Only Lock is active: '$appLabel' is blocked from leaving DeskDroid OS. Use EdgeBrowser, Web Apps, or built-in Windows tools—or Shut Down PC to exit."
                    return false
                }
            }
        }
        return systemRepo.launchInstalledApp(packageName)
    }

    fun openAppInfo(packageName: String) {
        if (preferences.value.insideOnlyMode) {
            val appLabel = _installedApps.value.firstOrNull { it.packageName == packageName }?.label ?: packageName
            _insideGuardNotice.value =
                "Package: $packageName ($appLabel)\nExternal System Settings navigation is locked while Inside-Only Mode is active."
            return
        }
        systemRepo.openAppDetails(packageName)
    }

    fun togglePinPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.togglePinnedPackage(packageName) }
    }

    // Multi-tab Browser
    fun openWebAppInBrowser(title: String, url: String) {
        val existing = _browserTabs.value.firstOrNull { it.url.startsWith(url) }
        if (existing != null) {
            _activeBrowserTabId.value = existing.id
        } else {
            val tab = BrowserTab(UUID.randomUUID().toString(), title, url, true)
            _browserTabs.update { it + tab }
            _activeBrowserTabId.value = tab.id
        }
        openAppWindow(DesktopAppType.BROWSER)
    }

    fun addBrowserTab(url: String = "https://www.google.com", title: String = "New Tab") {
        val tab = BrowserTab(UUID.randomUUID().toString(), title, url, true)
        _browserTabs.update { it + tab }
        _activeBrowserTabId.value = tab.id
    }

    fun selectBrowserTab(tabId: String) {
        _activeBrowserTabId.value = tabId
    }

    fun closeBrowserTab(tabId: String) {
        val current = _browserTabs.value
        if (current.size <= 1) {
            val reset = BrowserTab(UUID.randomUUID().toString(), "Google", "https://www.google.com", true)
            _browserTabs.value = listOf(reset)
            _activeBrowserTabId.value = reset.id
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _browserTabs.value = filtered
        if (_activeBrowserTabId.value == tabId) {
            _activeBrowserTabId.value = filtered.last().id
        }
    }

    fun updateBrowserTab(
        tabId: String,
        url: String? = null,
        title: String? = null,
        isDesktopMode: Boolean? = null
    ) {
        _browserTabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        url = url ?: tab.url,
                        title = title ?: tab.title,
                        isDesktopMode = isDesktopMode ?: tab.isDesktopMode
                    )
                } else tab
            }
        }
    }

    fun addBrowserBookmark(title: String, url: String) {
        viewModelScope.launch {
            prefsRepo.addBookmark(BrowserBookmark(title.ifBlank { url }, url))
        }
    }

    // File Explorer & Recycle Bin
    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _currentDirectory.value = path
            _files.value = systemRepo.listDirectory(path)
        }
    }

    fun navigateUpDirectory() {
        val current = File(_currentDirectory.value)
        val parent = current.parentFile ?: return
        if (parent.canRead()) {
            loadDirectory(parent.absolutePath)
        }
    }

    fun navigateToQuickLocation(kind: String) {
        val extRoot = systemRepo.getPrimaryStorageRoot()
        val wsRoot = systemRepo.getWorkspaceFallbackRoot()
        val target = when (kind) {
            "C_DRIVE" -> wsRoot
            "D_DRIVE" -> extRoot
            "DESKTOP" -> File(wsRoot, "Desktop")
            "DOWNLOADS" -> File(extRoot, Environment.DIRECTORY_DOWNLOADS)
            "DOCUMENTS" -> File(extRoot, Environment.DIRECTORY_DOCUMENTS)
            "PICTURES" -> File(extRoot, Environment.DIRECTORY_PICTURES)
            "MUSIC" -> File(extRoot, Environment.DIRECTORY_MUSIC)
            "MOVIES" -> File(extRoot, Environment.DIRECTORY_MOVIES)
            else -> extRoot
        }
        val valid = if (target.exists() && target.canRead()) target else wsRoot
        loadDirectory(valid.absolutePath)
    }

    fun openFileItem(item: FileItemNode) {
        if (item.isDirectory) {
            loadDirectory(item.path)
            return
        }
        when (item.category) {
            FileMimeCategory.TEXT -> {
                viewModelScope.launch {
                    systemRepo.readTextFile(item.path).onSuccess { text ->
                        _notepadContent.value = text
                        _notepadFilePath.value = item.path
                        openAppWindow(DesktopAppType.NOTEPAD, payload = item.path, customTitle = item.name)
                    }.onFailure {
                        _fileStatusMessage.value = "Could not open text file: ${it.message}"
                    }
                }
            }
            FileMimeCategory.IMAGE, FileMimeCategory.VIDEO, FileMimeCategory.AUDIO -> {
                openAppWindow(DesktopAppType.MEDIA_VIEWER, payload = item.path, customTitle = item.name)
            }
            else -> {
                _fileStatusMessage.value = "${item.name} (${formatBytes(item.sizeBytes)})"
            }
        }
    }

    fun createNewFolder(name: String) {
        viewModelScope.launch {
            val ok = systemRepo.createFolder(_currentDirectory.value, name)
            _fileStatusMessage.value = if (ok) "Created folder '$name'" else "Could not create folder"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun createNewTextFile(name: String) {
        viewModelScope.launch {
            val created = systemRepo.createTextFile(_currentDirectory.value, name)
            _fileStatusMessage.value = if (created != null) "Created '${created.name}'" else "Could not create file"
            if (created != null) loadDirectory(_currentDirectory.value)
        }
    }

    fun renameFile(item: FileItemNode, newName: String) {
        viewModelScope.launch {
            val ok = systemRepo.renameFileOrFolder(item.path, newName)
            _fileStatusMessage.value = if (ok) "Renamed to '$newName'" else "Rename failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun moveFileToRecycleBin(item: FileItemNode) {
        viewModelScope.launch {
            val ok = systemRepo.moveToRecycleBin(item.path)
            _fileStatusMessage.value = if (ok) "Moved '${item.name}' to Recycle Bin" else "Delete failed"
            if (ok) {
                loadDirectory(_currentDirectory.value)
                refreshRecycleBin()
            }
        }
    }

    fun refreshRecycleBin() {
        viewModelScope.launch {
            _recycleEntries.value = systemRepo.listRecycleBin()
        }
    }

    fun restoreRecycleEntry(entry: RecycleBinEntry) {
        viewModelScope.launch {
            if (systemRepo.restoreFromRecycleBin(entry)) {
                _fileStatusMessage.value = "Restored '${entry.name}'"
                refreshRecycleBin()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun permanentlyDeleteRecycleEntry(entry: RecycleBinEntry) {
        viewModelScope.launch {
            if (systemRepo.permanentlyDeleteFromBin(entry)) {
                refreshRecycleBin()
            }
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            systemRepo.emptyRecycleBin()
            refreshRecycleBin()
        }
    }

    fun copyFileToClipboard(item: FileItemNode) {
        _clipboardFilePath.value = item.path
        _clipboardIsCut.value = false
        _fileStatusMessage.value = "Copied '${item.name}'"
    }

    fun cutFileToClipboard(item: FileItemNode) {
        _clipboardFilePath.value = item.path
        _clipboardIsCut.value = true
        _fileStatusMessage.value = "Cut '${item.name}'"
    }

    fun pasteClipboardHere() {
        val src = _clipboardFilePath.value ?: return
        val isCut = _clipboardIsCut.value
        viewModelScope.launch {
            val ok = if (isCut) {
                systemRepo.moveFile(src, _currentDirectory.value)
            } else {
                systemRepo.copyFile(src, _currentDirectory.value)
            }
            if (ok && isCut) _clipboardFilePath.value = null
            _fileStatusMessage.value = if (ok) "Pasted successfully" else "Paste failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun clearFileStatusMessage() {
        _fileStatusMessage.value = null
    }

    fun getCapturedPhotosDir(): File {
        val extPictures = File(systemRepo.getPrimaryStorageRoot(), "Pictures/DeskDroid")
        if (extPictures.exists() || extPictures.mkdirs()) return extPictures
        val fallback = File(systemRepo.getWorkspaceFallbackRoot(), "Photos")
        fallback.mkdirs()
        return fallback
    }

    // Notepad
    fun updateNotepadText(text: String) {
        _notepadContent.value = text
    }

    fun createNewNote() {
        _notepadContent.value = ""
        _notepadFilePath.value = ""
    }

    fun saveCurrentNote(customFileName: String? = null) {
        viewModelScope.launch {
            val existingPath = _notepadFilePath.value
            val targetPath = when {
                !customFileName.isNullOrBlank() -> {
                    val notesDir = File(systemRepo.getPrimaryStorageRoot(), "Documents")
                    val targetDir = if (notesDir.exists() || notesDir.mkdirs()) notesDir else systemRepo.getWorkspaceFallbackRoot()
                    val clean = if (customFileName.contains(".")) customFileName else "$customFileName.txt"
                    File(targetDir, clean).absolutePath
                }
                existingPath.isNotBlank() -> existingPath
                else -> {
                    val notesDir = File(systemRepo.getWorkspaceFallbackRoot(), "Notes")
                    notesDir.mkdirs()
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    File(notesDir, "Note_$stamp.txt").absolutePath
                }
            }
            systemRepo.writeTextFile(targetPath, _notepadContent.value).onSuccess { savedPath ->
                _notepadFilePath.value = savedPath
                prefsRepo.saveNotepad(_notepadContent.value, savedPath)
                _fileStatusMessage.value = "Saved: ${File(savedPath).name}"
                if (_currentDirectory.value == File(savedPath).parent) {
                    loadDirectory(_currentDirectory.value)
                }
            }.onFailure {
                prefsRepo.saveNotepad(_notepadContent.value, existingPath)
                _fileStatusMessage.value = "Saved in internal workspace"
            }
        }
    }

    // Settings
    fun setTrackpadSide(side: TrackpadSide) = viewModelScope.launch { prefsRepo.setTrackpadSide(side) }
    fun setTrackpadSensitivity(value: Float) = viewModelScope.launch { prefsRepo.setTrackpadSensitivity(value) }
    fun setFloatingMouseScale(scale: Float) = viewModelScope.launch { prefsRepo.setFloatingMouseScale(scale) }
    fun setFloatingMousePosition(xFraction: Float, yFraction: Float) = viewModelScope.launch {
        prefsRepo.setFloatingMousePosition(xFraction, yFraction)
    }
    fun setFloatingMouseLocked(locked: Boolean) = viewModelScope.launch { prefsRepo.setFloatingMouseLocked(locked) }
    fun toggleFloatingMouseLocked() = viewModelScope.launch {
        prefsRepo.setFloatingMouseLocked(!preferences.value.isFloatingMouseLocked)
    }
    fun setFloatingMouseVisible(visible: Boolean) = viewModelScope.launch {
        prefsRepo.setFloatingMouseVisible(visible)
    }
    fun toggleFloatingMouseVisible() = viewModelScope.launch {
        val next = !preferences.value.isFloatingMouseVisible
        _isTrackpadVisible.value = next
        prefsRepo.setFloatingMouseVisible(next)
    }
    fun resetFloatingMousePosition() = viewModelScope.launch {
        prefsRepo.setFloatingMousePosition(0.96f, 0.92f)
    }
    fun setOrientationPreference(pref: OrientationPreference) = viewModelScope.launch { prefsRepo.setOrientationPreference(pref) }
    fun setWallpaperVariant(variant: Int) = viewModelScope.launch { prefsRepo.setWallpaperVariant(variant) }
    fun setStrictLockOnStart(enabled: Boolean) = viewModelScope.launch { prefsRepo.setStrictLockOnStart(enabled) }
    fun setInsideOnlyMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setInsideOnlyMode(enabled) }
    fun setRequireMandatoryLockGate(enabled: Boolean) = viewModelScope.launch { prefsRepo.setRequireMandatoryLockGate(enabled) }
    fun setNightLightEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNightLightEnabled(enabled) }
    fun setIconSize(size: DesktopIconSize) = viewModelScope.launch { prefsRepo.setIconSize(size) }
    fun setPcUserName(name: String) = viewModelScope.launch { prefsRepo.setPcUserName(name) }
    fun setShutdownPin(pin: String) = viewModelScope.launch { prefsRepo.setShutdownPin(pin) }

    // Command Prompt
    fun runTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        val output = mutableListOf<TerminalLine>()
        output.add(TerminalLine("C:\\Users\\${preferences.value.pcUserName.replace(" ", "")}> $cmd", isCommand = true))

        val parts = cmd.split(" ", limit = 2)
        val verb = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        when (verb) {
            "help" -> {
                output.add(TerminalLine("Windows-style DeskDroid Commands:"))
                output.add(TerminalLine("  dir / ls, cd, pwd, ver, systeminfo, tasklist"))
                output.add(TerminalLine("  battery, free, df, ipconfig, apps, web <url>"))
                output.add(TerminalLine("  open <explorer|browser|taskmgr|paint|camera|recycle|notes|settings>"))
                output.add(TerminalLine("  cls / clear, lock, restart, shutdown"))
            }
            "clear", "cls" -> {
                _terminalLines.value = emptyList()
                return
            }
            "pwd" -> output.add(TerminalLine(_currentDirectory.value))
            "dir", "ls" -> {
                val items = File(_currentDirectory.value).listFiles()?.sortedBy { it.name } ?: emptyList()
                if (items.isEmpty()) {
                    output.add(TerminalLine("(empty or All Files permission required)"))
                } else {
                    items.take(30).forEach { f ->
                        val prefix = if (f.isDirectory) "<DIR>    " else "         "
                        output.add(TerminalLine("$prefix${f.name}"))
                    }
                    if (items.size > 30) output.add(TerminalLine("... +${items.size - 30} more"))
                }
            }
            "ver", "uname" -> output.add(TerminalLine("DeskDroid OS Pro [11.0.22631] on ${_telemetry.value.androidVersion}"))
            "systeminfo" -> {
                output.add(TerminalLine("Host Name:    ${_telemetry.value.deviceModel}"))
                output.add(TerminalLine("OS Version:   DeskDroid OS 11 Pro (${_telemetry.value.androidVersion})"))
                output.add(TerminalLine("Total Memory: ${_telemetry.value.ramTotalMb} MB (${_telemetry.value.ramUsedMb} MB used)"))
                output.add(TerminalLine("CPU Load:     ${_telemetry.value.cpuPercent.toInt()}%"))
            }
            "tasklist" -> {
                if (_windows.value.isEmpty()) {
                    output.add(TerminalLine("No open desktop windows."))
                } else {
                    _windows.value.forEach { w ->
                        output.add(TerminalLine("  [PID ${w.id.take(4)}] ${w.title} (${w.snapMode})"))
                    }
                }
            }
            "battery" -> output.add(TerminalLine("${_telemetry.value.batteryPercent}% (${if (_telemetry.value.isCharging) "Charging" else "On Battery"})"))
            "free" -> output.add(TerminalLine("RAM: ${_telemetry.value.ramUsedMb} MB / ${_telemetry.value.ramTotalMb} MB"))
            "df" -> output.add(
                TerminalLine(
                    String.format(
                        Locale.US,
                        "Storage Used: %.1f GB / %.1f GB",
                        _telemetry.value.storageUsedGb,
                        _telemetry.value.storageTotalGb
                    )
                )
            )
            "ip", "ipconfig" -> output.add(TerminalLine("${_telemetry.value.networkLabel} | IPv4 Address: ${_telemetry.value.ipAddress}"))
            "apps" -> {
                _installedApps.value.take(25).forEach { app ->
                    output.add(TerminalLine("${app.label} -> ${app.packageName}"))
                }
                output.add(TerminalLine("Total indexed apps: ${_installedApps.value.size}"))
            }
            "web" -> {
                if (arg.isNotBlank()) {
                    val target = if (arg.startsWith("http")) arg else "https://$arg"
                    openWebAppInBrowser(arg, target)
                    output.add(TerminalLine("Opened '$target' in EdgeBrowser."))
                } else {
                    output.add(TerminalLine("Usage: web <url>", isError = true))
                }
            }
            "open" -> {
                when (arg.lowercase()) {
                    "browser", "edge" -> openAppWindow(DesktopAppType.BROWSER)
                    "files", "explorer", "thispc" -> openAppWindow(DesktopAppType.FILE_EXPLORER)
                    "recycle" -> openAppWindow(DesktopAppType.RECYCLE_BIN)
                    "taskmgr", "taskmanager" -> openAppWindow(DesktopAppType.TASK_MANAGER)
                    "paint" -> openAppWindow(DesktopAppType.PAINT)
                    "camera" -> openAppWindow(DesktopAppType.CAMERA)
                    "notes", "notepad" -> openAppWindow(DesktopAppType.NOTEPAD)
                    "perms", "permissions" -> openAppWindow(DesktopAppType.PERMISSIONS_HUB)
                    "settings" -> openAppWindow(DesktopAppType.SETTINGS)
                    else -> output.add(TerminalLine("Unknown app '$arg'", isError = true))
                }
                output.add(TerminalLine("Launched $arg."))
            }
            "lock" -> lockPcScreen()
            "restart" -> restartPcSession()
            "shutdown" -> openShutdownPrompt()
            else -> output.add(TerminalLine("'$verb' is not recognized as an internal command. Type 'help'.", isError = true))
        }

        _terminalLines.update { (it + output).takeLast(120) }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format(Locale.US, "%.2f GB", gb)
        }
    }
}
