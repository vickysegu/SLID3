package com.vickysegu.slid3.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.BgStyleMode
import com.vickysegu.slid3.model.IconStyleMode
import com.vickysegu.slid3.model.WallpaperMode
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

/**
 * 1:1 SLID3 Backdrop supporting all 4 HTML bgModes (GRID/Stripes, FROSTED, DUOTONE, AMOLED)
 * plus optional Scanlines.
 */
@Composable
fun Slid3StripedBackdrop(
    bgMode: BgStyleMode = BgStyleMode.GRID,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        when (bgMode) {
            BgStyleMode.AMOLED -> {
                drawRect(Color.Black)
            }
            BgStyleMode.FROSTED -> {
                drawRect(pal.navyBg)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.cobalt.copy(alpha = 0.58f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.22f),
                        radius = size.maxDimension * 0.58f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.orange.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * 0.84f, size.height * 0.78f),
                        radius = size.maxDimension * 0.58f
                    )
                )
            }
            BgStyleMode.DUOTONE -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            pal.navyBg,
                            lerpColor(pal.navyDeep, pal.cobalt, 0.38f),
                            lerpColor(pal.navyDeep, pal.orange, 0.18f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
            }
            BgStyleMode.GRID -> {
                drawRect(pal.navyBg)
                val stripeLight = lerpColor(pal.navyBg, Color.White, 0.065f)
                val stripeH = 3.dp.toPx()
                val step = 6.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawRect(stripeLight, topLeft = Offset(0f, y), size = Size(size.width, stripeH))
                    y += step
                }
                if (pal.navyBg != Color.Black) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(pal.cobalt.copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(size.width * 0.80f, size.height * 0.12f),
                            radius = size.maxDimension * 0.62f
                        )
                    )
                }
            }
        }

        if (pal.scanlineAlpha > 0.01f) {
            val scanColor = Color.Black.copy(alpha = (pal.scanlineAlpha * 0.55f).coerceIn(0f, 0.22f))
            val step = 4.dp.toPx()
            val bar = 2.dp.toPx()
            var sy = 0f
            while (sy < size.height) {
                drawRect(scanColor, topLeft = Offset(0f, sy), size = Size(size.width, bar))
                sy += step
            }
        }
    }
}

/**
 * 6 Built-in SLID3 Vector Wallpapers:
 * 1. shibuya  (HTML Shibuya Diagonal Poster)
 * 2. dreamcast (HTML Stripes + Concentric Rings)
 * 3. cybergrid (HTML Radar Triangle + Grid)
 * 4. tokyo    (Perspective Cyber Horizon Grid)
 * 5. sunset   (Y2K Retro Sunburst + Diagonal Blades)
 * 6. pulse    (Minimal Tech Blueprint Concentric Crosshair)
 */
