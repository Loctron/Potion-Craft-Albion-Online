package com.example.potioncalc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Единая тёмная тема по палитре: тёмный фон, светлые «пергаментные» карточки.
 * Поэтому на поверхностях (карточки, диалоги, поля) onSurface — тёмный, а на фоне — светлый.
 */
private val AppColorScheme = darkColorScheme(
    primary = Red, onPrimary = OnAccent,
    primaryContainer = Red, onPrimaryContainer = OnAccent,
    secondary = Green, onSecondary = OnAccent,
    secondaryContainer = Red, onSecondaryContainer = OnAccent,
    tertiary = Green, onTertiary = OnAccent,
    background = Ink, onBackground = Cream,
    surface = Cream, onSurface = Ink,
    surfaceVariant = Color(0xFFCDB991), onSurfaceVariant = Color(0xFF3B3629),
    surfaceTint = Cream,
    surfaceContainerLowest = Cream, surfaceContainerLow = Cream, surfaceContainer = Cream,
    surfaceContainerHigh = Cream, surfaceContainerHighest = Cream,
    outline = Color(0xFF6B6250), outlineVariant = Color(0xFFB5A27F),
    error = Red, onError = OnAccent,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp),
)

@Composable
fun PotionCalcTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColorScheme, typography = rememberAppTypography(), shapes = AppShapes, content = content)
}
