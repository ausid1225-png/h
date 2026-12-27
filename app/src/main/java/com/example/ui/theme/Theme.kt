package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class OsGlassColors(
    val glassFill: Color,
    val glassSoft: Color,
    val dockFill: Color,
    val border: Color,
    val textOnGlass: Color,
    val mutedOnGlass: Color,
    val scrim: Color,
    val isDark: Boolean,
)

val LocalOsGlassColors = staticCompositionLocalOf {
    OsGlassColors(
        glassFill = GlassDarkFill,
        glassSoft = GlassDarkSoft,
        dockFill = DockDarkFill,
        border = SlateBorderDark,
        textOnGlass = Color.White,
        mutedOnGlass = Color(0xCCDAE2F2),
        scrim = Color(0x9903060E),
        isDark = true,
    )
}

private val OsDarkColorScheme = darkColorScheme(
    primary = TitaniumBlue,
    onPrimary = Color.White,
    primaryContainer = SapphireDeep,
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = ChampagneGold,
    onSecondary = Color(0xFF2B1D0E),
    tertiary = AuroraTeal,
    background = MidnightCanvas,
    onBackground = Color(0xFFF3F6FC),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = Color(0xFFB5C0D6),
    outline = SlateBorderDark,
    error = SignalRed,
    onError = Color.White,
)

private val OsLightColorScheme = lightColorScheme(
    primary = TitaniumBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0A2454),
    secondary = ChampagneGold,
    onSecondary = Color.White,
    tertiary = AuroraTeal,
    background = PearlCanvas,
    onBackground = InkPrimary,
    surface = PearlSurface,
    onSurface = InkPrimary,
    surfaceVariant = PearlElevated,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorderLight,
    error = SignalRed,
    onError = Color.White,
)

val Os18Shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun Os18Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) OsDarkColorScheme else OsLightColorScheme
    val glassColors = if (darkTheme) {
        OsGlassColors(
            glassFill = GlassDarkFill,
            glassSoft = GlassDarkSoft,
            dockFill = DockDarkFill,
            border = SlateBorderDark,
            textOnGlass = Color.White,
            mutedOnGlass = Color(0xCCBFCBE0),
            scrim = Color(0x9902050C),
            isDark = true,
        )
    } else {
        OsGlassColors(
            glassFill = GlassLightFill,
            glassSoft = GlassLightSoft,
            dockFill = DockLightFill,
            border = SlateBorderLight,
            textOnGlass = InkPrimary,
            mutedOnGlass = InkSecondary,
            scrim = Color(0x550E1525),
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalOsGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Os18Typography,
            shapes = Os18Shapes,
            content = content,
        )
    }
}