@Composable
fun Slid3VectorWallpaper(
    kind: String,
    wallMode: WallpaperMode,
    dimAlpha: Float,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val sx = w / 600f
        val sy = h / 1000f
        val isDuo = wallMode == WallpaperMode.DUOTONE

        when (kind) {
            "shibuya" -> {
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF151A48))
                val c1 = if (isDuo) pal.cobalt else Color(0xFF2E53A8)
                val c2 = if (isDuo) pal.orange else Color(0xFFE86A28)
                val c3 = if (isDuo) pal.accent2 else Color(0xFF38BDF8)

                drawPath(Path().apply {
                    moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, 320f * sy); lineTo(0f, 520f * sy); close()
                }, c1)
                drawPath(Path().apply {
                    moveTo(0f, 560f * sy); lineTo(w, 360f * sy); lineTo(w, 430f * sy); lineTo(0f, 630f * sy); close()
                }, c2)
                drawPath(Path().apply {
                    moveTo(0f, 655f * sy); lineTo(w, 455f * sy); lineTo(w, 490f * sy); lineTo(0f, 690f * sy); close()
                }, c3)
                drawCircle(Color.White, radius = 110f * sx, center = Offset(460f * sx, 210f * sy), style = Stroke(width = 18f * sx))
                drawCircle(c2, radius = 55f * sx, center = Offset(460f * sx, 210f * sy))
                drawRect(Color.White, topLeft = Offset(40f * sx, 740f * sy), size = Size(220f * sx, 18f * sy))
                drawRect(c3, topLeft = Offset(40f * sx, 776f * sy), size = Size(140f * sx, 12f * sy))
            }

            "dreamcast" -> {
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF0F172A))
                val c1 = if (isDuo) pal.cobalt else Color(0xFF334155)
                val c2 = if (isDuo) pal.orange else Color(0xFFFF5A1F)
                val c3 = if (isDuo) pal.accent2 else Color(0xFF38BDF8)

                drawPath(Path().apply {
                    moveTo(-50f * sx, 180f * sy); lineTo(650f * sx, -20f * sy); lineTo(650f * sx, 120f * sy); lineTo(-50f * sx, 320f * sy); close()
                }, c1)
                drawPath(Path().apply {
                    moveTo(-50f * sx, 360f * sy); lineTo(650f * sx, 160f * sy); lineTo(650f * sx, 230f * sy); lineTo(-50f * sx, 430f * sy); close()
                }, c2)
                drawPath(Path().apply {
                    moveTo(-50f * sx, 460f * sy); lineTo(650f * sx, 260f * sy); lineTo(650f * sx, 295f * sy); lineTo(-50f * sx, 495f * sy); close()
                }, Color.White)
                drawCircle(c2, radius = 170f * sx, center = Offset(300f * sx, 680f * sy), style = Stroke(width = 24f * sx))
                drawCircle(c3, radius = 95f * sx, center = Offset(300f * sx, 680f * sy), style = Stroke(width = 14f * sx))
            }

            "cybergrid" -> {
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF0B1F2A))
                val gridC = (if (isDuo) pal.cobalt else Color(0xFF14B8A6)).copy(alpha = 0.55f)
                val limeC = if (isDuo) pal.accent2 else Color(0xFFA3E635)
                val fillC = if (isDuo) pal.cobalt else Color(0xFF0F766E)
                for (yStep in listOf(200f, 400f, 600f, 800f)) {
                    drawLine(gridC, Offset(0f, yStep * sy), Offset(w, yStep * sy), 2f * sx)
                }
                for (xStep in listOf(150f, 300f, 450f)) {
                    drawLine(gridC, Offset(xStep * sx, 0f), Offset(xStep * sx, h), 2f * sx)
                }
                drawPath(Path().apply {
                    moveTo(300f * sx, 180f * sy); lineTo(500f * sx, 520f * sy); lineTo(100f * sx, 520f * sy); close()
                }, limeC, style = Stroke(width = 12f * sx))
                drawPath(Path().apply {
                    moveTo(300f * sx, 260f * sy); lineTo(430f * sx, 480f * sy); lineTo(170f * sx, 480f * sy); close()
                }, fillC)
                drawRect(limeC, topLeft = Offset(0f, 880f * sy), size = Size(w, 40f * sy))
            }

            "tokyo" -> {
                // Perspective horizon cyber grid
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF080D24))
                val horizonY = h * 0.52f
                val c1 = if (isDuo) pal.cobalt else Color(0xFF2563EB)
                val c2 = if (isDuo) pal.orange else Color(0xFFFF5A1F)
                val c3 = if (isDuo) pal.accent2 else Color(0xFF38BDF8)

                drawRect(
                    brush = Brush.verticalGradient(listOf(c1.copy(alpha = 0.55f), Color.Transparent)),
                    topLeft = Offset.Zero,
                    size = Size(w, horizonY)
                )
                drawLine(c2, Offset(0f, horizonY), Offset(w, horizonY), 3.dp.toPx())
                // Perspective rays below horizon
                val cx = w * 0.5f
                for (i in -6..6) {
                    drawLine(c3.copy(alpha = 0.45f), Offset(cx, horizonY), Offset(cx + i * w * 0.24f, h), 1.5.dp.toPx())
                }
                var hy = horizonY + 24f * sy
                var step = 22f * sy
                while (hy < h) {
                    drawLine(c3.copy(alpha = 0.35f), Offset(0f, hy), Offset(w, hy), 1.5.dp.toPx())
                    hy += step
                    step *= 1.28f
                }
            }

            "sunset" -> {
                // Y2K Retro Sunburst + Diagonal Blades
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF1A103C))
                val c1 = if (isDuo) pal.orange else Color(0xFFFF5A1F)
                val c2 = if (isDuo) pal.accent2 else Color(0xFFFBBF24)
                val c3 = if (isDuo) pal.cobalt else Color(0xFF3B82F6)
                drawCircle(
                    brush = Brush.verticalGradient(listOf(c2, c1)),
                    radius = 165f * sx,
                    center = Offset(300f * sx, 380f * sy)
                )
                // Horizontal slice cutouts across the sun
                for (slice in listOf(410f, 445f, 475f, 500f, 520f)) {
                    drawRect(
                        color = if (isDuo) pal.navyDeep else Color(0xFF1A103C),
                        topLeft = Offset(100f * sx, slice * sy),
                        size = Size(400f * sx, 12f * sy)
                    )
                }
                drawPath(Path().apply {
                    moveTo(0f, 680f * sy); lineTo(w, 560f * sy); lineTo(w, h); lineTo(0f, h); close()
                }, c3.copy(alpha = 0.62f))
                drawLine(Color.White.copy(alpha = 0.75f), Offset(0f, 680f * sy), Offset(w, 560f * sy), 3.dp.toPx())
            }

            else -> {
                // pulse: Blueprint Crosshair + Concentric Rings
                drawRect(if (isDuo) pal.navyDeep else Color(0xFF070C1E))
                val c1 = if (isDuo) pal.cobalt else Color(0xFF1E46B8)
                val c2 = if (isDuo) pal.accent2 else Color(0xFFC8FF2E)
                val c3 = if (isDuo) pal.orange else Color(0xFFFF5A1F)
                val center = Offset(w * 0.5f, h * 0.56f)
                for (r in listOf(70f, 140f, 210f, 280f)) {
                    drawCircle(c1.copy(alpha = 0.55f), radius = r * sx, center = center, style = Stroke(width = 2.dp.toPx()))
                }
                drawLine(c2.copy(alpha = 0.40f), Offset(center.x, 0f), Offset(center.x, h), 1.5.dp.toPx())
                drawLine(c2.copy(alpha = 0.40f), Offset(0f, center.y), Offset(w, center.y), 1.5.dp.toPx())
                drawCircle(c3, radius = 14f * sx, center = center)
            }
        }

        // Treatment overlay: Scrim / Duotone / +Grid
        drawRect(pal.navyDeep.copy(alpha = dimAlpha.coerceIn(0f, 0.85f)))
        if (wallMode == WallpaperMode.GRID) {
            val step = 20.dp.toPx()
            val gColor = Color.White.copy(alpha = 0.08f)
            var gx = 0f
            while (gx < w) { drawLine(gColor, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx()); gx += step }
            var gy = 0f
            while (gy < h) { drawLine(gColor, Offset(0f, gy), Offset(w, gy), 1.dp.toPx()); gy += step }
        }
    }
}

