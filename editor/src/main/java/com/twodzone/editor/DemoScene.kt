package com.twodzone.editor

import com.twodzone.engine.graphics.AssetRegistry
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Sprite2D
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.script.ScriptNode

/**
 * First-launch demo project: a small platformer scene built entirely from
 * engine types — a tile ground, two scripted enemies, a gem sprite, a
 * camera and a label. Saved as `demo.json` so open/save/play all work
 * out of the box.
 */
object DemoScene {

    fun create(session: EditorSession) {
        val root = Node2D("DemoScene")

        // ---- terrain -------------------------------------------------
        val map = TileMap("Ground")
        EditorTypes.applyDefaultTileSet(map)
        map.build(48, 26)
        val grass = 1   // tile.grass
        val dirt = 2    // tile.dirt
        val wood = 4    // tile.wood
        for (c in 0 until 48) {
            map.setTile(c, 20, grass)
            for (r in 21 until 26) map.setTile(c, r, dirt)
        }
        // pits
        for (c in 17..19) for (r in 20 until 26) map.setTile(c, r, 0)
        for (c in 33..35) for (r in 20 until 26) map.setTile(c, r, 0)
        // platforms
        for (c in 6..11) map.setTile(c, 14, grass)
        for (c in 14..18) map.setTile(c, 11, grass)
        for (c in 22..28) map.setTile(c, 13, wood)
        for (c in 38..44) map.setTile(c, 15, grass)
        map.position.set(0f, 0f)
        root.addChild(map)

        // ---- scripted walker enemy ----------------------------------
        val walker = ScriptNode("Walker")
        walker.position.set(240f, 250f)
        walker.code = """
            var dir -1
            on ready
              gravity 1
            end
            on update
              speed dir 55
              if wall then set dir 0 - dir
              if edge then set dir 0 - dir
              if player_near 110 then speed dir 95
            end
            on hit
              free
            end
        """.trimIndent()
        root.addChild(walker)

        // ---- floating scripted gem ----------------------------------
        val gem = ScriptNode("Gem")
        gem.position.set(420f, 120f)
        gem.gravityScale = 0f
        gem.code = """
            on ready
              gravity 0
            end
            on hit
              free
            end
            on timer 2
              print gem tick
            end
        """.trimIndent()
        root.addChild(gem)

        // ---- gem sprite ---------------------------------------------
        val sprite = Sprite2D("GemSprite")
        sprite.assetKey = "tile.ice"
        sprite.region = AssetRegistry.regionFor("tile.ice")
        sprite.position.set(120f, 120f)
        root.addChild(sprite)

        // ---- label + camera -----------------------------------------
        val label = TextLabel("Title")
        label.text = "2D-Zone demo scene — edit me, paint tiles, press PLAY"
        label.fontSize = 12f
        label.position.set(60f, 40f)
        root.addChild(label)

        val camera = Camera2D("Camera")
        camera.position.set(384f, 220f)
        root.addChild(camera)

        session.sceneRoot = root
        session.save("demo.json")
    }
}
