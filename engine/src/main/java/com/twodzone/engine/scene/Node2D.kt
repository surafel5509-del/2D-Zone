package com.twodzone.engine.scene

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.math.Vector2

/**
 * A node with a 2D transform: position, rotation (radians) and scale.
 * Rendering nodes ([com.twodzone.engine.graphics.Sprite2D], TileMap, ...)
 * extend this class and override [draw].
 *
 * Set [screenSpace] to draw in virtual screen coordinates (HUD/UI) instead of
 * the world (camera) space.
 */
open class Node2D(name: String = "Node2D") : Node(name) {

    /** Local position. */
    val position = Vector2()

    /** Local rotation in radians (clockwise on screen, y-down). */
    var rotation: Float = 0f

    /** Local scale. */
    val scale = Vector2(1f, 1f)

    /** Draw order within the scene (lower first). Stable sort. */
    var zIndex: Int = 0

    /** Multiplies the alpha of everything this node draws (0..1). */
    var alpha: Float = 1f

    /** When true, this node is drawn in screen space (HUD/UI), ignoring the camera. */
    var screenSpace: Boolean = false

    // ------------------------------------------------------------- transforms

    fun setPosition(x: Float, y: Float): Node2D {
        position.set(x, y)
        return this
    }

    fun setScale(sx: Float, sy: Float): Node2D {
        scale.set(sx, sy)
        return this
    }

    fun translate(dx: Float, dy: Float): Node2D {
        position.add(dx, dy)
        return this
    }

    /** Global (world) position, walking up the parent chain. */
    fun globalPosition(): Vector2 {
        val out = Vector2(position.x, position.y)
        var p = parent
        while (p is Node2D) {
            // Apply parent scale and rotation to the accumulated position.
            out.mul(p.scale.x, p.scale.y)
            if (p.rotation != 0f) out.rotate(p.rotation)
            out.add(p.position.x, p.position.y)
            p = p.parent
        }
        return out
    }

    /** Global rotation in radians. */
    fun globalRotation(): Float {
        var r = rotation
        var p = parent
        while (p is Node2D) {
            r += p.rotation
            p = p.parent
        }
        return r
    }

    /** Uniform-ish global scale (average of axes). */
    fun globalScale(): Vector2 {
        val out = Vector2(scale.x, scale.y)
        var p = parent
        while (p is Node2D) {
            out.mul(p.scale.x, p.scale.y)
            p = p.parent
        }
        return out
    }

    /** Distance to another node in world space. */
    fun distanceTo(other: Node2D): Float = globalPosition().distanceTo(other.globalPosition())

    // --------------------------------------------------------------- drawing

    /**
     * Draw this node. The renderer is already set to the correct transform
     * (world/camera space, or screen space for [screenSpace] nodes).
     */
    open fun draw(r: Renderer) {}

    /** Optional debug drawing (collision shapes etc). */
    open fun drawDebug(r: Renderer) {}
}
