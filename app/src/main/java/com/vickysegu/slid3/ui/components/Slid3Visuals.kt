package com.vickysegu.slid3.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.IconStyleMode
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

/** 1:1 SLID3 Obsidian Navy + 22dp Crisp Technical Grid + Radial Cobalt Glow + Optional Scanlines */
@Composable
fun Slid3StripedBackdrop(modifier: Modifier = Modifier) {
    val pal = LocalSlid3Palette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(pal.navyBg)

        // Subtle radial cobalt glow in top-right (skipped on pure AMOLED black)
        if (pal.navyBg != Color.Black) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        pal.cobalt.copy(alpha = 0.42f),
                        pal.navyBg.copy(alpha = 0.0f)
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.10f),
                    radius = size.maxDimension * 0.65f
                )
            )
        }

        // Crisp 22dp technical grid matching prototype CSS
        val gridStep = 22.dp.toPx()
        val gridColor = if (pal.navyBg == Color.Black) {
            pal.accent2.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.045f)
        }
        val stroke = 1.dp.toPx()
        var gx = 0f
        while (gx < size.width) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = stroke)
            gx += gridStep
        }
        var gy = 0f
        while (gy < size.height) {
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = stroke)
            gy += gridStep
        }

        // Subtle CRT scanlines controlled by user slider
        if (pal.scanlineAlpha > 0.01f) {
            val scanColor = Color.White.copy(alpha = (pal.scanlineAlpha * 0.22f).coerceIn(0f, 0.09f))
            val step = 6.dp.toPx()
            val bar = 2.dp.toPx()
            var sy = 0f
            while (sy < size.height) {
                drawRect(scanColor, topLeft = Offset(0f, sy), size = Size(size.width, bar))
                sy += step
            }
        }
    }
}

/** 1-tone dark thin diagonal lines (used inside S-Bar & SubHeaders) */
fun DrawScope.drawDiagonalMotif(color: Color = Color.Black.copy(alpha = 0.14f)) {
    val spacing = 14.dp.toPx()
    val stroke = 2.dp.toPx()
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(
            color = color,
            start = Offset(x, size.height),
            end = Offset(x + size.height, 0f),
            strokeWidth = stroke
        )
        x += spacing
    }
}

/** 4-Corner Acid Lime HUD Brackets matching .brc-corner in SLID3 prototype */
@Composable
fun Slid3HudCorners(
    modifier: Modifier = Modifier,
    color: Color = LocalSlid3Palette.current.accent2,
    cornerSize: Dp = 12.dp,
    strokeWidth: Dp = 2.dp
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val len = cornerSize.toPx()
        val sw = strokeWidth.toPx()
        val pad = 6.dp.toPx()
        val w = size.width
        val h = size.height

        // Top-Left
        drawLine(color, Offset(pad, pad), Offset(pad + len, pad), sw)
        drawLine(color, Offset(pad, pad), Offset(pad, pad + len), sw)
        // Top-Right
        drawLine(color, Offset(w - pad, pad), Offset(w - pad - len, pad), sw)
        drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), sw)
        // Bottom-Left
        drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), sw)
        drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - len), sw)
        // Bottom-Right
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), sw)
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), sw)
    }
}

/**
 * 1:1 Non-Stretching 3-Slice SLID3 S-Bar ("menu"):
 * Exact Bezier match of prototype SVG:
 *   Left 132x64: White pocket + smooth S-curve + Cobalt lower base
 *   Middle: 8dp White stripe over Cobalt lower bar + geometric ornament
 *   Right 34x64: Concave upward-curving right tail + glossy [Search] button
 */
