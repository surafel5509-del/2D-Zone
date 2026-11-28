package com.twodzone.engine.tools

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D

/**
 * Debug tool: shows every known input action and whether it is currently
 * pressed, plus the active touch pointers. Great for testing bindings.
 */
open class InputViewer(
    private var x: Float = 130f,
    private var y: Float = 200f
) : Node2D("InputViewer") {

    init {
        screenSpace = true
        zIndex = 9400
    }

    fun placeAt(x: Float, y: Float) {
        this.x = x
        this.y = y
    }

    override fun draw(r: Renderer) {
        val input = game.input
        val actions = input.knownActions().sorted()

        val lineHeight = 9f
        val width = 92f
        val height = (actions.size + 1) * lineHeight + 6f

        r.drawSolidRect(x, y, width, height, Colors.withAlpha(Colors.BLACK, 0.5f))
        r.drawText("INPUT", x + 4f, y + 9f, 7f, Colors.withAlpha(Colors.CYAN, 0.9f))

        var yy = y + 9f + lineHeight
        for (action in actions) {
            val pressed = input.isActionPressed(action)
            r.drawSolidRect(
                x + 4f, yy - 5.5f, 5f, 5f,
                if (pressed) Colors.GREEN else Colors.withAlpha(Colors.GRAY, 0.6f)
            )
            r.drawText(action, x + 12f, yy, 7f, if (pressed) Colors.WHITE else Colors.LIGHT_GRAY)
            yy += lineHeight
        }
    }
}
