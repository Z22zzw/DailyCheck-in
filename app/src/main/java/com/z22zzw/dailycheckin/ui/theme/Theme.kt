package com.z22zzw.dailycheckin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DayColors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Leaf, onPrimaryContainer = Pine,
    secondary = Color(0xFF80541A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEAB9), onSecondaryContainer = Color(0xFF52380F),
    tertiary = Color(0xFF76518E), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1E5FB), onTertiaryContainer = Color(0xFF56366F),
    background = Mist, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceVariant = Color(0xFFE7EEE8), onSurfaceVariant = Color(0xFF50665D),
    outline = Color(0xFF657C72), outlineVariant = Color(0xFFDCE7DF),
    inverseSurface = Pine, inverseOnSurface = Mist
)

private val NightColors = darkColorScheme(
    primary = Color(0xFF95E0BD), onPrimary = Pine,
    primaryContainer = Color(0xFF214F41), onPrimaryContainer = Leaf,
    secondary = GoldenHour, onSecondary = Color(0xFF432E0A),
    secondaryContainer = Color(0xFF524121), onSecondaryContainer = Color(0xFFFFE9B5),
    tertiary = Color(0xFFE2C1F6), onTertiary = Color(0xFF442558),
    tertiaryContainer = Color(0xFF543963), onTertiaryContainer = Color(0xFFF2DFFF),
    background = Night, onBackground = Moonlight,
    surface = Color(0xFF1A2A25), onSurface = Moonlight,
    surfaceContainer = Color(0xFF1A2A25), surfaceContainerHigh = Color(0xFF23362F),
    surfaceVariant = Color(0xFF2B4239), onSurfaceVariant = Color(0xFFB3C9BD),
    outline = Color(0xFF879F94), outlineVariant = Color(0xFF344F43),
    inverseSurface = Leaf, inverseOnSurface = Pine
)

private val JournalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun DailyCheckInTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) NightColors else DayColors,
        typography = AppTypography,
        shapes = JournalShapes,
        content = content
    )
}
