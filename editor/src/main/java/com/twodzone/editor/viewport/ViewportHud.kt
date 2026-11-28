package com.twodzone.editor.viewport

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D

/**
 * Screen-space viewport HUD: the "EDIT · scene · FPS · N objects" status
 * chip and the zoom control in the viewport's top-right corner.
 */
class ViewportHud(
    private val session: EditorSession,
    private val viewport: EditorViewport
) : Node2D("ViewportHud"), TouchListener {

    init {
        screenSpace = true
        zIndex = 8000
    }

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    private fun countNodes(node: Node): Int {
        var n = if (node === session.sceneRoot) 0 else 1
        for (child in node.children) n += countNodes(child)
        return n
    }

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible) return false
        // zoom widget: (926..962) x (62..140)
        if (x in 926f..962f) {
            when (y) {
                in 62f..88f -> { viewport.zoomBy(1.25f); return true }
                in 114f..140f -> { viewport.zoomBy(0.8f); return true }
            }
        }
        return false
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {}
    override fun onTouchUp(pointerId: Int) {}

    override fun draw(r: Renderer) {
        // ---- status chip --------------------------------------------
        val fps = game.stats.fps
        val sceneName = session.currentFile.removeSuffix(".json")
        val objects = countNodes(session.sceneRoot)
        val chip = "EDIT · $sceneName · ${"%.0f".format(fps)} FPS · $objects objects"
        val chipW = 220f
        r.drawSolidRect(280f, 56f, chipW, 24f, Colors.withAlpha(Colors.BLACK, 0.55f))
        r.drawRectOutline(280f, 56f, chipW, 24f, Colors.withAlpha(Colors.WHITE, 0.25f))
        r.drawText(chip, 292f, 72f, 10f, Colors.rgb(228, 231, 240))

        // ---- zoom widget --------------------------------------------
        val zx = 926f
        val zy = 62f
        r.drawSolidRect(zx, zy, 36f, 78f, Colors.withAlpha(Colors.BLACK, 0.55f))
        r.drawRectOutline(zx, zy, 36f, 78f, Colors.withAlpha(Colors.WHITE, 0.25f))
        r.drawText("+", zx + 18f, zy + 21f, 14f, Colors.WHITE, Paint.Align.CENTER)
        r.drawText("${(viewport.cam.zoom * 100).toInt()}%", zx + 18f, zy + 51f, 9f, Colors.rgb(255, 214, 120), Paint.Align.CENTER)
        r.drawText("-", zx + 18f, zy + 76f, 16f, Colors.WHITE, Paint.Align.CENTER)
    }
}
