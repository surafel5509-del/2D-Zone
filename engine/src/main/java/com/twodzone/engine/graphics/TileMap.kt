package com.twodzone.engine.graphics

import com.twodzone.engine.math.Rect2
import com.twodzone.engine.scene.Node2D

/** One tile kind: a region of a texture plus collision flags. */
class Tile(
    val id: Int,
    val region: TextureRegion?,
    val solid: Boolean,
    val oneWay: Boolean = false,
    val hazard: Boolean = false
)

/** A registry of [Tile]s. Id 0 is always the empty tile. */
class TileSet {
    private val tiles = ArrayList<Tile>()

    init {
        tiles.add(Tile(0, null, solid = false))
    }

    val size: Int get() = tiles.size

    fun add(
        region: TextureRegion?,
        solid: Boolean,
        oneWay: Boolean = false,
        hazard: Boolean = false
    ): Int {
        val id = tiles.size
        tiles.add(Tile(id, region, solid, oneWay, hazard))
        return id
    }

    fun get(id: Int): Tile? = if (id in tiles.indices) tiles[id] else null
}

/**
 * A chunked grid of tiles. The node's position is the top-left corner of the
 * grid. Tile id 0 is empty. Collision rects can be queried for physics.
 */
open class TileMap(name: String = "TileMap") : Node2D(name) {

    var tileSet: TileSet = TileSet()

    /** Cell size in world units (square cells). */
    var cellSize: Float = 16f

    var columns: Int = 0
        private set
    var rows: Int = 0
        private set

    private var grid: Array<IntArray> = arrayOf()

    // ----------------------------------------------------------------- build

    fun build(columns: Int, rows: Int, fill: Int = 0) {
        this.columns = columns
        this.rows = rows
        grid = Array(rows) { IntArray(columns) { fill } }
    }

    fun setTile(col: Int, row: Int, id: Int) {
        if (col in 0 until columns && row in 0 until rows) {
            grid[row][col] = id
        }
    }

    fun getTile(col: Int, row: Int): Int {
        return if (col in 0 until columns && row in 0 until rows) grid[row][col] else 0
    }

    fun getTileKind(col: Int, row: Int): Tile? = tileSet.get(getTile(col, row))

    /**
     * Builds the grid from rows of characters using [legend].
     * Example: legend of '#' to grassId, '.' to 0.
     */
    fun loadFromStrings(rows: List<String>, legend: Map<Char, Int>) {
        val h = rows.size
        val w = rows.maxOfOrNull { it.length } ?: 0
        build(w, h)
        for (r in 0 until h) {
            val line = rows[r]
            for (c in line.indices) {
                grid[r][c] = legend[line[c]] ?: 0
            }
        }
    }

    // ------------------------------------------------------------ conversion

    fun worldToCellX(worldX: Float): Int =
        Math.floor(((worldX - position.x) / cellSize).toDouble()).toInt()

    fun worldToCellY(worldY: Float): Int =
        Math.floor(((worldY - position.y) / cellSize).toDouble()).toInt()

    fun cellToWorldX(col: Int): Float = position.x + col * cellSize

    fun cellToWorldY(row: Int): Float = position.y + row * cellSize

    // -------------------------------------------------------------- queries

    /**
     * Collects collision rects of solid tiles overlapping [aabb]
     * (world space, aligned to this map's position).
     */
    fun getCollisionRects(aabb: Rect2, out: MutableList<Rect2>) {
        val cs = cellSize
        val x0 = worldToCellX(aabb.left) - 1
        val y0 = worldToCellY(aabb.top) - 1
        val x1 = worldToCellX(aabb.right) + 1
        val y1 = worldToCellY(aabb.bottom) + 1
        for (row in y0..y1) {
            for (col in x0..x1) {
                val tile = getTileKind(col, row) ?: continue
                if (tile.solid) {
                    out.add(Rect2(cellToWorldX(col), cellToWorldY(row), cs, cs))
                }
            }
        }
    }

    /** Invokes [action] for every non-empty tile whose cell overlaps [aabb]. */
    fun forEachTileIn(aabb: Rect2, action: (col: Int, row: Int, tile: Tile) -> Unit) {
        val x0 = worldToCellX(aabb.left)
        val y0 = worldToCellY(aabb.top)
        val x1 = worldToCellX(aabb.right)
        val y1 = worldToCellY(aabb.bottom)
        for (row in y0..y1) {
            for (col in x0..x1) {
                val id = getTile(col, row)
                if (id != 0) {
                    val tile = tileSet.get(id) ?: continue
                    action(col, row, tile)
                }
            }
        }
    }

    /** World-space rect of one cell. */
    fun cellRect(col: Int, row: Int): Rect2 =
        Rect2(cellToWorldX(col), cellToWorldY(row), cellSize, cellSize)

    // ------------------------------------------------------------- lifecycle

    override fun onReady() {
        super.onReady()
        scene?.physics?.addTileMap(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.physics?.removeTileMap(this)
    }

    // --------------------------------------------------------------- drawing

    override fun draw(r: Renderer) {
        if (grid.isEmpty()) return
        val view = r.viewRect
        val cs = cellSize
        val x0 = Math.max(0, worldToCellX(view.left) - 1)
        val y0 = Math.max(0, worldToCellY(view.top) - 1)
        val x1 = Math.min(columns - 1, worldToCellX(view.right) + 1)
        val y1 = Math.min(rows - 1, worldToCellY(view.bottom) + 1)
        if (x1 < x0 || y1 < y0) return

        for (row in y0..y1) {
            for (col in x0..x1) {
                val id = grid[row][col]
                if (id == 0) continue
                val tile = tileSet.get(id) ?: continue
                val reg = tile.region ?: continue
                r.drawRegion(
                    reg,
                    cellToWorldX(col),
                    cellToWorldY(row),
                    cs,
                    cs,
                    alpha = alpha
                )
            }
        }
    }
}
