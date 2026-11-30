package com.example.gameformywords.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun GameForMyWordsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = DarkPrimary,
            onPrimary = Color.White,
            secondary = DarkPrimary,
            onSecondary = Color.White,
            tertiary = DarkPrimary,
            background = DarkBackground,
            surface = DarkSurface,
            onBackground = DarkTextPrimary,
            onSurface = DarkTextPrimary,
            primaryContainer = DarkElevatedSurface,
            onPrimaryContainer = DarkTextPrimary,
            secondaryContainer = DarkElevatedSurface,
            surfaceVariant = DarkSecondaryBackground,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkBorder,
            outlineVariant = DarkBorder,
            surfaceTint = DarkPrimary
        )
    } else {
        lightColorScheme(
            primary = BrandPurple,
            onPrimary = Color.White,
            secondary = BrandPurpleSecondary,
            onSecondary = Color.White,
            tertiary = BrandPurpleLight,
            background = BrandBackground,
            surface = Color.White,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            primaryContainer = BrandPurpleSoft,
            onPrimaryContainer = BrandPurple,
            secondaryContainer = BrandPurpleDecoration,
            outline = Color(0xFFF0F0F0)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