/** Draw 4 Y2K L-shaped corner brackets (.brc-corner) + subtle showcase grid inside Hero Stage */
fun DrawScope.drawStageGridAndCorners(accent: Color, gridColor: Color) {
    val step = 22.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        y += step
    }
    val len = 10.dp.toPx()
    val pad = 5.dp.toPx()
    val sw = 2.dp.toPx()
    // Top-left
    drawLine(accent, Offset(pad, pad), Offset(pad + len, pad), sw)
    drawLine(accent, Offset(pad, pad), Offset(pad, pad + len), sw)
    // Top-right
    drawLine(accent, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), sw)
    drawLine(accent, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw)
    // Bottom-left
    drawLine(accent, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), sw)
    drawLine(accent, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), sw)
    // Bottom-right
    drawLine(accent, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), sw)
    drawLine(accent, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), sw)
}

/**
 * 1:1 Preset-Specific Full-Height Title Bar & Home S-Bar Ornaments
 */
fun DrawScope.drawPresetTitleOrnament(
    presetId: String,
    cobalt: Color,
    orange: Color,
    accent2: Color,
    startX: Float,
    topY: Float,
    availW: Float,
    availH: Float
) {
    if (availW < 24f || availH < 12f) return
    val sx = (availW / 130f).coerceAtMost(availH / 40f * 1.15f)
    val sy = availH / 56f

    when (presetId) {
        "slid3" -> {
            drawPath(Path().apply {
                moveTo(startX + 8f * sx, topY + availH)
                lineTo(startX + 32f * sx, topY)
                lineTo(startX + 48f * sx, topY)
                lineTo(startX + 24f * sx, topY + availH)
                close()
            }, orange.copy(alpha = 0.62f))
            drawPath(Path().apply {
                moveTo(startX + 32f * sx, topY + availH)
                lineTo(startX + 56f * sx, topY)
                lineTo(startX + 64f * sx, topY)
                lineTo(startX + 40f * sx, topY + availH)
                close()
            }, accent2.copy(alpha = 0.90f))
            for (cIdx in 0..1) {
                val cx = startX + (64f + cIdx * 15f) * sx
                val cy = topY + 18f * sy
                drawPath(Path().apply {
                    moveTo(cx + 4f * sx, cy)
                    lineTo(cx + 14f * sx, cy)
                    lineTo(cx + 18f * sx, cy + 10f * sy)
                    lineTo(cx + 10f * sx, cy + 20f * sy)
                    lineTo(cx, cy + 20f * sy)
                    lineTo(cx + 7f * sx, cy + 10f * sy)
                    close()
                }, accent2.copy(alpha = 0.88f))
            }
        }
        "acid" -> {
            drawPath(Path().apply {
                moveTo(startX + 4f * sx, topY + availH)
                lineTo(startX + 26f * sx, topY)
                lineTo(startX + 38f * sx, topY)
                lineTo(startX + 16f * sx, topY + availH)
                close()
            }, accent2.copy(alpha = 0.88f))
            drawPath(Path().apply {
                moveTo(startX + 24f * sx, topY + availH)
                lineTo(startX + 46f * sx, topY)
                lineTo(startX + 52f * sx, topY)
                lineTo(startX + 30f * sx, topY + availH)
                close()
            }, accent2.copy(alpha = 0.45f))
            for (cIdx in 0..2) {
                val cx = startX + (56f + cIdx * 15f) * sx
                val cy = topY + 16f * sy
                drawPath(Path().apply {
                    moveTo(cx + 4f * sx, cy)
                    lineTo(cx + 14f * sx, cy)
                    lineTo(cx + 19f * sx, cy + 12f * sy)
                    lineTo(cx + 11f * sx, cy + 24f * sy)
                    lineTo(cx + 1f * sx, cy + 24f * sy)
                    lineTo(cx + 8f * sx, cy + 12f * sy)
                    close()
                }, accent2.copy(alpha = 0.92f))
            }
        }
        "wipeout" -> {
            for (i in 0..3) {
                val ox = startX + (10f + i * 16f) * sx
                drawLine(
                    color = orange.copy(alpha = 0.72f),
                    start = Offset(ox, topY + availH),
                    end = Offset(ox + 24f * sx, topY),
                    strokeWidth = 3.5.dp.toPx()
                )
            }
            drawRect(
                color = accent2.copy(alpha = 0.88f),
                topLeft = Offset(startX + 80f * sx, topY + 24f * sy),
                size = Size(32f * sx, 6f * sy)
            )
        }
        "minimal" -> {
            val midY = topY + availH * 0.5f
            drawLine(accent2.copy(alpha = 0.58f), Offset(startX + 8f * sx, midY), Offset(startX + 84f * sx, midY), 2.dp.toPx())
            drawCircle(orange.copy(alpha = 0.92f), radius = 4.dp.toPx(), center = Offset(startX + 96f * sx, midY))
        }
        "amoled" -> {
            val midY = topY + availH * 0.5f
            drawLine(accent2.copy(alpha = 0.75f), Offset(startX + 6f * sx, midY), Offset(startX + 70f * sx, midY), 1.5.dp.toPx())
            val dCx = startX + 86f * sx
            val dR = 11f * sy
            drawPath(Path().apply {
                moveTo(dCx, midY - dR)
                lineTo(dCx + dR, midY)
                lineTo(dCx, midY + dR)
                lineTo(dCx - dR, midY)
                close()
            }, orange, style = Stroke(width = 2.dp.toPx()))
            drawCircle(accent2, radius = 2.8.dp.toPx(), center = Offset(dCx, midY))
        }
        "compact" -> {
            val by = topY + 18f * sy
            val bh = 18f * sy
            drawRoundRect(orange.copy(alpha = 0.85f), Offset(startX + 10f * sx, by), Size(14f * sx, bh), CornerRadius(2.dp.toPx()))
            drawRoundRect(accent2.copy(alpha = 0.92f), Offset(startX + 30f * sx, by), Size(14f * sx, bh), CornerRadius(2.dp.toPx()))
            drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(startX + 50f * sx, by), Size(14f * sx, bh), CornerRadius(2.dp.toPx()))
        }
        else -> {
            val midY = topY + availH * 0.5f
            drawPath(Path().apply {
                moveTo(startX + 18f * sx, topY + 10f * sy)
                lineTo(startX + 8f * sx, topY + 10f * sy)
                lineTo(startX + 8f * sx, topY + 46f * sy)
                lineTo(startX + 18f * sx, topY + 46f * sy)
            }, accent2.copy(alpha = 0.82f), style = Stroke(width = 2.dp.toPx()))
            var dx = startX + 24f * sx
            while (dx < startX + 80f * sx) {
                drawLine(Color.White.copy(alpha = 0.62f), Offset(dx, midY), Offset(dx + 6f * sx, midY), 2.dp.toPx())
                dx += 12f * sx
            }
            drawPath(Path().apply {
                moveTo(startX + 86f * sx, topY + 10f * sy)
                lineTo(startX + 96f * sx, topY + 10f * sy)
                lineTo(startX + 96f * sx, topY + 46f * sy)
                lineTo(startX + 86f * sx, topY + 46f * sy)
            }, orange.copy(alpha = 0.88f), style = Stroke(width = 2.dp.toPx()))
        }
    }
}

