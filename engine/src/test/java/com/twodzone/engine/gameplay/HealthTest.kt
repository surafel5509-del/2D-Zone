package com.twodzone.engine.gameplay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthTest {

    @Test
    fun damageReducesHealthAndEmits() {
        val h = Health(3)
        val changes = ArrayList<Int>()
        h.changed.connect { changes.add(it) }

        assertFalse(h.damage(1))
        assertEquals(2, h.current)
        assertEquals(listOf(2), changes)
    }

    @Test
    fun deathEmitsOnce() {
        val h = Health(2)
        var deaths = 0
        h.died.connect { deaths++ }

        h.damage(1)
        assertTrue(h.damage(1))              // killing blow returns true
        assertTrue(h.isDead)
        assertEquals(1, deaths)

        h.damage(1)                          // overkill: no second death
        assertEquals(1, deaths)
    }

    @Test
    fun healClampsAtMax() {
        val h = Health(3)
        h.damage(2)                          // 1 left
        h.heal(10)
        assertEquals(3, h.current)
    }

    @Test
    fun healDoesNothingWhenDead() {
        val h = Health(1)
        h.kill()
        h.heal(1)
        assertTrue(h.isDead)
    }

    @Test
    fun killAndReset() {
        val h = Health(3)
        h.kill()
        assertTrue(h.isDead)
        assertEquals(0, h.current)

        h.reset()
        assertEquals(3, h.current)
        assertFalse(h.isDead)
    }

    @Test
    fun damageClampsAtZero() {
        val h = Health(2)
        h.damage(5)
        assertEquals(0, h.current)
    }
}
