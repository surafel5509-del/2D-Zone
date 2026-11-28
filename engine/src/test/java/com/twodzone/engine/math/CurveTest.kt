package com.twodzone.engine.math

import com.twodzone.engine.assertClose
import org.junit.Test

class CurveTest {

    @Test
    fun samplesExactValuesAtKeys() {
        val c = Curve().addKey(0f, 0f).addKey(1f, 10f).addKey(2f, 5f)
        assertClose(0f, c.sample(0f))
        assertClose(10f, c.sample(1f))
        assertClose(5f, c.sample(2f))
    }

    @Test
    fun clampsOutsideDomain() {
        val c = Curve().addKey(1f, 7f).addKey(2f, 9f)
        assertClose(7f, c.sample(-5f))
        assertClose(9f, c.sample(99f))
    }

    @Test
    fun durationAndEmpty() {
        assertClose(0f, Curve().duration)
        assertClose(0f, Curve().sample(0.5f))            // empty curve samples zero
        val c = Curve().addKey(0f, 1f).addKey(3f, 2f)
        assertClose(3f, c.duration)
        assertClose(1f, c.sample(0f))                    // single key handled too
    }

    @Test
    fun interpolatesBetweenKeys() {
        val c = Curve().addKey(0f, 0f).addKey(1f, 1f)    // flat tangents: smooth S-curve
        assertClose(0.5f, c.sample(0.5f))                // hermite symmetry
        assertClose(0.25f, c.sample(0.25f), 0.1f)        // roughly between
    }

    @Test
    fun bezierEndpoints() {
        val start = Curve.bezier(0f, 5f, 10f, 5f, 10f, 0f, 0f)
        assertClose(0f, start[0])
        assertClose(0f, start[1])
        val end = Curve.bezier(0f, 5f, 10f, 5f, 10f, 0f, 1f)
        assertClose(10f, end[0])
        assertClose(0f, end[1])
    }

    @Test
    fun smoothStepShape() {
        val c = Curve.smoothStep()
        assertClose(0f, c.sample(0f))
        assertClose(1f, c.sample(1f))
        assertClose(0.5f, c.sample(0.5f))
    }
}
