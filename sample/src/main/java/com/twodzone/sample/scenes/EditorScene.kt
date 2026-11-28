package com.twodzone.sample.scenes

import com.twodzone.engine.core.Scene
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.ParallaxLayer
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.tools.DevConsole
import com.twodzone.engine.tools.TileEditor
import com.twodzone.engine.ui.UIButton
import com.twodzone.sample.LevelData
import com.twodzone.sample.LevelStore
import com.twodzone.sample.LevelTiles
import com.twodzone.sample.PlatformerGame

/**
 * The in-game level editor: paint terrain with the palette, pan with two
 * fingers (or the arrow buttons), save to persistent storage and play the
 * result instantly. Powered by the engine's TileEditor tool.
 */
class EditorScene : Scene("Editor") {

    private lateinit var tileMap: TileMap
    private lateinit var editor: TileEditor
    private lateinit var tiles: LevelTiles.Set
    private lateinit var cameraNode: Camera2D
    private lateinit var rows: MutableList<CharArray>

    init {
        backgroundColor = Colors.rgb(94, 156, 232)
    }

    override fun onEnter() {
        val ctx = game.view.context
        val gfx = (game as PlatformerGame).gfx

        val loaded = LevelStore.load(ctx) ?: LevelData.build()
        rows = loaded.map { it.toCharArray() }.toMutableList()

        // Sky background.
        val sky = ParallaxLayer("Sky")
        sky.region = gfx.sky
        sky.scrollX = 0f
        sky.scrollY = 0f
        sky.tileX = true
        sky.width = 32f
        sky.height = 270f
        sky.zIndex = -30
        addChild(sky)

        // Terrain under edit.
        tiles = LevelTiles.build(gfx)
        tileMap = TileMap("Terrain")
        tileMap.tileSet = tiles.tileSet
        tileMap.cellSize = 16f
        tileMap.loadFromStrings(loaded, tiles.legend)
        addChild(tileMap)

        cameraNode = Camera2D("Camera")
        cameraNode.limits = Rect2(0f, 0f, LevelData.COLS * 16f, LevelData.ROWS * 16f)
        cameraNode.snapTo(240f, 135f)
        addChild(cameraNode)
        camera = cameraNode

        // The painting tool (registered before buttons so buttons win taps).
        editor = TileEditor()
        editor.tileMap = tileMap
        editor.camera = cameraNode
        editor.brush = tiles.grassId
        editor.painted.connect {
            (game as PlatformerGame).sfx.play("pause", 0.35f, 1.6f)
        }
        addChild(editor)

        // ---- title
        val title = TextLabel("Title")
        title.text = "LEVEL EDITOR"
        title.fontSize = 12f
        title.color = Colors.WHITE
        title.shadow = 1.2f
        title.position.set(8f, 14f)
        addChild(title)

        // ---- top bar
        topButton("play", "PLAY", 250f) {
            save()
            (game as PlatformerGame).sfx.play("win", 0.6f)
            game.sceneManager.switch(LevelScene())
        }
        topButton("save", "SAVE", 316f) {
            save()
            (game as PlatformerGame).sfx.play("coin")
        }
        topButton("reset", "RESET", 382f) {
            LevelStore.clear(game.view.context)
            game.sceneManager.switch(EditorScene())
        }
        topButton("menu", "MENU", 448f) {
            game.sceneManager.switch(MenuScene())
        }

        // ---- pan buttons
        val panLeft = topButton("panL", "<", 206f) {
            cameraNode.position.x -= 220f
        }
        panLeft.width = 18f
        val panRight = topButton("panR", ">", 226f) {
            cameraNode.position.x += 220f
        }
        panRight.width = 18f

        // ---- palette
        val brushes = listOf(
            "GRASS" to tiles.grassId,
            "DIRT" to tiles.dirtId,
            "STONE" to tiles.stoneId,
            "PLANK" to tiles.plankId,
            "SPIKE" to tiles.spikeId,
            "ERASE" to 0
        )
        for ((i, brush) in brushes.withIndex()) {
            val button = UIButton("Brush${brush.first}")
            button.text = brush.first
            button.width = 68f
            button.height = 18f
            button.fontSize = 8f
            button.position.set(38f + i * 80f, 252f)
            val id = brush.second
            button.onClick.connect {
                editor.brush = id
                (game as PlatformerGame).sfx.play("pause", 0.4f, 1.8f)
            }
            addChild(button)
        }

        addChild(DevConsole(game.console))
    }

    override fun process(delta: Float) {
        if (game.input.isActionJustPressed("pause")) {
            game.sceneManager.switch(MenuScene())
        }
    }

    private fun topButton(name: String, label: String, x: Float, onClick: () -> Unit): UIButton {
        val button = UIButton(name)
        button.text = label
        button.width = 58f
        button.height = 18f
        button.fontSize = 8f
        button.position.set(x, 14f)
        button.onClick.connect(onClick)
        addChild(button)
        return button
    }

    /** Copies the painted tilemap back into the character rows (keeping entities). */
    private fun syncRowsToGrid() {
        for (r in rows.indices) {
            val line = rows[r]
            for (c in line.indices) {
                if (c >= tileMap.columns || r >= tileMap.rows) continue
                val id = tileMap.getTile(c, r)
                val ch = tiles.charForId(id)
                if (ch == LevelTiles.EMPTY && tiles.isEntityChar(line[c])) continue
                line[c] = ch
            }
        }
    }

    private fun save() {
        syncRowsToGrid()
        LevelStore.save(game.view.context, rows.map { String(it) })
    }
}
