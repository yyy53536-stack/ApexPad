package com.apexpad.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexpad.app.model.DefaultMappings
import com.apexpad.app.model.NormalizedPoint
import com.apexpad.app.model.PadButton
import com.apexpad.app.ui.components.GlyphButton
import com.apexpad.app.ui.theme.LocalApexPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MappingEditorSheet(
    gameName: String,
    initialPoints: Map<PadButton, NormalizedPoint>,
    useTouchMode: Boolean,
    onTouchModeChange: (Boolean) -> Unit,
    onSave: (Map<PadButton, NormalizedPoint>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalApexPalette.current
    val points = remember(initialPoints) {
        mutableStateMapOf<PadButton, NormalizedPoint>().apply { putAll(initialPoints) }
    }
    var selectedBtn by remember { mutableStateOf<PadButton?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "توظيف الأزرار — $gameName",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اسحب كل زر للمكان المقابل له في النصف العلوي من الشاشة",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                GlyphButton("✕", size = 32.dp, onClick = onDismiss)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode toggle: Direct Touch Tap vs Controller KeyEvent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useTouchMode) "وضع اللمس المباشر (input tap)" else "وضع يد التحكم (KeyEvent)",
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (useTouchMode) "يعمل مع كل الألعاب حتى أثناء تقسيم الشاشة" else "مناسب للمحاكيات فقط",
                        color = palette.textSecondary,
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = useTouchMode,
                    onCheckedChange = onTouchModeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.background,
                        checkedTrackColor = palette.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive mini-canvas representing the TOP HALF of the screen (0..100% X, 0..50% Y)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF06080D))
                        .border(1.5.dp, palette.primary.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    val density = LocalDensity.current
                    val wPx = with(density) { maxWidth.toPx() }
                    val hPx = with(density) { maxHeight.toPx() }
                    val markerSizeDp = 30.dp
                    val halfMarkerPx = with(density) { (markerSizeDp / 2).toPx() }

                    Text(
                        text = "النصف العلوي من الشاشة (مكان اللعبة)",
                        color = palette.textSecondary.copy(alpha = 0.35f),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    DefaultMappings.points.keys.forEach { btn ->
                        val pt = points[btn] ?: DefaultMappings.points[btn]!!
                        // Map screen yFraction (0..0.5) into editor box (0..1)
                        val editorX = (pt.xFraction * wPx) - halfMarkerPx
                        val editorY = ((pt.yFraction / 0.50f).coerceIn(0f, 1f) * hPx) - halfMarkerPx
                        val isSelected = selectedBtn == btn

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(editorX.roundToInt(), editorY.roundToInt()) }
                                .size(markerSizeDp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) palette.primary else palette.surfaceElevated.copy(alpha = 0.92f)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color.White else palette.primary,
                                    shape = CircleShape
                                )
                                .pointerInput(btn) {
                                    detectDragGestures(
                                        onDragStart = { selectedBtn = btn },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val cur = points[btn] ?: DefaultMappings.points[btn]!!
                                            val newX = (cur.xFraction + dragAmount.x / wPx).coerceIn(0.03f, 0.97f)
                                            val newY = (cur.yFraction + (dragAmount.y / hPx) * 0.50f).coerceIn(0.03f, 0.48f)
                                            points[btn] = NormalizedPoint(newX, newY)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = btn.label.take(3),
                                color = if (isSelected) palette.background else palette.textPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onReset()
                        points.clear()
                        points.putAll(DefaultMappings.points)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("إعادة ضبط", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onSave(points.toMap()) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("حفظ التوظيف ✓", color = palette.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
