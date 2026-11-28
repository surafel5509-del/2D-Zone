package com.twodzone.engine.physics

import com.twodzone.engine.math.Rect2
import java.util.IdentityHashMap

/**
 * A uniform-grid spatial hash broadphase. Rebuilt each physics step; used to
 * turn body-vs-body pair tests from O(n²) into near O(n).
 */
class SpatialHash<T : Any>(private val cellSize: Float = 64f) {

    private val cells = HashMap<Long, MutableList<T>>()
    private val stamps = IdentityHashMap<T, Int>()
    private var queryStamp = 0

    fun clear() {
        cells.clear()
    }

    fun insert(aabb: Rect2, item: T) {
        val x0 = cellOf(aabb.left)
        val x1 = cellOf(aabb.right)
        val y0 = cellOf(aabb.top)
        val y1 = cellOf(aabb.bottom)
        for (cy in y0..y1) {
            for (cx in x0..x1) {
                val key = pack(cx, cy)
                val list = cells.getOrPut(key) { ArrayList(4) }
                if (!list.contains(item)) list.add(item)
            }
        }
    }

    /**
     * Collects items whose cells overlap [aabb] (each item at most once).
     * The result may contain items that don't precisely overlap — callers
     * still run exact tests.
     */
    fun query(aabb: Rect2, out: MutableList<T>) {
        queryStamp++
        val x0 = cellOf(aabb.left)
        val x1 = cellOf(aabb.right)
        val y0 = cellOf(aabb.top)
        val y1 = cellOf(aabb.bottom)
        for (cy in y0..y1) {
            for (cx in x0..x1) {
                val list = cells[pack(cx, cy)] ?: continue
                for (item in list) {
                    if (stamps[item] != queryStamp) {
                        stamps[item] = queryStamp
                        out.add(item)
                    }
                }
            }
        }
    }

    private fun cellOf(v: Float): Int = Math.floor((v / cellSize).toDouble()).toInt()

    private fun pack(cx: Int, cy: Int): Long =
        (cx.toLong() shl 32) xor (cy.toLong() and 0xFFFFFFFFL)
}
