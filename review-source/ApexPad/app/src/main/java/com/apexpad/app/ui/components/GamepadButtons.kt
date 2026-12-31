package com.apexpad.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import android.view.MotionEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CancellationException
import com.apexpad.app.service.TouchDiagnostics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexpad.app.model.PadButton
import com.apexpad.app.ui.theme.LocalApexPalette
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ShoulderTrigger(
    button: PadButton,
    label: String,
    isHeavy: Boolean = false,
    modifier: Modifier = Modifier,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    val diagnosticContext = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "triggerScale"
    )

    val shape = RoundedCornerShape(
        topStart = if (isHeavy) 18.dp else 10.dp,
        topEnd = if (isHeavy) 18.dp else 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 10.dp
    )

    // Keep the hit-test surface fixed; animate only the visual child.
    Box(
        modifier = modifier
            .height(if (isHeavy) 42.dp else 34.dp)
            .trackButtonHold(
                button = button,
                context = diagnosticContext,
                onDown = onDown,
                onUp = onUp,
                onPressedChanged = { pressed = it }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = if (pressed) {
                            listOf(palette.primary.copy(alpha = 0.85f), palette.secondary.copy(alpha = 0.7f))
                        } else {
                            listOf(palette.surfaceElevated, palette.surface)
                        }
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = if (pressed) palette.primary else palette.border,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (pressed) palette.background else palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
fun ActionRoundButton(
    button: PadButton,
    accentColor: Color,
    size: Dp = 54.dp,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    val diagnosticContext = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = 800f),
        label = "actionScale"
    )

    // The outer box is the stable touch target. Scale/shadow are visual only.
    Box(
        modifier = Modifier
            .size(size)
            .trackButtonHold(
                button = button,
                context = diagnosticContext,
                onDown = onDown,
                onUp = onUp,
                onPressedChanged = { pressed = it }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .shadow(
                    elevation = if (pressed) 14.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = accentColor,
                    spotColor = accentColor
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (pressed) {
                            listOf(accentColor, accentColor.copy(alpha = 0.65f))
                        } else {
                            listOf(palette.surfaceElevated, Color(0xFF0E1118))
                        }
                    )
                )
                .border(
                    width = if (pressed) 2.5.dp else 1.5.dp,
                    color = if (pressed) Color.White.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.75f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = button.label,
                color = if (pressed) palette.background else accentColor,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun ActionDiamondCluster(
    buttonSize: Dp = 54.dp,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ActionRoundButton(PadButton.Y, palette.buttonY, buttonSize, onDown, onUp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ActionRoundButton(PadButton.X, palette.buttonX, buttonSize, onDown, onUp)
            Spacer(modifier = Modifier.width(buttonSize * 0.62f))
            ActionRoundButton(PadButton.B, palette.buttonB, buttonSize, onDown, onUp)
        }
        ActionRoundButton(PadButton.A, palette.buttonA, buttonSize, onDown, onUp)
    }
}

@Composable
fun DPadCluster(
    armSize: Dp = 48.dp,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DPadKey(PadButton.DPAD_UP, armSize, onDown, onUp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            DPadKey(PadButton.DPAD_LEFT, armSize, onDown, onUp)
            Box(
                modifier = Modifier
                    .size(armSize)
                    .background(palette.surface, RoundedCornerShape(4.dp))
                    .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(palette.background, CircleShape)
                        .border(1.dp, palette.primary.copy(alpha = 0.35f), CircleShape)
                )
            }
            DPadKey(PadButton.DPAD_RIGHT, armSize, onDown, onUp)
        }
        DPadKey(PadButton.DPAD_DOWN, armSize, onDown, onUp)
    }
}

