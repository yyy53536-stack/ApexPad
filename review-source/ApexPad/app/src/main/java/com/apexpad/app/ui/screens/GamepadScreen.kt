package com.apexpad.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.apexpad.app.model.PadButton
import com.apexpad.app.ui.components.GlyphButton
import com.apexpad.app.ui.components.NativeGamepadView

@Composable
fun GamepadScreen(
    activeGameName: String?,
    injectorReady: Boolean,
    soundEnabled: Boolean,
    useJoystick: Boolean,
    onButtonDown: (PadButton) -> Unit,
    onButtonUp: (PadButton) -> Unit,
    onOpenLiveMapper: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleJoystick: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToLauncher: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141A26))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                GlyphButton("↩", size = 34.dp, onClick = onBackToLauncher)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = activeGameName ?: "ApexPad",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(if (injectorReady) Color(0xFF10B981) else Color(0xFFF59E0B), CircleShape))
                        Spacer(Modifier.width(5.dp))
                        Text(if (injectorReady) "LIVE" else "Fallback", color = Color.LightGray, fontSize = 10.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                GlyphButton("تعديل", size = 46.dp, active = true, onClick = onOpenLiveMapper)
                GlyphButton(if (soundEnabled) "♪" else "✕", size = 34.dp, active = soundEnabled, onClick = onToggleSound)
                GlyphButton(if (useJoystick) "◎" else "✚", size = 34.dp, onClick = onToggleJoystick)
                GlyphButton("⚙", size = 34.dp, onClick = onOpenSettings)
            }
        }

        Spacer(Modifier.height(6.dp))
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                NativeGamepadView(
                    context = context,
                    onButtonDown = onButtonDown,
                    onButtonUp = onButtonUp,
                    joystickEnabled = useJoystick
                )
            },
            update = { view ->
                view.onButtonDown = onButtonDown
                view.onButtonUp = onButtonUp
                view.joystickEnabled = useJoystick
                view.invalidate()
            }
        )
    }
}
