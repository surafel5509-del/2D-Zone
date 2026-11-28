package com.twodzone.sample.scenes

import com.twodzone.engine.core.Scene
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.ParallaxLayer
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.graphics.TileSet
import com.twodzone.engine.input.VirtualControls
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.math.Vector2
import com.twodzone.engine.ui.UIButton
import com.twodzone.sample.LevelData
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.entities.Checkpoint
import com.twodzone.sample.entities.Coin
import com.twodzone.sample.entities.Enemy
import com.twodzone.sample.entities.GameFX
import com.twodzone.sample.entities.GoalFlag
import com.twodzone.sample.entities.MovingPlatform
import com.twodzone.sample.entities.Player
import com.twodzone.sample.ui.Hud

/**
 * The platformer level: terrain, entities, camera, HUD, touch controls,
 * pause menu, checkpoints, death/respawn and the win condition.
 */
class LevelScene : Scene("Level") {

    lateinit var tileMap: TileMap
        private set

    lateinit var player: Player
        private set

    val enemies = ArrayList<Enemy>()
    val fx = GameFX()

    private lateinit var hud: Hud
    private val checkpoint = Vector2()

    var score: Int = 0
        private set

    var coinsCollected: Int = 0
        private set

    init {
        backgroundColor = Colors.rgb(94, 156, 232)
    }

    // ------------------------------------------------------------ building

    override fun onEnter() {
        buildBackground()
        buildLevel()
        addChild(fx)

        // Camera: follow the player inside level bounds.
        val cam = Camera2D("Camera")
        cam.target = player
        cam.smoothing = 8f
        cam.limits = Rect2(0f, 0f, LevelData.COLS * 16f, LevelData.ROWS * 16f)
        cam.snapTo(player.position.x, player.position.y)
        addChild(cam)
        camera = cam

        // HUD + touch controls.
        hud = Hud()
        addChild(hud)
        addTouchControls()

        // Pause button.
        val pauseButton = UIButton("PauseButton")
        pauseButton.text = "II"
        pauseButton.width = 26f
        pauseButton.height = 16f
        pauseButton.fontSize = 8f
        pauseButton.position.set(458f, 44f)
        pauseButton.onClick.connect { openPause() }
        addChild(pauseButton)

        (game as PlatformerGame).sfx.startMusic()
    }

    private fun buildBackground() {
        val gfx = (game as PlatformerGame).gfx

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
        clouds.scrollX = 0.12f
        clouds.scrollY = 0.05f
        clouds.tileX = true
        clouds.position.set(0f, 14f)
        clouds.width = 256f
        clouds.height = 72f
        clouds.zIndex = -29
        addChild(clouds)

        val hills = ParallaxLayer("Hills")
        hills.region = gfx.hills
        hills.scrollX = 0.35f
        hills.scrollY = 0.18f
        hills.tileX = true
        hills.position.set(0f, 178f)
        hills.width = 256f
        hills.height = 96f
        hills.zIndex = -28
        addChild(hills)
    }

    private fun buildLevel() {
        val gfx = (game as PlatformerGame).gfx
        val rows = LevelData.build()

        // ---- terrain
        val map = TileMap("Terrain")
        val ts = TileSet()
        val grassId = ts.add(gfx.grass, solid = true)
        val dirtId = ts.add(gfx.dirt, solid = true)
        val stoneId = ts.add(gfx.stone, solid = true)
        val plankId = ts.add(gfx.plank, solid = true, oneWay = true)
        val spikeId = ts.add(gfx.spike, solid = true, hazard = true)
        map.tileSet = ts
        map.cellSize = 16f
        map.loadFromStrings(
            rows,
            mapOf(
                '#' to grassId,
                '=' to dirtId,
                'X' to stoneId,
                '-' to plankId,
                '^' to spikeId
            )
        )
        addChild(map)
        tileMap = map

        // ---- entities
        var spawnX = 64f
        var spawnY = 240f
        for (y in rows.indices) {
            val line = rows[y]
            for (x in line.indices) {
                val cx = x * 16f + 8f
                val cy = y * 16f + 8f
                when (line[x]) {
                    'P' -> {
                        spawnX = cx
                        spawnY = cy
                    }
                    'E' -> {
                        val enemy = Enemy(this, cx, cy)
                        enemies.add(enemy)
                        addChild(enemy)
                    }
                    'C' -> addChild(Coin(this, cx, cy))
                    'K' -> addChild(Checkpoint(this, cx, cy))
                    'G' -> addChild(GoalFlag(this, cx, cy))
                    'M' -> addChild(MovingPlatform(cx, cy, cx + 3.2f * 16f, cy))
                    'V' -> addChild(MovingPlatform(cx, cy, cx, cy - 3.4f * 16f))
                }
            }
        }

        val hero = Player(this)
        hero.setPosition(spawnX, spawnY)
        addChild(hero)
        player = hero

        checkpoint.set(spawnX, spawnY)
    }

    private fun addTouchControls() {
        val controls = VirtualControls()
        controls.baseX = 58f
        controls.baseY = 212f
        controls.stickRadius = 30f
        controls.actionUp = "jump"
        controls.addButton("jump", "A", 430f, 212f, 25f)
        controls.addButton("attack", "B", 380f, 232f, 21f)
        addChild(controls)
    }

    // -------------------------------------------------------------- update

    override fun process(delta: Float) {
        if (game.input.isActionJustPressed("pause")) {
            openPause()
            return
        }

        // Fell out of the world?
        if (player.position.y > LevelData.ROWS * 16f + 64f &&
            player.state != Player.State.DEAD
        ) {
            player.kill()
        }
    }

    private fun openPause() {
        (game as PlatformerGame).sfx.play("pause")
        (game as PlatformerGame).sfx.pauseMusic()
        game.sceneManager.push(PauseMenu())
    }

    // --------------------------------------------------------------- hooks

    fun playSound(name: String) {
        (game as PlatformerGame).sfx.play(name)
    }

    fun addScore(amount: Int) {
        score += amount
        hud.score = score
    }

    fun onPlayerHurt(health: Int) {
        hud.health = health
    }

    fun onCoinCollected(x: Float, y: Float) {
        coinsCollected++
        addScore(100)
        hud.coins = coinsCollected
        fx.coinAt(x, y)
        playSound("coin")
    }

    fun activateCheckpoint(x: Float, y: Float) {
        checkpoint.set(x, y)
        addScore(500)
        playSound("checkpoint")
    }

    fun respawnPlayer() {
        player.respawnAt(checkpoint.x, checkpoint.y)
        camera?.snapTo(checkpoint.x, checkpoint.y)
        hud.health = player.maxHealth
    }

    fun win() {
        playSound("win")
        addScore(1000)
        game.sceneManager.push(WinScene(score, coinsCollected))
    }
}
