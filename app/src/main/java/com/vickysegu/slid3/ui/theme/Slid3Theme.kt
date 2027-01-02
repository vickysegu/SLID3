package com.vickysegu.slid3.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.vickysegu.slid3.R
import com.vickysegu.slid3.model.FontStyleMode
import com.vickysegu.slid3.model.LauncherStateData

val ChakraPetchFontFamily = FontFamily(
    Font(R.font.chakra_petch_medium, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.chakra_petch_medium, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.chakra_petch_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.chakra_petch_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.chakra_petch_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.chakra_petch_bold, FontWeight.ExtraBold, FontStyle.Normal),
    Font(R.font.chakra_petch_bold, FontWeight.Black, FontStyle.Normal),
    Font(R.font.chakra_petch_bold_italic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.chakra_petch_bold_italic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(R.font.chakra_petch_bold_italic, FontWeight.Black, FontStyle.Italic)
)

@Immutable
data class Slid3PaletteTokens(
    val cobalt: Color,
    val orange: Color,
    val accent2: Color,
    val navyBg: Color,
    val navyDeep: Color,
    val surfaceCard: Color,
    val modalBg: Color,
    val ink: Color,
    val cyan: Color,
    val hardShadowDp: Float,
    val cornerRadiusDp: Float,
    val scanlineAlpha: Float,
    val displayFont: FontFamily,
    val bodyFont: FontFamily
)

val LocalSlid3Palette = staticCompositionLocalOf {
    Slid3PaletteTokens(
        cobalt = Color(0xFF1E46B8),
        orange = Color(0xFFFF5A1F),
        accent2 = Color(0xFFC8FF2E),
        navyBg = Color(0xFF090E2B),
        navyDeep = Color(0xFF06091C),
        surfaceCard = Color(0xFF132054),
        modalBg = Color(0xFF0D1336),
        ink = Color(0xFF070A1D),
        cyan = Color(0xFFC8FF2E),
        hardShadowDp = 4f,
        cornerRadiusDp = 10f,
        scanlineAlpha = 0.14f,
        displayFont = ChakraPetchFontFamily,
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
    val accent2 = Color(state.accent2Hex)
    val navyBg = Color(state.navyHex)
    val navyDeep = if (state.navyHex == 0xFF000000) Color.Black else lerp(navyBg, Color.Black, 0.36f)
    val surfaceCard = if (state.navyHex == 0xFF000000) Color(0xFF0B111E) else lerp(navyBg, cobalt, 0.24f)
    val modalBg = if (state.navyHex == 0xFF000000) Color(0xFF080C16) else lerp(navyBg, cobalt, 0.12f)
    val ink = Color(0xFF070A1D)

    val displayFamily = when (state.fontMode) {
        FontStyleMode.MONO -> FontFamily.Monospace
        FontStyleMode.SANS -> FontFamily.SansSerif
        FontStyleMode.Y2K -> ChakraPetchFontFamily
    }

    val tokens = Slid3PaletteTokens(
        cobalt = cobalt,
        orange = orange,
        accent2 = accent2,
        navyBg = navyBg,
        navyDeep = navyDeep,
        surfaceCard = surfaceCard,
        modalBg = modalBg,
        ink = ink,
        cyan = accent2,
        hardShadowDp = state.hardShadowDp,
        cornerRadiusDp = state.cornerRadiusDp,
        scanlineAlpha = state.scanlineAlpha,
        displayFont = displayFamily,
        bodyFont = FontFamily.SansSerif
    )

    val colors = darkColorScheme(
        primary = cobalt,
        secondary = orange,
        tertiary = accent2,
        background = navyBg,
        surface = surfaceCard,
        onPrimary = Color.White,
        onSecondary = ink,
        onBackground = Color.White,
        onSurface = Color.White
    )

    val baseTypography = MaterialTheme.typography
    val typography = baseTypography.copy(
        displayLarge = baseTypography.displayLarge.copy(fontFamily = displayFamily),
        headlineMedium = baseTypography.headlineMedium.copy(fontFamily = displayFamily),
        titleLarge = baseTypography.titleLarge.copy(fontFamily = displayFamily),
        titleMedium = baseTypography.titleMedium.copy(fontFamily = displayFamily),
        labelLarge = baseTypography.labelLarge.copy(fontFamily = displayFamily)
    )

    CompositionLocalProvider(LocalSlid3Palette provides tokens) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content
        )
    }
}
