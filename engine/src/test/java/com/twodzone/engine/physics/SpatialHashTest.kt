package com.twodzone.engine.physics

import com.twodzone.engine.math.Rect2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpatialHashTest {

    @Test
    fun queryReturnsOnlyNearbyItems() {
        val hash = SpatialHash<String>(32f)
        hash.insert(Rect2(0f, 0f, 10f, 10f), "near")
        hash.insert(Rect2(500f, 500f, 10f, 10f), "far")

        val out = ArrayList<String>()
        hash.query(Rect2(0f, 0f, 20f, 20f), out)
        assertTrue(out.contains("near"))
        assertFalse(out.contains("far"))
    }

    @Test
    fun queryAcrossCellsHasNoDuplicates() {
        val hash = SpatialHash<String>(16f)
        hash.insert(Rect2(0f, 0f, 100f, 100f), "big")   // spans many cells

        val out = ArrayList<String>()
        hash.query(Rect2(0f, 0f, 200f, 200f), out)
        assertEquals(1, out.size)                        // de-duplicated
    }

    @Test
    fun clearEmptiesTheHash() {
        val hash = SpatialHash<String>(32f)
        hash.insert(Rect2(0f, 0f, 10f, 10f), "a")
        hash.clear()
        val out = ArrayList<String>()
        hash.query(Rect2(0f, 0f, 100f, 100f), out)
        assertTrue(out.isEmpty())
    }

    @Test
    fun sameItemInsertedTwiceIsReturned() {
        val hash = SpatialHash<String>(64f)
        hash.insert(Rect2(0f, 0f, 5f, 5f), "x")
        hash.insert(Rect2(100f, 100f, 5f, 5f), "x")     // stamp moves; insert re-adds
        val out = ArrayList<String>()
        hash.query(Rect2(0f, 0f, 200f, 200f), out)
        assertEquals(1, out.size)                        // still de-duplicated per query
    }
}
