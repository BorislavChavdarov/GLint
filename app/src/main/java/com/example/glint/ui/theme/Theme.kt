package com.example.glint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GoldSecondary,
    onPrimary = NightBackground,
    primaryContainer = GoldTertiary,
    onPrimaryContainer = GoldHighlight,
    secondary = GoldHighlight,
    onSecondary = NightBackground,
    secondaryContainer = NightSurfaceVariant,
    onSecondaryContainer = NightText,
    tertiary = GoldPrimary,
    onTertiary = NightBackground,
    background = NightBackground,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightMutedText,
    surfaceContainer = Color(0xFF282117),
    surfaceContainerHigh = Color(0xFF32291D),
    surfaceContainerLowest = Color(0xFF120F0A),
    outline = NightOutline,
    outlineVariant = Color(0xFF5E523D)
)

private val LightColorScheme = lightColorScheme(
    primary = GoldPrimary,
    onPrimary = Color.White,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldTertiary,
    secondary = GoldSecondary,
    onSecondary = SlateText,
    secondaryContainer = GoldHighlight,
    onSecondaryContainer = GoldTertiary,
    tertiary = Color(0xFF7B5A14),
    onTertiary = Color.White,
    background = SlateBackground,
    onBackground = SlateText,
    surface = SlateSurface,
    onSurface = SlateText,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    surfaceContainer = Color(0xFFF1EBE0),
    surfaceContainerHigh = Color(0xFFF8F3E9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    outline = SlateOutline,
    outlineVariant = Color(0xFFD1C5B0)
)

@Composable
fun GLintTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}