package com.twodzone.engine.debug

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D

/**
 * Engine debug HUD: fps, draw calls, physics body count. Add it to any scene
 * (or enable `config.debugOverlay` in your game and add one globally).
 */
open class DebugOverlay : Node2D("DebugOverlay") {

    var textColor: Int = Colors.GREEN
    var backgroundColor: Int = Colors.withAlpha(Colors.BLACK, 0.45f)

    init {
        screenSpace = true
        zIndex = 10000
    }

    override fun draw(r: Renderer) {
        val g = game
        val fps = g.stats.fps
        val bodies = scene?.physics?.bodyCount ?: 0
        val tweens = g.tweens.activeCount

        r.drawSolidRect(2f, 2f, 168f, 54f, backgroundColor)
        r.drawText("FPS  ${"%.0f".format(fps)}  ${r.backendName}", 6f, 12f, 8f, textColor)
        r.drawText("DRAW ${r.drawCalls}  BODY $bodies  TWN $tweens", 6f, 22f, 8f, textColor)
        r.drawText(
            "UPD ${"%.1f".format(g.stats.updateMs)}ms  RND ${"%.1f".format(g.stats.renderMs)}ms",
            6f, 32f, 8f, textColor
        )
        val cam = r.camera
        if (cam != null) {
            r.drawText("CAM ${cam.renderX.toInt()},${cam.renderY.toInt()}", 6f, 42f, 8f, textColor)
        }
    }
}
