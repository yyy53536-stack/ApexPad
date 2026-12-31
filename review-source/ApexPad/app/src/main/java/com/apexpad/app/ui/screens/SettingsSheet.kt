package com.apexpad.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexpad.app.ui.components.GlyphButton
import com.apexpad.app.ui.theme.LocalApexPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    useJoystick: Boolean,
    touchMapperEnabled: Boolean,
    overlayGranted: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onJoystickChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onStartDiagnostics: () -> Unit,
    onShareDiagnostics: () -> Unit
) {
    val palette = LocalApexPalette.current
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إعدادات ApexPad v3.3", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                GlyphButton("✕", size = 34.dp, onClick = onDismiss)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Single supported touch engine: Android AccessibilityService.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.background)
                    .border(
                        width = 1.2.dp,
                        color = if (touchMapperEnabled) Color(0xFF10B981) else palette.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (touchMapperEnabled) "محرك اللمس Accessibility — LIVE ✓" else "محرك اللمس غير مفعّل",
                        color = if (touchMapperEnabled) Color(0xFF10B981) else palette.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "فعّل خدمة ApexPad Touch Mapper من إمكانية الوصول. هذا المحرك مسؤول عن الضغط المستمر وتعدد اللمسات.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = { context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إعدادات إمكانية الوصول", color = palette.background, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (overlayGranted) "✓ صلاحية الظهور فوق التطبيقات مفعّلة" else "صلاحية الظهور فوق التطبيقات مطلوبة للمعايرة العائمة",
                        color = if (overlayGranted) Color(0xFF10B981) else palette.textSecondary,
                        fontSize = 11.sp
                    )
                    if (!overlayGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("منح صلاحية الظهور فوق التطبيقات", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ToggleRow("الأصوات (SoundPool)", "مؤثرات بدون كراش أو تأخير", soundEnabled, onSoundChange)
            Spacer(modifier = Modifier.height(8.dp))
            ToggleRow("الاهتزاز (Haptics)", "نبضة خفيفة عند الضغط", hapticsEnabled, onHapticsChange)
            Spacer(modifier = Modifier.height(8.dp))
            ToggleRow("عصا الأنالوج", "تبديل الـ D-Pad إلى Joystick", useJoystick, onJoystickChange)

            Spacer(modifier = Modifier.height(14.dp))
            Text("تشخيص الضغط المطوّل", color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("ابدأ جلسة جديدة، جرّب الضغط المطوّل وتزامن إصبعين، ثم شارك التقرير.", color = palette.textSecondary, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onStartDiagnostics,
                colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("بدء جلسة تشخيص جديدة", color = palette.textPrimary, fontWeight = FontWeight.Bold) }
            Button(
                onClick = onShareDiagnostics,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("مشاركة تقرير التشخيص", color = palette.background, fontWeight = FontWeight.Bold) }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (touchMapperEnabled) Color(0xFF10B981) else palette.surfaceElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (touchMapperEnabled) "محول اللمس مفعّل ✓" else "تفعيل محول اللمس",
                    color = if (touchMapperEnabled) Color.Black else palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalApexPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.background)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.background, checkedTrackColor = palette.primary)
        )
    }
}
