package com.twodzone.engine.ui

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal0

/**
 * A screen-space push button for HUDs and menus. (x, y) is the button center.
 * Fires [onClick] when released.
 */
open class UIButton(name: String = "Button") : Node2D(name), TouchListener, com.twodzone.engine.core.SerializableNode {

    var text: String = ""
    var width: Float = 120f
    var height: Float = 28f

    /** Fired when the button is tapped and released. */
    val onClick = Signal0()

    var normalColor: Int = Colors.withAlpha(Colors.DARK_GRAY, 0.9f)
    var pressedColor: Int = Colors.withAlpha(Colors.CYAN, 0.8f)
    var hoverColor: Int = Colors.withAlpha(Colors.GRAY, 0.9f)
    var borderColor: Int = Colors.withAlpha(Colors.WHITE, 0.5f)
    var textColor: Int = Colors.WHITE
    var fontSize: Float = 10f

    private var pressed = false
    private var pressedPointerId = -1

    init {
        screenSpace = true
        zIndex = 100
    }

    override fun saveState(obj: org.json.JSONObject) {
        obj.put("text", text)
        obj.put("width", width.toDouble())
        obj.put("height", height.toDouble())
        obj.put("fontSize", fontSize.toDouble())
        obj.put("textColor", textColor)
    }

    override fun loadState(obj: org.json.JSONObject) {
        text = obj.optString("text", "")
        width = obj.optDouble("width", 120.0).toFloat()
        height = obj.optDouble("height", 28.0).toFloat()
        fontSize = obj.optDouble("fontSize", 10.0).toFloat()
        textColor = obj.optInt("textColor", Colors.WHITE)
    }

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    private fun hitTest(x: Float, y: Float): Boolean {
        return x >= position.x - width * 0.5f && x <= position.x + width * 0.5f &&
            y >= position.y - height * 0.5f && y <= position.y + height * 0.5f
    }

    // ---------------------------------------------------------- TouchListener

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible || !active) return false
        if (hitTest(x, y)) {
            pressed = true
            pressedPointerId = pointerId
            return true
        }
        return false
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        // Keep pressed state; click fires on release.
    }

    override fun onTouchUp(pointerId: Int) {
        if (pressed && pointerId == pressedPointerId) {
            pressed = false
            pressedPointerId = -1
            onClick.emit()
        }
    }

    // ---------------------------------------------------------------- drawing

    override fun draw(r: Renderer) {
        val x = position.x - width * 0.5f
        val y = position.y - height * 0.5f
        val bg = if (pressed) pressedColor else normalColor

        r.drawSolidRect(x, y, width, height, bg, alpha)
        r.drawRectOutline(x, y, width, height, borderColor, 1f, alpha)
        if (text.isNotEmpty()) {
            r.drawText(
                text,
                position.x,
                position.y + fontSize * 0.36f,
                fontSize,
                textColor,
                android.graphics.Paint.Align.CENTER,
                alpha
            )
        }
    }
}
