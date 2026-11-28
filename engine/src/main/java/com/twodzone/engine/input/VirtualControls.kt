package com.twodzone.engine.input

import android.graphics.Paint
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D
import kotlin.math.min
import kotlin.math.sqrt

/**
 * On-screen touch controls drawn by the engine: a virtual analog joystick
 * (left half of the screen) and circular action buttons. Feeds [Input]
 * actions, so game code just reads `isActionPressed("jump")`.
 */
open class VirtualControls : Node2D("VirtualControls"), TouchListener {

    /** An on-screen action button. */
    class TouchButton(
        val action: String,
        var label: String,
        var x: Float,
        var y: Float,
        var radius: Float
    ) {
        internal var pointerId: Int = -1
    }

    // Joystick -----------------------------------------------------------------
    var showJoystick: Boolean = true

    /** Fixed joystick base position (virtual screen px). */
    var baseX: Float = 62f
    var baseY: Float = 210f

    /** Joystick config: base and knob radii in virtual pixels. */
    var stickRadius: Float = 30f
    var knobRadius: Float = 13f

    /** Analog stick dead zone (0..1). */
    var deadZone: Float = 0.18f

    /** Action names fed by the stick directions. */
    var actionLeft: String = "left"
    var actionRight: String = "right"
    var actionUp: String = "up"
    var actionDown: String = "down"

    /** Analog value in -1..1. */
    var analogX: Float = 0f
        private set
    var analogY: Float = 0f
        private set

    private var stickPointerId: Int = -1
    private var knobX: Float = 0f
    private var knobY: Float = 0f

    // Buttons -------------------------------------------------------------------
    private val buttons = ArrayList<TouchButton>()

    fun addButton(action: String, label: String, x: Float, y: Float, radius: Float = 22f): TouchButton {
        val b = TouchButton(action, label, x, y, radius)
        buttons.add(b)
        return b
    }

    fun clearButtons() {
        for (b in buttons) {
            if (b.pointerId >= 0) inputOrNull()?.releaseTouch(b.action)
        }
        buttons.clear()
    }

    // Appearance ----------------------------------------------------------------
    var baseColor: Int = Colors.withAlpha(Colors.DARK_GRAY, 0.55f)
    var knobColor: Int = Colors.withAlpha(Colors.LIGHT_GRAY, 0.75f)
    var buttonColor: Int = Colors.withAlpha(Colors.DARK_GRAY, 0.55f)
    var buttonActiveColor: Int = Colors.withAlpha(Colors.CYAN, 0.7f)
    var labelColor: Int = Colors.WHITE

    init {
        screenSpace = true
        zIndex = 500
    }

    private fun inputOrNull(): com.twodzone.engine.input.Input? =
        scene?.game?.input

    // ---------------------------------------------------------- TouchListener

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        val input = inputOrNull() ?: return false

        // Buttons first (they sit above the joystick zone).
        for (b in buttons) {
            val dx = x - b.x
            val dy = y - b.y
            if (dx * dx + dy * dy <= b.radius * b.radius * 1.25f) {
                b.pointerId = pointerId
                input.holdTouch(b.action)
                return true
            }
        }

        if (showJoystick && stickPointerId == -1 && x < virtualHalfWidth()) {
            stickPointerId = pointerId
            updateStick(x, y)
            return true
        }
        return false
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        if (pointerId == stickPointerId) {
            updateStick(x, y)
        }
    }

    override fun onTouchUp(pointerId: Int) {
        val input = inputOrNull() ?: return

        for (b in buttons) {
            if (b.pointerId == pointerId) {
                b.pointerId = -1
                input.releaseTouch(b.action)
            }
        }

        if (pointerId == stickPointerId) {
            stickPointerId = -1
            setAnalog(0f, 0f)
        }
    }

    private fun virtualHalfWidth(): Float {
        val s = scene
        return (s?.game?.config?.virtualWidth ?: 480) * 0.5f
    }

    private fun updateStick(x: Float, y: Float) {
        var dx = (x - baseX) / stickRadius
        var dy = (y - baseY) / stickRadius
        val len = sqrt(dx * dx + dy * dy)
        if (len > 1f) {
            dx /= len
            dy /= len
        }
        setAnalog(dx, dy)
    }

    private fun setAnalog(x: Float, y: Float) {
        val input = inputOrNull()
        analogX = if (kotlin.math.abs(x) < deadZone) 0f else x
        analogY = if (kotlin.math.abs(y) < deadZone) 0f else y
        knobX = analogX * stickRadius
        knobY = analogY * stickRadius

        if (input != null) {
            if (analogX < -0.3f) input.pressAction(actionLeft) else input.releaseAction(actionLeft)
            if (analogX > 0.3f) input.pressAction(actionRight) else input.releaseAction(actionRight)
            if (analogY < -0.3f) input.pressAction(actionUp) else input.releaseAction(actionUp)
            if (analogY > 0.3f) input.pressAction(actionDown) else input.releaseAction(actionDown)
        }
    }

    // ---------------------------------------------------------------- drawing

    override fun draw(r: Renderer) {
        if (alpha <= 0f) return

        if (showJoystick) {
            r.drawCircle(baseX, baseY, stickRadius, baseColor, alpha, filled = true)
            r.drawCircle(baseX, baseY, stickRadius, Colors.withAlpha(Colors.WHITE, 0.35f), alpha, filled = false)
            r.drawCircle(baseX + knobX, baseY + knobY, knobRadius, knobColor, alpha, filled = true)
        }

        for (b in buttons) {
            val active = b.pointerId >= 0
            val color = if (active) buttonActiveColor else buttonColor
            r.drawCircle(b.x, b.y, b.radius, color, alpha, filled = true)
            r.drawCircle(b.x, b.y, b.radius, Colors.withAlpha(Colors.WHITE, 0.35f), alpha, filled = false)
            if (b.label.isNotEmpty()) {
                val size = min(b.radius * 0.9f, 16f)
                r.drawText(
                    b.label,
                    b.x,
                    b.y + size * 0.36f,
                    size,
                    labelColor,
                    Paint.Align.CENTER,
                    alpha
                )
            }
        }
    }
}
