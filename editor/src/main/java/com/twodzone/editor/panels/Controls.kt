package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D

/** A rectangular editor button with an optional toggle state. */
class EButton(
    val label: String,
    var x: Float,
    var y: Float,
    var w: Float,
    var h: Float,
    val toggled: () -> Boolean = { false },
    val onClick: () -> Unit
)

/**
 * Base class for editor dock panels: a screen-space node with button
 * handling and touch forwarding for custom interactions (drag-scrub, paint).
 */
abstract class PanelNode(name: String) : Node2D(name), TouchListener {

    val buttons = ArrayList<EButton>()

    init {
        screenSpace = true
        zIndex = 500
    }

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    fun button(
        label: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float = 22f,
        toggled: () -> Boolean = { false },
        onClick: () -> Unit
    ): EButton {
        val b = EButton(label, x, y, w, h, toggled, onClick)
        buttons.add(b)
        return b
    }

    fun hitButton(b: EButton, x: Float, y: Float): Boolean =
        x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible || !active) return false
        for (b in buttons) {
            if (hitButton(b, x, y)) {
                b.onClick()
                return true
            }
        }
        return onPanelTouch(pointerId, x, y)
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        onPanelMove(pointerId, x, y)
    }

    override fun onTouchUp(pointerId: Int) {
        onPanelUp(pointerId)
    }

    /** Panel hit test outside of buttons. Return true to consume. */
    open fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean = false

    open fun onPanelMove(pointerId: Int, x: Float, y: Float) {}

    open fun onPanelUp(pointerId: Int) {}

    fun drawButtons(r: Renderer) {
        for (b in buttons) {
            val active = b.toggled()
            val bg = when {
                active -> Colors.rgb(74, 116, 200)
                else -> Colors.rgb(54, 58, 74)
            }
            r.drawSolidRect(b.x, b.y, b.w, b.h, bg, alpha)
            r.drawRectOutline(b.x, b.y, b.w, b.h, Colors.withAlpha(Colors.WHITE, 0.22f), 1f, alpha)
            r.drawText(
                b.label, b.x + b.w * 0.5f, b.y + b.h * 0.68f,
                9f, Colors.WHITE, Paint.Align.CENTER, alpha
            )
        }
    }

    fun drawHeader(r: Renderer, text: String, x: Float, y: Float) {
        r.drawText(text, x, y, 10f, Colors.rgb(170, 190, 230), alpha = alpha)
    }
}
