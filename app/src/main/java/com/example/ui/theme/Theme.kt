package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

@Immutable
data class WadeExtendedColors(
    val cyberBlue: Color,
    val neonCyan: Color,
    val dataYellow: Color,
    val successGreen: Color,
    val errorRed: Color,
    val pythPurple: Color,
    val wallPink: Color,
    val simOrange: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val inputSurface: Color
)

private val DarkExtended = WadeExtendedColors(
    cyberBlue = CyberBlue,
    neonCyan = NeonCyan,
    dataYellow = DataYellow,
    successGreen = SuccessGreen,
    errorRed = ErrorRed,
    pythPurple = PythPurple,
    wallPink = WallPink,
    simOrange = SimOrange,
    glassSurface = Color(0xF01E293B),
    glassBorder = Color(0x18FFFFFF),
    inputSurface = Color(0xFF0E131D)
)

private val SunExtended = WadeExtendedColors(
    cyberBlue = Color(0xFF2563EB),
    neonCyan = Color(0xFF0891B2),
    dataYellow = Color(0xFFB45309),
    successGreen = Color(0xFF15803D),
    errorRed = Color(0xFFDC2626),
    pythPurple = Color(0xFF7E22CE),
    wallPink = Color(0xFFBE185D),
    simOrange = Color(0xFFEA580C),
    glassSurface = Color(0xFFFFFFFF),
    glassBorder = Color(0xFFCBD5E1),
    inputSurface = Color(0xFFF1F5F9)
)

val LocalWadeColors = staticCompositionLocalOf { DarkExtended }

private val WadeDarkColorScheme = darkColorScheme(
    primary = CyberBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D3B6E),
    onPrimaryContainer = CyberBlueLight,
    secondary = NeonCyanLight,
    onSecondary = Color(0xFF003640),
    secondaryContainer = Color(0xFF004E5C),
    onSecondaryContainer = Color(0xFFACEDFF),
    tertiary = DataYellow,
    onTertiary = Color(0xFF1E1B00),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHighest,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFF4B1113),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WadeSunColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = SunBackground,
    onBackground = SunOnSurface,
    surface = SunBackground,
    onSurface = SunOnSurface,
    surfaceVariant = SunSurfaceHighest,
    onSurfaceVariant = SunOnSurfaceVariant,
    surfaceContainerLowest = SunSurfaceLowest,
    surfaceContainerLow = SunSurfaceLow,
    surfaceContainer = SunSurfaceContainer,
    surfaceContainerHigh = SunSurfaceHigh,
    surfaceContainerHighest = SunSurfaceHighest,
    outline = SunOutline,
    outlineVariant = SunOutlineVariant,
    error = ErrorRedDark,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val WadeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WadeProTheme(
    isSunMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isSunMode) WadeSunColorScheme else WadeDarkColorScheme
    val extendedColors = if (isSunMode) SunExtended else DarkExtended

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalWadeColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WadeTypography,
            shapes = WadeShapes,
            content = content
        )
    }
}
