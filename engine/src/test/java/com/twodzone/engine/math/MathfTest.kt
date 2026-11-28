package com.twodzone.engine.math

import com.twodzone.engine.assertClose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathfTest {

    @Test
    fun clamp() {
        assertClose(5f, Mathf.clamp(5f, 0f, 10f))
        assertClose(0f, Mathf.clamp(-3f, 0f, 10f))
        assertClose(10f, Mathf.clamp(42f, 0f, 10f))
        assertEquals(7, Mathf.clamp(7, 0, 10))
        assertEquals(0, Mathf.clamp(-1, 0, 10))
    }

    @Test
    fun lerp() {
        assertClose(5f, Mathf.lerp(0f, 10f, 0.5f))
        assertClose(0f, Mathf.lerp(0f, 10f, 0f))
        assertClose(10f, Mathf.lerp(0f, 10f, 1f))
    }

    @Test
    fun damp() {
        val a = Mathf.damp(0f, 10f, 0.5f, 1f / 60f)   // smoothing ∈ (0,1) = retain factor
        assertTrue(a > 0f && a < 10f)   // moves toward target, never overshoots
        assertClose(10f, Mathf.damp(0f, 10f, 0f, 1f)) // no smoothing → snaps to target
    }

    @Test
    fun moveToward() {
        assertClose(3f, Mathf.moveToward(0f, 10f, 3f))    // steps by maxDelta
        assertClose(10f, Mathf.moveToward(0f, 10f, 50f))  // reaches exactly
        assertClose(8f, Mathf.moveToward(10f, 0f, 2f))    // works downward
    }

    @Test
    fun sign() {
        assertClose(1f, Mathf.sign(3.2f))
        assertClose(-1f, Mathf.sign(-0.4f))
        assertClose(0f, Mathf.sign(0f))
    }

    @Test
    fun approxEquals() {
        assertTrue(Mathf.approxEquals(1f, 1f + 1e-7f))
        assertFalse(Mathf.approxEquals(1f, 1.1f))
        assertTrue(Mathf.approxEquals(1f, 1.05f, 0.1f))
    }

    @Test
    fun wrap() {
        assertClose(8f, Mathf.wrap(8f, 0f, 10f))
        assertClose(1f, Mathf.wrap(11f, 0f, 10f))
        assertClose(9f, Mathf.wrap(-1f, 0f, 10f))
    }
}
