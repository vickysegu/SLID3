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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vickysegu.slid3.model.IconStyleMode
import com.vickysegu.slid3.ui.theme.LocalSlid3Palette

/** Pure Flat Y2K striped background + optional CRT scanline overlay (zero blur) */
@Composable
fun Slid3StripedBackdrop(modifier: Modifier = Modifier) {
    val pal = LocalSlid3Palette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(pal.navyBg)
        val stripeColor = Color.White.copy(alpha = 0.045f + pal.scanlineAlpha * 0.35f)
        val step = 6.dp.toPx()
        val bar = 3.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawRect(stripeColor, topLeft = Offset(0f, y), size = androidx.compose.ui.geometry.Size(size.width, bar))
            y += step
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

/**
 * 1:1 Non-Stretching 3-Slice SLID3 S-Bar ("menu"):
 * Fixed left pocket with clickable orange ◀ triangle -> opens Notif Hub,
 * fluid middle 8dp white stripe, and concave upward-curving right tail + [🔍] button.
 */
@Composable
fun Slid3SwooshBar(
    modifier: Modifier = Modifier,
    title: String = "menu",
    onOpenHub: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val pal = LocalSlid3Palette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(pal.cobalt)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDiagonalMotif()
            val w = size.width
            val h = size.height
            val stripeY = 14.dp.toPx()
            val stripeH = 8.dp.toPx()
            val leftW = 128.dp.toPx()
            val rightTail = 34.dp.toPx()

            // White top-left rounded shoulder + pocket + smooth S-curve + middle stripe + right concave tail
            val whitePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(leftW * 0.42f, 0f)
                cubicTo(leftW * 0.66f, 0f, leftW * 0.72f, stripeY, leftW, stripeY)
                lineTo(w - rightTail, stripeY)
                cubicTo(w - rightTail * 0.35f, stripeY, w - 4.dp.toPx(), 6.dp.toPx(), w, 0f)
                lineTo(w, stripeY + stripeH)
                cubicTo(w - rightTail * 0.35f, stripeY + stripeH, w - rightTail * 0.65f, stripeY + stripeH, w - rightTail, stripeY + stripeH)
                lineTo(leftW, stripeY + stripeH)
                cubicTo(leftW * 0.76f, stripeY + stripeH, leftW * 0.68f, h, leftW * 0.44f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(whitePath, color = Color.White)

            // Inner cobalt lower base under middle & right
            val pocketCut = Path().apply {
                moveTo(10.dp.toPx(), 10.dp.toPx())
                lineTo(leftW * 0.42f, 10.dp.toPx())
                cubicTo(leftW * 0.58f, 10.dp.toPx(), leftW * 0.62f, h - 10.dp.toPx(), leftW * 0.40f, h - 10.dp.toPx())
                lineTo(10.dp.toPx(), h - 10.dp.toPx())
                close()
            }
            drawPath(pocketCut, color = Color.White)

            // Clickable Orange ◀ Triangle inside the left white pocket
            val triCx = 30.dp.toPx()
            val triCy = h * 0.5f
            val tri = Path().apply {
                moveTo(triCx - 9.dp.toPx(), triCy)
                lineTo(triCx + 7.dp.toPx(), triCy - 9.dp.toPx())
                lineTo(triCx + 7.dp.toPx(), triCy + 9.dp.toPx())
                close()
            }
            drawPath(tri, color = pal.orange)
        }

        // Left pocket click target -> Notif Hub
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(72.dp)
                .fillMaxHeight()
                .clickable(onClick = onOpenHub)
        )

        // Centered-left "menu" title
        Text(
            text = title,
            color = Color.White,
            fontFamily = pal.displayFont,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = 20.sp,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 112.dp, bottom = 5.dp)
        )

        // Right [🔍] Search button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 5.dp)
                .size(30.dp)
                .background(pal.navyDeep, RoundedCornerShape(4.dp))
                .border(1.5.dp, Color.White, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenSearch)
        ) {
            Icon(Icons.Default.Search, contentDescription = "Cari", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

/** Clean Flat Y2K Sub-Header with 1-tone dark diagonal lines + Kinetic TDR bracketed status */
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
            .background(pal.cobalt)
            .statusBarsPadding()
            .height(50.dp)
            .let { if (onTitleClick != null) it.clickable(onClick = onTitleClick) else it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDiagonalMotif()
            drawLine(Color.White, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx())
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = title.uppercase(),
                color = Color.White,
                fontFamily = pal.displayFont,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 17.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "[ $bracketStatus ]",
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier = Modifier
                    .background(pal.navyDeep, RoundedCornerShape(3.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

/** Clean Flat Bottom Console Deck with crisp white top border */
@Composable
fun Slid3FlatDeck(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalSlid3Palette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pal.navyDeep)
            .border(width = 0.dp, color = Color.Transparent)
            .navigationBarsPadding()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(Color.White.copy(alpha = 0.88f)))
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), content = content)
    }
}

