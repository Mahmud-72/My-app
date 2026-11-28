package com.example.model

import android.graphics.drawable.Drawable

enum class DesktopAppType(val defaultTitle: String) {
    FILE_EXPLORER("File Explorer"),
    RECYCLE_BIN("Recycle Bin"),
    BROWSER("Microsoft Edge"),
    APP_DRAWER("All apps"),
    TASK_MANAGER("Task Manager"),
    PAINT("Paint"),
    NOTEPAD("Notepad"),
    SYSTEM_MONITOR("System Info"),
    PERMISSIONS_HUB("Windows Security"),
    MEDIA_VIEWER("Media Player"),
    GALLERY("Photos & Media"),
    CAMERA("Camera"),
    CALCULATOR("Calculator"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    CLIPBOARD("Clipboard"),
    TERMINAL("Windows Terminal"),
    SETTINGS("Settings")
}

sealed class AppLaunchResolution {
    data class BuiltInWindow(val appType: DesktopAppType) : AppLaunchResolution()
    data class InOsWebApp(val title: String, val url: String) : AppLaunchResolution()
    data class ExternalNativeApp(val packageName: String) : AppLaunchResolution()
}

enum class MouseCursorShape {
    ARROW,
    HAND,
    IBEAM,
    RESIZE,
    GRAB,
    AUTOSCROLL
}

sealed class RightClickTarget {
    data object DesktopWallpaper : RightClickTarget()
    data class DesktopShortcutItem(
        val id: String,
        val label: String,
        val appType: DesktopAppType? = null,
        val packageName: String? = null
    ) : RightClickTarget()
    data class WindowFrame(
        val windowId: String,
        val appType: DesktopAppType,
        val title: String
    ) : RightClickTarget()
}

data class ClipboardEntry(
    val id: String,
    val text: String,
    val timestamp: Long,
    val isPinned: Boolean = false
)

data class ClockAlarmItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true
)

data class CalendarEventItem(
    val id: String,
    val dateKey: String,
    val title: String,
    val timeLabel: String
)

data class GalleryMediaItem(
    val path: String,
    val name: String,
    val category: FileMimeCategory,
    val sizeBytes: Long,
    val lastModified: Long
)

enum class WindowSnapMode {
    FLOATING,
    MAXIMIZED,
    SNAP_LEFT,
    SNAP_RIGHT
}

enum class DesktopSessionPhase {
    BOOTING,
    OOBE_SETUP,
    SIGN_IN,
    DESKTOP
}

enum class ShutdownExitMode {
    SWITCH_HOME_SETTINGS,
    QUICK_EXIT_TO_STOCK_HOME,
    DIRECT_EXIT
}

enum class DesktopIconSize(val label: String, val iconDp: Int, val cellDp: Int) {
    SMALL("Small icons", 34, 72),
    MEDIUM("Medium icons", 42, 84),
    LARGE("Large icons", 52, 98)
}

enum class DesktopSortMode(val label: String) {
    NAME("Name"),
    TYPE("Item type")
}

data class DesktopWindow(
    val id: String,
    val appType: DesktopAppType,
    val title: String = appType.defaultTitle,
    val xDp: Float = 24f,
    val yDp: Float = 24f,
    val widthDp: Float = 520f,
    val heightDp: Float = 380f,
    val isMinimized: Boolean = false,
    val snapMode: WindowSnapMode = WindowSnapMode.FLOATING,
    val zIndex: Int = 1,
    val payload: String? = null
) {
    val isMaximized: Boolean get() = snapMode == WindowSnapMode.MAXIMIZED
}

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val isDesktopMode: Boolean = true
)

data class WebAppShortcut(
    val id: String,
    val name: String,
    val url: String,
    val category: String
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

data class RecycleBinEntry(
    val id: String,
    val name: String,
    val originalPath: String,
    val binPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val deletedAt: Long
)

data class TelemetrySample(
    val cpuPercent: Float,
    val ramPercent: Float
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
    val cpuPercent: Float = 18f,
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
    LANDSCAPE("Landscape PC"),
    PORTRAIT("Portrait"),
    AUTO("Auto Rotate")
}

data class BrowserBookmark(
    val title: String,
    val url: String
)

data class RecentActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val appType: DesktopAppType,
    val payload: String? = null
)

data class DesktopPreferencesState(
    val pinnedPackages: Set<String> = emptySet(),
    val bookmarks: List<BrowserBookmark> = listOf(
        BrowserBookmark("Google", "https://www.google.com"),
        BrowserBookmark("YouTube", "https://www.youtube.com"),
        BrowserBookmark("WhatsApp Web", "https://web.whatsapp.com"),
        BrowserBookmark("Facebook", "https://www.facebook.com"),
        BrowserBookmark("Wikipedia", "https://en.wikipedia.org"),
        BrowserBookmark("GitHub", "https://github.com")
    ),
    val notepadText: String = "# DeskDroid OS Notes\nWelcome to your Windows 11 Pro workspace on Android.\nWrite notes or open any text file from File Explorer.",
    val notepadPath: String = "",
    val trackpadSide: TrackpadSide = TrackpadSide.RIGHT,
    val trackpadSensitivity: Float = 1.75f,
    val floatingMouseScale: Float = 1.0f,
    val floatingMouseXFraction: Float = 0.96f,
    val floatingMouseYFraction: Float = 0.92f,
    val isFloatingMouseLocked: Boolean = false,
    val isFloatingMouseVisible: Boolean = true,
    val orientationPreference: OrientationPreference = OrientationPreference.LANDSCAPE,
    val wallpaperVariant: Int = 0,
    val strictLockOnStart: Boolean = true,
    val insideOnlyMode: Boolean = false,
    val requireMandatoryLockGate: Boolean = true,
    val nightLightEnabled: Boolean = false,
    val iconSize: DesktopIconSize = DesktopIconSize.MEDIUM,
    val pcUserName: String = "Admin PC",
    val shutdownPin: String = "",
    val clipboardEntries: List<ClipboardEntry> = emptyList(),
    val clockAlarms: List<ClockAlarmItem> = emptyList(),
    val calendarEvents: List<CalendarEventItem> = emptyList()
)

data class TerminalLine(
    val text: String,
    val isCommand: Boolean = false,
    val isError: Boolean = false
)
