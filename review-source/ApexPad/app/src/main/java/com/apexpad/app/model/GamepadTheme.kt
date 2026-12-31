package com.apexpad.app.model

import androidx.compose.ui.graphics.Color

/** Fixed application palette. User-selectable gamepad themes were removed. */
data class ApexPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val buttonA: Color,
    val buttonB: Color,
    val buttonX: Color,
    val buttonY: Color
)

object ApexPalettes {
    val ObsidianCyber = ApexPalette(
        background = Color(0xFF080A0F),
        surface = Color(0xFF11151F),
        surfaceElevated = Color(0xFF1A2030),
        border = Color(0xFF283248),
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF8B5CF6),
        accentGlow = Color(0x4000E5FF),
        textPrimary = Color(0xFFF3F6FC),
        textSecondary = Color(0xFF8D98B0),
        buttonA = Color(0xFF10B981),
        buttonB = Color(0xFFF43F5E),
        buttonX = Color(0xFF38BDF8),
        buttonY = Color(0xFFF59E0B)
    )
}
