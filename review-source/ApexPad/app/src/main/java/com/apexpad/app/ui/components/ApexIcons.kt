package com.apexpad.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexpad.app.ui.theme.LocalApexPalette

/**
 * Lightweight zero-dependency icon glyph button.
 * Replaces material-icons-extended to slash APK size from ~14MB down to ~2-4MB.
 */
@Composable
fun GlyphButton(
    glyph: String,
    size: Dp = 36.dp,
    tint: Color? = null,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalApexPalette.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (active) palette.primary else palette.border,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            color = tint ?: if (active) palette.primary else palette.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
