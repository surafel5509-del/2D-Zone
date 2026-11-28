package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.StaticBody2D
import com.twodzone.sample.PlatformerGame

/**
 * A mover platform (static body with velocity): rides between two points and
 * carries the player via the physics engine's ground-velocity handling.
 */
class MovingPlatform(
    private val x1: Float,
    private val y1: Float,
    private val x2: Float,
    private val y2: Float
) : StaticBody2D("MovingPlatform") {

    companion object {
        const val SPEED = 42f
    }

    private var towardEnd = true

    init {
        position.set(x1, y1)
        shape = CollisionShape.Box(20f, 5f)
        oneWay = true
        layer = 1
        zIndex = 4
    }

    override fun process(delta: Float) {
        val targetX = if (towardEnd) x2 else x1
        val targetY = if (towardEnd) y2 else y1
        val dx = targetX - position.x
        val dy = targetY - position.y
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        if (dist < 2f) {
            towardEnd = !towardEnd
            velocity.setZero()
        } else {
            velocity.set(dx / dist * SPEED, dy / dist * SPEED)
        }
    }

    override fun draw(r: Renderer) {
        val gfx = (game as PlatformerGame).gfx
        r.drawRegion(gfx.plank, position.x - 20f, position.y - 5f, 40f, 10f, alpha = alpha)
    }
}
