package com.apexpad.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.apexpad.app.audio.SoundEffect
import com.apexpad.app.audio.SoundEngine
import com.apexpad.app.data.AppRepository
import com.apexpad.app.data.PreferencesManager
import com.apexpad.app.model.ApexPalettes
import com.apexpad.app.model.GameInfo
import com.apexpad.app.model.PadButton
import com.apexpad.app.service.LiveCalibrationOverlay
import com.apexpad.app.service.TouchMapperService
import com.apexpad.app.service.TouchDiagnostics
import com.apexpad.app.ui.screens.GamepadScreen
import com.apexpad.app.ui.screens.LauncherScreen
import com.apexpad.app.ui.screens.SettingsSheet
import com.apexpad.app.ui.theme.ApexPadTheme

class MainActivity : ComponentActivity() {

    private lateinit var prefs: PreferencesManager
    private lateinit var repo: AppRepository
    private lateinit var soundEngine: SoundEngine
    private var lastHintTime = 0L

    private var onServiceStatusChanged: (() -> Unit)? = null

    override fun onResume() {
        super.onResume()
        onServiceStatusChanged?.invoke()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = PreferencesManager(this)
        repo = AppRepository(this)
        soundEngine = SoundEngine(this).apply { enabled = prefs.soundEnabled }

        setContent {
            var soundEnabled by remember { mutableStateOf(prefs.soundEnabled) }
            var hapticsEnabled by remember { mutableStateOf(prefs.hapticsEnabled) }
            var useJoystick by remember { mutableStateOf(prefs.useJoystick) }
            var showAllApps by remember { mutableStateOf(prefs.showAllApps) }
            var showSettings by remember { mutableStateOf(false) }

            var mapperEnabled by remember { mutableStateOf(TouchMapperService.isEnabled) }
            var overlayGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) }

            onServiceStatusChanged = {
                mapperEnabled = TouchMapperService.isEnabled
                overlayGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
            }

            var installedApps by remember { mutableStateOf<List<GameInfo>>(emptyList()) }
            val reloadApps: () -> Unit = {
                Thread {
                    val loaded = repo.loadInstalledApps(prefs)
                    runOnUiThread { installedApps = loaded }
                }.start()
            }
            LaunchedEffect(Unit) { reloadApps() }

            var activeGameName by remember { mutableStateOf<String?>(null) }
            var activeGamePkg by remember { mutableStateOf("default_game") }
            var isGamepadMode by remember { mutableStateOf(false) }

            val palette = ApexPalettes.ObsidianCyber

            val realSize: () -> Pair<Int, Int> = {
                val m = DisplayMetrics()
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.getRealMetrics(m)
                Pair(m.widthPixels.coerceAtLeast(1), m.heightPixels.coerceAtLeast(1))
            }