@Composable
private fun DPadKey(
    button: PadButton,
    size: Dp,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    val diagnosticContext = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(stiffness = 800f),
        label = "dpadScale"
    )

    // Keep pointer input outside the animated visual layer.
    Box(
        modifier = Modifier
            .size(size)
            .trackButtonHold(
                button = button,
                context = diagnosticContext,
                onDown = onDown,
                onUp = onUp,
                onPressedChanged = { pressed = it }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .clip(RoundedCornerShape(10.dp))
                .background(if (pressed) palette.primary.copy(alpha = 0.85f) else palette.surfaceElevated)
                .border(
                    width = 1.2.dp,
                    color = if (pressed) palette.primary else palette.border,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = button.label,
                color = if (pressed) palette.background else palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Uses Android's native MotionEvent stream so a held pointer is not tied to a
 * cancellable Compose pointerInput coroutine. Each control owns its pointer ID.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Modifier.trackButtonHold(
    button: PadButton,
    context: android.content.Context,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit,
    onPressedChanged: (Boolean) -> Unit
): Modifier {
    val activePointerId = remember(button) { intArrayOf(-1) }
    return pointerInteropFilter { event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId[0] = event.getPointerId(event.actionIndex)
                onPressedChanged(true)
                TouchDiagnostics.record(context, "NATIVE_BUTTON_DOWN button=$button pointerId=${activePointerId[0]}")
                onDown(button)
                true
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                val liftedId = event.getPointerId(event.actionIndex)
                if (liftedId == activePointerId[0]) {
                    TouchDiagnostics.record(context, "NATIVE_BUTTON_UP button=$button pointerId=$liftedId")
                    activePointerId[0] = -1
                    onPressedChanged(false)
                    onUp(button)
                }
                true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (activePointerId[0] != -1) {
                    TouchDiagnostics.record(context, "NATIVE_BUTTON_CANCEL button=$button pointerId=${activePointerId[0]}")
                    activePointerId[0] = -1
                    onPressedChanged(false)
                    onUp(button)
                }
                true
            }
            MotionEvent.ACTION_MOVE -> true
            else -> true
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AnalogJoystick(
    size: Dp = 148.dp,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    val joystickSizePx = with(LocalDensity.current) { size.toPx() }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var activeDir by remember { mutableStateOf<PadButton?>(null) }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(colors = listOf(palette.surfaceElevated, palette.background)))
            .border(2.dp, palette.border, CircleShape)
            .pointerInteropFilter { event ->
                val maxRadius = joystickSizePx * 0.30f
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        offset = Offset(event.x - joystickSizePx / 2f, event.y - joystickSizePx / 2f)
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val raw = Offset(event.x - joystickSizePx / 2f, event.y - joystickSizePx / 2f)
                        val dist = hypot(raw.x, raw.y)
                        offset = if (dist > maxRadius && dist > 0f) Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius) else raw
                        val dir = if (dist > maxRadius * 0.42f) {
                            if (abs(offset.x) > abs(offset.y)) {
                                if (offset.x > 0) PadButton.DPAD_RIGHT else PadButton.DPAD_LEFT
                            } else {
                                if (offset.y > 0) PadButton.DPAD_DOWN else PadButton.DPAD_UP
                            }
                        } else null
                        if (dir != activeDir) {
                            activeDir?.let { onUp(it) }
                            activeDir = dir
                            dir?.let { onDown(it) }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        activeDir?.let { onUp(it) }
                        activeDir = null
                        offset = Offset.Zero
                        true
                    }
                    else -> true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = palette.primary.copy(alpha = 0.16f),
                radius = this.size.minDimension * 0.36f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
                .size(size * 0.42f)
                .shadow(10.dp, CircleShape, ambientColor = palette.primary, spotColor = palette.primary)
                .clip(CircleShape)
                .background(Brush.radialGradient(colors = listOf(palette.primary.copy(alpha = 0.45f), palette.surfaceElevated)))
                .border(2.dp, palette.primary, CircleShape)
        )
    }
}

@Composable
fun MiniPillButton(
    button: PadButton,
    label: String,
    onDown: (PadButton) -> Unit,
    onUp: (PadButton) -> Unit
) {
    val palette = LocalApexPalette.current
    val diagnosticContext = LocalContext.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(if (pressed) palette.primary else palette.surfaceElevated)
            .border(1.dp, if (pressed) palette.primary else palette.border, RoundedCornerShape(50))
            .trackButtonHold(
                button = button,
                context = diagnosticContext,
                onDown = onDown,
                onUp = onUp,
                onPressedChanged = { pressed = it }
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (pressed) palette.background else palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}
