package com.example.system

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.roundToInt

@Stable
class VirtualMouseController {
    var cursorPosition by mutableStateOf(Offset(260f, 260f))
        private set

    var isCursorVisible by mutableStateOf(true)
        private set

    var isDragActive by mutableStateOf(false)
        private set

    var lastClickTimestamp by mutableLongStateOf(0L)
        private set

    var lastClickPosition by mutableStateOf(Offset.Zero)
        private set

    var screenBounds by mutableStateOf(Rect(0f, 0f, 1080f, 1920f))
        private set

    var trackpadBounds by mutableStateOf(Rect.Zero)
        private set

    @Volatile
    var isDispatchingSyntheticEvent: Boolean = false
        private set

    private var dragDownTime: Long = 0L

    fun updateScreenSize(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            screenBounds = Rect(0f, 0f, widthPx, heightPx)
            cursorPosition = Offset(
                x = cursorPosition.x.coerceIn(4f, widthPx - 8f),
                y = cursorPosition.y.coerceIn(4f, heightPx - 8f)
            )
        }
    }

    fun updateTrackpadBounds(rect: Rect) {
        trackpadBounds = rect
    }

    fun updateCursorVisibility(visible: Boolean) {
        isCursorVisible = visible
    }

    fun moveBy(delta: Offset, sensitivity: Float, targetView: View?) {
        isCursorVisible = true
        val newX = (cursorPosition.x + delta.x * sensitivity)
            .coerceIn(4f, (screenBounds.width - 8f).coerceAtLeast(10f))
        val newY = (cursorPosition.y + delta.y * sensitivity)
            .coerceIn(4f, (screenBounds.height - 8f).coerceAtLeast(10f))
        cursorPosition = Offset(newX, newY)

        if (isDragActive && targetView != null) {
            dispatchSyntheticMotion(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                pos = cursorPosition,
                downTime = dragDownTime
            )
        }
    }

    fun performLeftClick(targetView: View?) {
        if (targetView == null) return
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return

        lastClickPosition = pos
        lastClickTimestamp = System.currentTimeMillis()

        val now = SystemClock.uptimeMillis()
        dispatchSyntheticMotion(targetView, MotionEvent.ACTION_DOWN, pos, now)
        dispatchSyntheticMotion(targetView, MotionEvent.ACTION_UP, pos, now)
    }

    fun performScroll(targetView: View?, verticalDeltaPx: Float) {
        if (targetView == null) return
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return
        val now = SystemClock.uptimeMillis()
        dispatchSyntheticMotion(targetView, MotionEvent.ACTION_DOWN, pos, now)
        dispatchSyntheticMotion(
            targetView,
            MotionEvent.ACTION_MOVE,
            Offset(pos.x, (pos.y + verticalDeltaPx).coerceIn(4f, screenBounds.height - 8f)),
            now
        )
        dispatchSyntheticMotion(
            targetView,
            MotionEvent.ACTION_UP,
            Offset(pos.x, (pos.y + verticalDeltaPx).coerceIn(4f, screenBounds.height - 8f)),
            now
        )
    }

    fun toggleDragLock(targetView: View?) {
        if (targetView == null) {
            isDragActive = false
            return
        }
        val pos = cursorPosition
        if (!isDragActive) {
            if (trackpadBounds.contains(pos)) return
            isDragActive = true
            dragDownTime = SystemClock.uptimeMillis()
            dispatchSyntheticMotion(targetView, MotionEvent.ACTION_DOWN, pos, dragDownTime)
        } else {
            isDragActive = false
            dispatchSyntheticMotion(targetView, MotionEvent.ACTION_UP, pos, dragDownTime)
        }
    }

    fun cancelDragIfNeeded(targetView: View?) {
        if (isDragActive && targetView != null) {
            isDragActive = false
            dispatchSyntheticMotion(targetView, MotionEvent.ACTION_UP, cursorPosition, dragDownTime)
        } else {
            isDragActive = false
        }
    }

    private fun dispatchSyntheticMotion(
        targetView: View,
        action: Int,
        pos: Offset,
        downTime: Long
    ) {
        val eventTime = SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(
            downTime,
            eventTime,
            action,
            pos.x.roundToInt().toFloat(),
            pos.y.roundToInt().toFloat(),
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