/**
 * 1:1 Non-Stretching 3-Slice SLID3 S-Bar ("menu") with Exact Preset Ornament
 */
@Composable
fun Slid3SwooshBar(
    title: String = "menu",
    presetId: String = "slid3",
    onOpenHub: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val scaleY = h / 64f
            val leftW = (132f * scaleY).coerceAtMost(w * 0.42f)
            val sx = leftW / 132f
            val rightW = (34f * scaleY).coerceAtMost(w * 0.14f)
            val rx = rightW / 34f
            val rightStart = w - rightW

            val cobaltPath = Path().apply {
                moveTo(0f, 44f * scaleY)
                lineTo(68f * sx, 44f * scaleY)
                cubicTo(90f * sx, 44f * scaleY, 96f * sx, 24f * scaleY, 118f * sx, 24f * scaleY)
                lineTo(w, 24f * scaleY)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(cobaltPath, color = pal.cobalt)

            val ornStart = 178.dp.toPx()
            val ornEnd = (w - (if (onOpenSettings != null) 88.dp.toPx() else 54.dp.toPx())).coerceAtLeast(ornStart)
            drawPresetTitleOrnament(
                presetId = presetId,
                cobalt = pal.cobalt,
                orange = pal.orange,
                accent2 = pal.accent2,
                startX = ornStart,
                topY = 24f * scaleY,
                availW = ornEnd - ornStart,
                availH = h - 24f * scaleY
            )

            val whiteRibbon = Path().apply {
                moveTo(0f, 36f * scaleY)
                quadraticTo(0f, 16f * scaleY, 20f * sx, 16f * scaleY)
                lineTo(rightStart + 12f * rx, 16f * scaleY)
                quadraticTo(w, 16f * scaleY, w, 0f)
                lineTo(w, 24f * scaleY)
                lineTo(118f * sx, 24f * scaleY)
                cubicTo(96f * sx, 24f * scaleY, 90f * sx, 44f * scaleY, 68f * sx, 44f * scaleY)
                lineTo(0f, 44f * scaleY)
                close()
            }
            drawPath(whiteRibbon, color = Color.White)

            val triCx = 36f * sx
            val triCy = 30f * scaleY
            val tri = Path().apply {
                moveTo(triCx - 8.dp.toPx(), triCy)
                lineTo(triCx + 6.dp.toPx(), triCy - 7.5.dp.toPx())
                lineTo(triCx + 6.dp.toPx(), triCy + 7.5.dp.toPx())
                close()
            }
            drawPath(tri, color = pal.orange)
        }

        // Left pocket click target -> Notif Hub
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 14.dp)
                .width(78.dp)
                .height(34.dp)
                .clickable(onClick = onOpenHub)
        )

        Text(
            text = title.lowercase(),
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 20.sp,
            letterSpacing = 1.8.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 104.dp, bottom = 7.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 6.dp)
        ) {
            if (onOpenSettings != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 30.dp, height = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.cobalt)
                        .border(1.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenSettings)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 34.dp, height = 28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(pal.cobalt)
                    .border(1.5.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenSearch)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** 1:1 SLID3 Clean Sub-Header with Preset-Specific Full-Height Ornament */
@Composable
fun Slid3SubHeader(
    title: String,
    bracketStatus: String,
    presetId: String = "slid3",
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    rightContent: (@Composable RowScope.() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null
) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(pal.cobalt)
            .statusBarsPadding()
            .height(52.dp)
            .let { if (onTitleClick != null) it.clickable(onClick = onTitleClick) else it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ornStart = 128.dp.toPx()
            val ornEnd = (size.width - 104.dp.toPx()).coerceAtLeast(ornStart)
            drawPresetTitleOrnament(
                presetId = presetId,
                cobalt = pal.cobalt,
                orange = pal.orange,
                accent2 = pal.accent2,
                startX = ornStart,
                topY = 0f,
                availW = ornEnd - ornStart,
                availH = size.height
            )
            drawLine(
                Color.White,
                Offset(0f, size.height - 1.dp.toPx()),
                Offset(size.width, size.height - 1.dp.toPx()),
                2.dp.toPx()
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 19.sp,
                    letterSpacing = 1.4.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (rightContent != null) {
                    rightContent()
                }
                Text(
                    text = "[ $bracketStatus ]",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    modifier = Modifier
                        .background(pal.navyDeep.copy(alpha = 0.88f), RoundedCornerShape(4.dp))
                        .border(1.dp, pal.accent2.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/** Crisp Vector Sun+Cloud / Rain Weather Icon (ZERO emojis!) */
@Composable
fun Slid3WeatherIcon(
    weatherCode: Int,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val s = w / 24f

        if (weatherCode <= 2) {
            drawCircle(
                color = Color(0xFFFCD34D),
                radius = 4.2f * s,
                center = Offset(9f * s, 9f * s)
            )
        }
        if (weatherCode >= 1) {
            drawRoundRect(
                color = Color(0xFFBAE6FD),
                topLeft = Offset(6.5f * s, 11.5f * s),
                size = Size(14f * s, 7.2f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s)
            )
            drawCircle(Color(0xFFBAE6FD), radius = 4.2f * s, center = Offset(11.5f * s, 11.5f * s))
            drawCircle(Color(0xFFBAE6FD), radius = 3.2f * s, center = Offset(16.2f * s, 12.2f * s))
        }
        if (weatherCode >= 51) {
            val rainColor = Color(0xFF38BDF8)
            drawLine(rainColor, Offset(9.5f * s, 19.5f * s), Offset(8.2f * s, 22.8f * s), strokeWidth = 1.6f * s)
            drawLine(rainColor, Offset(14f * s, 19.5f * s), Offset(12.7f * s, 22.8f * s), strokeWidth = 1.6f * s)
            drawLine(rainColor, Offset(18.5f * s, 19.5f * s), Offset(17.2f * s, 22.8f * s), strokeWidth = 1.6f * s)
        }
    }
}

val SLID3_CAT_ICON_KEYS = listOf("chat", "music", "briefcase", "spark", "wallet", "wrench", "gamepad", "star", "heart", "book")

/** Crisp Category Folder Vector Icon matching HTML catIconSVG() (ZERO emojis!) */
fun categoryIconVector(catName: String, customIconKey: String? = null): ImageVector {
    when (customIconKey?.lowercase()) {
        "chat" -> return Icons.Rounded.ChatBubbleOutline
        "music" -> return Icons.Rounded.MusicNote
        "briefcase" -> return Icons.Rounded.WorkOutline
        "spark" -> return Icons.Rounded.Bolt
        "wallet" -> return Icons.Rounded.AccountBalanceWallet
        "wrench" -> return Icons.Rounded.Build
        "gamepad" -> return Icons.Rounded.SportsEsports
        "star" -> return Icons.Rounded.StarOutline
        "heart" -> return Icons.Rounded.FavoriteBorder
        "book" -> return Icons.Rounded.MenuBook
    }
    val u = catName.uppercase()
    return when {
        u == "SEMUA" -> Icons.Rounded.GridView
        "KOMUNIKASI" in u || "CHAT" in u -> Icons.Rounded.ChatBubbleOutline
        "MEDIA" in u || "MUSIK" in u -> Icons.Rounded.MusicNote
        "PRODUKTIVITAS" in u || "KERJA" in u -> Icons.Rounded.WorkOutline
        "KREATIF" in u || "SOSIAL" in u -> Icons.Rounded.Bolt
        "KEUANGAN" in u || "WALLET" in u -> Icons.Rounded.AccountBalanceWallet
        "GAME" in u -> Icons.Rounded.SportsEsports
        "UTILITAS" in u || "ALAT" in u -> Icons.Rounded.Build
        else -> Icons.Rounded.Folder
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color =
    Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )

/** Clean Flat Y2K Bottom Thumb Deck */
@Composable
fun Slid3FlatDeck(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalSlid3Palette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pal.navyDeep.copy(alpha = 0.96f))
            .navigationBarsPadding()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.85f)))
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), content = content)
    }
}