@Composable
fun Slid3SwooshBar(
    title: String = "menu",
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
            val leftW = (132f * scaleY).coerceAtMost(w * 0.45f)
            val sx = leftW / 132f
            val rightW = (34f * scaleY).coerceAtMost(w * 0.14f)
            val rx = rightW / 34f
            val rightStart = w - rightW

            // 1. Lower Cobalt Body across all 3 slices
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

            // Subtle geometric ornament slashes inside cobalt bar (matching slid3-hdr-ornament)
            val ornStart = leftW + 76.dp.toPx()
            val ornEnd = (w - 58.dp.toPx()).coerceAtLeast(ornStart)
            var ox = ornStart
            var idx = 0
            while (ox < ornEnd - 10.dp.toPx()) {
                val barColor = when (idx % 3) {
                    0 -> pal.accent2.copy(alpha = 0.24f)
                    1 -> Color.White.copy(alpha = 0.16f)
                    else -> pal.orange.copy(alpha = 0.24f)
                }
                val slash = Path().apply {
                    moveTo(ox, h)
                    lineTo(ox + 10.dp.toPx(), 24f * scaleY)
                    lineTo(ox + 16.dp.toPx(), 24f * scaleY)
                    lineTo(ox + 6.dp.toPx(), h)
                    close()
                }
                drawPath(slash, color = barColor)
                ox += 16.dp.toPx()
                idx++
            }

            // 2. Crisp White S-Curve Ribbon + Left Pocket + Right Concave Tail
            val whiteRibbon = Path().apply {
                // Left rounded pocket top-left: M0,36 Q0,16 20,16 L132,16
                moveTo(0f, 36f * scaleY)
                quadraticTo(0f, 16f * scaleY, 20f * sx, 16f * scaleY)
                lineTo(rightStart + 12f * rx, 16f * scaleY)
                // Right concave tail curving up to top-right: Q34,16 34,0
                quadraticTo(w, 16f * scaleY, w, 0f)
                lineTo(w, 24f * scaleY)
                lineTo(118f * sx, 24f * scaleY)
                // Smooth S-curve down to y=44
                cubicTo(96f * sx, 24f * scaleY, 90f * sx, 44f * scaleY, 68f * sx, 44f * scaleY)
                lineTo(0f, 44f * scaleY)
                close()
            }
            drawPath(whiteRibbon, color = Color.White)

            // 3. Bottom subtle Acid Lime hairline under bar
            drawLine(
                color = pal.accent2.copy(alpha = 0.45f),
                start = Offset(0f, h - 1.dp.toPx()),
                end = Offset(w, h - 1.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )

            // 4. Clickable Cyber Orange left-pointing triangle inside the left white pocket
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

        // Centered-left "menu" title in lowercase bold italic Chakra Petch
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

        // Glossy Y2K [Settings] + [Search] buttons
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(pal.cobalt.copy(alpha = 0.95f), pal.navyDeep)
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenSettings)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 34.dp, height = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(pal.cobalt.copy(alpha = 0.95f), pal.navyDeep)
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenSearch)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Cari", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** 1:1 SLID3 Clean Sub-Header with Cobalt gradient, diagonal motif, and Acid Lime bottom border */
@Composable
fun Slid3SubHeader(
    title: String,
    bracketStatus: String,
    modifier: Modifier = Modifier,
    onTitleClick: (() -> Unit)? = null
) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(pal.cobalt, lerpColor(pal.cobalt, pal.navyDeep, 0.42f))
                )
            )
            .statusBarsPadding()
            .height(52.dp)
            .let { if (onTitleClick != null) it.clickable(onClick = onTitleClick) else it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDiagonalMotif()
            drawLine(
                pal.accent2,
                Offset(0f, size.height - 1.25.dp.toPx()),
                Offset(size.width, size.height - 1.25.dp.toPx()),
                2.5.dp.toPx()
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = title.lowercase(),
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 19.sp,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "[ $bracketStatus ]",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                modifier = Modifier
                    .background(pal.navyDeep.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .border(1.dp, pal.accent2.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color =
    Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )

/** Clean Bottom Console Deck with Acid Lime top hairline */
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
        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(pal.accent2.copy(alpha = 0.35f)))
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), content = content)
    }
}

/** Chamfered 12dp Y2K Folder Shape */
fun slid3ChamferShape(cutDp: Dp = 12.dp) = GenericShape { size, _ ->
    val c = cutDp.value * 2.5f
    moveTo(0f, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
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
                    IconStyleMode.ORIGINAL -> pal.navyDeep.copy(alpha = 0.45f)
                }
            )
            .border(
                width = if (iconStyle == IconStyleMode.OUTLINE) 1.5.dp else 1.dp,
                color = if (iconStyle == IconStyleMode.OUTLINE) pal.accent2 else Color.White.copy(alpha = 0.28f),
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
            .background(pal.navyDeep, RoundedCornerShape(8.dp))
            .border(1.dp, pal.accent2.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenPortfolio)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Column {
            Text(
                text = "BY VISEGU · SLID3",
                color = pal.accent2,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "vickysegu.github.io",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Slid3MicroBarcode(color = pal.accent2.copy(alpha = 0.8f))
    }
}
