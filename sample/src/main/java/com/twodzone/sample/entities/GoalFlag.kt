package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * The goal flag: touching it completes the level.
 */
class GoalFlag(
    private val level: LevelScene,
    x: Float,
    y: Float
) : Area2D("Goal") {

    private var triggered = false

    init {
        position.set(x, y)
        shape = CollisionShape.Box(9f, 15f)
        layer = 8
        mask = 1
        zIndex = 6

        bodyEntered.connect { body: Body2D ->
            if (!triggered && body.name == "Player") {
                triggered = true
                level.win()
            }
        }
    }

    override fun draw(r: Renderer) {
        val gfx = (game as PlatformerGame).gfx
        r.drawRegion(
            gfx.flag,
            position.x - 12f, position.y - 16f, 24f, 32f,
            alpha = alpha
        )
    }
}
