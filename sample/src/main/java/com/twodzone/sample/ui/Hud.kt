package com.twodzone.sample.ui

import android.graphics.Paint
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D
import com.twodzone.sample.PlatformerGame

/**
 * In-game HUD: hearts, score and coin counter (screen space).
 */
class Hud : Node2D("Hud") {

    var health: Int = 3
    var score: Int = 0
    var coins: Int = 0

    init {
        screenSpace = true
        zIndex = 200
    }

    override fun draw(r: Renderer) {
        val gfx = (game as PlatformerGame).gfx

        // Hearts.
        for (i in 0 until 3) {
            val heart = if (i < health) gfx.heartFull else gfx.heartEmpty
            r.drawRegion(heart, 8f + i * 13f, 6f, 11f, 11f)
        }

        // Coin counter.
        r.drawRegion(gfx.coinFrames[0], 372f, 7f, 9f, 9f)
        r.drawText("x $coins", 384f, 15f, 9f, Colors.YELLOW)

        // Score.
        r.drawText(
            "SCORE ${score.toString().padStart(6, '0')}",
            472f, 15f, 9f, Colors.WHITE, Paint.Align.RIGHT
        )
    }
}
