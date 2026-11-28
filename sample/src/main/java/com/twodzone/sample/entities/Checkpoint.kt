package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * A checkpoint flag: touch it to set the respawn point.
 */
class Checkpoint(
    private val level: LevelScene,
    x: Float,
    y: Float
) : Area2D("Checkpoint") {

    var activated: Boolean = false
        private set

    init {
        position.set(x, y)
        shape = CollisionShape.Box(6f, 11f)
        layer = 4
        mask = 1
        zIndex = 6

        bodyEntered.connect { body: Body2D ->
            if (!activated && body.name == "Player") {
                activated = true
                level.activateCheckpoint(position.x, position.y)
            }
        }
    }

    override fun draw(r: Renderer) {
        val gfx = (game as PlatformerGame).gfx
        val tint = if (activated) {
            com.twodzone.engine.graphics.Colors.WHITE
        } else {
            com.twodzone.engine.graphics.Colors.rgb(200, 200, 210)
        }
        r.drawRegion(
            gfx.checkpoint,
            position.x - 8f, position.y - 12f, 16f, 24f,
            color = tint, alpha = alpha
        )
    }
}
