package com.twodzone.engine.graphics

import com.twodzone.engine.math.Mathf
import com.twodzone.engine.scene.Node2D

/**
 * A background layer that scrolls slower than the world.
 * [scrollX]/[scrollY] = how much of the camera motion the layer follows
 * (0 = fixed to the screen, 1 = moves with the world).
 */
open class ParallaxLayer(name: String = "ParallaxLayer") : Node2D(name) {

    var region: TextureRegion? = null

    /** Scroll follow factor per axis (0 = static on screen, 1 = world-locked). */
    var scrollX: Float = 0.5f
    var scrollY: Float = 0.5f

    /** Tile the layer infinitely per axis. */
    var tileX: Boolean = true
    var tileY: Boolean = false

    /** Draw size; (0, 0) = native region size. */
    var width: Float = 0f
    var height: Float = 0f

    var tint: Int = Colors.WHITE

    override fun draw(r: Renderer) {
        val reg = region ?: return
        val cam = r.camera
        val camX = cam?.renderX ?: 0f
        val camY = cam?.renderY ?: 0f
        val view = r.viewRect

        val w = if (width > 0f) width else reg.width.toFloat()
        val h = if (height > 0f) height else reg.height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Effective world offset of the layer's origin (node position included).
        val offX = position.x + camX * (1f - scrollX)
        val offY = position.y + camY * (1f - scrollY)

        val startCol: Int
        val endCol: Int
        if (tileX) {
            startCol = Mathf.floor((view.left - offX) / w) - 1
            endCol = Mathf.ceil((view.right - offX) / w) + 1
        } else {
            startCol = 0
            endCol = 0
        }

        val startRow: Int
        val endRow: Int
        if (tileY) {
            startRow = Mathf.floor((view.top - offY) / h) - 1
            endRow = Mathf.ceil((view.bottom - offY) / h) + 1
        } else {
            startRow = 0
            endRow = 0
        }

        for (row in startRow..endRow) {
            for (col in startCol..endCol) {
                r.drawRegion(
                    reg,
                    offX + col * w,
                    offY + row * h,
                    w,
                    h,
                    color = tint,
                    alpha = alpha
                )
            }
        }
    }
}
