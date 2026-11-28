package com.twodzone.engine.math

import com.twodzone.engine.assertClose
import org.junit.Assert.assertTrue
import org.junit.Test

class EasingTest {

    @Test
    fun allCurvesStartAtZeroAndEndAtOne() {
        val curves = mapOf(
            "linear" to Easing.linear,
            "quadIn" to Easing.quadIn,
            "quadOut" to Easing.quadOut,
            "quadInOut" to Easing.quadInOut,
            "cubicIn" to Easing.cubicIn,
            "cubicOut" to Easing.cubicOut,
            "cubicInOut" to Easing.cubicInOut,
            "sineInOut" to Easing.sineInOut,
            "backOut" to Easing.backOut,
            "elasticOut" to Easing.elasticOut,
            "bounceOut" to Easing.bounceOut
        )
        for ((name, ease) in curves) {
            assertClose("$name(0)", 0f, ease(0f), 1e-2f)
            assertClose("$name(1)", 1f, ease(1f), 1e-2f)
        }
    }

    @Test
    fun classicMidpoints() {
        assertClose(0.25f, Easing.quadIn(0.5f))      // t²
        assertClose(0.75f, Easing.quadOut(0.5f))     // t(2-t)
        assertClose(0.5f, Easing.quadInOut(0.5f))
        assertClose(0.125f, Easing.cubicIn(0.5f))    // t³
        assertClose(0.5f, Easing.cubicInOut(0.5f))
    }

    @Test
    fun backOutOvershoots() {
        assertTrue(Easing.backOut(0.8f) > 1f)        // anticipation overshoot
    }

    @Test
    fun powAndReverse() {
        val sqrt = Easing.pow(0.5f)
        assertClose(0.5f, sqrt(0.25f))
        val reversed = Easing.reverse(Easing.quadIn)
        assertClose(0.75f, reversed(0.5f))           // 1 - quadIn(0.5)
    }
}
