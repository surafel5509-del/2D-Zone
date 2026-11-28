package com.twodzone.engine.ai

import java.util.PriorityQueue

/**
 * A* pathfinding on a grid (4-directional, no corner cutting). Designed for
 * tilemap navigation: give it a blocked test and it returns a list of
 * (col, row) cells from start to goal.
 *
 * ```
 * val finder = PathFinder(cols, rows) { c, r -> tileMap.getTileKind(c, r)?.solid == true }
 * val path = finder.findPath(3, 5, 40, 5)
 * ```
 */
class PathFinder(
    private val cols: Int,
    private val rows: Int,
    private val isBlocked: (col: Int, row: Int) -> Boolean
) {

    private class Node(
        val col: Int,
        val row: Int,
        var g: Int,
        var f: Int,
        var parent: Node?
    )

    private val open = PriorityQueue<Node>(compareBy { it.f })
    private val bestG = HashMap<Long, Int>()

    /**
     * Finds a path of (col, row) cells from start to goal (inclusive), or null.
     * [maxNodes] bounds the search cost for huge maps.
     */
    fun findPath(
        startCol: Int,
        startRow: Int,
        goalCol: Int,
        goalRow: Int,
        maxNodes: Int = 3000
    ): List<Pair<Int, Int>>? {
        if (!inBounds(startCol, startRow) || !inBounds(goalCol, goalRow)) return null
        if (isBlocked(goalCol, goalRow)) return null
        if (startCol == goalCol && startRow == goalRow) {
            return listOf(startCol to startRow)
        }

        open.clear()
        bestG.clear()

        val start = Node(startCol, startRow, 0, heuristic(startCol, startRow, goalCol, goalRow), null)
        open.add(start)
        bestG[key(startCol, startRow)] = 0

        var expanded = 0
        while (open.isNotEmpty() && expanded < maxNodes) {
            val current = open.poll()
            expanded++

            if (current.col == goalCol && current.row == goalRow) {
                return reconstruct(current)
            }

            // Skip stale queue entries.
            val known = bestG[key(current.col, current.row)] ?: continue
            if (current.g > known) continue

            // 4 neighbours.
            tryStep(current, current.col + 1, current.row, goalCol, goalRow)
            tryStep(current, current.col - 1, current.row, goalCol, goalRow)
            tryStep(current, current.col, current.row + 1, goalCol, goalRow)
            tryStep(current, current.col, current.row - 1, goalCol, goalRow)
        }
        return null
    }

    private fun tryStep(from: Node, col: Int, row: Int, goalCol: Int, goalRow: Int) {
        if (!inBounds(col, row)) return
        if (isBlocked(col, row)) return
        val g = from.g + 1
        val k = key(col, row)
        val known = bestG[k]
        if (known != null && g >= known) return
        bestG[k] = g
        open.add(Node(col, row, g, g + heuristic(col, row, goalCol, goalRow), from))
    }

    private fun reconstruct(end: Node): List<Pair<Int, Int>> {
        val path = ArrayList<Pair<Int, Int>>()
        var n: Node? = end
        while (n != null) {
            path.add(n.col to n.row)
            n = n.parent
        }
        path.reverse()
        return path
    }

    private fun heuristic(col: Int, row: Int, goalCol: Int, goalRow: Int): Int =
        Math.abs(col - goalCol) + Math.abs(row - goalRow)

    private fun inBounds(col: Int, row: Int): Boolean = col in 0 until cols && row in 0 until rows

    private fun key(col: Int, row: Int): Long = (col.toLong() shl 32) xor (row.toLong() and 0xFFFFFFFFL)
}
