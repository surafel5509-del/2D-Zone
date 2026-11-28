package com.twodzone.sample.scenes

import com.twodzone.engine.core.Locale
import com.twodzone.engine.core.Scene
import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.ParallaxLayer
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.graphics.TileSet
import com.twodzone.engine.tools.DevConsole
import com.twodzone.engine.ui.UIButton
import com.twodzone.sample.PlatformerGame

/**
 * The title screen: parallax background, animated hero, PLAY / QUIT.
 */
class MenuScene : Scene("Menu") {

    private var time = 0f
    private lateinit var subtitle: TextLabel

    init {
        backgroundColor = Colors.rgb(94, 156, 232)
    }

    override fun onEnter() {
        val gfx = (game as PlatformerGame).gfx

        // ---- parallax background
        val sky = ParallaxLayer("Sky")
        sky.region = gfx.sky
        sky.scrollX = 0f
        sky.scrollY = 0f
        sky.tileX = true
        sky.width = 32f
        sky.height = 270f
        sky.zIndex = -30
        addChild(sky)

        val clouds = ParallaxLayer("Clouds")
        clouds.region = gfx.clouds
        clouds.scrollX = 0.10f
        clouds.scrollY = 0.05f
        clouds.tileX = true
        clouds.position.set(0f, 18f)
        clouds.width = 256f
        clouds.height = 72f
        clouds.zIndex = -29
        addChild(clouds)

        val hills = ParallaxLayer("Hills")
        hills.region = gfx.hills
        hills.scrollX = 0.28f
        hills.scrollY = 0.15f
        hills.tileX = true
        hills.position.set(0f, 182f)
        hills.width = 256f
        hills.height = 96f
        hills.zIndex = -28
        addChild(hills)

        // ---- decorative ground strip
        val ground = TileMap("MenuGround")
        val ts = TileSet()
        val grassId = ts.add(gfx.grass, solid = false)
        val dirtId = ts.add(gfx.dirt, solid = false)
        ground.tileSet = ts
        ground.cellSize = 16f
        ground.loadFromStrings(
            listOf(
                "#".repeat(36),
                "=".repeat(36),
                "=".repeat(36)
            ),
            mapOf('#' to grassId, '=' to dirtId)
        )
        ground.position.set(-28f, 256f)
        ground.zIndex = -20
        addChild(ground)

        // ---- animated hero
        val hero = AnimatedSprite2D("Hero")
        hero.addAnimation("idle", gfx.heroIdle, 3f)
        hero.addAnimation("run", gfx.heroRun, 10f)
        hero.scale.set(2f, 2f)
        hero.position.set(120f, 241f)
        hero.play("idle")
        addChild(hero)

        // ---- title
        val title = TextLabel("Title")
        title.text = "2D ZONE"
        title.fontSize = 40f
        title.align = TextLabel.Align.CENTER
        title.position.set(240f, 78f)
        title.shadow = 2.5f
        addChild(title)

        subtitle = TextLabel("Subtitle")
        subtitle.text = Locale.tr("subtitle")
        subtitle.fontSize = 8f
        subtitle.align = TextLabel.Align.CENTER
        subtitle.position.set(240f, 96f)
        addChild(subtitle)

        val best = TextLabel("Best")
        best.text = "${Locale.tr("best")} ${(game as PlatformerGame).saves.getInt("best", 0)}"
        best.fontSize = 9f
        best.color = Colors.YELLOW
        best.align = TextLabel.Align.CENTER
        best.position.set(240f, 112f)
        addChild(best)

        // ---- buttons
        val play = UIButton("Play")
        play.text = Locale.tr("play")
        play.width = 150f
        play.height = 28f
        play.position.set(240f, 146f)
        play.onClick.connect { startGame() }
        addChild(play)

        val editor = UIButton("Editor")
        editor.text = Locale.tr("editor")
        editor.width = 150f
        editor.height = 24f
        editor.fontSize = 9f
        editor.position.set(240f, 182f)
        editor.onClick.connect {
            (game as PlatformerGame).sfx.play("coin")
            game.sceneManager.switch(EditorScene())
        }
        addChild(editor)

        val quit = UIButton("Quit")
        quit.text = Locale.tr("quit")
        quit.width = 150f
        quit.height = 24f
        quit.fontSize = 9f
        quit.position.set(240f, 216f)
        quit.onClick.connect { game.quit() }
        addChild(quit)

        // ---- language toggle (English / Amharic)
        val lang = UIButton("Lang")
        lang.text = Locale.tr("lang")
        lang.width = 54f
        lang.height = 16f
        lang.fontSize = 8f
        lang.position.set(446f, 16f)
        lang.onClick.connect {
            val g = game as PlatformerGame
            Locale.language = if (Locale.language == "en") "am" else "en"
            g.saves.putString("lang", Locale.language)
            g.sfx.play("pause")
            game.sceneManager.switch(MenuScene()) // rebuild texts
        }
        addChild(lang)

        addChild(DevConsole(game.console))
    }

    override fun process(delta: Float) {
        time += delta
        subtitle.alpha = 0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(time * 2.2f))

        if (game.input.isActionJustPressed("jump") ||
            game.input.isActionJustPressed("confirm")
        ) {
            startGame()
        }
    }

    private fun startGame() {
        (game as PlatformerGame).sfx.play("coin")
        game.sceneManager.switch(LevelScene())
    }
}
