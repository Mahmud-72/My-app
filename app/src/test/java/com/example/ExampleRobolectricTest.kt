package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppLaunchResolution
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopSessionPhase
import com.example.model.MouseCursorShape
import com.example.model.RightClickTarget
import com.example.system.InOsAppRouter
import com.example.system.SystemLockController
import com.example.system.VirtualMouseController
import com.example.viewmodel.DeskDroidViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DeskDroid OS", appName)
    }

    @Test
    fun `in-os app router maps browsers, web apps, built-in suites inside and native-only outside`() {
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.BROWSER),
            InOsAppRouter.resolve("com.android.chrome", "Chrome")
        )
        assertEquals(
            AppLaunchResolution.InOsWebApp("YouTube", "https://www.youtube.com"),
            InOsAppRouter.resolve("com.google.android.youtube", "YouTube")
        )
        assertEquals(
            AppLaunchResolution.InOsWebApp("WhatsApp Web", "https://web.whatsapp.com"),
            InOsAppRouter.resolve("com.whatsapp", "WhatsApp")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.GALLERY),
            InOsAppRouter.resolve("com.google.android.apps.photos", "Photos")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.CLOCK),
            InOsAppRouter.resolve("com.android.deskclock", "Clock")
        )
        assertEquals(
            AppLaunchResolution.BuiltInWindow(DesktopAppType.CALENDAR),
            InOsAppRouter.resolve("com.google.android.calendar", "Calendar")
        )
        assertEquals(
            AppLaunchResolution.ExternalNativeApp("com.android.dialer"),
            InOsAppRouter.resolve("com.android.dialer", "Phone")
        )
        assertEquals(
            AppLaunchResolution.ExternalNativeApp("com.bKash.customerapp"),
            InOsAppRouter.resolve("com.bKash.customerapp", "bKash")
        )
    }

    @Test
    fun `launcher settings fallback chain includes home and default apps`() {
        val actions = SystemLockController.buildLauncherSettingsFallbackIntents().map { it.action }
        assertEquals(
            listOf(
                Settings.ACTION_HOME_SETTINGS,
                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                Settings.ACTION_SETTINGS
            ),
            actions
        )
    }

    @Test
    fun `inside only mode defaults to false so mandatory external apps open directly`() {
        val defaults = DesktopPreferencesState()
        assertFalse(defaults.insideOnlyMode)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        assertFalse(vm.preferences.value.insideOnlyMode)

        // Chrome launches inside built-in Edge Browser window without leaving DeskDroid OS
        assertTrue(vm.launchInstalledOrInsideApp("com.android.chrome"))
        assertTrue(vm.windows.value.any { it.appType == DesktopAppType.BROWSER })

        vm.markExternalLaunchInFlight(1500L)
        assertTrue(vm.shouldSuppressAutoLock())
    }

    @Test
    fun `virtual mouse supports volume wheel toggle, volume zone detection, and wheel scroll steps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)
        mouse.updateTrackpadBounds(Rect(800f, 1400f, 1060f, 1880f))
        mouse.updateTaskbarVolumeBounds(Rect(700f, 1840f, 920f, 1920f))

        assertFalse(mouse.isWheelVolumeMode)
        mouse.toggleWheelVolumeMode()
        assertTrue(mouse.isWheelVolumeMode)
        mouse.setWheelVolumeModeEnabled(false)
        assertFalse(mouse.isWheelVolumeMode)

        mouse.moveBy(Offset(760f - mouse.cursorPosition.x, 1880f - mouse.cursorPosition.y), 1f, null)
        assertTrue(mouse.isCursorOverVolumeZone())
        assertEquals(MouseCursorShape.HAND, mouse.cursorShape)

        // Move cursor over main workspace and scroll smoothly via wheel steps
        mouse.moveBy(Offset(300f - mouse.cursorPosition.x, 400f - mouse.cursorPosition.y), 1f, null)
        assertFalse(mouse.isCursorOverVolumeZone())
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)
        assertTrue(mouse.performWheelScrollStep(dummyView, 24f))
        assertTrue(mouse.performWheelScrollStep(dummyView, -18f))
        mouse.endWheelScroll(dummyView)
    }

    @Test
    fun `virtual mouse resolves right-click targets, cursor shapes, and left press drag cycle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        val shortcut = RightClickTarget.DesktopShortcutItem("browser", "Microsoft Edge", DesktopAppType.BROWSER)
        mouse.registerShortcutRegion(Rect(40f, 40f, 140f, 140f), shortcut)

        val winTarget = RightClickTarget.WindowFrame("w1", DesktopAppType.NOTEPAD, "Notepad")
        mouse.registerWindowRegion(20, Rect(200f, 150f, 700f, 550f), winTarget)
        mouse.registerResizeRegion("w1", Rect(660f, 510f, 700f, 550f))
        mouse.registerTextInputRegion("note_input", Rect(220f, 220f, 600f, 480f))

        // Over shortcut -> HAND & DesktopShortcutItem target
        mouse.moveBy(Offset(80f - mouse.cursorPosition.x, 80f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.HAND, mouse.cursorShape)
        assertEquals(shortcut, mouse.resolveRightClickTarget())

        // Over text input inside window -> IBEAM & WindowFrame target
        mouse.moveBy(Offset(320f - mouse.cursorPosition.x, 300f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.IBEAM, mouse.cursorShape)
        assertEquals(winTarget, mouse.resolveRightClickTarget())

        // Over resize corner -> RESIZE
        mouse.moveBy(Offset(680f - mouse.cursorPosition.x, 530f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.RESIZE, mouse.cursorShape)

        // Holding L button switches shape to GRAB until released
        mouse.beginLeftPress(dummyView)
        assertTrue(mouse.isLeftButtonHeld)
        assertEquals(MouseCursorShape.GRAB, mouse.cursorShape)
        mouse.endLeftPress(dummyView)
        assertFalse(mouse.isLeftButtonHeld)

        // Empty wallpaper -> DesktopWallpaper target & ARROW
        mouse.moveBy(Offset(950f - mouse.cursorPosition.x, 900f - mouse.cursorPosition.y), 1f, dummyView)
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)
        assertEquals(RightClickTarget.DesktopWallpaper, mouse.resolveRightClickTarget())
    }

    @Test
    fun `virtual mouse applies pointer acceleration and supports middle-click auto-scroll and double-click`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummyView = View(context).apply { layout(0, 0, 1080, 1920) }
        val mouse = VirtualMouseController()
        mouse.updateScreenSize(1080f, 1920f)

        val startX = mouse.cursorPosition.x
        // Micro precision movement (<=2.2px) uses 0.88x precision factor
        mouse.moveByAccelerated(Offset(2f, 0f), 1f, dummyView)
        val slowDelta = mouse.cursorPosition.x - startX
        assertTrue(slowDelta < 2f && slowDelta > 1.5f)

        // Fast swipe accelerates (>1.5x)
        val midX = mouse.cursorPosition.x
        mouse.moveByAccelerated(Offset(20f, 0f), 1f, dummyView)
        val fastDelta = mouse.cursorPosition.x - midX
        assertTrue(fastDelta > 35f)

        // Middle-click toggles AUTOSCROLL mode and cursor shape
        mouse.toggleAutoScrollMiddleClick(dummyView)
        assertTrue(mouse.isAutoScrollMode)
        assertEquals(MouseCursorShape.AUTOSCROLL, mouse.cursorShape)

        // Left-click exits auto-scroll cleanly
        mouse.performLeftClick(dummyView)
        assertFalse(mouse.isAutoScrollMode)
        assertEquals(MouseCursorShape.ARROW, mouse.cursorShape)

        // Double-click records timestamp cleanly
        mouse.performDoubleClick(dummyView)
        assertTrue(mouse.lastClickTimestamp > 0L)
    }

    private fun awaitCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(30, TimeUnit.MILLISECONDS)
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not met within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `viewmodel clipboard, clock alarms, and calendar events update cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        vm.recordClipboardText("DeskDroid OS Pro")
        awaitCondition { vm.preferences.value.clipboardEntries.any { it.text == "DeskDroid OS Pro" } }
        val clip = vm.preferences.value.clipboardEntries.first { it.text == "DeskDroid OS Pro" }

        vm.toggleClipboardPin(clip.id)
        awaitCondition { vm.preferences.value.clipboardEntries.firstOrNull { it.id == clip.id }?.isPinned == true }

        vm.addClockAlarm(7, 30, "Morning Standup")
        awaitCondition { vm.preferences.value.clockAlarms.any { it.label == "Morning Standup" && it.isEnabled } }

        vm.addCalendarEvent("2026-11-28", "Release APK", "04:00 PM")
        awaitCondition { vm.preferences.value.calendarEvents.any { it.title == "Release APK" } }
    }

    @Test
    fun `viewmodel volume controls adjust media volume and show HUD`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)

        vm.setVolumeFraction(0.5f, showHud = true)
        assertTrue(vm.isVolumeHudVisible.value)

        vm.adjustVolumeByStep(1)
        assertTrue(vm.isVolumeHudVisible.value)
        assertTrue(vm.volumeFraction.value in 0f..1f)

        shadowOf(Looper.getMainLooper()).idleFor(1800, TimeUnit.MILLISECONDS)
        assertFalse(vm.isVolumeHudVisible.value)
    }

    @Test
    fun `permission and settings fallback chains end with general Android settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val allFilesActions = SystemLockController.openAllFilesAccessIntents(context).map { it.action }
        assertTrue(allFilesActions.contains(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, allFilesActions.last())

        val writeSettingsActions = SystemLockController.openWriteSettingsIntents(context).map { it.action }
        assertTrue(writeSettingsActions.contains(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, writeSettingsActions.last())

        val defaultLauncherActions = SystemLockController.openDefaultLauncherIntents(context).map { it.action }
        assertTrue(defaultLauncherActions.contains(Settings.ACTION_HOME_SETTINGS))
        assertEquals(Settings.ACTION_SETTINGS, defaultLauncherActions.last())

        val appDetailsActions = SystemLockController.openAppDetailsIntents(context).map { it.action }
        assertEquals(
            listOf(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Settings.ACTION_SETTINGS),
            appDetailsActions
        )
    }

    @Test
    fun `shutdown resets cleanly on activity stop and boots fresh on reopen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.signInToDesktop()
        vm.openAppWindow(DesktopAppType.NOTEPAD)
        assertEquals(DesktopSessionPhase.DESKTOP, vm.sessionPhase.value)
        assertTrue(vm.windows.value.isNotEmpty())

        var exitCalled = false
        vm.beginShutdownSequence {
            exitCalled = true
            true
        }
        assertTrue(vm.isShuttingDown.value)
        assertTrue(vm.isShutdownInProgress.value)

        // Advance Robolectric main looper past the 420ms shutdown beat
        shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)
        assertTrue(exitCalled)

        // Simulate Activity stopping after launching Settings / exiting
        vm.onActivityStopped()
        assertFalse(vm.isShuttingDown.value)
        assertFalse(vm.isShutdownInProgress.value)

        // Simulate user opening DeskDroid OS again -> must clear windows and start fresh Boot
        vm.onActivityForegrounded()
        assertFalse(vm.isShuttingDown.value)
        assertTrue(vm.windows.value.isEmpty())
        assertEquals(DesktopSessionPhase.BOOTING, vm.sessionPhase.value)
    }

    @Test
    fun `shutdown watchdog recovers if exit fails so UI never hangs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DeskDroidViewModel(app)
        vm.signInToDesktop()

        vm.beginShutdownSequence { false }
        assertTrue(vm.isShuttingDown.value)

        // Advance past 420ms + 1200ms safety watchdog without calling onActivityStopped
        shadowOf(Looper.getMainLooper()).idleFor(2000, TimeUnit.MILLISECONDS)

        assertFalse(vm.isShuttingDown.value)
        assertFalse(vm.isShutdownInProgress.value)
    }
}
