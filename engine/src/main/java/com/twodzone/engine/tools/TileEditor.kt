package com.twodzone.engine.tools

import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.math.Vector2
import com.twodzone.engine.scene.Node2D

/**
 * In-game tile painting tool: drag to paint the current [brush] tile into a
 * [TileMap]; two-finger drag pans the camera. Pair it with your own palette
 * UI (set [brush] from buttons) and persist the map (see sample LevelStore).
 */
open class TileEditor : Node2D("TileEditor"), TouchListener {

    /** The map being edited. */
    var tileMap: TileMap? = null

    /** Camera used for pan and virtual→world conversion. */
    var camera: Camera2D? = null

    /** Tile id to paint; 0 = erase. */
    var brush: Int = 1

    /** Master switch (disable while using other UI). */
    var enabled: Boolean = true

    /** Emitted with (col, row) on every painted cell — hook for sounds/undo. */
    val painted = com.twodzone.engine.scene.Signal<Pair<Int, Int>>()

    private val pointers = HashMap<Int, Vector2>()
    private var paintingId = -1
    private val tmp = Vector2()
    private val mid = Vector2()
    private val lastMid = Vector2()
    private var panning = false

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    // ---------------------------------------------------------- TouchListener

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!enabled || !visible) return false
        pointers[pointerId] = Vector2(x, y)
        if (pointers.size == 1) {
            paintingId = pointerId
            paintAt(x, y)
        } else if (pointers.size == 2) {
            // Second finger: switch to camera panning.
            paintingId = -1
            panning = true
            computeMid(mid)
            lastMid.set(mid)
        }
        return true
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        val stored = pointers[pointerId] ?: return
        stored.set(x, y)

        if (panning && pointers.size >= 2) {
            computeMid(mid)
            val cam = camera ?: return
            cam.position.x -= (mid.x - lastMid.x) / cam.zoom
            cam.position.y -= (mid.y - lastMid.y) / cam.zoom
            lastMid.set(mid)
        } else if (pointerId == paintingId) {
            paintAt(x, y)
        }
    }

    override fun onTouchUp(pointerId: Int) {
        pointers.remove(pointerId)
        if (pointerId == paintingId) paintingId = -1
        if (pointers.size < 2) panning = false
        if (paintingId == -1 && pointers.size == 1) {
            paintingId = pointers.keys.first()
        }
    }

    private fun computeMid(out: Vector2) {
        var sx = 0f
        var sy = 0f
        for (p in pointers.values) {
            sx += p.x
            sy += p.y
        }
        val n = pointers.size.coerceAtLeast(1)
        out.set(sx / n, sy / n)
    }

    private fun paintAt(virtualX: Float, virtualY: Float) {
        val map = tileMap ?: return
        val renderer = scene?.game?.renderer ?: return
        renderer.virtualToWorld(virtualX, virtualY, camera, tmp)

        val col = map.worldToCellX(tmp.x)
        val row = map.worldToCellY(tmp.y)
        if (col < 0 || col >= map.columns || row < 0 || row >= map.rows) return
        if (map.getTile(col, row) != brush) {
            map.setTile(col, row, brush)
            painted.emit(col to row)
        }
    }

    // --------------------------------------------------------------- drawing

    override fun draw(r: Renderer) {
        val map = tileMap ?: return
        val cam = camera ?: return

        // Brush cursor: highlight the cell under the painting pointer.
        if (paintingId >= 0) {
            val p = pointers[paintingId] ?: return
            r.virtualToWorld(p.x, p.y, cam, tmp)
            val col = map.worldToCellX(tmp.x)
            val row = map.worldToCellY(tmp.y)
            if (col in 0 until map.columns && row in 0 until map.rows) {
                r.drawRectOutline(
                    map.cellToWorldX(col),
                    map.cellToWorldY(row),
                    map.cellSize,
                    map.cellSize,
                    com.twodzone.engine.graphics.Colors.withAlpha(
                        com.twodzone.engine.graphics.Colors.WHITE, 0.8f
                    ),
                    1.5f
                )
            }
        }
    }
}
