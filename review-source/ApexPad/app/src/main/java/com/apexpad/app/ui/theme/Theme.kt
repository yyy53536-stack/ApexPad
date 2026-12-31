package com.apexpad.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.apexpad.app.model.ApexPalette
import com.apexpad.app.model.ApexPalettes

val LocalApexPalette = staticCompositionLocalOf { ApexPalettes.ObsidianCyber }

@Composable
fun ApexPadTheme(
    palette: ApexPalette,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        secondary = palette.secondary,
        background = palette.background,
        surface = palette.surface,
        onPrimary = palette.background,
        onSecondary = palette.textPrimary,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary
    )

    CompositionLocalProvider(LocalApexPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
