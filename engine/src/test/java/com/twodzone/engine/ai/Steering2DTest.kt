package com.twodzone.engine.ai

import com.twodzone.engine.assertClose
import com.twodzone.engine.math.Vector2
import org.junit.Assert.assertTrue
import org.junit.Test

class Steering2DTest {

    private val out = Vector2()

    @Test
    fun seekMovesTowardTargetAtFullSpeed() {
        Steering2D.seek(Vector2(0f, 0f), Vector2(10f, 0f), 5f, out)
        assertClose(5f, out.x)
        assertClose(0f, out.y)
    }

    @Test
    fun fleeMovesAwayAtFullSpeed() {
        Steering2D.flee(Vector2(0f, 0f), Vector2(10f, 0f), 5f, out)
        assertClose(-5f, out.x)
        assertClose(0f, out.y)
    }

    @Test
    fun seekFromZeroPositionIsSafe() {
        Steering2D.seek(Vector2(1f, 1f), Vector2(1f, 1f), 5f, out)
        assertTrue(out.isZero())
    }

    @Test
    fun arriveSlowsInsideSlowRadius() {
        // 30 units away, slow radius 60 → half speed
        Steering2D.arrive(Vector2(0f, 0f), Vector2(30f, 0f), 10f, 60f, out)
        assertClose(5f, out.length(), 1e-3f)

        // far away → full speed
        Steering2D.arrive(Vector2(0f, 0f), Vector2(200f, 0f), 10f, 60f, out)
        assertClose(10f, out.length(), 1e-3f)

        // on the target → stop
        Steering2D.arrive(Vector2(4f, 4f), Vector2(4f, 4f), 10f, 60f, out)
        assertTrue(out.isZero())
    }

    @Test
    fun limitCapsSpeed() {
        val v = Vector2(30f, 40f)                  // length 50
        Steering2D.limit(v, 10f)
        assertClose(10f, v.length(), 1e-3f)

        val slow = Vector2(3f, 4f)                 // length 5 < 10 → untouched
        Steering2D.limit(slow, 10f)
        assertClose(5f, slow.length(), 1e-3f)
    }

    @Test
    fun wanderStaysWithinReach() {
        val state = FloatArray(1)
        Steering2D.wander(
            Vector2(0f, 0f), Vector2(1f, 0f), 4f,
            jitter = 0.3f, radius = 2f, distance = 5f,
            state = state, out = out
        )
        assertClose(4f, out.length(), 1e-3f)   // always a full-speed desire
    }
}
