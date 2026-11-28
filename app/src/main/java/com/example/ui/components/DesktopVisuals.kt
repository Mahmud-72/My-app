package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DesktopAppType
import com.example.system.VirtualMouseController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import kotlin.math.roundToInt

fun appIconForType(type: DesktopAppType): ImageVector = when (type) {
    DesktopAppType.FILE_EXPLORER -> Icons.Rounded.FolderOpen
    DesktopAppType.BROWSER -> Icons.Rounded.Language
    DesktopAppType.APP_DRAWER -> Icons.Rounded.Apps
    DesktopAppType.NOTEPAD -> Icons.Rounded.Description
    DesktopAppType.SYSTEM_MONITOR -> Icons.Rounded.Memory
    DesktopAppType.PERMISSIONS_HUB -> Icons.Rounded.Security
    DesktopAppType.MEDIA_VIEWER -> Icons.Rounded.PermMedia
    DesktopAppType.CALCULATOR -> Icons.Rounded.Calculate
    DesktopAppType.TERMINAL -> Icons.Rounded.Terminal
    DesktopAppType.SETTINGS -> Icons.Rounded.Settings
}

fun appColorForType(type: DesktopAppType): Color = when (type) {
    DesktopAppType.FILE_EXPLORER -> AmberWarning
    DesktopAppType.BROWSER -> CyanAccent
    DesktopAppType.APP_DRAWER -> IndigoAccent
    DesktopAppType.NOTEPAD -> Color(0xFF60A5FA)
    DesktopAppType.SYSTEM_MONITOR -> EmeraldSuccess
    DesktopAppType.PERMISSIONS_HUB -> Color(0xFFF472B6)
    DesktopAppType.MEDIA_VIEWER -> Color(0xFFA78BFA)
    DesktopAppType.CALCULATOR -> Color(0xFF2DD4BF)
    DesktopAppType.TERMINAL -> Color(0xFF34D399)
    DesktopAppType.SETTINGS -> Color(0xFF94A3B8)
}

@Composable
fun DesktopWallpaper(
    variant: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(ObsidianDeep)) {
        when (variant) {
            0 -> {
                Image(
                    painter = painterResource(id = R.drawable.img_desktop_wallpaper),
                    contentDescription = "DeskDroid OS Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x33070B12),
                                    Color(0x1A0B0F17),
                                    Color(0x88070B12)
                                )
                            )
                        )
                )
            }
            1 -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF132238), ObsidianBg, ObsidianDeep),
                            center = Offset(size.width * 0.35f, size.height * 0.28f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                    val step = 48.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = Color(0x1438BDF8),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color(0x1438BDF8),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF090D16),
                                    Color(0xFF131B2E),
                                    Color(0xFF0B1320)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun DrawableAppIcon(
    drawable: Drawable?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap: ImageBitmap? = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                if (d is BitmapDrawable && d.bitmap != null) {
                    d.bitmap.asImageBitmap()
                } else {
                    val w = d.intrinsicWidth.coerceIn(48, 128)
                    val h = d.intrinsicHeight.coerceIn(48, 128)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    d.setBounds(0, 0, canvas.width, canvas.height)
                    d.draw(canvas)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        androidx.compose.material3.Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = contentDescription,
            tint = CyanAccent,
            modifier = modifier
        )
    }
}

@Composable
fun MouseCursorOverlay(
    mouseController: VirtualMouseController,
    modifier: Modifier = Modifier
) {
    if (!mouseController.isCursorVisible) return

    val pos = mouseController.cursorPosition
    val clickTime = mouseController.lastClickTimestamp
    val rippleAnim = remember { Animatable(0f) }

    LaunchedEffect(clickTime) {
        if (clickTime > 0L) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(1f, animationSpec = tween(durationMillis = 280))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (clickTime > 0L && rippleAnim.value < 0.99f) {
            val clickPos = mouseController.lastClickPosition
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = 8.dp.toPx() + 20.dp.toPx() * rippleAnim.value
                drawCircle(
                    color = CyanAccent.copy(alpha = (1f - rippleAnim.value) * 0.7f),
                    radius = radius,
                    center = clickPos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Canvas(
            modifier = Modifier
                .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
                .size(26.dp)
        ) {
            val w = size.width
            val h = size.height
            val pointerPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(0f, h * 0.78f)
                lineTo(w * 0.28f, h * 0.58f)
                lineTo(w * 0.48f, h * 0.92f)
                lineTo(w * 0.62f, h * 0.84f)
                lineTo(w * 0.42f, h * 0.50f)
                lineTo(w * 0.74f, h * 0.48f)
                close()
            }

            drawPath(
                path = pointerPath,
                color = if (mouseController.isDragActive) CyanAccent else Color.White
            )
            drawPath(
                path = pointerPath,
                color = ObsidianDeep,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}