/** Density-aware Chamfered Y2K Folder Shape */
fun slid3ChamferShape(cutDp: Dp = 12.dp): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { cutDp.toPx() }.coerceAtMost(minOf(size.width, size.height) * 0.45f)
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width - c, 0f)
            lineTo(size.width, c)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Density-aware Slanted Parallelogram Shape matching HTML .brc-list-row & .brc-msg-shell */
fun slid3SlantedShape(
    skewPx: Float = 14f,
    flushLeft: Boolean = false,
    flushRight: Boolean = false
): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val skew = (skewPx / 2.5f * density.density).coerceAtMost(size.width * 0.25f)
        val path = Path().apply {
            when {
                flushLeft -> {
                    moveTo(0f, 0f)
                    lineTo(size.width - skew, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                flushRight -> {
                    moveTo(skew, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                else -> {
                    moveTo(skew, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width - skew, size.height)
                    lineTo(0f, size.height)
                    close()
                }
            }
        }
        return Outline.Generic(path)
    }
}

/** Real App Icon Renderer with ORIGINAL / MONO / OUTLINE visual modes */
@Composable
fun Slid3AppIcon(
    bitmap: ImageBitmap?,
    fallbackLetter: String,
    iconStyle: IconStyleMode,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                when (iconStyle) {
                    IconStyleMode.OUTLINE -> Color.Transparent
                    IconStyleMode.MONO -> pal.navyDeep
                    IconStyleMode.ORIGINAL -> pal.navyDeep.copy(alpha = 0.55f)
                }
            )
            .border(
                width = if (iconStyle == IconStyleMode.OUTLINE) 1.5.dp else 1.dp,
                color = if (iconStyle == IconStyleMode.OUTLINE) pal.accent2 else Color.White.copy(alpha = 0.30f),
                shape = shape
            )
    ) {
        if (bitmap != null) {
            val filter = when (iconStyle) {
                IconStyleMode.MONO -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                IconStyleMode.OUTLINE -> ColorFilter.tint(pal.accent2, BlendMode.SrcAtop)
                IconStyleMode.ORIGINAL -> null
            }
            Image(
                bitmap = bitmap,
                contentDescription = null,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize().padding(3.dp)
            )
        } else {
            Text(
                text = fallbackLetter.take(1).uppercase(),
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

/** Micro Barcode Motif */
@Composable
fun Slid3MicroBarcode(modifier: Modifier = Modifier, color: Color = Color.White.copy(alpha = 0.72f)) {
    Canvas(modifier = modifier.width(46.dp).height(12.dp)) {
        val widths = floatArrayOf(2f, 1f, 3f, 1f, 1f, 2f, 3f, 1f, 2f, 1f, 3f, 2f)
        var x = 0f
        widths.forEachIndexed { idx, w ->
            val px = w * 1.6f
            if (idx % 2 == 0) drawRect(color, Offset(x, 0f), Size(px, size.height))
            x += px + 1.4f
        }
    }
}

/** Clean VISEGU Watermark Footer */
@Composable
fun Slid3ViseguWatermark(
    onOpenPortfolio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .background(pal.navyDeep, RoundedCornerShape(6.dp))
            .border(1.5.dp, pal.orange, RoundedCornerShape(6.dp))
            .clickable(onClick = onOpenPortfolio)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BY VISEGU / SLID3",
                    color = pal.accent2,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "DEV // SYS · v1.0.0",
                    color = pal.ink,
                    fontFamily = pal.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    modifier = Modifier
                        .background(pal.orange, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Text(
                text = "vickysegu.github.io",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Slid3MicroBarcode(color = pal.accent2.copy(alpha = 0.85f))
    }
}

/** Y2K Slanted Cyber-Toast HUD (#y2k-hint-popup) */
data class Slid3HintMessage(
    val id: Long,
    val tag: String,
    val text: String,
    val tone: String = "ok",
    val durationMs: Long = 2200L
)

@Composable
fun Slid3Y2kHintPopup(
    hint: Slid3HintMessage?,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val progress = remember(hint?.id) { Animatable(1f) }
    LaunchedEffect(hint?.id) {
        if (hint != null) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = hint.durationMs.toInt(), easing = LinearEasing)
            )
        }
    }
    val ledPulse by rememberInfiniteTransition(label = "hintLed").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "hintLedAlpha"
    )

    AnimatedVisibility(
        visible = hint != null,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(150)),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        val current = hint ?: return@AnimatedVisibility
        val accent = when (current.tone) {
            "err" -> Color(0xFFFF4D4F)
            "warn" -> Color(0xFFFBBF24)
            "info" -> Color(0xFF38BDF8)
            "accent" -> pal.orange
            else -> pal.accent2
        }
        val shape = slid3SlantedShape(skewPx = 12f, flushRight = true)
        Column(
            modifier = Modifier
                .widthIn(min = 180.dp, max = 300.dp)
                .clip(shape)
                .background(pal.navyDeep.copy(alpha = 0.96f))
                .border(1.5.dp, accent.copy(alpha = 0.90f), shape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = ledPulse))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = current.tag.uppercase(),
                        color = accent,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1
                    )
                    Text(
                        text = current.text,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(accent)
            )
        }
    }
}

/** 170ms Diagonal Scanline Sweep Overlay (#brc-scan-wipe) */
@Composable
fun Slid3ScanWipeOverlay(
    triggerId: Long,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0L) {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(170, easing = LinearEasing))
        }
    }
    val p = sweep.value
    if (triggerId > 0L && p < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val bandW = size.width * 0.28f
            val x = -bandW + (size.width + bandW * 2f) * p
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        pal.accent2.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    startX = x,
                    endX = x + bandW
                ),
                topLeft = Offset(x, 0f),
                size = Size(bandW, size.height)
            )
        }
    }
}

/** 180ms Radial App Launch Flash Overlay (#brc-launch-flash) */
@Composable
fun Slid3LaunchFlashOverlay(
    triggerId: Long,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val alphaAnim = remember { Animatable(0f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0L) {
            alphaAnim.snapTo(0.45f)
            alphaAnim.animateTo(0f, tween(180, easing = LinearEasing))
        }
    }
    val a = alphaAnim.value
    if (a > 0.01f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = a),
                        pal.accent2.copy(alpha = a * 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.75f
                )
            )
        }
    }
}
