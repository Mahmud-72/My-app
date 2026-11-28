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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DesktopWindow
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
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    if (window.isMinimized) return

    val density = LocalDensity.current
    val effectiveX = if (window.isMaximized) 0f else window.xDp
    val effectiveY = if (window.isMaximized) 0f else window.yDp
    val effectiveW = if (window.isMaximized) workspaceWidthDp else window.widthDp.coerceAtMost(workspaceWidthDp)
    val effectiveH = if (window.isMaximized) workspaceHeightDp else window.heightDp.coerceAtMost(workspaceHeightDp)

    val cornerShape = if (window.isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp)
    val borderColor = if (isFocused) GlassBorderActive else GlassBorder

    Surface(
        shape = cornerShape,
        color = GlassSurface,
        modifier = Modifier
            .offset(x = effectiveX.dp, y = effectiveY.dp)
            .width(effectiveW.dp)
            .height(effectiveH.dp)
            .shadow(if (isFocused) 18.dp else 8.dp, cornerShape)
            .border(if (isFocused) 1.2.dp else 0.8.dp, borderColor, cornerShape)
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                })
            }
            .testTag("window_${window.appType.name.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .background(GlassElevated)
                        .pointerInput(window.id, window.isMaximized) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (!window.isMaximized) {
                                        val dx = with(density) { dragAmount.x.toDp().value }
                                        val dy = with(density) { dragAmount.y.toDp().value }
                                        onMove(dx, dy)
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = appIconForType(window.appType),
                            contentDescription = null,
                            tint = appColorForType(window.appType),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WindowControlDot(
                            icon = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = Color(0xFFFBBF24),
                            testTag = "win_min_${window.id}",
                            onClick = onMinimize
                        )
                        WindowControlDot(
                            icon = if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                            contentDescription = if (window.isMaximized) "Restore" else "Maximize",
                            tint = CyanAccent,
                            testTag = "win_max_${window.id}",
                            onClick = onToggleMaximize
                        )
                        WindowControlDot(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close Window",
                            tint = ShutdownRed,
                            testTag = "win_close_${window.id}",
                            onClick = onClose
                        )
                    }
                }

                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GlassBorder)
                )

                // Window Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            // Bottom-Right Resize Grip (when not maximized)
            if (!window.isMaximized) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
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
                        tint = CyanAccent.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowControlDot(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f))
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
