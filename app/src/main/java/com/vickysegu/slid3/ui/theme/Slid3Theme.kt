package com.vickysegu.slid3.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import com.vickysegu.slid3.model.FontStyleMode
import com.vickysegu.slid3.model.LauncherStateData

@Immutable
data class Slid3PaletteTokens(
    val cobalt: Color,
    val orange: Color,
    val navyBg: Color,
    val navyDeep: Color,
    val surfaceCard: Color,
    val modalBg: Color,
    val cyan: Color,
    val hardShadowDp: Float,
    val cornerRadiusDp: Float,
    val scanlineAlpha: Float,
    val displayFont: FontFamily,
    val bodyFont: FontFamily
)

val LocalSlid3Palette = staticCompositionLocalOf {
    Slid3PaletteTokens(
        cobalt = Color(0xFF2E53A8),
        orange = Color(0xFFE86A28),
        navyBg = Color(0xFF151A48),
        navyDeep = Color(0xFF0B0F36),
        surfaceCard = Color(0xFF192361),
        modalBg = Color(0xFF0F143F),
        cyan = Color(0xFF38BDF8),
        hardShadowDp = 4f,
        cornerRadiusDp = 6f,
        scanlineAlpha = 0.08f,
        displayFont = FontFamily.SansSerif,
        bodyFont = FontFamily.SansSerif
    )
}

@Composable
fun Slid3LauncherTheme(
    state: LauncherStateData,
    content: @Composable () -> Unit
) {
    val cobalt = Color(state.cobaltHex)
    val orange = Color(state.orangeHex)
    val navyBg = Color(state.navyHex)
    val navyDeep = lerp(navyBg, Color.Black, 0.42f)
    val surfaceCard = lerp(navyDeep, cobalt, 0.24f)
    val modalBg = lerp(navyBg, Color.Black, 0.28f)

    val displayFamily = when (state.fontMode) {
        FontStyleMode.MONO -> FontFamily.Monospace
        FontStyleMode.SANS -> FontFamily.SansSerif
        FontStyleMode.Y2K -> FontFamily.SansSerif
    }

    val tokens = Slid3PaletteTokens(
        cobalt = cobalt,
        orange = orange,
        navyBg = navyBg,
        navyDeep = navyDeep,
        surfaceCard = surfaceCard,
        modalBg = modalBg,
        cyan = Color(0xFF38BDF8),
        hardShadowDp = state.hardShadowDp,
        cornerRadiusDp = state.cornerRadiusDp,
        scanlineAlpha = state.scanlineAlpha,
        displayFont = displayFamily,
        bodyFont = FontFamily.SansSerif
    )

    val colors = darkColorScheme(
        primary = cobalt,
        secondary = orange,
        background = navyBg,
        surface = surfaceCard,
        onPrimary = Color.White,
        onSecondary = Color.White,
        onBackground = Color.White,
        onSurface = Color.White
    )

    CompositionLocalProvider(LocalSlid3Palette provides tokens) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
