package com.twodzone.engine.math

import com.twodzone.engine.assertClose
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Rect2Test {

    @Test
    fun edgesAndCenter() {
        val r = Rect2(10f, 20f, 30f, 40f)
        assertClose(10f, r.left)
        assertClose(20f, r.top)
        assertClose(40f, r.right)
        assertClose(60f, r.bottom)
        assertClose(25f, r.centerX)
        assertClose(40f, r.centerY)
    }

    @Test
    fun contains() {
        val r = Rect2(0f, 0f, 10f, 10f)
        assertTrue(r.contains(5f, 5f))
        assertTrue(r.contains(0f, 0f))       // inclusive left/top
        assertFalse(r.contains(10f, 5f))     // exclusive right/bottom
        assertFalse(r.contains(-1f, 5f))
    }

    @Test
    fun intersects() {
        val a = Rect2(0f, 0f, 10f, 10f)
        assertTrue(a.intersects(Rect2(5f, 5f, 10f, 10f)))   // overlapping
        assertFalse(a.intersects(Rect2(20f, 0f, 5f, 5f)))   // apart
        assertFalse(a.intersects(Rect2(10f, 0f, 5f, 5f)))   // touching edge only
    }

    @Test
    fun intersectsCircle() {
        val r = Rect2(0f, 0f, 10f, 10f)
        assertTrue(r.intersectsCircle(5f, 5f, 1f))          // inside
        assertTrue(r.intersectsCircle(12f, 5f, 3f))         // reaches the edge
        assertFalse(r.intersectsCircle(15f, 5f, 3f))        // too far
    }

    @Test
    fun expand() {
        val r = Rect2(10f, 10f, 10f, 10f).expand(5f, 2f)
        assertClose(5f, r.left)
        assertClose(8f, r.top)
        assertClose(20f, r.width)
        assertClose(14f, r.height)
    }
}
