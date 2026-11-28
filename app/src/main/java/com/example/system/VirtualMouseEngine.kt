package com.example.system

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.model.MouseCursorShape
import com.example.model.RightClickTarget
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class VirtualMouseController {
    var cursorPosition by mutableStateOf(Offset(260f, 260f))
        private set

    var isCursorVisible by mutableStateOf(true)
        private set

    var isDragActive by mutableStateOf(false)
        private set

    var isLeftButtonHeld by mutableStateOf(false)
        private set

    var isRightButtonHeld by mutableStateOf(false)

    var isAutoScrollMode by mutableStateOf(false)
        private set

    var autoScrollAnchor by mutableStateOf(Offset.Zero)
        private set

    var isWheelVolumeMode by mutableStateOf(false)
        private set

    var cursorShape by mutableStateOf(MouseCursorShape.ARROW)
        private set

    var lastClickTimestamp by mutableLongStateOf(0L)
        private set

    var lastClickPosition by mutableStateOf(Offset.Zero)
        private set

    var screenBounds by mutableStateOf(Rect(0f, 0f, 1080f, 1920f))
        private set

    var trackpadBounds by mutableStateOf(Rect.Zero)
        private set

    var taskbarVolumeBounds by mutableStateOf(Rect.Zero)
        private set

    var controlCenterVolumeBounds by mutableStateOf(Rect.Zero)
        private set

    @Volatile
    var isDispatchingSyntheticEvent: Boolean = false
        private set

    private val shortcutRegions = mutableMapOf<String, Pair<Rect, RightClickTarget.DesktopShortcutItem>>()
    private val windowRegions = mutableMapOf<String, Triple<Int, Rect, RightClickTarget.WindowFrame>>()
    private val resizeRegions = mutableMapOf<String, Rect>()
    private val textInputRegions = mutableMapOf<String, Rect>()

    private var dragDownTime: Long = 0L
    private var leftHoldDownTime: Long = 0L
    private var wheelTouchDownTime: Long = 0L
    private var wheelTouchCurrentY: Float = 0f
    private var isWheelTouchDragging: Boolean = false
    private var lastHoverDispatchMs: Long = 0L

    fun updateScreenSize(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            screenBounds = Rect(0f, 0f, widthPx, heightPx)
            cursorPosition = Offset(
                x = cursorPosition.x.coerceIn(4f, widthPx - 8f),
                y = cursorPosition.y.coerceIn(4f, heightPx - 8f)
            )
            refreshCursorShape()
        }
    }

    fun updateTrackpadBounds(rect: Rect) {
        trackpadBounds = rect
    }

    fun updateTaskbarVolumeBounds(rect: Rect) {
        taskbarVolumeBounds = rect
    }

    fun updateControlCenterVolumeBounds(rect: Rect) {
        controlCenterVolumeBounds = rect
    }

    fun registerShortcutRegion(rect: Rect, item: RightClickTarget.DesktopShortcutItem) {
        shortcutRegions[item.id] = rect to item
    }

    fun clearShortcutRegions() {
        shortcutRegions.clear()
    }

    fun registerWindowRegion(zIndex: Int, rect: Rect, target: RightClickTarget.WindowFrame) {
        windowRegions[target.windowId] = Triple(zIndex, rect, target)
    }

    fun unregisterWindowRegion(windowId: String) {
        windowRegions.remove(windowId)
        resizeRegions.remove(windowId)
    }

    fun registerResizeRegion(windowId: String, rect: Rect) {
        resizeRegions[windowId] = rect
    }

    fun registerTextInputRegion(id: String, rect: Rect) {
        textInputRegions[id] = rect
    }

    fun unregisterTextInputRegion(id: String) {
        textInputRegions.remove(id)
    }

    fun isCursorOverVolumeZone(): Boolean {
        return taskbarVolumeBounds.contains(cursorPosition) ||
            controlCenterVolumeBounds.contains(cursorPosition)
    }

    fun toggleWheelVolumeMode() {
        isWheelVolumeMode = !isWheelVolumeMode
    }

    fun setWheelVolumeModeEnabled(enabled: Boolean) {
        isWheelVolumeMode = enabled
    }

    fun updateCursorVisibility(visible: Boolean) {
        isCursorVisible = visible
    }

    fun resolveRightClickTarget(): RightClickTarget {
        val pos = cursorPosition
        val topWindow = windowRegions.values
            .filter { (_, rect, _) -> rect.contains(pos) }
            .maxByOrNull { it.first }
        if (topWindow != null) {
            return topWindow.third
        }
        val shortcut = shortcutRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (shortcut != null) {
            return shortcut.second
        }
        return RightClickTarget.DesktopWallpaper
    }

    private fun refreshCursorShape() {
        val pos = cursorPosition
        val nextShape = when {
            isAutoScrollMode -> MouseCursorShape.AUTOSCROLL
            isDragActive || isLeftButtonHeld -> MouseCursorShape.GRAB
            resizeRegions.values.any { it.contains(pos) } -> MouseCursorShape.RESIZE
            textInputRegions.values.any { it.contains(pos) } -> MouseCursorShape.IBEAM
            shortcutRegions.values.any { it.first.contains(pos) } ||
                isCursorOverVolumeZone() -> MouseCursorShape.HAND
            else -> MouseCursorShape.ARROW
        }
        if (cursorShape != nextShape) {
            cursorShape = nextShape
        }
    }

    fun moveByAccelerated(rawDelta: Offset, sensitivity: Float, targetView: View?) {
        val speed = kotlin.math.hypot(rawDelta.x.toDouble(), rawDelta.y.toDouble()).toFloat()
        val accel = when {
            speed <= 2.2f -> 0.88f
            speed <= 8.5f -> 0.88f + ((speed - 2.2f) / 6.3f) * 0.82f
            else -> (1.70f + ((speed - 8.5f) / 12f)).coerceAtMost(2.85f)
        }
        moveBy(rawDelta, sensitivity * accel, targetView)
    }

    fun moveBy(delta: Offset, sensitivity: Float, targetView: View?) {
        isCursorVisible = true
        val newX = (cursorPosition.x + delta.x * sensitivity)
            .coerceIn(4f, (screenBounds.width - 8f).coerceAtLeast(10f))
        val newY = (cursorPosition.y + delta.y * sensitivity)
            .coerceIn(4f, (screenBounds.height - 8f).coerceAtLeast(10f))
        cursorPosition = Offset(newX, newY)

        if (isAutoScrollMode && targetView != null) {
            val panDy = (newY - autoScrollAnchor.y) * 0.18f
            if (abs(panDy) >= 1.5f) {
                performWheelScrollStep(targetView, panDy)
            }
            refreshCursorShape()
            return
        }

        if (isLeftButtonHeld && targetView != null) {
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = cursorPosition,
                downTime = leftHoldDownTime
            )
        } else if (isDragActive && targetView != null) {
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = cursorPosition,
                downTime = dragDownTime
            )
        } else if (targetView != null) {
            // Dispatch lightweight hover only when cursor sits over an active Browser window (prevents Compose frame lag)
            val now = SystemClock.uptimeMillis()
            if (now - lastHoverDispatchMs >= 48L) {
                lastHoverDispatchMs = now
                val overBrowser = windowRegions.values.any { (_, rect, target) ->
                    target.appType == com.example.model.DesktopAppType.BROWSER && rect.contains(cursorPosition)
                }
                if (overBrowser) {
                    val webView = findDeepestViewByClass(
                        targetView.rootView ?: targetView,
                        cursorPosition,
                        WebView::class.java
                    )
                    if (webView != null) {
                        dispatchSyntheticHover(webView, cursorPosition)
                    }
                }
            }
        }
        refreshCursorShape()
    }

    fun toggleAutoScrollMiddleClick(targetView: View?) {
        if (isAutoScrollMode) {
            isAutoScrollMode = false
            endWheelScroll(targetView)
        } else {
            val pos = cursorPosition
            if (trackpadBounds.contains(pos)) return
            isAutoScrollMode = true
            autoScrollAnchor = pos
        }
        refreshCursorShape()
    }

    fun exitAutoScrollIfActive(targetView: View?) {
        if (isAutoScrollMode) {
            isAutoScrollMode = false
            endWheelScroll(targetView)
            refreshCursorShape()
        }
    }

    fun beginLeftPress(targetView: View?) {
        if (targetView == null) return
        if (isAutoScrollMode) {
            exitAutoScrollIfActive(targetView)
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return
        if (isDragActive) {
            toggleDragLock(targetView)
            return
        }

        isLeftButtonHeld = true
        leftHoldDownTime = SystemClock.uptimeMillis()
        dispatchSyntheticTouch(targetView, MotionEvent.ACTION_DOWN, pos, leftHoldDownTime)
        refreshCursorShape()
    }

    fun endLeftPress(targetView: View?) {
        if (!isLeftButtonHeld) return
        isLeftButtonHeld = false
        if (targetView != null) {
            val pos = cursorPosition
            lastClickPosition = pos
            lastClickTimestamp = System.currentTimeMillis()
            dispatchSyntheticTouch(targetView, MotionEvent.ACTION_UP, pos, leftHoldDownTime)
        }
        refreshCursorShape()
    }

    fun performLeftClick(targetView: View?) {
        if (targetView == null) return
        if (isAutoScrollMode) {
            exitAutoScrollIfActive(targetView)
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return

        lastClickPosition = pos
        lastClickTimestamp = System.currentTimeMillis()

        val downTime = SystemClock.uptimeMillis()
        dispatchSyntheticTouch(targetView, MotionEvent.ACTION_DOWN, pos, downTime)
        dispatchSyntheticTouch(targetView, MotionEvent.ACTION_UP, pos, downTime)
    }

    fun performDoubleClick(targetView: View?) {
        if (targetView == null) return
        performLeftClick(targetView)
        performLeftClick(targetView)
    }

    fun performWheelScrollStep(targetView: View?, dragAmountPx: Float): Boolean {
        if (targetView == null || dragAmountPx == 0f) return false
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return false

        // 1. Check if a WebView sits directly beneath the virtual cursor
        val webViewUnderCursor = findDeepestViewByClass(
            targetView.rootView ?: targetView,
            pos,
            WebView::class.java
        )
        if (webViewUnderCursor != null) {
            val beforeY = webViewUnderCursor.scrollY
            val vScroll = (-dragAmountPx / 14f).coerceIn(-6f, 6f)
            val sent = dispatchMouseWheelScrollToView(webViewUnderCursor, pos, vScroll)
            val dyPx = (dragAmountPx * 2.6f).roundToInt()
            if (dyPx != 0 && webViewUnderCursor.scrollY == beforeY) {
                val dir = if (dyPx > 0) 1 else -1
                if (webViewUnderCursor.canScrollVertically(dir)) {
                    webViewUnderCursor.scrollBy(0, dyPx)
                    return true
                }
            }
            if (sent || webViewUnderCursor.scrollY != beforeY) return true
        }

        // 2. Dispatch mouse hover + mouse ACTION_SCROLL into Compose / root view
        dispatchSyntheticHover(targetView, pos)
        val vScroll = (-dragAmountPx / 15f).coerceIn(-6f, 6f)
        if (dispatchMouseWheelScrollToView(targetView, pos, vScroll)) {
            return true
        }

        // 3. Smooth multi-frame touch drag fallback across touchSlop for touch-only views
        val minY = 16f
        val maxY = (screenBounds.height - 20f).coerceAtLeast(36f)
        if (!isWheelTouchDragging) {
            isWheelTouchDragging = true
            wheelTouchDownTime = SystemClock.uptimeMillis()
            wheelTouchCurrentY = pos.y.coerceIn(minY, maxY)
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_DOWN,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime
            )
            // Immediately nudge past touchSlop on first step so scroll starts right away
            val slopNudge = if (dragAmountPx > 0f) -26f else 26f
            wheelTouchCurrentY = (wheelTouchCurrentY + slopNudge).coerceIn(minY, maxY)
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime
            )
        }

        val nextY = wheelTouchCurrentY - (dragAmountPx * 2.4f)
        if (nextY < minY || nextY > maxY) {
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_UP,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime
            )
            wheelTouchDownTime = SystemClock.uptimeMillis()
            wheelTouchCurrentY = pos.y.coerceIn(minY, maxY)
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_DOWN,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime
            )
        } else {
            wheelTouchCurrentY = nextY
            dispatchSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime
            )
        }
        return true
    }

    fun endWheelScroll(targetView: View?) {
        if (isWheelTouchDragging) {
            isWheelTouchDragging = false
            if (targetView != null) {
                dispatchSyntheticTouch(
                    targetView = targetView,
                    action = MotionEvent.ACTION_UP,
                    windowPos = Offset(cursorPosition.x, wheelTouchCurrentY),
                    downTime = wheelTouchDownTime
                )
            }
        }
    }

    fun performScroll(targetView: View?, verticalDeltaPx: Float) {
        performWheelScrollStep(targetView, -verticalDeltaPx)
        endWheelScroll(targetView)
    }

    private fun <T : View> findDeepestViewByClass(root: View, windowPos: Offset, targetClass: Class<T>): T? {
        if (root.visibility != View.VISIBLE) return null
        val loc = IntArray(2)
        root.getLocationInWindow(loc)
        val left = loc[0].toFloat()
        val top = loc[1].toFloat()
        val right = left + root.width
        val bottom = top + root.height
        if (windowPos.x < left || windowPos.x > right || windowPos.y < top || windowPos.y > bottom) {
            return null
        }
        if (root is ViewGroup) {
            for (i in root.childCount - 1 downTo 0) {
                val child = root.getChildAt(i) ?: continue
                val found = findDeepestViewByClass(child, windowPos, targetClass)
                if (found != null) return found
            }
        }
        return if (targetClass.isInstance(root)) targetClass.cast(root) else null
    }

    private fun dispatchMouseWheelScrollToView(targetView: View, windowPos: Offset, vScrollValue: Float): Boolean {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = (windowPos.x - loc[0]).coerceIn(0f, targetView.width.toFloat().coerceAtLeast(1f))
        val localY = (windowPos.y - loc[1]).coerceIn(0f, targetView.height.toFloat().coerceAtLeast(1f))

        val now = SystemClock.uptimeMillis()
        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
                setAxisValue(MotionEvent.AXIS_VSCROLL, vScrollValue)
            }
        )
        val event = runCatching {
            MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_SCROLL,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_MOUSE,
                0
            )
        }.getOrNull() ?: return false

        isDispatchingSyntheticEvent = true
        return try {
            targetView.dispatchGenericMotionEvent(event)
        } finally {
            isDispatchingSyntheticEvent = false
            event.recycle()
        }
    }

    private fun dispatchSyntheticHover(targetView: View, windowPos: Offset) {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = (windowPos.x - loc[0]).coerceAtLeast(0f)
        val localY = (windowPos.y - loc[1]).coerceAtLeast(0f)
        val now = SystemClock.uptimeMillis()
        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
            }
        )
        val hoverEvent = runCatching {
            MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_HOVER_MOVE,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_MOUSE,
                0
            )
        }.getOrNull() ?: return

        isDispatchingSyntheticEvent = true
        try {
            targetView.dispatchGenericMotionEvent(hoverEvent)
        } finally {
            isDispatchingSyntheticEvent = false
            hoverEvent.recycle()
        }
    }

    fun toggleDragLock(targetView: View?) {
        if (targetView == null) {
            isDragActive = false
            refreshCursorShape()
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos) && !isDragActive) return

        if (!isDragActive) {
            isDragActive = true
            dragDownTime = SystemClock.uptimeMillis()
            dispatchSyntheticTouch(targetView, MotionEvent.ACTION_DOWN, pos, dragDownTime)
        } else {
            isDragActive = false
            dispatchSyntheticTouch(targetView, MotionEvent.ACTION_UP, cursorPosition, dragDownTime)
        }
        refreshCursorShape()
    }

    fun cancelDragIfNeeded(targetView: View?) {
        if (isLeftButtonHeld && targetView != null) {
            dispatchSyntheticTouch(targetView, MotionEvent.ACTION_CANCEL, cursorPosition, leftHoldDownTime)
        }
        isLeftButtonHeld = false
        if (isDragActive && targetView != null) {
            dispatchSyntheticTouch(targetView, MotionEvent.ACTION_CANCEL, cursorPosition, dragDownTime)
        }
        isDragActive = false
        refreshCursorShape()
    }

    private fun dispatchSyntheticTouch(
        targetView: View,
        action: Int,
        windowPos: Offset,
        downTime: Long
    ) {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = windowPos.x - loc[0]
        val localY = windowPos.y - loc[1]

        val eventTime = SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(
            downTime,
            eventTime,
            action,
            localX,
            localY,
            0
        )
        isDispatchingSyntheticEvent = true
        try {
            targetView.dispatchTouchEvent(event)
        } finally {
            isDispatchingSyntheticEvent = false
            event.recycle()
        }
    }
}
