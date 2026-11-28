package com.twodzone.engine.graphics

import com.twodzone.engine.math.Mathf
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.scene.Node2D

/**
 * 2D camera. Follows an optional [target] with smoothing, clamps to world
 * [limits], and supports screen shake. The renderer uses [renderX]/[renderY]
 * (the smoothed position plus shake offset) as the view center.
 */
open class Camera2D(name: String = "Camera2D") : Node2D(name) {

    /** Zoom factor: 2 = view is half the world size (zoomed in). */
    var zoom: Float = 1f
        set(value) {
            field = value.coerceAtLeast(0.01f)
        }

    /** Node to follow, or null for manual control. */
    var target: Node2D? = null

    /** Smoothing speed for following (higher = snappier, 0 = instant). */
    var smoothing: Float = 8f

    /** Optional world bounds the view must stay inside. */
    var limits: Rect2? = null

    /** Extra offset added to the view center (e.g. look-ahead). */
    val offset = com.twodzone.engine.math.Vector2()

    // Values consumed by the renderer.
    var renderX: Float = 0f
        private set
    var renderY: Float = 0f
        private set

    private var shakeStrength = 0f
    private var shakeTime = 0f
    private var shakeDuration = 0f

    init {
        // Cameras follow their target smoothly; default to active transform.
        screenSpace = false
    }

    /** Immediately place the camera at (x, y) with no smoothing. */
    fun snapTo(x: Float, y: Float) {
        position.set(x, y)
        renderX = x
        renderY = y
    }

    fun lookAt(target: Node2D) {
        val g = target.globalPosition()
        snapTo(g.x, g.y)
    }

    /** Triggers a decaying screen shake. */
    fun shake(strength: Float, duration: Float = 0.3f) {
        if (strength >= shakeStrength) {
            shakeStrength = strength
            shakeDuration = duration
            shakeTime = duration
        }
    }

    /**
     * The engine updates cameras explicitly after physics each frame
     * (see Scene.tick) so the view tracks the final physics positions.
     */
    override fun process(delta: Float) {
        // Intentionally empty: see updateCamera().
    }

    /** Follows the target, applies limits and shake. Called by the engine. */
    fun updateCamera(delta: Float) {
        val t = target
        if (t != null) {
            val g = t.globalPosition()
            if (smoothing <= 0f) {
                position.set(g.x, g.y)
            } else {
                val factor = 1f - Math.pow(
                    (1f / (1f + smoothing)).toDouble(), delta.toDouble()
                ).toFloat()
                position.x += (g.x - position.x) * factor
                position.y += (g.y - position.y) * factor
            }
        }

        // Clamp the view inside [limits].
        val lim = limits
        if (lim != null) {
            val scene = scene
            val halfW = (scene?.game?.config?.virtualWidth ?: 480) * 0.5f / zoom
            val halfH = (scene?.game?.config?.virtualHeight ?: 270) * 0.5f / zoom
            if (lim.width > halfW * 2f) {
                position.x = Mathf.clamp(position.x, lim.x + halfW, lim.x + lim.width - halfW)
            } else {
                position.x = lim.centerX
            }
            if (lim.height > halfH * 2f) {
                position.y = Mathf.clamp(position.y, lim.y + halfH, lim.y + lim.height - halfH)
            } else {
                position.y = lim.centerY
            }
        }

        // Screen shake.
        var sx = 0f
        var sy = 0f
        if (shakeTime > 0f) {
            shakeTime -= delta
            val decay = if (shakeDuration > 0f) (shakeTime / shakeDuration).coerceIn(0f, 1f) else 0f
            val s = shakeStrength * decay
            sx = (Math.random().toFloat() * 2f - 1f) * s
            sy = (Math.random().toFloat() * 2f - 1f) * s
            if (shakeTime <= 0f) {
                shakeStrength = 0f
            }
        }

        renderX = position.x + offset.x + sx
        renderY = position.y + offset.y + sy
    }
}
