package com.twodzone.engine.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PoolTest {

    @Test
    fun obtainCreatesWhenEmpty() {
        var created = 0
        val pool = Pool { "item-${created++}" }
        val a = pool.obtain()
        assertEquals("item-0", a)
        assertEquals(0, pool.availableCount)
    }

    @Test
    fun releasedItemsAreReused() {
        val pool = Pool { Any() }
        val a = pool.obtain()
        pool.release(a)
        assertEquals(1, pool.availableCount)
        val b = pool.obtain()
        assertSame(a, b)                        // same instance comes back
        assertEquals(0, pool.availableCount)
    }

    @Test
    fun clearDropsEverything() {
        val pool = Pool { Any() }
        pool.release(pool.obtain())
        pool.release(pool.obtain())
        pool.clear()
        assertEquals(0, pool.availableCount)
    }
}
