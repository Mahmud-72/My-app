package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.VirtualMouseController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val HOLD_TO_MOVE_MS = 5000L
private const val HOLD_PROGRESS_DELAY_MS = 350L

@Composable
fun FloatingPcMouse(
    mouseController: VirtualMouseController,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    scale: Float,
    xFraction: Float,
    yFraction: Float,
    isLocked: Boolean,
    sensitivity: Float,
    onPositionChanged: (xFraction: Float, yFraction: Float) -> Unit,
    onToggleLock: () -> Unit,
    onRightClickAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rootView = LocalView.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val clampedScale = scale.coerceIn(0.65f, 1.65f)
    val mouseWidthDp = 96f * clampedScale
    val mouseHeightDp = 148f * clampedScale
    val edgeMarginDp = 10f

    val wsWidthPx = with(density) { workspaceWidthDp.dp.toPx() }
    val wsHeightPx = with(density) { workspaceHeightDp.dp.toPx() }
    val mouseWidthPx = with(density) { mouseWidthDp.dp.toPx() }
    val mouseHeightPx = with(density) { mouseHeightDp.dp.toPx() }
    val marginPx = with(density) { edgeMarginDp.dp.toPx() }
    val touchSlopPx = with(density) { 16.dp.toPx() }

    val maxLeftPx = (wsWidthPx - mouseWidthPx - marginPx).coerceAtLeast(marginPx)
    val maxTopPx = (wsHeightPx - mouseHeightPx - marginPx).coerceAtLeast(marginPx)
    val availW = (maxLeftPx - marginPx).coerceAtLeast(1f)
    val availH = (maxTopPx - marginPx).coerceAtLeast(1f)

    var isRepositioning by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var activeXpx by remember(xFraction, wsWidthPx, clampedScale) {
        mutableFloatStateOf((marginPx + xFraction.coerceIn(0f, 1f) * availW).coerceIn(marginPx, maxLeftPx))
    }
    var activeYpx by remember(yFraction, wsHeightPx, clampedScale) {
        mutableFloatStateOf((marginPx + yFraction.coerceIn(0f, 1f) * availH).coerceIn(marginPx, maxTopPx))
    }
    var lockBadgeBounds by remember { mutableStateOf(Rect.Zero) }

    val mouseShape = RoundedCornerShape(
        topStart = (44f * clampedScale).dp,
        topEnd = (44f * clampedScale).dp,
        bottomStart = (32f * clampedScale).dp,
        bottomEnd = (32f * clampedScale).dp
    )

    val borderColor = when {
        isRepositioning -> CyanAccent
        isLocked -> AmberWarning.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.24f)
    }

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    x = activeXpx.coerceIn(marginPx, maxLeftPx).roundToInt(),
                    y = activeYpx.coerceIn(marginPx, maxTopPx).roundToInt()
                )
            }
            .width(mouseWidthDp.dp)
            .height(mouseHeightDp.dp)
            .shadow(14.dp, mouseShape)
            .clip(mouseShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE8323232),
                        Color(0xEB222222),
                        Color(0xF0171717)
                    )
                )
            )
            .border(
                width = if (isRepositioning) 2.dp else 1.dp,
                color = borderColor,
                shape = mouseShape
            )
            .onGloballyPositioned { coords ->
                mouseController.updateTrackpadBounds(coords.boundsInRoot())
            }
            .pointerInput(isLocked, maxLeftPx, maxTopPx, availW, availH) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (lockBadgeBounds.contains(down.position)) {
                        return@awaitEachGesture
                    }

                    val downPos = down.position
                    var cancelledByMovement = false
                    var holdJob: Job? = null

                    if (!isLocked) {
                        holdJob = scope.launch {
                            val startMs = System.currentTimeMillis()
                            while (true) {
                                val elapsed = System.currentTimeMillis() - startMs
                                if (elapsed >= HOLD_TO_MOVE_MS) {
                                    holdProgress = 0f
                                    isRepositioning = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    break
                                }
                                holdProgress = if (elapsed > HOLD_PROGRESS_DELAY_MS) {
                                    ((elapsed - HOLD_PROGRESS_DELAY_MS).toFloat() /
                                        (HOLD_TO_MOVE_MS - HOLD_PROGRESS_DELAY_MS).toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                delay(40L)
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                break
                            }
                            if (isRepositioning) {
                                val delta = change.positionChange()
                                if (delta != Offset.Zero) {
                                    activeXpx = (activeXpx + delta.x).coerceIn(marginPx, maxLeftPx)
                                    activeYpx = (activeYpx + delta.y).coerceIn(marginPx, maxTopPx)
                                    change.consume()
                                }
                            } else if (!cancelledByMovement) {
                                val dist = hypot(
                                    (change.position.x - downPos.x).toDouble(),
                                    (change.position.y - downPos.y).toDouble()
                                ).toFloat()
                                if (dist > touchSlopPx) {
                                    cancelledByMovement = true
                                    holdJob?.cancel()
                                    holdProgress = 0f
                                }
                            }
                        }
                    } finally {
                        holdJob?.cancel()
                        holdProgress = 0f
                        if (isRepositioning) {
                            isRepositioning = false
                            val nextXFrac = ((activeXpx - marginPx) / availW).coerceIn(0f, 1f)
                            val nextYFrac = ((activeYpx - marginPx) / availH).coerceIn(0f, 1f)
                            onPositionChanged(nextXFrac, nextYFrac)
                        }
                    }
                }
            }
            .testTag("floating_pc_mouse")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Mouse Hardware Deck: Left Click | Scroll Wheel | Right Click
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            ) {
                // Left Mouse Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                mouseController.performLeftClick(rootView)
                            }
                        }
                        .testTag("mouse_left_button")
                ) {
                    Text(
                        text = "L",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9f * clampedScale).coerceIn(7f, 12f).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CoolGray.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = (6f * clampedScale).dp)
                    )
                }

                // Vertical Divider + Interactive Scroll Wheel + Divider
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width((20f * clampedScale).dp)
                        .fillMaxHeight()
                        .padding(vertical = (8f * clampedScale).dp)
                        .pointerInput(rootView, isRepositioning) {
                            detectVerticalDragGestures { change, dragAmount ->
                                if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                    change.consume()
                                    mouseController.performScroll(rootView, -dragAmount * 1.55f)
                                }
                            }
                        }
                        .testTag("mouse_scroll_wheel")
                ) {
                    // Ribbed PC Scroll Wheel
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width((12f * clampedScale).dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF121212))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .padding(vertical = (4f * clampedScale).dp, horizontal = (2f * clampedScale).dp)
                    ) {
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((1.3f * clampedScale).coerceAtLeast(1f).dp)
                                    .background(Color.White.copy(alpha = 0.34f))
                            )
                        }
                    }
                }

                // Right Mouse Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                onRightClickAction()
                            }
                        }
                        .testTag("mouse_right_button")
                ) {
                    Text(
                        text = "R",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9f * clampedScale).coerceIn(7f, 12f).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CoolGray.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = (6f * clampedScale).dp)
                    )
                }
            }

            // Seam Line separating mouse buttons from ergonomic optical palm/touch pad
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Lower Ergonomic Optical Sensor Pad (Steers cursor immediately, tap = Left Click, double-tap = Drag-Hold)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f)
                    .pointerInput(sensitivity, rootView, isRepositioning) {
                        detectTapGestures(
                            onTap = {
                                if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                    mouseController.performLeftClick(rootView)
                                }
                            },
                            onDoubleTap = {
                                if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                    mouseController.toggleDragLock(rootView)
                                }
                            }
                        )
                    }
                    .pointerInput(sensitivity, rootView, isRepositioning) {
                        detectDragGestures { change, dragAmount ->
                            if (!isRepositioning && !mouseController.isDispatchingSyntheticEvent) {
                                change.consume()
                                mouseController.moveBy(dragAmount, sensitivity, rootView)
                            }
                        }
                    }
                    .testTag("mouse_sensor_pad")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle optical mouse belly arc + sensor LED dot
                    val cx = size.width / 2f
                    val cy = size.height * 0.52f
                    drawCircle(
                        color = if (mouseController.isDragActive) CyanAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (mouseController.isDragActive) CyanAccent else CyanAccent.copy(alpha = 0.48f),
                        radius = (2.4f * clampedScale).dp.toPx(),
                        center = Offset(cx, size.height * 0.74f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isRepositioning) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = "Moving Mouse",
                            tint = CyanAccent,
                            modifier = Modifier.size((18f * clampedScale).dp)
                        )
                        Text(
                            text = "MOVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8f * clampedScale).coerceIn(7f, 11f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyanAccent
                        )
                    } else if (mouseController.isDragActive) {
                        Text(
                            text = "DRAG",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8f * clampedScale).coerceIn(7f, 11f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyanAccent
                        )
                    }
                }
            }
        }

        // Subtle 5-second hold-to-move circular progress indicator
        if (holdProgress > 0f && !isLocked && !isRepositioning) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size((42f * clampedScale).dp)
            ) {
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawArc(
                    color = CyanAccent,
                    startAngle = -90f,
                    sweepAngle = 360f * holdProgress,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Tiny Lock / Unlock Icon anchored on upper-right edge of mouse
        val lockSizeDp = (21f * clampedScale).coerceIn(18f, 26f)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = (6f * clampedScale).dp, end = (6f * clampedScale).dp)
                .size(lockSizeDp.dp)
                .clip(CircleShape)
                .background(
                    if (isLocked) AmberWarning.copy(alpha = 0.92f)
                    else Color(0xCC181818)
                )
                .border(
                    width = 0.8.dp,
                    color = if (isLocked) AmberWarning else GlassBorder,
                    shape = CircleShape
                )
                .onGloballyPositioned { coords ->
                    lockBadgeBounds = coords.boundsInParent()
                }
                .clickable(onClick = onToggleLock)
                .testTag("floating_mouse_lock_button")
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = if (isLocked) "Unlock mouse position" else "Lock mouse position",
                tint = if (isLocked) Color.Black else IceWhite.copy(alpha = 0.82f),
                modifier = Modifier.size((lockSizeDp * 0.58f).dp)
            )
        }
    }
}
