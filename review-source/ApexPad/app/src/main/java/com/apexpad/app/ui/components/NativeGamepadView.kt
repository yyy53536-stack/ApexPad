package com.apexpad.app.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.apexpad.app.model.PadButton
import kotlin.math.abs
import kotlin.math.hypot

/**
 * One Android View owns the complete gamepad touch stream.
 * Keeping all controls in one View is intentional: Android delivers every
 * pointer (including POINTER_DOWN/POINTER_UP) to the same owner, so separate
 * Compose interop nodes cannot steal or cancel each other's streams.
 */
class NativeGamepadView(
    context: Context,
    var onButtonDown: (PadButton) -> Unit,
    var onButtonUp: (PadButton) -> Unit,
    var joystickEnabled: Boolean
) : View(context) {

    private data class Contact(val button: PadButton?, val isStick: Boolean = false)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val contacts = LinkedHashMap<Int, Contact>()
    private val activeCounts = HashMap<PadButton, Int>()
    private val hitRects = LinkedHashMap<PadButton, RectF>()
    private val stickRect = RectF()
    private var stickPointerId = -1
    private var stickX = 0f
    private var stickY = 0f
    private var stickCenterX = 0f
    private var stickCenterY = 0f
    private var stickRadius = 0f
    private var activeStickDirection: PadButton? = null

    private val backgroundColor = Color.rgb(20, 26, 38)
    private val normalColor = Color.rgb(43, 54, 74)
    private val pressedColor = Color.rgb(38, 150, 125)
    private val textColor = Color.WHITE

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateGeometry()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(backgroundColor)
        calculateGeometry()
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.LTGRAY
        paint.textSize = 12f
        canvas.drawText("APEXPAD • NATIVE CONTROLS", width / 2f, 17f, paint)

        drawShoulder(canvas, PadButton.L2, "L2")
        drawShoulder(canvas, PadButton.L1, "L1")
        drawShoulder(canvas, PadButton.R1, "R1")
        drawShoulder(canvas, PadButton.R2, "R2")

        if (joystickEnabled) drawStick(canvas) else {
            drawButton(canvas, PadButton.DPAD_UP, "↑")
            drawButton(canvas, PadButton.DPAD_LEFT, "←")
            drawButton(canvas, PadButton.DPAD_RIGHT, "→")
            drawButton(canvas, PadButton.DPAD_DOWN, "↓")
        }

        drawButton(canvas, PadButton.Y, "Y")
        drawButton(canvas, PadButton.X, "X")
        drawButton(canvas, PadButton.B, "B")
        drawButton(canvas, PadButton.A, "A")
        drawButton(canvas, PadButton.SELECT, "SEL")
        drawButton(canvas, PadButton.START, "START")
    }

    private fun calculateGeometry() {
        hitRects.clear()
        val w = width.toFloat()
        val h = height.toFloat()
        val margin = (w * 0.025f).coerceAtLeast(8f)
        val shoulderH = (h * 0.12f).coerceIn(34f, 54f)
        val shoulderW = (w * 0.19f).coerceIn(58f, 104f)
        val shoulderGap = (w * 0.025f).coerceAtLeast(8f)

        hitRects[PadButton.L2] = RectF(margin, 25f, margin + shoulderW, 25f + shoulderH)
        hitRects[PadButton.L1] = RectF(margin + shoulderW + shoulderGap, 25f, margin + 2 * shoulderW + shoulderGap, 25f + shoulderH)
        hitRects[PadButton.R2] = RectF(w - margin - shoulderW, 25f, w - margin, 25f + shoulderH)
        hitRects[PadButton.R1] = RectF(w - margin - 2 * shoulderW - shoulderGap, 25f, w - margin - shoulderW - shoulderGap, 25f + shoulderH)

        val buttonD = (w * 0.145f).coerceIn(42f, 66f)
        val gap = buttonD * 0.16f
        val rightX = w * 0.78f
        val centerY = h * 0.59f
        hitRects[PadButton.Y] = RectF(rightX - buttonD / 2f, centerY - buttonD - gap, rightX + buttonD / 2f, centerY - gap)
        hitRects[PadButton.X] = RectF(rightX - buttonD * 1.5f - gap, centerY - buttonD / 2f, rightX - buttonD / 2f - gap, centerY + buttonD / 2f)
        hitRects[PadButton.B] = RectF(rightX + buttonD / 2f + gap, centerY - buttonD / 2f, rightX + buttonD * 1.5f + gap, centerY + buttonD / 2f)
        hitRects[PadButton.A] = RectF(rightX - buttonD / 2f, centerY + gap, rightX + buttonD / 2f, centerY + buttonD + gap)

        val dpadD = (w * 0.145f).coerceIn(42f, 66f)
        val leftX = w * 0.22f
        val dpadY = h * 0.59f
        hitRects[PadButton.DPAD_UP] = RectF(leftX - dpadD / 2f, dpadY - dpadD - gap, leftX + dpadD / 2f, dpadY - gap)
        hitRects[PadButton.DPAD_LEFT] = RectF(leftX - dpadD * 1.5f - gap, dpadY - dpadD / 2f, leftX - dpadD / 2f - gap, dpadY + dpadD / 2f)
        hitRects[PadButton.DPAD_RIGHT] = RectF(leftX + dpadD / 2f + gap, dpadY - dpadD / 2f, leftX + dpadD * 1.5f + gap, dpadY + dpadD / 2f)
        hitRects[PadButton.DPAD_DOWN] = RectF(leftX - dpadD / 2f, dpadY + gap, leftX + dpadD / 2f, dpadY + dpadD + gap)

        val smallW = (w * 0.14f).coerceIn(48f, 72f)
        val smallH = (h * 0.10f).coerceIn(30f, 42f)
        val smallY = h * 0.86f
        hitRects[PadButton.SELECT] = RectF(w * 0.43f - smallW / 2f, smallY, w * 0.43f + smallW / 2f, smallY + smallH)
        hitRects[PadButton.START] = RectF(w * 0.57f - smallW / 2f, smallY, w * 0.57f + smallW / 2f, smallY + smallH)

        stickCenterX = leftX
        stickCenterY = dpadY
        stickRadius = (w * 0.19f).coerceIn(54f, 88f)
        stickRect.set(stickCenterX - stickRadius, stickCenterY - stickRadius, stickCenterX + stickRadius, stickCenterY + stickRadius)
    }

    private fun drawButton(canvas: Canvas, button: PadButton, label: String) {
        val rect = hitRects[button] ?: return
        val active = activeCounts.containsKey(button)
        paint.color = if (active) pressedColor else normalColor
        canvas.drawRoundRect(rect, rect.width() * 0.18f, rect.height() * 0.18f, paint)
        paint.color = textColor
        paint.textSize = if (label.length > 2) 12f else 21f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, rect.centerX(), rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
    }

    private fun drawShoulder(canvas: Canvas, button: PadButton, label: String) {
        val rect = hitRects[button] ?: return
        paint.color = if (activeCounts.containsKey(button)) pressedColor else normalColor
        canvas.drawRoundRect(rect, 9f, 9f, paint)
        paint.color = textColor
        paint.textSize = 15f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, rect.centerX(), rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint)
    }

    private fun drawStick(canvas: Canvas) {
        paint.color = Color.rgb(36, 46, 64)
        canvas.drawCircle(stickCenterX, stickCenterY, stickRadius, paint)
        paint.color = Color.rgb(83, 101, 128)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawCircle(stickCenterX, stickCenterY, stickRadius, paint)
        paint.style = Paint.Style.FILL
        paint.color = if (stickPointerId != -1) pressedColor else Color.rgb(87, 111, 148)
        val knobX = if (stickPointerId != -1) stickX else stickCenterX
        val knobY = if (stickPointerId != -1) stickY else stickCenterY
        canvas.drawCircle(knobX, knobY, stickRadius * 0.43f, paint)
        paint.color = Color.LTGRAY
        paint.textSize = 12f
        canvas.drawText("STICK", stickCenterX, stickCenterY + stickRadius + 17f, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                val id = event.getPointerId(index)
                if (!contacts.containsKey(id)) {
                    val x = event.getX(index)
                    val y = event.getY(index)
                    if (joystickEnabled && stickPointerId == -1 && stickRect.contains(x, y)) {
                        contacts[id] = Contact(null, true)
                        stickPointerId = id
                        updateStick(x, y)
                    } else {
                        val button = hitRects.entries.firstOrNull { it.value.contains(x, y) }?.key
                        contacts[id] = Contact(button)
                        if (button != null) press(button)
                    }
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)
                    if (id == stickPointerId) updateStick(event.getX(i), event.getY(i))
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                val id = event.getPointerId(event.actionIndex)
                releaseContact(id)
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                releaseEverything()
                invalidate()
                return true
            }
        }
        return true
    }

    private fun press(button: PadButton) {
        val count = activeCounts[button] ?: 0
        activeCounts[button] = count + 1
        if (count == 0) onButtonDown(button)
    }

    private fun release(button: PadButton) {
        val count = activeCounts[button] ?: return
        if (count <= 1) {
            activeCounts.remove(button)
            onButtonUp(button)
        } else activeCounts[button] = count - 1
    }

    private fun releaseContact(pointerId: Int) {
        val contact = contacts.remove(pointerId) ?: return
        if (contact.isStick) {
            if (pointerId == stickPointerId) {
                setStickDirection(null)
                stickPointerId = -1
            }
        } else contact.button?.let(::release)
    }

    private fun releaseEverything() {
        contacts.keys.toList().forEach(::releaseContact)
        activeCounts.keys.toList().forEach { button ->
            activeCounts.remove(button)
            onButtonUp(button)
        }
        setStickDirection(null)
        stickPointerId = -1
    }

    private fun updateStick(x: Float, y: Float) {
        val dx = x - stickCenterX
        val dy = y - stickCenterY
        val distance = hypot(dx, dy)
        val limit = stickRadius * 0.78f
        val factor = if (distance > limit && distance > 0f) limit / distance else 1f
        stickX = stickCenterX + dx * factor
        stickY = stickCenterY + dy * factor
        val next = if (distance < stickRadius * 0.18f) null else if (abs(dx) > abs(dy)) {
            if (dx > 0) PadButton.DPAD_RIGHT else PadButton.DPAD_LEFT
        } else {
            if (dy > 0) PadButton.DPAD_DOWN else PadButton.DPAD_UP
        }
        setStickDirection(next)
    }

    private fun setStickDirection(next: PadButton?) {
        if (next == activeStickDirection) return
        activeStickDirection?.let(::release)
        activeStickDirection = next
        next?.let(::press)
    }

    override fun onDetachedFromWindow() {
        releaseEverything()
        super.onDetachedFromWindow()
    }
}
