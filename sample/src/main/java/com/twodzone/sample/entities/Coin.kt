package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * A spinning gold coin. Collected on touch (area overlap + signal).
 */
class Coin(
    private val level: LevelScene,
    x: Float,
    y: Float
) : Area2D("Coin") {

    private var time = Mathf.random(0f, 6f)
    private var collected = false

    init {
        position.set(x, y)
        shape = CollisionShape.Box(6f, 6f)
        layer = 2
        mask = 1
        zIndex = 6

        bodyEntered.connect { body: Body2D -> onBodyEntered(body) }
    }

    private fun onBodyEntered(body: Body2D) {
        if (collected || body.name != "Player") return
        collected = true
        level.onCoinCollected(position.x, position.y)
        queueFree()
    }

    override fun process(delta: Float) {
        time += delta
    }

    override fun draw(r: Renderer) {
        if (collected) return
        val gfx = (game as PlatformerGame).gfx
        val frame = gfx.coinFrames[((time * 8f).toInt()) % gfx.coinFrames.size]
        val bob = kotlin.math.sin(time * 2.6f) * 1.6f
        r.drawRegion(frame, position.x - 5f, position.y - 5f + bob, 10f, 10f, alpha = alpha)
    }
}
