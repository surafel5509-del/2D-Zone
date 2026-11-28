package com.twodzone.engine.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PathFinderTest {

    /** 10x10 grid, wall down column 5 for rows 0..8 — the only gap is row 9. */
    private fun finderWithWall(): PathFinder = PathFinder(10, 10) { col, row ->
        col == 5 && row <= 8
    }

    private fun assertValidPath(path: List<Pair<Int, Int>>) {
        for (i in 0 until path.size - 1) {
            val (c0, r0) = path[i]
            val (c1, r1) = path[i + 1]
            val manhattan = kotlin.math.abs(c0 - c1) + kotlin.math.abs(r0 - r1)
            assertTrue("steps must be 4-adjacent", manhattan == 1)
        }
    }

    @Test
    fun routesAroundAWall() {
        val path = finderWithWall().findPath(1, 5, 8, 5)
        assertNotNull(path)
        val p = path!!
        assertEquals(1 to 5, p.first())
        assertEquals(8 to 5, p.last())
        assertValidPath(p)
        // must cross the wall through its only gap
        assertTrue(p.any { it.first == 5 && it.second == 9 })
    }

    @Test
    fun straightLineOnOpenGrid() {
        val path = PathFinder(10, 10) { _, _ -> false }.findPath(0, 0, 3, 0)
        assertNotNull(path)
        val p = path!!
        assertEquals(0 to 0, p.first())
        assertEquals(3 to 0, p.last())
        assertEquals(4, p.size)                  // shortest possible
    }

    @Test
    fun startEqualsGoal() {
        val path = PathFinder(10, 10) { _, _ -> false }.findPath(4, 4, 4, 4)
        assertNotNull(path)
        assertEquals(listOf(4 to 4), path)
    }

    @Test
    fun blockedGoalReturnsNull() {
        val finder = PathFinder(10, 10) { col, row -> col == 7 && row == 3 }
        assertNull(finder.findPath(0, 0, 7, 3))
    }

    @Test
    fun outOfBoundsReturnsNull() {
        val finder = PathFinder(10, 10) { _, _ -> false }
        assertNull(finder.findPath(-1, 0, 5, 5))
        assertNull(finder.findPath(0, 0, 10, 10))
    }

    @Test
    fun unreachableGoalReturnsNull() {
        // goal (6,6) is open but sealed inside a ring of blocked cells
        val sealed = PathFinder(10, 10) { col, row ->
            col in 5..7 && row in 5..7 && !(col == 6 && row == 6)
        }
        assertNull(sealed.findPath(0, 0, 6, 6))
    }

    @Test
    fun maxNodesBoundsTheSearch() {
        val finder = PathFinder(10, 10) { _, _ -> false }
        assertNull(finder.findPath(0, 0, 9, 9, maxNodes = 1))
    }
}