/** Chamfered 12dp Y2K Folder Shape (calm top-right bevel) */
fun slid3ChamferShape(cutDp: Dp = 12.dp) = GenericShape { size, layoutDirection ->
    val cut = (cutDp.value * 2.6f).coerceAtMost(size.minDimension * 0.35f)
    moveTo(0f, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, cut)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

/** Renders an app ImageBitmap honoring ORIGINAL / MONO / OUTLINE style */
@Composable
fun Slid3AppIcon(
    bitmap: ImageBitmap?,
    fallbackLetter: String,
    iconStyle: IconStyleMode,
    size: Dp = 36.dp
) {
    val pal = LocalSlid3Palette.current
    val filter = when (iconStyle) {
        IconStyleMode.ORIGINAL -> null
        IconStyleMode.MONO -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        IconStyleMode.OUTLINE -> ColorFilter.tint(Color.White, BlendMode.SrcIn)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(if (bitmap == null) pal.cobalt else Color.Transparent)
            .border(
                width = if (iconStyle == IconStyleMode.OUTLINE) 1.5.dp else 0.dp,
                color = if (iconStyle == IconStyleMode.OUTLINE) Color.White else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = fallbackLetter,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize().padding(if (iconStyle == IconStyleMode.OUTLINE) 4.dp else 0.dp)
            )
        } else {
            Text(
                text = fallbackLetter.take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.44f).sp
            )
        }
    }
}

/** 1-Color Kinetic TDR Micro-Barcode */
@Composable
fun Slid3MicroBarcode(modifier: Modifier = Modifier, color: Color = Color.White.copy(alpha = 0.72f)) {
    val widths = listOf(2f, 4f, 1.5f, 3f, 1.5f, 5f, 2f, 1.5f, 3.5f, 2f, 4f, 1.5f, 2.5f)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier.height(14.dp)) {
        widths.forEach { w ->
            Box(modifier = Modifier.width(w.dp).fillMaxHeight().background(color))
        }
    }
}

/**
 * Cool Pure Flat Y2K / Kinetic TDR Creator Watermark Badge: VISEGU -> https://vickysegu.github.io
 */
@Composable
fun Slid3ViseguWatermark(
    onOpenPortfolio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSlid3Palette.current
    val shape = RoundedCornerShape(pal.cornerRadiusDp.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .background(pal.navyDeep, shape)
            .border(1.5.dp, pal.orange, shape)
            .clickable(onClick = onOpenPortfolio)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .background(pal.orange, RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "DEV // SYS",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        )
                    }
                    Text(
                        text = "VISEGU",
                        color = Color.White,
                        fontFamily = pal.displayFont,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        letterSpacing = 2.4.sp
                    )
                }
                Text(
                    text = "vickysegu.github.io ↗",
                    color = pal.cyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Slid3MicroBarcode(color = Color.White.copy(alpha = 0.8f))
                Text(
                    text = "[SLID3 OS v7.14]",
                    color = Color.White.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp
                )
            }
        }
    }
}
