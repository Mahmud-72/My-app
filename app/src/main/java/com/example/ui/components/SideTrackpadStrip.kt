package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TrackpadSide
import com.example.system.VirtualMouseController
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassTaskbar

/**
 * Compact empty side-edge touchpad zone that acts as a real laptop mouse trackpad.
 * Sliding moves the on-screen desktop cursor; tapping performs a Left Click at cursor;
 * dedicated mini buttons handle Drag-Lock, Scroll, and Quick Context Menu.
 */
@Composable
fun SideTrackpadStrip(
    mouseController: VirtualMouseController,
    side: TrackpadSide,
    sensitivity: Float,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRightClickAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rootView = LocalView.current

    if (!isExpanded) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .padding(vertical = 80.dp)
                .width(24.dp)
                .height(96.dp)
                .clip(
                    if (side == TrackpadSide.RIGHT) {
                        RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                    } else {
                        RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                    }
                )
                .background(GlassElevated)
                .border(1.dp, CyanAccent.copy(alpha = 0.5f))
                .clickable(onClick = onToggleExpanded)
                .testTag("trackpad_expand_tab")
        ) {
            Icon(
                imageVector = if (side == TrackpadSide.RIGHT) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                contentDescription = "Show Mouse Pad",
                tint = CyanAccent,
                modifier = Modifier.size(18.dp)
            )
        }
        return
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .width(54.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassTaskbar.copy(alpha = 0.88f))
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .onGloballyPositioned { coords ->
                mouseController.updateTrackpadBounds(coords.boundsInRoot())
            }
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("side_trackpad_strip")
    ) {
        // Collapse + Drag Lock Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(onClick = onToggleExpanded)
                    .testTag("trackpad_collapse_button")
            ) {
                Icon(
                    imageVector = if (side == TrackpadSide.RIGHT) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                    contentDescription = "Hide Mouse Pad",
                    tint = CoolGray,
                    modifier = Modifier.size(16.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (mouseController.isDragActive) CyanAccent.copy(alpha = 0.25f)
                        else Color.White.copy(alpha = 0.06f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (mouseController.isDragActive) CyanAccent else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { mouseController.toggleDragLock(rootView) }
                    .testTag("trackpad_drag_lock_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenWith,
                    contentDescription = "Drag Hold Toggle",
                    tint = if (mouseController.isDragActive) CyanAccent else CoolGray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Main Empty Touchpad Surface (moves cursor & tap = Left Click)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x66070B12))
                .border(1.dp, CyanAccent.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                .pointerInput(sensitivity, rootView) {
                    detectTapGestures(
                        onTap = {
                            if (!mouseController.isDispatchingSyntheticEvent) {
                                mouseController.performLeftClick(rootView)
                            }
                        },
                        onLongPress = {
                            if (!mouseController.isDispatchingSyntheticEvent) {
                                onRightClickAction()
                            }
                        }
                    )
                }
                .pointerInput(sensitivity, rootView) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            if (!mouseController.isDispatchingSyntheticEvent) {
                                change.consume()
                                mouseController.moveBy(dragAmount, sensitivity, rootView)
                            }
                        }
                    )
                }
                .testTag("trackpad_touch_surface")
        ) {
            // Subtle dot grid texture
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 3
                val rows = 10
                val dx = size.width / (cols + 1)
                val dy = size.height / (rows + 1)
                for (c in 1..cols) {
                    for (r in 1..rows) {
                        drawCircle(
                            color = Color(0x2638BDF8),
                            radius = 1.5.dp.toPx(),
                            center = Offset(c * dx, r * dy)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mouse,
                    contentDescription = null,
                    tint = CyanAccent.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "PAD",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = CoolGray.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Scroll + Left/Right Click Controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable { mouseController.performScroll(rootView, 160f) }
                    .testTag("trackpad_scroll_up")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Scroll Up",
                    tint = CoolGray,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable { mouseController.performScroll(rootView, -160f) }
                    .testTag("trackpad_scroll_down")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = "Scroll Down",
                    tint = CoolGray,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyanAccent.copy(alpha = 0.16f))
                    .clickable { mouseController.performLeftClick(rootView) }
                    .testTag("trackpad_left_click")
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = "Left Click",
                    tint = CyanAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onRightClickAction)
                    .testTag("trackpad_right_click")
            ) {
                Text(
                    text = "MENU",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = CoolGray
                )
            }
        }
    }
}
