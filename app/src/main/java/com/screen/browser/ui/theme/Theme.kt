package com.screen.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.screen.browser.data.AppTheme

private val DarkScheme = darkColorScheme(
    primary = Flame,
    onPrimary = Ink,
    primaryContainer = Color(0xFF3A1B10),
    onPrimaryContainer = Ember,
    secondary = Mint,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF14301F),
    onSecondaryContainer = Mint,
    tertiary = Sky,
    background = Ink,
    onBackground = Bone,
    surface = Coal,
    onSurface = Bone,
    surfaceVariant = Graphite,
    onSurfaceVariant = Smoke,
    surfaceTint = Flame,
    outline = Wire,
    outlineVariant = Color(0xFF1F1F23),
    error = Rose,
    onError = Ink,
)

private val LightScheme = lightColorScheme(
    primary = FlameDeep,
    onPrimary = Sheet,
    primaryContainer = Color(0xFFFFE3D8),
    onPrimaryContainer = Color(0xFF5A1B08),
    secondary = Color(0xFF1E7A4C),
    onSecondary = Sheet,
    background = Paper,
    onBackground = Charcoal,
    surface = Sheet,
    onSurface = Charcoal,
    surfaceVariant = Sand,
    onSurfaceVariant = Color(0xFF5C574D),
    surfaceTint = FlameDeep,
    outline = Clay,
    outlineVariant = Color(0xFFDDD8CC),
    error = Color(0xFFB3261E),
    onError = Sheet,
)

val ScreenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ScreenTheme(
    theme: AppTheme = AppTheme.Dark,
    content: @Composable () -> Unit,
) {
    val dark = when (theme) {
        AppTheme.Dark -> true
        AppTheme.Light -> false
        AppTheme.System -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = ScreenTypography,
        shapes = ScreenShapes,
        content = content,
    )
}
