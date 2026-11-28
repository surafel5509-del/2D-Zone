package com.twodzone.engine.physics

import com.twodzone.engine.assertClose
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollisionTest {

    private val box = CollisionShape.Box(5f, 5f)        // half extents 5 → 10x10
    private val smallBox = CollisionShape.Box(2f, 2f)   // half extents 2 → 4x4
    private val circle = CollisionShape.Circle(4f)

    @Test
    fun aabbOfMatchesShapeExtents() {
        val r = Collisions.aabbOf(box, 10f, 20f, com.twodzone.engine.math.Rect2())
        assertClose(5f, r.left)
        assertClose(15f, r.top)
        assertClose(10f, r.width)       // half extents × 2
        assertClose(10f, r.height)
    }

    @Test
    fun boxBoxOverlapAndSeparation() {
        assertTrue(Collisions.overlaps(box, 0f, 0f, smallBox, 4f, 0f))    // 5+2 > 4
        assertFalse(Collisions.overlaps(box, 0f, 0f, smallBox, 8f, 0f))   // 5+2 < 8
    }

    @Test
    fun boxBoxManifold() {
        val m = Manifold()
        val hit = Collisions.collide(box, 0f, 0f, smallBox, 4f, 0f, m)
        assertTrue(hit)
        assertClose(1f, m.normalX)      // pushed toward b
        assertClose(0f, m.normalY)
        assertClose(3f, m.depth)        // 5+2 - 4
    }

    @Test
    fun circleCircleOverlap() {
        assertTrue(Collisions.overlaps(circle, 0f, 0f, circle, 6f, 0f))
        assertFalse(Collisions.overlaps(circle, 0f, 0f, circle, 12f, 0f))
    }

    @Test
    fun circleCircleManifoldNormal() {
        val m = Manifold()
        assertTrue(Collisions.collide(circle, 0f, 0f, circle, 6f, 0f, m))
        assertClose(1f, m.normalX)
        assertClose(0f, m.normalY)
        assertClose(2f, m.depth)        // 4+4 - 6
    }

    @Test
    fun boxCircleBothWays() {
        assertTrue(Collisions.overlaps(box, 0f, 0f, circle, 8f, 0f))
        assertFalse(Collisions.overlaps(box, 0f, 0f, circle, 30f, 0f))
        // reversed argument order still collides
        assertTrue(Collisions.overlaps(circle, 8f, 0f, box, 0f, 0f))
    }

    @Test
    fun circleInsideBoxCollides() {
        assertTrue(Collisions.overlaps(box, 0f, 0f, circle, 0f, 0f))
    }
}
