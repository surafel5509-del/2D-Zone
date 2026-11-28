package com.twodzone.engine.math

import com.twodzone.engine.assertClose
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Vector2Test {

    @Test
    fun setAndCopy() {
        val v = Vector2(3f, 4f)
        assertClose(3f, v.x)
        assertClose(4f, v.y)

        val c = v.copy()
        c.add(1f, 1f)
        assertClose(3f, v.x)      // copy is independent
        assertClose(4f, c.x)

        v.setZero()
        assertTrue(v.isZero())
    }

    @Test
    fun arithmetic() {
        val v = Vector2(1f, 2f)
        v.add(2f, 3f)
        assertClose(3f, v.x)
        assertClose(5f, v.y)
        v.sub(1f, 1f)
        assertClose(2f, v.x)
        assertClose(4f, v.y)
        v.scale(0.5f)
        assertClose(1f, v.x)
        assertClose(2f, v.y)

        val sum = Vector2(1f, 1f) + Vector2(2f, 3f)
        assertClose(3f, sum.x)
        assertClose(4f, sum.y)
        val diff = Vector2(5f, 5f) - Vector2(2f, 1f)
        assertClose(3f, diff.x)
        assertClose(4f, diff.y)
        val scaled = Vector2(1f, -2f) * 2f
        assertClose(2f, scaled.x)
        assertClose(-4f, scaled.y)
        val neg = -Vector2(1f, -1f)
        assertClose(-1f, neg.x)
        assertClose(1f, neg.y)
    }

    @Test
    fun lengthAndNormalize() {
        val v = Vector2(3f, 4f)
        assertClose(5f, v.length())
        assertClose(25f, v.lengthSquared())

        v.normalize()
        assertClose(1f, v.length())
        assertClose(0.6f, v.x)

        val zero = Vector2(0f, 0f).normalize()
        assertTrue(zero.isZero())       // zero vectors stay zero
    }

    @Test
    fun products() {
        val a = Vector2(1f, 2f)
        val b = Vector2(3f, 4f)
        assertClose(11f, a.dot(b))
        assertClose(-2f, a.cross(b))    // 1*4 - 2*3
    }

    @Test
    fun distance() {
        val a = Vector2(0f, 0f)
        val b = Vector2(3f, 4f)
        assertClose(5f, a.distanceTo(b))
        assertClose(25f, a.distanceSquaredTo(b))
    }

    @Test
    fun lerp() {
        val v = Vector2(0f, 0f).lerp(Vector2(10f, 20f), 0.5f)
        assertClose(5f, v.x)
        assertClose(10f, v.y)
    }

    @Test
    fun rotate() {
        // y-down space: +90° rotates (1,0) toward (0,1)
        val v = Vector2(1f, 0f).rotate(Mathf.PI / 2f)
        assertClose(0f, v.x)
        assertClose(1f, v.y)
    }

    @Test
    fun factories() {
        assertTrue(Vector2.zero().isZero())
        assertClose(1f, Vector2.one().x)
        assertClose(-1f, Vector2.up().y)     // y grows downward
        assertClose(1f, Vector2.down().y)
        assertClose(-1f, Vector2.left().x)
        assertClose(1f, Vector2.right().x)
        assertFalse(Vector2.right().isZero())
    }
}
