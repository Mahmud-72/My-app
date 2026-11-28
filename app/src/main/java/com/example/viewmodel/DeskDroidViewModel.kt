package com.example.viewmodel

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DesktopPreferencesRepository
import com.example.data.SystemRepository
import com.example.model.BrowserBookmark
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopWindow
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.InstalledAppInfo
import com.example.model.OrientationPreference
import com.example.model.PermissionStatusItem
import com.example.model.SystemTelemetry
import com.example.model.TerminalLine
import com.example.model.TrackpadSide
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

    private val _windows = MutableStateFlow<List<DesktopWindow>>(emptyList())
    val windows: StateFlow<List<DesktopWindow>> = _windows.asStateFlow()

    private val _isStartMenuOpen = MutableStateFlow(false)
    val isStartMenuOpen: StateFlow<Boolean> = _isStartMenuOpen.asStateFlow()

    private val _isControlCenterOpen = MutableStateFlow(false)
    val isControlCenterOpen: StateFlow<Boolean> = _isControlCenterOpen.asStateFlow()

    private val _isShutdownDialogOpen = MutableStateFlow(false)
    val isShutdownDialogOpen: StateFlow<Boolean> = _isShutdownDialogOpen.asStateFlow()

    private val _isShuttingDown = MutableStateFlow(false)
    val isShuttingDown: StateFlow<Boolean> = _isShuttingDown.asStateFlow()

    private val _isTrackpadVisible = MutableStateFlow(true)
    val isTrackpadVisible: StateFlow<Boolean> = _isTrackpadVisible.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _currentDirectory = MutableStateFlow(systemRepo.getPrimaryStorageRoot().absolutePath)
    val currentDirectory: StateFlow<String> = _currentDirectory.asStateFlow()

    private val _files = MutableStateFlow<List<FileItemNode>>(emptyList())
    val files: StateFlow<List<FileItemNode>> = _files.asStateFlow()

    private val _clipboardFilePath = MutableStateFlow<String?>(null)
    val clipboardFilePath: StateFlow<String?> = _clipboardFilePath.asStateFlow()

    private val _fileStatusMessage = MutableStateFlow<String?>(null)
    val fileStatusMessage: StateFlow<String?> = _fileStatusMessage.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
    val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

    private val _browserUrl = MutableStateFlow("https://www.google.com")
    val browserUrl: StateFlow<String> = _browserUrl.asStateFlow()

    private val _isDesktopUserAgent = MutableStateFlow(true)
    val isDesktopUserAgent: StateFlow<Boolean> = _isDesktopUserAgent.asStateFlow()

    private val _notepadContent = MutableStateFlow(DesktopPreferencesState().notepadText)
    val notepadContent: StateFlow<String> = _notepadContent.asStateFlow()

    private val _notepadFilePath = MutableStateFlow("")
    val notepadFilePath: StateFlow<String> = _notepadFilePath.asStateFlow()

    private val _terminalLines = MutableStateFlow(
        listOf(
            TerminalLine("DeskDroid OS Command Console v1.0"),
            TerminalLine("Type 'help' for built-in commands, 'apps' for packages, or 'shutdown' to exit.")
        )
    )
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    private var maxZIndex = 10
    private var lastViewportWidthDp = 400f
    private var lastViewportHeightDp = 700f

    init {
        refreshSystemState()
        refreshInstalledApps()
        loadDirectory(_currentDirectory.value)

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
                _telemetry.value = systemRepo.collectTelemetry()
                delay(3000L)
            }
        }
    }

    fun updateWorkspaceViewportDp(widthDp: Float, heightDp: Float) {
        lastViewportWidthDp = widthDp
        lastViewportHeightDp = heightDp
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            _telemetry.value = systemRepo.collectTelemetry()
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

    fun openAppWindow(appType: DesktopAppType, payload: String? = null, customTitle: String? = null) {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false

        val existing = _windows.value.firstOrNull {
            it.appType == appType && (payload == null || it.payload == payload)
        }
        if (existing != null && appType != DesktopAppType.MEDIA_VIEWER) {
            focusWindow(existing.id)
            return
        }

        if (appType == DesktopAppType.BROWSER && !payload.isNullOrBlank()) {
            _browserUrl.value = payload
        }

        val isLandscape = lastViewportWidthDp > lastViewportHeightDp
        val defaultW = if (isLandscape) {
            (lastViewportWidthDp * 0.62f).coerceIn(360f, 760f)
        } else {
            (lastViewportWidthDp * 0.94f).coerceAtLeast(280f)
        }
        val defaultH = if (isLandscape) {
            (lastViewportHeightDp * 0.80f).coerceIn(300f, 600f)
        } else {
            (lastViewportHeightDp * 0.72f).coerceAtLeast(320f)
        }

        val offsetStep = (_windows.value.size % 5) * 16f
        val startX = if (isLandscape) (28f + offsetStep) else ((lastViewportWidthDp - defaultW) / 2f).coerceAtLeast(6f)
        val startY = if (isLandscape) (18f + offsetStep) else (16f + offsetStep)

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
            isMaximized = !isLandscape && appType == DesktopAppType.BROWSER,
            zIndex = maxZIndex,
            payload = payload
        )
        _windows.update { it + newWindow }
    }

    fun focusWindow(windowId: String) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) {
                    win.copy(isMinimized = false, zIndex = maxZIndex)
                } else {
                    win
                }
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

    fun toggleMaximizeWindow(windowId: String) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) {
                    win.copy(isMaximized = !win.isMaximized, isMinimized = false, zIndex = maxZIndex)
                } else {
                    win
                }
            }
        }
    }

    fun closeWindow(windowId: String) {
        _windows.update { list -> list.filterNot { it.id == windowId } }
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && !win.isMaximized) {
                    val maxX = (lastViewportWidthDp - 80f).coerceAtLeast(40f)
                    val maxY = (lastViewportHeightDp - 48f).coerceAtLeast(40f)
                    win.copy(
                        xDp = (win.xDp + deltaXDp).coerceIn(-win.widthDp + 100f, maxX),
                        yDp = (win.yDp + deltaYDp).coerceIn(0f, maxY)
                    )
                } else {
                    win
                }
            }
        }
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && !win.isMaximized) {
                    win.copy(
                        widthDp = (win.widthDp + deltaWDp).coerceIn(240f, lastViewportWidthDp),
                        heightDp = (win.heightDp + deltaHDp).coerceIn(220f, lastViewportHeightDp)
                    )
                } else {
                    win
                }
            }
        }
    }

    fun minimizeAllWindows() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false
        _windows.update { list -> list.map { it.copy(isMinimized = true) } }
    }

    fun toggleStartMenu() {
        _isControlCenterOpen.value = false
        _isStartMenuOpen.update { !it }
    }

    fun toggleControlCenter() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.update { !it }
    }

    fun closeOverlays() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false
    }

    fun toggleTrackpadVisible() {
        _isTrackpadVisible.update { !it }
    }

    fun openShutdownPrompt() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false
        _isShutdownDialogOpen.value = true
    }

    fun dismissShutdownPrompt() {
        _isShutdownDialogOpen.value = false
    }

    fun beginShutdownSequence(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isShutdownDialogOpen.value = false
            _isShuttingDown.value = true
            delay(850L)
            onComplete()
        }
    }

    // Installed Apps
    fun launchExternalApp(packageName: String): Boolean {
        closeOverlays()
        return systemRepo.launchInstalledApp(packageName)
    }

    fun openAppInfo(packageName: String) {
        systemRepo.openAppDetails(packageName)
    }

    fun togglePinPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.togglePinnedPackage(packageName) }
    }

    // File Explorer
    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _currentDirectory.value = path
            _files.value = systemRepo.listDirectory(path)
        }
    }

    fun navigateUpDirectory() {
        val current = File(_currentDirectory.value)
        val rootPath = systemRepo.getPrimaryStorageRoot().absolutePath
        if (current.absolutePath == rootPath || current.parentFile == null) {
            return
        }
        val parent = current.parentFile ?: return
        if (parent.canRead()) {
            loadDirectory(parent.absolutePath)
        }
    }

    fun navigateToQuickLocation(kind: String) {
        val root = systemRepo.getPrimaryStorageRoot()
        val target = when (kind) {
            "HOME" -> root
            "WORKSPACE" -> systemRepo.getWorkspaceFallbackRoot()
            "DOWNLOADS" -> File(root, Environment.DIRECTORY_DOWNLOADS)
            "DOCUMENTS" -> File(root, Environment.DIRECTORY_DOCUMENTS)
            "PICTURES" -> File(root, Environment.DIRECTORY_PICTURES)
            "DCIM" -> File(root, Environment.DIRECTORY_DCIM)
            "MUSIC" -> File(root, Environment.DIRECTORY_MUSIC)
            "MOVIES" -> File(root, Environment.DIRECTORY_MOVIES)
            else -> root
        }
        val valid = if (target.exists() && target.canRead()) target else root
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
                    val result = systemRepo.readTextFile(item.path)
                    result.onSuccess { text ->
                        _notepadContent.value = text
                        _notepadFilePath.value = item.path
                        openAppWindow(DesktopAppType.NOTEPAD, payload = item.path, customTitle = item.name)
                    }.onFailure {
                        _fileStatusMessage.value = "Could not open text file: ${it.message}"
                    }
                }
            }
            FileMimeCategory.IMAGE, FileMimeCategory.VIDEO, FileMimeCategory.AUDIO -> {
                openAppWindow(
                    DesktopAppType.MEDIA_VIEWER,
                    payload = item.path,
                    customTitle = item.name
                )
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

    fun renameFile(item: FileItemNode, newName: String) {
        viewModelScope.launch {
            val ok = systemRepo.renameFileOrFolder(item.path, newName)
            _fileStatusMessage.value = if (ok) "Renamed to '$newName'" else "Rename failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun deleteFile(item: FileItemNode) {
        viewModelScope.launch {
            val ok = systemRepo.deleteFileOrFolder(item.path)
            _fileStatusMessage.value = if (ok) "Deleted '${item.name}'" else "Delete failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun copyFileToClipboard(item: FileItemNode) {
        _clipboardFilePath.value = item.path
        _fileStatusMessage.value = "Copied '${item.name}' to clipboard"
    }

    fun pasteClipboardHere() {
        val src = _clipboardFilePath.value ?: return
        viewModelScope.launch {
            val ok = systemRepo.copyFile(src, _currentDirectory.value)
            _fileStatusMessage.value = if (ok) "Pasted successfully" else "Paste failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun clearFileStatusMessage() {
        _fileStatusMessage.value = null
    }

    // Browser
    fun setBrowserUrl(url: String) {
        val trimmed = url.trim()
        _browserUrl.value = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${trimmed.replace(" ", "+")}"
        }
    }

    fun toggleDesktopUserAgent() {
        _isDesktopUserAgent.update { !it }
    }

    fun addBrowserBookmark(title: String, url: String) {
        viewModelScope.launch {
            prefsRepo.addBookmark(BrowserBookmark(title.ifBlank { url }, url))
        }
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
            val result = systemRepo.writeTextFile(targetPath, _notepadContent.value)
            result.onSuccess { savedPath ->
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
    fun setTrackpadSide(side: TrackpadSide) {
        viewModelScope.launch { prefsRepo.setTrackpadSide(side) }
    }

    fun setTrackpadSensitivity(value: Float) {
        viewModelScope.launch { prefsRepo.setTrackpadSensitivity(value) }
    }

    fun setOrientationPreference(pref: OrientationPreference) {
        viewModelScope.launch { prefsRepo.setOrientationPreference(pref) }
    }

    fun setWallpaperVariant(variant: Int) {
        viewModelScope.launch { prefsRepo.setWallpaperVariant(variant) }
    }

    fun setStrictLockOnStart(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setStrictLockOnStart(enabled) }
    }

    fun setShutdownPin(pin: String) {
        viewModelScope.launch { prefsRepo.setShutdownPin(pin) }
    }

    // Command Console
    fun runTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        val output = mutableListOf<TerminalLine>()
        output.add(TerminalLine("deskdroid@android:~$ $cmd", isCommand = true))

        val parts = cmd.split(" ", limit = 2)
        val verb = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        when (verb) {
            "help" -> {
                output.add(TerminalLine("Available commands:"))
                output.add(TerminalLine("  pwd, ls, uname, whoami, battery, free, df, ip"))
                output.add(TerminalLine("  apps, launch <name>, open <browser|files|notes|perms>"))
                output.add(TerminalLine("  clear, shutdown"))
            }
            "clear" -> {
                _terminalLines.value = emptyList()
                return
            }
            "pwd" -> output.add(TerminalLine(_currentDirectory.value))
            "ls" -> {
                val items = File(_currentDirectory.value).listFiles()?.sortedBy { it.name } ?: emptyList()
                if (items.isEmpty()) {
                    output.add(TerminalLine("(empty or storage permission required)"))
                } else {
                    items.take(30).forEach { f ->
                        val prefix = if (f.isDirectory) "[DIR] " else "      "
                        output.add(TerminalLine("$prefix${f.name}"))
                    }
                    if (items.size > 30) output.add(TerminalLine("... +${items.size - 30} more"))
                }
            }
            "whoami" -> output.add(TerminalLine("deskdroid-user (Launcher=${_telemetry.value.isDefaultLauncher})"))
            "uname" -> output.add(TerminalLine("${_telemetry.value.deviceModel} | ${_telemetry.value.androidVersion}"))
            "battery" -> output.add(TerminalLine("${_telemetry.value.batteryPercent}% (${if (_telemetry.value.isCharging) "Charging" else "Discharging"})"))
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
            "ip" -> output.add(TerminalLine("${_telemetry.value.networkLabel} | IP: ${_telemetry.value.ipAddress}"))
            "apps" -> {
                _installedApps.value.take(25).forEach { app ->
                    output.add(TerminalLine("${app.label} -> ${app.packageName}"))
                }
                output.add(TerminalLine("Total installed launchable apps: ${_installedApps.value.size}"))
            }
            "launch" -> {
                val match = _installedApps.value.firstOrNull {
                    it.label.contains(arg, ignoreCase = true) || it.packageName.contains(arg, ignoreCase = true)
                }
                if (match != null) {
                    val launched = launchExternalApp(match.packageName)
                    output.add(TerminalLine(if (launched) "Launching ${match.label}..." else "Failed to launch ${match.label}"))
                } else {
                    output.add(TerminalLine("App '$arg' not found.", isError = true))
                }
            }
            "open" -> {
                when (arg.lowercase()) {
                    "browser" -> openAppWindow(DesktopAppType.BROWSER)
                    "files", "explorer" -> openAppWindow(DesktopAppType.FILE_EXPLORER)
                    "notes", "notepad" -> openAppWindow(DesktopAppType.NOTEPAD)
                    "perms", "permissions" -> openAppWindow(DesktopAppType.PERMISSIONS_HUB)
                    "settings" -> openAppWindow(DesktopAppType.SETTINGS)
                    "monitor" -> openAppWindow(DesktopAppType.SYSTEM_MONITOR)
                    else -> output.add(TerminalLine("Unknown window '$arg'", isError = true))
                }
                output.add(TerminalLine("Opened $arg window."))
            }
            "shutdown" -> {
                openShutdownPrompt()
                output.add(TerminalLine("Initiating shutdown sequence..."))
            }
            else -> output.add(TerminalLine("Command not found: $verb (type 'help')", isError = true))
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
