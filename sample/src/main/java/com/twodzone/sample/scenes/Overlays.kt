package com.twodzone.sample.scenes

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.ui.UIButton
import com.twodzone.engine.ui.UIPanel
import com.twodzone.engine.core.Locale
import com.twodzone.engine.core.Scene
import com.twodzone.sample.PlatformerGame

/**
 * The pause overlay (GAME PAUSED / RESUME / QUIT). Freezes the level below
 * ([Scene.pauseBelow]) while staying transparent.
 */
class PauseMenu : Scene("PauseMenu") {

    init {
        drawsBackground = false
        pauseBelow = true
    }

    override fun onEnter() {
        val dim = UIPanel("Dim")
        dim.width = 480f
        dim.height = 270f
        dim.color = Colors.withAlpha(Colors.BLACK, 0.45f)
        dim.borderWidth = 0f
        addChild(dim)

        val panel = UIPanel("Panel")
        panel.width = 190f
        panel.height = 150f
        panel.position.set(240f, 135f)
        addChild(panel)

        val title = TextLabel("Title")
        title.text = Locale.tr("paused")
        title.fontSize = 16f
        title.align = TextLabel.Align.CENTER
        title.position.set(240f, 108f)
        title.shadow = 1.5f
        addChild(title)

        val resume = UIButton("Resume")
        resume.text = Locale.tr("resume")
        resume.width = 140f
        resume.height = 26f
        resume.position.set(240f, 138f)
        resume.onClick.connect { close() }
        addChild(resume)

        val quit = UIButton("Quit")
        quit.text = Locale.tr("quit")
        quit.width = 140f
        quit.height = 26f
        quit.position.set(240f, 172f)
        quit.onClick.connect {
            val g = game as PlatformerGame
            g.sfx.stopMusic()
            game.sceneManager.switch(MenuScene())
        }
        addChild(quit)
    }

    override fun process(delta: Float) {
        if (game.input.isActionJustPressed("pause")) {
            close()
        }
    }

    private fun close() {
        (game as PlatformerGame).sfx.resumeMusic()
        game.sceneManager.pop()
    }
}

/**
 * Level-complete overlay with the final score.
 */
class WinScene(
    private val score: Int,
    private val coins: Int
) : Scene("WinScene") {

    init {
        drawsBackground = false
        pauseBelow = true
    }

    override fun onEnter() {
        val g = game as PlatformerGame
        val oldBest = g.saves.getInt("best", 0)
        val isNewBest = score > oldBest
        if (isNewBest) g.saves.putInt("best", score)
        val best = if (isNewBest) score else oldBest

        val dim = UIPanel("Dim")
        dim.width = 480f
        dim.height = 270f
        dim.color = Colors.withAlpha(Colors.BLACK, 0.5f)
        dim.borderWidth = 0f
        addChild(dim)

        val panel = UIPanel("Panel")
        panel.width = 220f
        panel.height = 168f
        panel.position.set(240f, 135f)
        panel.color = Colors.withAlpha(Colors.rgb(28, 34, 58), 0.92f)
        addChild(panel)

        val title = TextLabel("Title")
        title.text = Locale.tr("complete")
        title.fontSize = 16f
        title.color = Colors.YELLOW
        title.align = TextLabel.Align.CENTER
        title.position.set(240f, 100f)
        title.shadow = 1.5f
        addChild(title)

        val stats = TextLabel("Stats")
        stats.text = "${Locale.tr("score")} ${score.toString().padStart(6, '0')}   " +
            "${Locale.tr("coins")} $coins"
        stats.fontSize = 9f
        stats.align = TextLabel.Align.CENTER
        stats.position.set(240f, 122f)
        addChild(stats)

        val bestLabel = TextLabel("Best")
        bestLabel.text = if (isNewBest) Locale.tr("newbest") else "${Locale.tr("best")} $best"
        bestLabel.fontSize = 9f
        bestLabel.color = Colors.YELLOW
        bestLabel.align = TextLabel.Align.CENTER
        bestLabel.position.set(240f, 136f)
        addChild(bestLabel)

        val again = UIButton("Again")
        again.text = Locale.tr("again")
        again.width = 150f
        again.height = 26f
        again.position.set(240f, 162f)
        again.onClick.connect {
            g.sfx.stopMusic()
            game.sceneManager.switch(LevelScene())
        }
        addChild(again)

        val menu = UIButton("Menu")
        menu.text = Locale.tr("menu")
        menu.width = 150f
        menu.height = 26f
        menu.position.set(240f, 194f)
        menu.onClick.connect {
            g.sfx.stopMusic()
            game.sceneManager.switch(MenuScene())
        }
        addChild(menu)
    }
}
