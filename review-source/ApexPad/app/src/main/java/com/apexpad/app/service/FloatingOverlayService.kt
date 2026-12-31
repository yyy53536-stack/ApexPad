package com.apexpad.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.apexpad.app.audio.SoundEffect
import com.apexpad.app.audio.SoundEngine
import com.apexpad.app.data.PreferencesManager
import com.apexpad.app.model.ApexPalettes
import com.apexpad.app.model.PadButton

/**
 * Floating Gamepad Overlay Service (SYSTEM_ALERT_WINDOW).
 * Works over ANY game, including games that block Android Split-Screen!
 */
class FloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var prefs: PreferencesManager
    private lateinit var soundEngine: SoundEngine
    private var isCollapsed = false
    private var controlsContainer: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = PreferencesManager(this)
        soundEngine = SoundEngine(this).apply { enabled = prefs.soundEnabled }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        buildOverlay()
    }

    override fun onDestroy() {
        rootView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootView = null
        soundEngine.release()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun toArgb(color: androidx.compose.ui.graphics.Color): Int {
        return Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
    }

    private fun buildOverlay() {
        val palette = ApexPalettes.ObsidianCyber
        val primaryArgb = toArgb(palette.primary)
        val surfaceArgb = Color.argb(228, 12, 15, 22)
        val borderArgb = toArgb(palette.border)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(18)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
            background = GradientDrawable().apply {
                setColor(surfaceArgb)
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), primaryArgb)
            }
        }

        // Top draggable bar
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(2), dp(6), dp(6))
        }

        val title = TextView(this).apply {
            text = "≡  ApexPad العائم"
            setTextColor(primaryArgb)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val toggleBtn = makeChipButton("تصغير", borderArgb, Color.WHITE) {
            isCollapsed = !isCollapsed
            controlsContainer?.visibility = if (isCollapsed) View.GONE else View.VISIBLE
            (it as? TextView)?.text = if (isCollapsed) "إظهار" else "تصغير"
        }

        val closeBtn = makeChipButton("✕", Color.parseColor("#66F43F5E"), Color.WHITE) {
            stopSelf()
        }

        header.addView(title)
        header.addView(toggleBtn)
        header.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(6), 1)
        })
        header.addView(closeBtn)

        // Drag to reposition vertically
        var initialY = 0
        var initialTouchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.y = (initialY + (initialTouchY - event.rawY)).toInt().coerceAtLeast(0)
                    windowManager?.updateViewLayout(container, params)
                    true
                }
                else -> false
            }
        }

        // Controls body
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(2))
        }
        controlsContainer = body

        // Left: D-Pad
        val dpad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        dpad.addView(makePadKey(PadButton.DPAD_UP, "▲", 40, primaryArgb))
        val midRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        midRow.addView(makePadKey(PadButton.DPAD_LEFT, "◄", 40, primaryArgb))
        midRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)) })
        midRow.addView(makePadKey(PadButton.DPAD_RIGHT, "►", 40, primaryArgb))
        dpad.addView(midRow)
        dpad.addView(makePadKey(PadButton.DPAD_DOWN, "▼", 40, primaryArgb))

        // Center: L1 / R1 / Start
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(4), 0)
        }
        val lrRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        lrRow.addView(makePadKey(PadButton.L1, "L1", 34, primaryArgb))
        lrRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(6), 1) })
        lrRow.addView(makePadKey(PadButton.R1, "R1", 34, primaryArgb))
        center.addView(lrRow)
        center.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(8)) })
        center.addView(makePadKey(PadButton.START, "STA", 34, Color.parseColor("#8D98B0")))

        // Right: ABXY
        val abxy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        abxy.addView(makePadKey(PadButton.Y, "Y", 42, toArgb(palette.buttonY)))
        val xbRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        xbRow.addView(makePadKey(PadButton.X, "X", 42, toArgb(palette.buttonX)))
        xbRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)) })
        xbRow.addView(makePadKey(PadButton.B, "B", 42, toArgb(palette.buttonB)))
        abxy.addView(xbRow)
        abxy.addView(makePadKey(PadButton.A, "A", 42, toArgb(palette.buttonA)))

        body.addView(dpad)
        body.addView(center)
        body.addView(abxy)

        container.addView(header)
        container.addView(body)

        rootView = container
        try {
            windowManager?.addView(container, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun makeChipButton(label: String, bgColor: Int, textColor: Int, onClick: (View) -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(textColor)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { onClick(it) }
        }
    }

    private fun makePadKey(button: PadButton, label: String, sizeDp: Int, accent: Int): TextView {
        val normalBg = GradientDrawable().apply {
            setColor(Color.argb(215, 26, 32, 48))
            cornerRadius = dp(sizeDp / 2).toFloat()
            setStroke(dp(1), accent)
        }
        val pressedBg = GradientDrawable().apply {
            setColor(accent)
            cornerRadius = dp(sizeDp / 2).toFloat()
            setStroke(dp(1), Color.WHITE)
        }
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(accent)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            background = normalBg
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = pressedBg
                        setTextColor(Color.BLACK)
                        playButtonFeedback(button)
                        TouchMapperService.instance?.dispatchButtonTap(button)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = normalBg
                        setTextColor(accent)
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun playButtonFeedback(button: PadButton) {
        soundEngine.play(
            when (button) {
                PadButton.A -> SoundEffect.BTN_A
                PadButton.B -> SoundEffect.BTN_B
                PadButton.X -> SoundEffect.BTN_X
                PadButton.Y -> SoundEffect.BTN_Y
                PadButton.L1, PadButton.R1 -> SoundEffect.TRIGGER_CLACK
                PadButton.START -> SoundEffect.START_CLICK
                else -> SoundEffect.DPAD_CLICK
            }
        )
        if (prefs.hapticsEnabled) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(14L)
                }
            } catch (_: Exception) {
            }
        }
    }
}