            val handleButtonDown: (PadButton) -> Unit = { button ->
                TouchDiagnostics.record(this@MainActivity, "UI_DOWN button=${button.name} mapper=${TouchMapperService.isEnabled}")
                soundEngine.play(
                    when (button) {
                        PadButton.A -> SoundEffect.BTN_A
                        PadButton.B -> SoundEffect.BTN_B
                        PadButton.X -> SoundEffect.BTN_X
                        PadButton.Y -> SoundEffect.BTN_Y
                        PadButton.L1, PadButton.L2, PadButton.R1, PadButton.R2 -> SoundEffect.TRIGGER_CLACK
                        PadButton.START, PadButton.SELECT -> SoundEffect.START_CLICK
                        else -> SoundEffect.DPAD_CLICK
                    }
                )
                if (hapticsEnabled) vibrate(if (button == PadButton.L2 || button == PadButton.R2) 20L else 12L)

                val (w, h) = realSize()
                val pt = prefs.getButtonPoint(activeGamePkg, button)
                val x = pt.xFraction * w
                val y = pt.yFraction * h

                if (TouchMapperService.isEnabled) {
                    TouchMapperService.instance?.dispatchHoldDown(button.ordinal, x, y)
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastHintTime > 3000L) {
                        lastHintTime = now
                        Toast.makeText(
                            this@MainActivity,
                            "فعّل ApexPad Touch Mapper من إعدادات إمكانية الوصول لتعمل أزرار التحكم.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }

            val handleButtonUp: (PadButton) -> Unit = { button ->
                TouchDiagnostics.record(this@MainActivity, "UI_UP button=${button.name} mapper=${TouchMapperService.isEnabled}")
                val (w, h) = realSize()
                val pt = prefs.getButtonPoint(activeGamePkg, button)
                val x = pt.xFraction * w
                val y = pt.yFraction * h
                TouchMapperService.instance?.dispatchHoldUp(button.ordinal, x, y)
            }

            val openLiveMapper: () -> Unit = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(
                        this@MainActivity,
                        "فعّل إذن الظهور فوق التطبيقات عشان تظهر الدوائر فوق اللعبة",
                        Toast.LENGTH_LONG
                    ).show()
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    val i = Intent(this@MainActivity, LiveCalibrationOverlay::class.java).apply {
                        putExtra(LiveCalibrationOverlay.EXTRA_PACKAGE_NAME, activeGamePkg)
                    }
                    startService(i)
                }
            }

            ApexPadTheme(palette = palette) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    if (isGamepadMode) {
                        GamepadScreen(
                            activeGameName = activeGameName,
                            injectorReady = mapperEnabled,
                            soundEnabled = soundEnabled,
                            useJoystick = useJoystick,
                            onButtonDown = handleButtonDown,
                            onButtonUp = handleButtonUp,
                            onOpenLiveMapper = openLiveMapper,
                            onToggleSound = {
                                soundEnabled = !soundEnabled
                                prefs.soundEnabled = soundEnabled
                                soundEngine.enabled = soundEnabled
                                if (soundEnabled) soundEngine.play(SoundEffect.UI_TICK)
                            },
                            onToggleJoystick = {
                                useJoystick = !useJoystick
                                prefs.useJoystick = useJoystick
                                soundEngine.play(SoundEffect.UI_TICK)
                            },
                            onOpenSettings = {
                                soundEngine.play(SoundEffect.UI_TICK)
                                onServiceStatusChanged?.invoke()
                                showSettings = true
                            },
                            onBackToLauncher = {
                                TouchMapperService.instance?.releaseAll()
                                soundEngine.play(SoundEffect.UI_TICK)
                                isGamepadMode = false
                            }
                        )
                    } else {
                        LauncherScreen(
                            apps = installedApps,
                            showAllApps = showAllApps,
                            touchMapperEnabled = mapperEnabled,
                            overlayGranted = overlayGranted,
                            onToggleShowAll = { showAll ->
                                showAllApps = showAll
                                prefs.showAllApps = showAll
                                soundEngine.play(SoundEffect.UI_TICK)
                            },
                            onRefresh = {
                                soundEngine.play(SoundEffect.UI_TICK)
                                onServiceStatusChanged?.invoke()
                                reloadApps()
                            },
                            onOpenSettings = {
                                soundEngine.play(SoundEffect.UI_TICK)
                                onServiceStatusChanged?.invoke()
                                showSettings = true
                            },
                            onOpenGamepadOnly = {
                                soundEngine.play(SoundEffect.GAME_LAUNCH)
                                activeGameName = "ApexPad v3.4"
                                activeGamePkg = "default_game"
                                isGamepadMode = true
                            },
                            onLaunchGame = { game ->
                                soundEngine.play(SoundEffect.GAME_LAUNCH)
                                prefs.recordLaunch(game.packageName)
                                activeGameName = game.label
                                activeGamePkg = game.packageName
                                isGamepadMode = true
                                repo.launchInSplitScreen(game.packageName)
                            }
                        )
                    }

                    if (showSettings) {
                        SettingsSheet(
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            useJoystick = useJoystick,
                            touchMapperEnabled = mapperEnabled,
                            overlayGranted = overlayGranted,
                            onSoundChange = {
                                soundEnabled = it
                                prefs.soundEnabled = it
                                soundEngine.enabled = it
                                if (it) soundEngine.play(SoundEffect.UI_TICK)
                            },
                            onHapticsChange = {
                                hapticsEnabled = it
                                prefs.hapticsEnabled = it
                                if (it) vibrate(14L)
                            },
                            onJoystickChange = {
                                useJoystick = it
                                prefs.useJoystick = it
                                soundEngine.play(SoundEffect.UI_TICK)
                            },
                            onDismiss = { showSettings = false },
                            onStartDiagnostics = {
                                TouchDiagnostics.startNewSession(this@MainActivity)
                                Toast.makeText(this@MainActivity, "بدأت جلسة التشخيص. ارجع للوحة وجرب الضغط.", Toast.LENGTH_LONG).show()
                            },
                            onShareDiagnostics = { TouchDiagnostics.shareReport(this@MainActivity) }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        onServiceStatusChanged = null
        TouchMapperService.instance?.releaseAll()
        soundEngine.release()
        super.onDestroy()
    }

    private fun vibrate(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }
}
