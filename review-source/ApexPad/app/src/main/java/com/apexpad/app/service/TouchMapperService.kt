package com.apexpad.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
import com.apexpad.app.model.DefaultMappings
import com.apexpad.app.model.PadButton

/**
 * Accessibility-only touch mapper.
 * All held controls are represented as strokes in ONE active accessibility
 * gesture. This is important: dispatchGesture() cancels a gesture already in
 * progress, so dispatching one gesture per button breaks multi-touch and turns
 * holds into taps. We continue the whole group together every 500 ms.
 */
class TouchMapperService : AccessibilityService() {

    private data class HoldState(
        val pointerId: Int,
        val x: Float,
        val y: Float,
        var stroke: GestureDescription.StrokeDescription? = null,
        var lastX: Float = x + 0.5f,
        var lastY: Float = y + 0.5f,
        var nextX: Float = x,
        var nextY: Float = y,
        var releaseRequested: Boolean = false
    )

    private val handler = Handler(Looper.getMainLooper())
    // All mutations happen on the main thread (the accessibility callback
    // handler and Compose event callbacks both run there).
    private val holds = LinkedHashMap<Int, HoldState>()
    private var gestureInFlight = false
    private var recoveryAttempt = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        TouchDiagnostics.record(this, "SERVICE_CONNECTED")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        TouchDiagnostics.record(this, "SERVICE_INTERRUPT active=${holds.size} inFlight=$gestureInFlight")
        holds.clear()
        gestureInFlight = false
    }

    override fun onDestroy() {
        TouchDiagnostics.record(this, "SERVICE_DESTROY active=${holds.size} inFlight=$gestureInFlight")
        holds.clear()
        gestureInFlight = false
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dispatchTapAt(xPx: Float, yPx: Float) {
        if (holds.isNotEmpty() || gestureInFlight) return
        val (x, y) = clamp(xPx, yPx)
        val path = Path().apply { moveTo(x, y); lineTo(x + 0.5f, y + 0.5f) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 90L, false)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, handler)
    }

    fun dispatchHoldDown(pointerId: Int, xPx: Float, yPx: Float) {
        if (holds.containsKey(pointerId)) {
            TouchDiagnostics.record(this, "ENGINE_DOWN_IGNORED id=$pointerId reason=already_held")
            return
        }
        val (x, y) = clamp(xPx, yPx)
        holds[pointerId] = HoldState(pointerId, x, y)
        TouchDiagnostics.record(this, "ENGINE_DOWN id=$pointerId active=${holds.size} inFlight=$gestureInFlight")
        if (!gestureInFlight) dispatchNextBatch()
    }

    fun dispatchHoldUp(pointerId: Int, xPx: Float, yPx: Float) {
        val state = holds[pointerId] ?: run {
            TouchDiagnostics.record(this, "ENGINE_UP_WITHOUT_DOWN id=$pointerId active=${holds.size}")
            return
        }
        state.releaseRequested = true
        TouchDiagnostics.record(this, "ENGINE_UP id=$pointerId active=${holds.size} inFlight=$gestureInFlight")
        // The current group is allowed to reach its continuation boundary.
        // The next group marks this pointer's continuation as final (UP), while
        // all other pointers continue holding without being cancelled.
        if (!gestureInFlight) dispatchNextBatch()
    }

    private fun dispatchNextBatch() {
        if (gestureInFlight || holds.isEmpty()) return

        val builder = GestureDescription.Builder()
        val finalIds = ArrayList<Int>()
        var strokeCount = 0

        try {
            for (state in holds.values.toList()) {
                val isNew = state.stroke == null
                val stroke = if (isNew) {
                    val path = Path().apply {
                        moveTo(state.x, state.y)
                        lineTo(state.lastX, state.lastY)
                    }
                    GestureDescription.StrokeDescription(
                        path,
                        0L,
                        if (state.releaseRequested) 40L else SEGMENT_MS,
                        !state.releaseRequested
                    )
                } else {
                    val path = Path().apply {
                        moveTo(state.lastX, state.lastY)
                        lineTo(state.nextX, state.nextY)
                    }
                    state.stroke!!.continueStroke(
                        path,
                        0L,
                        if (state.releaseRequested) 40L else SEGMENT_MS,
                        !state.releaseRequested
                    )
                }
                builder.addStroke(stroke)
                strokeCount++
                if (state.releaseRequested) finalIds.add(state.pointerId)
                state.stroke = stroke
                if (!isNew && !state.releaseRequested) {
                    val oldX = state.lastX
                    val oldY = state.lastY
                    state.lastX = state.nextX
                    state.lastY = state.nextY
                    state.nextX = oldX
                    state.nextY = oldY
                }
            }
        } catch (e: Exception) {
            TouchDiagnostics.record(this, "BUILD_EXCEPTION type=${e.javaClass.simpleName} message=${e.message}")
            holds.clear()
            gestureInFlight = false
            return
        }

        if (strokeCount == 0) return
        gestureInFlight = true
        val accepted = dispatchGesture(
            builder.build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    TouchDiagnostics.record(this@TouchMapperService, "GESTURE_COMPLETED strokes=$strokeCount final=${finalIds.size} activeBefore=${holds.size}")
                    finalIds.forEach { holds.remove(it) }
                    gestureInFlight = false
                    recoveryAttempt = 0
                    if (holds.isNotEmpty()) dispatchNextBatch()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    recoverAfterGestureFailure(finalIds, "cancelled")
                }
            },
            handler
        )
        TouchDiagnostics.record(this, "GESTURE_DISPATCH accepted=$accepted strokes=$strokeCount final=${finalIds.size} active=${holds.size}")
        if (!accepted) {
            recoverAfterGestureFailure(finalIds, "rejected")
        }
    }


    private fun recoverAfterGestureFailure(finalIds: List<Int>, reason: String) {
        TouchDiagnostics.record(
            this,
            "GESTURE_RECOVERY reason=$reason final=${finalIds.size} active=${holds.size}"
        )

        // Buttons whose physical release was already requested must not be
        // pressed again after Android cancels the synthetic gesture.
        finalIds.forEach { holds.remove(it) }

        // Recreate the remaining held contacts as fresh DOWN strokes.
        holds.values.forEach { state ->
            state.stroke = null
            state.lastX = state.x + 0.5f
            state.lastY = state.y + 0.5f
            state.nextX = state.x
            state.nextY = state.y
        }

        gestureInFlight = false

        if (holds.isEmpty()) {
            recoveryAttempt = 0
            return
        }

        val delayMs = when (recoveryAttempt.coerceAtMost(3)) {
            0 -> 120L
            1 -> 250L
            2 -> 500L
            else -> 1000L
        }
        recoveryAttempt = (recoveryAttempt + 1).coerceAtMost(4)

        handler.postDelayed({
            if (!gestureInFlight && holds.isNotEmpty()) {
                dispatchNextBatch()
            }
        }, delayMs)
    }

    fun releaseAll() {
        TouchDiagnostics.record(this, "RELEASE_ALL active=${holds.size} inFlight=$gestureInFlight")
        holds.values.forEach { it.releaseRequested = true }
        if (!gestureInFlight) dispatchNextBatch()
    }

    fun dispatchButtonTap(button: PadButton) {
        val point = DefaultMappings.points[button] ?: return
        val metrics: DisplayMetrics = resources.displayMetrics
        dispatchTapAt(point.xFraction * metrics.widthPixels, point.yFraction * metrics.heightPixels)
    }

    private fun clamp(xPx: Float, yPx: Float): Pair<Float, Float> {
        val metrics: DisplayMetrics = resources.displayMetrics
        return Pair(
            xPx.coerceIn(1f, (metrics.widthPixels - 1).coerceAtLeast(1).toFloat()),
            yPx.coerceIn(1f, (metrics.heightPixels - 1).coerceAtLeast(1).toFloat())
        )
    }

    companion object {
        private const val SEGMENT_MS = 500L
        @Volatile var instance: TouchMapperService? = null
            private set
        val isEnabled: Boolean get() = instance != null
    }
}
