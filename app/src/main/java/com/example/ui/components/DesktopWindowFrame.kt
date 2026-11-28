package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DesktopWindow
import com.example.model.RightClickTarget
import com.example.model.WindowSnapMode
import com.example.system.VirtualMouseController
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderActive
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    mouseController: VirtualMouseController? = null,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnapMode: (WindowSnapMode) -> Unit,
    onClose: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    DisposableEffect(window.id, window.isMinimized) {
        onDispose {
            mouseController?.unregisterWindowRegion(window.id)
        }
    }

    if (window.isMinimized) return

    val density = LocalDensity.current
    var showSnapMenu by remember { mutableStateOf(false) }

    val clampedFloatingW = window.widthDp.coerceAtMost(workspaceWidthDp)
    val clampedFloatingH = window.heightDp.coerceAtMost(workspaceHeightDp.coerceAtLeast(120f))
    val clampedFloatingX = window.xDp.coerceIn(0f, (workspaceWidthDp - clampedFloatingW).coerceAtLeast(0f))
    val clampedFloatingY = window.yDp.coerceIn(0f, (workspaceHeightDp - clampedFloatingH).coerceAtLeast(0f))

    val (effectiveX, effectiveY, effectiveW, effectiveH) = when (window.snapMode) {
        WindowSnapMode.MAXIMIZED -> listOf(0f, 0f, workspaceWidthDp, workspaceHeightDp.coerceAtLeast(120f))
        WindowSnapMode.SNAP_LEFT -> listOf(0f, 0f, workspaceWidthDp / 2f, workspaceHeightDp.coerceAtLeast(120f))
        WindowSnapMode.SNAP_RIGHT -> listOf(workspaceWidthDp / 2f, 0f, workspaceWidthDp / 2f, workspaceHeightDp.coerceAtLeast(120f))
        WindowSnapMode.FLOATING -> listOf(
            clampedFloatingX,
            clampedFloatingY,
            clampedFloatingW,
            clampedFloatingH
        )
    }

    val cornerShape = if (window.snapMode == WindowSnapMode.FLOATING) {
        RoundedCornerShape(8.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    val borderColor = if (isFocused) GlassBorderActive else GlassBorder

    Surface(
        shape = cornerShape,
        color = GlassSurface,
        modifier = Modifier
            .offset(x = effectiveX.dp, y = effectiveY.dp)
            .width(effectiveW.dp)
            .height(effectiveH.dp)
            .shadow(if (isFocused) 20.dp else 8.dp, cornerShape)
            .border(if (isFocused) 1.dp else 0.7.dp, borderColor, cornerShape)
            .onGloballyPositioned { coords ->
                mouseController?.registerWindowRegion(
                    zIndex = window.zIndex,
                    rect = coords.boundsInRoot(),
                    target = RightClickTarget.WindowFrame(window.id, window.appType, window.title)
                )
            }
            .pointerInput(window.id) {
                detectTapGestures(onPress = { onFocus() })
            }
            .testTag("window_${window.appType.name.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Windows 11 Pro Mica Title Bar (Drag to move, Double-Click to Maximize/Restore)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(if (isFocused) Color(0xFF242424) else Color(0xFF1C1C1C))
                        .pointerInput(window.id) {
                            detectTapGestures(
                                onPress = { onFocus() },
                                onDoubleTap = { onToggleMaximize() }
                            )
                        }
                        .pointerInput(window.id, window.snapMode) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (window.snapMode == WindowSnapMode.FLOATING) {
                                        val dx = with(density) { dragAmount.x.toDp().value }
                                        val dy = with(density) { dragAmount.y.toDp().value }
                                        onMove(dx, dy)
                                    }
                                }
                            )
                        }
                        .padding(start = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = appIconForType(window.appType),
                            contentDescription = null,
                            tint = appColorForType(window.appType),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Win11 Right-Aligned Title Bar Controls: Snap | Min | Max | Close
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            Win11CaptionButton(
                                icon = Icons.Rounded.ViewColumn,
                                contentDescription = "Snap Layout",
                                tint = CoolGray,
                                hoverBg = Color.White.copy(alpha = 0.08f),
                                testTag = "win_snap_${window.id}",
                                onClick = { showSnapMenu = true }
                            )
                            DropdownMenu(
                                expanded = showSnapMenu,
                                onDismissRequest = { showSnapMenu = false },
                                modifier = Modifier.background(GlassElevated)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Snap Left (50%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.SNAP_LEFT)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Snap Right (50%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.SNAP_RIGHT)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Maximize") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.MAXIMIZED)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Floating Window") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.FLOATING)
                                    }
                                )
                            }
                        }

                        Win11CaptionButton(
                            icon = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = IceWhite,
                            hoverBg = Color.Transparent,
                            testTag = "win_min_${window.id}",
                            onClick = onMinimize
                        )
                        Win11CaptionButton(
                            icon = if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                            contentDescription = if (window.isMaximized) "Restore" else "Maximize",
                            tint = IceWhite,
                            hoverBg = Color.Transparent,
                            testTag = "win_max_${window.id}",
                            onClick = onToggleMaximize
                        )
                        Win11CaptionButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close Window",
                            tint = IceWhite,
                            hoverBg = ShutdownRed.copy(alpha = 0.85f),
                            testTag = "win_close_${window.id}",
                            onClick = onClose
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GlassBorder)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            if (window.snapMode == WindowSnapMode.FLOATING) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion(window.id, coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dw = with(density) { dragAmount.x.toDp().value }
                                    val dh = with(density) { dragAmount.y.toDp().value }
                                    onResize(dw, dh)
                                }
                            )
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Resize window",
                        tint = CyanAccent.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Win11CaptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    hoverBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(38.dp)
            .height(36.dp)
            .background(hoverBg)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
    }
}
