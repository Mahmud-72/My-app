package com.example.model

import android.graphics.drawable.Drawable

enum class DesktopAppType(val defaultTitle: String) {
    FILE_EXPLORER("This PC — File Explorer"),
    BROWSER("DeskBrowser"),
    APP_DRAWER("All Programs"),
    NOTEPAD("Notepad Editor"),
    SYSTEM_MONITOR("System Monitor"),
    PERMISSIONS_HUB("Permissions & Kiosk"),
    MEDIA_VIEWER("Media Viewer"),
    CALCULATOR("Calculator"),
    TERMINAL("Command Console"),
    SETTINGS("Desktop Settings")
}

data class DesktopWindow(
    val id: String,
    val appType: DesktopAppType,
    val title: String = appType.defaultTitle,
    val xDp: Float = 24f,
    val yDp: Float = 24f,
    val widthDp: Float = 360f,
    val heightDp: Float = 420f,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zIndex: Int = 1,
    val payload: String? = null
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val icon: Drawable? = null
)

enum class FileMimeCategory {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    TEXT,
    APK,
    ARCHIVE,
    OTHER
}

data class FileItemNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String,
    val category: FileMimeCategory,
    val childCount: Int = 0
)

enum class PermissionActionType {
    RUNTIME_PERMISSION,
    ALL_FILES_ACCESS,
    WRITE_SETTINGS,
    DEFAULT_LAUNCHER,
    SCREEN_PINNING_LOCK,
    DEVICE_OWNER_GUIDE
}

data class PermissionStatusItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isGranted: Boolean,
    val isCritical: Boolean,
    val actionType: PermissionActionType,
    val manifestPermissions: List<String> = emptyList()
)

data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val networkLabel: String = "Offline",
    val isWifiConnected: Boolean = false,
    val ipAddress: String = "0.0.0.0",
    val androidVersion: String = "",
    val deviceModel: String = "",
    val isDefaultLauncher: Boolean = false,
    val isInLockTaskMode: Boolean = false,
    val isDeviceOwner: Boolean = false
)

enum class TrackpadSide(val label: String) {
    RIGHT("Right Side"),
    LEFT("Left Side")
}

enum class OrientationPreference(val label: String) {
    AUTO("Auto (Rotate)"),
    LANDSCAPE("Landscape PC"),
    PORTRAIT("Portrait Mobile")
}

data class BrowserBookmark(
    val title: String,
    val url: String
)

data class DesktopPreferencesState(
    val pinnedPackages: Set<String> = emptySet(),
    val bookmarks: List<BrowserBookmark> = listOf(
        BrowserBookmark("Google", "https://www.google.com"),
        BrowserBookmark("YouTube", "https://www.youtube.com"),
        BrowserBookmark("Wikipedia", "https://en.wikipedia.org"),
        BrowserBookmark("GitHub", "https://github.com")
    ),
    val notepadText: String = "# DeskDroid OS Notes\nWelcome to your Android PC workspace.\nWrite notes or open text files from File Explorer.",
    val notepadPath: String = "",
    val trackpadSide: TrackpadSide = TrackpadSide.RIGHT,
    val trackpadSensitivity: Float = 1.65f,
    val orientationPreference: OrientationPreference = OrientationPreference.AUTO,
    val wallpaperVariant: Int = 0,
    val strictLockOnStart: Boolean = true,
    val shutdownPin: String = ""
)

data class TerminalLine(
    val text: String,
    val isCommand: Boolean = false,
    val isError: Boolean = false
)
