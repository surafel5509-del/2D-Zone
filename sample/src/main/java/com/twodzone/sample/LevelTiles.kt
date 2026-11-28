package com.twodzone.sample

import com.twodzone.engine.graphics.TileSet
import com.twodzone.sample.gfx.GameAssets

/**
 * Shared terrain tileset + the level character legend used by both gameplay
 * and the level editor.
 */
object LevelTiles {

    const val EMPTY: Char = '.'
    const val GRASS: Char = '#'
    const val DIRT: Char = '='
    const val STONE: Char = 'X'
    const val PLANK: Char = '-'
    const val SPIKE: Char = '^'

    /** Entity characters (never touched by the editor's terrain sync). */
    val entityChars = charArrayOf('P', 'E', 'C', 'K', 'G', 'M', 'V', 'B', 'H')

    class Set(
        val tileSet: TileSet,
        val grassId: Int,
        val dirtId: Int,
        val stoneId: Int,
        val plankId: Int,
        val spikeId: Int
    ) {
        val legend: Map<Char, Int> = mapOf(
            GRASS to grassId,
            DIRT to dirtId,
            STONE to stoneId,
            PLANK to plankId,
            SPIKE to spikeId
        )

        fun idForChar(c: Char): Int = legend[c] ?: 0

        fun charForId(id: Int): Char = when (id) {
            grassId -> GRASS
            dirtId -> DIRT
            stoneId -> STONE
            plankId -> PLANK
            spikeId -> SPIKE
            else -> EMPTY
        }

        fun isEntityChar(c: Char): Boolean = c in entityChars
    }

    fun build(gfx: GameAssets): Set {
        val ts = TileSet()
        val grassId = ts.add(gfx.grass, solid = true)
        val dirtId = ts.add(gfx.dirt, solid = true)
        val stoneId = ts.add(gfx.stone, solid = true)
        val plankId = ts.add(gfx.plank, solid = true, oneWay = true)
        val spikeId = ts.add(gfx.spike, solid = true, hazard = true)
        return Set(ts, grassId, dirtId, stoneId, plankId, spikeId)
    }
}
