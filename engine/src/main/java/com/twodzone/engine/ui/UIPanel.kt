package com.twodzone.engine.ui

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D

/**
 * A screen-space rectangle panel (menu background). (x, y) is the center.
 */
open class UIPanel(name: String = "Panel") : Node2D(name) {

    var width: Float = 160f
    var height: Float = 100f
    var color: Int = Colors.withAlpha(Colors.BLACK, 0.75f)
    var borderColor: Int = Colors.withAlpha(Colors.WHITE, 0.35f)
    var borderWidth: Float = 1.5f

    init {
        screenSpace = true
        zIndex = 50
    }

    override fun draw(r: Renderer) {
        val x = position.x - width * 0.5f
        val y = position.y - height * 0.5f
        r.drawSolidRect(x, y, width, height, color, alpha)
        if (borderWidth > 0f) {
            r.drawRectOutline(x, y, width, height, borderColor, borderWidth, alpha)
        }
    }
}
