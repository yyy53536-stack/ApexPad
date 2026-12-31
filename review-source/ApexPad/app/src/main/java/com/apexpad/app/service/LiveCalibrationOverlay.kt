package com.apexpad.app.service

import android.app.AlertDialog
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.apexpad.app.data.PreferencesManager
import com.apexpad.app.model.DefaultMappings
import com.apexpad.app.model.NormalizedPoint
import com.apexpad.app.model.PadButton

/**
 * Live Calibration Overlay — fixed RTL bug!
 * Forces LAYOUT_DIRECTION_LTR + Gravity.TOP|LEFT + translation (v.x/v.y) so every
 * floating button glides freely in full 360° (left/right/up/down) directly over the game.
 */
class LiveCalibrationOverlay : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: FrameLayout? = null
    private lateinit var prefs: PreferencesManager
    private var gamePackage: String = "default_game"
    private val markerViews = HashMap<PadButton, TextView>()
    private val currentPoints = HashMap<PadButton, NormalizedPoint>()

    private var realW = 1080
    private var realH = 2400
    // Window coordinates are not guaranteed to start at physical screen (0,0)
    // on every Android skin / inset configuration. Keep the actual overlay origin.
    private var overlayOriginX = 0
    private var overlayOriginY = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        gamePackage = intent?.getStringExtra(EXTRA_PACKAGE_NAME) ?: "default_game"
        if (rootView == null) {
            prefs = PreferencesManager(this)
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager?.defaultDisplay?.getRealMetrics(metrics)
            realW = metrics.widthPixels.coerceAtLeast(1)
            realH = metrics.heightPixels.coerceAtLeast(1)
            buildOverlay()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        rootView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootView = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun buildOverlay() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
        }

        // CRITICAL FIX: Force LTR so markers are NOT snapped to the right edge on Arabic phones!
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.argb(40, 0, 0, 0))
        }

        // Floating Save / Reset / Close bar at bottom
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 10, 14, 22))
                cornerRadius = dp(50).toFloat()
                setStroke(dp(1), Color.parseColor("#E6B84C"))
            }
        }

        val saveBtn = makePill("✓ حفظ", Color.parseColor("#E6B84C"), Color.BLACK) {
            val loc = IntArray(2)
            for ((btn, view) in markerViews) {
                view.getLocationOnScreen(loc)
                val cx = (loc[0] + view.width / 2f).coerceIn(1f, realW - 1f)
                val cy = (loc[1] + view.height / 2f).coerceIn(1f, realH - 1f)
                prefs.saveButtonPoint(gamePackage, btn, NormalizedPoint(cx / realW.toFloat(), cy / realH.toFloat()))
            }
            prefs.saveMappedButtons(gamePackage, markerViews.keys)
            Toast.makeText(this, "تم حفظ أماكن الأزرار ✓", Toast.LENGTH_SHORT).show()
            stopSelf()
        }

        val resetBtn = makePill("↺ ضبط", Color.parseColor("#1E293B"), Color.WHITE) {
            prefs.resetButtonPoints(gamePackage)
            prefs.saveMappedButtons(gamePackage, DefaultMappings.points.keys)
            for (btn in markerViews.keys.toList()) {
                if (btn !in DefaultMappings.points) {
                    rootView?.removeView(markerViews.remove(btn))
                    currentPoints.remove(btn)
                }
            }
            for (btn in DefaultMappings.points.keys) {
                val pt = DefaultMappings.points[btn] ?: continue
                currentPoints[btn] = pt
                if (markerViews[btn] == null) addMarker(btn, pt)
                positionMarker(markerViews[btn], pt)
            }
        }

        val addBtn = makePill("＋ زر", Color.parseColor("#243449"), Color.WHITE) {
            val available = PadButton.values().filter { it !in markerViews.keys }
            if (available.isEmpty()) {
                Toast.makeText(this, "كل أزرار يد التحكم مضافة بالفعل", Toast.LENGTH_SHORT).show()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("إضافة زر عائم")
                    .setItems(available.map { it.label }.toTypedArray()) { _, which ->
                        val btn = available[which]
                        val point = NormalizedPoint(0.5f, 0.30f)
                        currentPoints[btn] = point
                        addMarker(btn, point)
                        prefs.saveMappedButtons(gamePackage, markerViews.keys)
                    }
                    .setNegativeButton("إلغاء", null)
                    .create().also { dialog ->
                        dialog.window?.setType(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE)
                        dialog.show()
                    }
            }
        }

        val closeBtn = makePill("✕", Color.parseColor("#88F43F5E"), Color.WHITE) {
            stopSelf()
        }

        bar.addView(saveBtn)
        bar.addView(space(8))
        bar.addView(addBtn)
        bar.addView(space(8))
        bar.addView(resetBtn)
        bar.addView(space(8))
        bar.addView(closeBtn)

        val barParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            bottomMargin = dp(28)
        }
        root.addView(bar, barParams)

        rootView = root
        for (btn in prefs.getMappedButtons(gamePackage)) {
            val savedPt = prefs.getButtonPoint(gamePackage, btn)
            currentPoints[btn] = savedPt
            addMarker(btn, savedPt)
        }

        try {
            windowManager?.addView(root, params)
            root.post {
                val origin = IntArray(2)
                root.getLocationOnScreen(origin)
                overlayOriginX = origin[0]
                overlayOriginY = origin[1]
                for ((btn, marker) in markerViews) {
                    val point = currentPoints[btn] ?: continue
                    marker.x = point.xFraction * realW - overlayOriginX - dp(56) / 2f
                    marker.y = point.yFraction * realH - overlayOriginY - dp(56) / 2f
                }
            }
        } catch (_: Exception) {
            Toast.makeText(this, "فعّل إذن الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    private fun addMarker(btn: PadButton, savedPt: NormalizedPoint) {
        val root = rootView ?: return
        val markerSize = dp(56)
        val halfMarker = markerSize / 2f
        val accent = when (btn) {
                PadButton.A -> Color.parseColor("#10B981")
                PadButton.B -> Color.parseColor("#F43F5E")
                PadButton.X -> Color.parseColor("#38BDF8")
                PadButton.Y -> Color.parseColor("#F59E0B")
                else -> Color.parseColor("#E6B84C")
            }

        val marker = TextView(this).apply {
            text = btn.label.take(3)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(205, 14, 18, 28))
                setStroke(dp(2), accent)
            }
        }
        val lp = FrameLayout.LayoutParams(markerSize, markerSize).apply { gravity = Gravity.TOP or Gravity.LEFT }
        marker.x = savedPt.xFraction * realW - halfMarker
        marker.y = savedPt.yFraction * realH - halfMarker
        var downAt = 0L
        var moved = false
        marker.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downAt = android.os.SystemClock.elapsedRealtime(); moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    moved = true
                    val screenX = event.rawX.coerceIn(halfMarker, realW - halfMarker)
                    val screenY = event.rawY.coerceIn(halfMarker, realH - halfMarker)
                    v.x = screenX - overlayOriginX - halfMarker
                    v.y = screenY - overlayOriginY - halfMarker
                    currentPoints[btn] = NormalizedPoint(screenX / realW.toFloat(), screenY / realH.toFloat())
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && android.os.SystemClock.elapsedRealtime() - downAt > 700L && markerViews.size > 1) {
                        root.removeView(v)
                        markerViews.remove(btn)
                        currentPoints.remove(btn)
                        prefs.saveMappedButtons(gamePackage, markerViews.keys)
                        Toast.makeText(this, "تمت إزالة ${btn.label}. لإعادته اضغط ＋ زر", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
        markerViews[btn] = marker
        root.addView(marker, lp)
        root.post {
            marker.x = savedPt.xFraction * realW - overlayOriginX - halfMarker
            marker.y = savedPt.yFraction * realH - overlayOriginY - halfMarker
        }
    }

    private fun positionMarker(view: View?, pt: NormalizedPoint) {
        view ?: return
        val halfMarker = dp(56) / 2f
        view.x = (pt.xFraction * realW) - overlayOriginX - halfMarker
        view.y = (pt.yFraction * realH) - overlayOriginY - halfMarker
    }

    private fun makePill(text: String, bg: Int, fg: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(fg)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = GradientDrawable().apply {
                setColor(bg)
                cornerRadius = dp(50).toFloat()
            }
            setOnClickListener { onClick() }
        }
    }

    private fun space(wDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(dp(wDp), 1)
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }
}
