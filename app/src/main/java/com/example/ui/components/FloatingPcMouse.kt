package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.derivedStateOf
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
import kotlin.math.abs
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
    isImeOpen: Boolean = false,
    onPositionChanged: (xFraction: Float, yFraction: Float) -> Unit,
    onToggleLock: () -> Unit,
    onRightClickAction: () -> Unit,
    onAdjustVolume: (deltaSteps: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rootView = LocalView.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val baseScale = scale.coerceIn(0.65f, 1.65f)
    val maxScaleForHeight = ((workspaceHeightDp - 16f) / 152f).coerceIn(0.60f, baseScale)
    val clampedScale = if (isImeOpen) maxScaleForHeight else baseScale

    val mouseWidthDp = 98f * clampedScale
    val mouseHeightDp = 152f * clampedScale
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

    val targetXpx = (marginPx + xFraction.coerceIn(0f, 1f) * availW).coerceIn(marginPx, maxLeftPx)
    val targetYpx = if (isImeOpen) {
        (maxTopPx - marginPx * 0.5f).coerceIn(marginPx, maxTopPx)
    } else {
        (marginPx + yFraction.coerceIn(0f, 1f) * availH).coerceIn(marginPx, maxTopPx)
    }

    var dragXpx by remember(targetXpx) { mutableFloatStateOf(targetXpx) }
    var dragYpx by remember(targetYpx) { mutableFloatStateOf(targetYpx) }

    val animatedXpx by animateFloatAsState(
        targetValue = if (isRepositioning) dragXpx else targetXpx,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mouse_x_anim"
    )
    val animatedYpx by animateFloatAsState(
        targetValue = if (isRepositioning) dragYpx else targetYpx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mouse_y_anim"
    )

    var lockBadgeBounds by remember { mutableStateOf(Rect.Zero) }
    var wheelRibPhase by remember { mutableFloatStateOf(0f) }

    // derivedStateOf isolates cursorPosition from recomposing the whole mouse body per pixel!
    val isOverVolume by remember {
        derivedStateOf { mouseController.isCursorOverVolumeZone() }
    }
    val isActiveGlow by remember {
        derivedStateOf {
            mouseController.isLeftButtonHeld ||
                mouseController.isRightButtonHeld ||
                mouseController.isDragActive ||
                mouseController.isAutoScrollMode
        }
    }

    val mouseShape = RoundedCornerShape(
        topStart = (46f * clampedScale).dp,
        topEnd = (46f * clampedScale).dp,
        bottomStart = (34f * clampedScale).dp,
        bottomEnd = (34f * clampedScale).dp
    )

    val borderColor = when {
        isRepositioning -> CyanAccent
        isActiveGlow -> CyanAccent
        isLocked -> AmberWarning.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.20f)
    }

    Box(
        modifier = modifier
            .offset {
                val effX = if (isRepositioning) dragXpx else animatedXpx
                val effY = if (isRepositioning) dragYpx else animatedYpx
                IntOffset(
                    x = effX.coerceIn(marginPx, maxLeftPx).roundToInt(),
                    y = effY.coerceIn(marginPx, maxTopPx).roundToInt()
                )
            }
            .width(mouseWidthDp.dp)
            .height(mouseHeightDp.dp)
            .shadow(16.dp, mouseShape)
            .clip(mouseShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF22B2E35),
                        Color(0xF51A1C21),
                        Color(0xFA101216)
                    )
                )
            )
            .border(
                width = if (isRepositioning || isActiveGlow) 1.8.dp else 1.dp,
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
                                    dragXpx = animatedXpx
                                    dragYpx = animatedYpx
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
                                    dragXpx = (dragXpx + delta.x).coerceIn(marginPx, maxLeftPx)
                                    dragYpx = (dragYpx + delta.y).coerceIn(marginPx, maxTopPx)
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
                            val nextXFrac = ((dragXpx - marginPx) / availW).coerceIn(0f, 1f)
                            val nextYFrac = ((dragYpx - marginPx) / availH).coerceIn(0f, 1f)
                            onPositionChanged(nextXFrac, nextYFrac)
                        }
                    }
                }
            }
            .testTag("floating_pc_mouse")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Contoured Ergonomic Mouse Deck: Left Switch | Metallic Scroll Wheel (Middle Click) | Right Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF2D3139),
                                Color(0xFF1F2228)
                            )
                        )
                    )
            ) {
                // Left Mouse Button (L): tactile press/hold/drag microswitch
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (mouseController.isLeftButtonHeld) {
                                Brush.verticalGradient(
                                    listOf(CyanAccent.copy(alpha = 0.28f), CyanAccent.copy(alpha = 0.10f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.04f), Color.Transparent)
                                )
                            }
                        )
                        .pointerInput(rootView, isRepositioning) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositioning || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                mouseController.beginLeftPress(rootView)
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            break
                                        }
                                    }
                                } finally {
                                    mouseController.endLeftPress(rootView)
                                }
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
                        color = if (mouseController.isLeftButtonHeld) CyanAccent else CoolGray.copy(alpha = 0.78f),
                        modifier = Modifier.padding(top = (8f * clampedScale).dp)
                    )
                }

                // Vertical Groove + Metallic Knurled Scroll Wheel (Scroll + Middle-Click Auto-Pan)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width((24f * clampedScale).dp)
                        .fillMaxHeight()
                        .background(Color(0xFF131519))
                        .padding(vertical = (6f * clampedScale).dp)
                        .pointerInput(rootView, isRepositioning) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositioning || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                val downTime = SystemClock.uptimeMillis()
                                var lastY = down.position.y
                                var totalAbsDy = 0f
                                var movedPastSlop = false
                                var volAccumulator = 0f

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            break
                                        }
                                        val dy = change.position.y - lastY
                                        lastY = change.position.y
                                        totalAbsDy += abs(dy)
                                        if (!movedPastSlop && totalAbsDy > 4f) {
                                            movedPastSlop = true
                                        }
                                        if (movedPastSlop && dy != 0f) {
                                            change.consume()
                                            wheelRibPhase = (wheelRibPhase + dy * 0.25f) % 10f
                                            if (mouseController.isCursorOverVolumeZone()) {
                                                volAccumulator += dy
                                                val stepThreshold = 16f
                                                while (volAccumulator <= -stepThreshold) {
                                                    onAdjustVolume(1)
                                                    volAccumulator += stepThreshold
                                                }
                                                while (volAccumulator >= stepThreshold) {
                                                    onAdjustVolume(-1)
                                                    volAccumulator -= stepThreshold
                                                }
                                            } else {
                                                mouseController.performWheelScrollStep(rootView, dy)
                                            }
                                        }
                                    }
                                    val elapsed = SystemClock.uptimeMillis() - downTime
                                    if (!movedPastSlop && elapsed < 260L) {
                                        mouseController.toggleAutoScrollMiddleClick(rootView)
                                    }
                                } finally {
                                    if (movedPastSlop) {
                                        mouseController.endWheelScroll(rootView)
                                    }
                                }
                            }
                        }
                        .testTag("mouse_scroll_wheel")
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width((13f * clampedScale).dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    isOverVolume || mouseController.isAutoScrollMode -> Color(0xFF0A2736)
                                    else -> Color(0xFF202329)
                                }
                            )
                            .border(
                                1.dp,
                                if (isOverVolume || mouseController.isAutoScrollMode) CyanAccent else Color.White.copy(alpha = 0.24f),
                                RoundedCornerShape(50)
                            )
                            .padding(vertical = (4f * clampedScale).dp, horizontal = (2f * clampedScale).dp)
                    ) {
                        repeat(5) { idx ->
                            val highlight = abs(((wheelRibPhase.toInt() % 5 + 5) % 5) - idx) == 0
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((1.5f * clampedScale).coerceAtLeast(1f).dp)
                                    .background(
                                        when {
                                            isOverVolume || mouseController.isAutoScrollMode -> CyanAccent
                                            highlight -> Color.White.copy(alpha = 0.80f)
                                            else -> Color.White.copy(alpha = 0.34f)
                                        }
                                    )
                            )
                        }
                    }

                    if (isOverVolume || mouseController.isAutoScrollMode) {
                        Text(
                            text = if (isOverVolume) "VOL" else "PAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (7f * clampedScale).coerceIn(6f, 9f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(3.dp))
                                .background(CyanAccent)
                                .padding(horizontal = 2.dp)
                        )
                    }
                }

                // Right Mouse Button (R): instant tactile press + target-aware Context Menu
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (mouseController.isRightButtonHeld) {
                                Brush.verticalGradient(
                                    listOf(CyanAccent.copy(alpha = 0.28f), CyanAccent.copy(alpha = 0.10f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.04f), Color.Transparent)
                                )
                            }
                        )
                        .pointerInput(rootView, isRepositioning) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositioning || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                mouseController.isRightButtonHeld = true
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            break
                                        }
                                    }
                                    onRightClickAction()
                                } finally {
                                    mouseController.isRightButtonHeld = false
                                }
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
                        color = if (mouseController.isRightButtonHeld) CyanAccent else CoolGray.copy(alpha = 0.78f),
                        modifier = Modifier.padding(top = (8f * clampedScale).dp)
                    )
                }
            }

            // Precision Seam Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Zero-Slop, 0ms-Click Optical Sensor Pad with Auto Pointer Acceleration
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f)
                    .pointerInput(sensitivity, rootView, isRepositioning) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (isRepositioning || mouseController.isDispatchingSyntheticEvent) {
                                return@awaitEachGesture
                            }
                            val downTime = SystemClock.uptimeMillis()
                            var totalDist = 0f
                            var moved = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    break
                                }
                                val delta = change.positionChange()
                                if (delta != Offset.Zero) {
                                    totalDist += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                    if (totalDist > 1.8f) {
                                        moved = true
                                    }
                                    change.consume()
                                    mouseController.moveByAccelerated(delta, sensitivity, rootView)
                                }
                            }

                            val elapsed = SystemClock.uptimeMillis() - downTime
                            // Instant 0ms Left Click on quick tap (double-click works naturally on rapid 2nd tap!)
                            if (!moved && elapsed < 260L && !isRepositioning) {
                                mouseController.performLeftClick(rootView)
                            }
                        }
                    }
                    .testTag("mouse_sensor_pad")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.50f
                    drawCircle(
                        color = if (isActiveGlow) CyanAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = if (isActiveGlow) CyanAccent else CyanAccent.copy(alpha = 0.55f),
                        radius = (2.6f * clampedScale).dp.toPx(),
                        center = Offset(cx, size.height * 0.76f)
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
                    } else if (mouseController.isDragActive || mouseController.isLeftButtonHeld) {
                        Text(
                            text = "DRAG",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8f * clampedScale).coerceIn(7f, 11f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyanAccent
                        )
                    } else if (mouseController.isAutoScrollMode) {
                        Text(
                            text = "PAN",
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
