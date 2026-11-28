package com.twodzone.engine.physics

import com.twodzone.engine.math.Rect2

/** Collision shape types. Boxes are axis-aligned. */
sealed class CollisionShape {
    data class Box(val halfWidth: Float, val halfHeight: Float) : CollisionShape()
    data class Circle(val radius: Float) : CollisionShape()

    val halfExtentsX: Float
        get() = when (this) {
            is Box -> halfWidth
            is Circle -> radius
        }

    val halfExtentsY: Float
        get() = when (this) {
            is Box -> halfHeight
            is Circle -> radius
        }
}

/** Contact information produced by narrow-phase collision tests. */
class Manifold {
    var normalX = 0f
    var normalY = 0f
    var depth = 0f
    var contactX = 0f
    var contactY = 0f

    fun set(normalX: Float, normalY: Float, depth: Float, contactX: Float, contactY: Float) {
        this.normalX = normalX
        this.normalY = normalY
        this.depth = depth
        this.contactX = contactX
        this.contactY = contactY
    }
}

/** Result of a raycast. */
class RayHit(
    val x: Float,
    val y: Float,
    val normalX: Float,
    val normalY: Float,
    val distance: Float,
    val body: Body2D?
)

/** Narrow-phase collision tests. Normal points from shape A to shape B. */
object Collisions {

    fun aabbOf(shape: CollisionShape, x: Float, y: Float, out: Rect2): Rect2 {
        val hx = shape.halfExtentsX
        val hy = shape.halfExtentsY
        return out.set(x - hx, y - hy, hx * 2f, hy * 2f)
    }

    /** Fast overlap test (any shapes). */
    fun overlaps(
        aShape: CollisionShape, ax: Float, ay: Float,
        bShape: CollisionShape, bx: Float, by: Float
    ): Boolean {
        val m = Manifold()
        return collide(aShape, ax, ay, bShape, bx, by, m)
    }

    /** Full narrow phase. Returns true and fills [out] on contact. */
    fun collide(
        aShape: CollisionShape, ax: Float, ay: Float,
        bShape: CollisionShape, bx: Float, by: Float,
        out: Manifold
    ): Boolean {
        return when {
            aShape is CollisionShape.Box && bShape is CollisionShape.Box ->
                boxBox(aShape, ax, ay, bShape, bx, by, out)
            aShape is CollisionShape.Circle && bShape is CollisionShape.Circle ->
                circleCircle(aShape, ax, ay, bShape, bx, by, out)
            aShape is CollisionShape.Box && bShape is CollisionShape.Circle ->
                boxCircle(aShape, ax, ay, bShape, bx, by, out)
            aShape is CollisionShape.Circle && bShape is CollisionShape.Box -> {
                val hit = boxCircle(bShape, bx, by, aShape, ax, ay, out)
                if (hit) {
                    out.normalX = -out.normalX
                    out.normalY = -out.normalY
                }
                hit
            }
            else -> false
        }
    }

    private fun boxBox(
        a: CollisionShape.Box, ax: Float, ay: Float,
        b: CollisionShape.Box, bx: Float, by: Float,
        out: Manifold
    ): Boolean {
        val dx = bx - ax
        val dy = by - ay
        val overlapX = (a.halfWidth + b.halfWidth) - kotlin.math.abs(dx)
        if (overlapX <= 0f) return false
        val overlapY = (a.halfHeight + b.halfHeight) - kotlin.math.abs(dy)
        if (overlapY <= 0f) return false

        return if (overlapX < overlapY) {
            val nx = if (dx < 0f) -1f else 1f
            out.set(nx, 0f, overlapX, ax + nx * a.halfWidth, ay)
            true
        } else {
            val ny = if (dy < 0f) -1f else 1f
            out.set(0f, ny, overlapY, ax, ay + ny * a.halfHeight)
            true
        }
    }

    private fun circleCircle(
        a: CollisionShape.Circle, ax: Float, ay: Float,
        b: CollisionShape.Circle, bx: Float, by: Float,
        out: Manifold
    ): Boolean {
        val dx = bx - ax
        val dy = by - ay
        val rSum = a.radius + b.radius
        val distSq = dx * dx + dy * dy
        if (distSq > rSum * rSum) return false
        val dist = kotlin.math.sqrt(distSq)
        return if (dist > 1e-6f) {
            val nx = dx / dist
            val ny = dy / dist
            out.set(nx, ny, rSum - dist, ax + nx * a.radius, ay + ny * a.radius)
            true
        } else {
            out.set(0f, -1f, rSum, ax, ay)
            true
        }
    }

    private fun boxCircle(
        box: CollisionShape.Box, bx: Float, by: Float,
        circle: CollisionShape.Circle, cx: Float, cy: Float,
        out: Manifold
    ): Boolean {
        val dx = cx - bx
        val dy = cy - by
        val closestX = dx.coerceIn(-box.halfWidth, box.halfWidth)
        val closestY = dy.coerceIn(-box.halfHeight, box.halfHeight)
        val nx = dx - closestX
        val ny = dy - closestY
        val distSq = nx * nx + ny * ny

        if (distSq > circle.radius * circle.radius) return false

        if (distSq > 1e-6f) {
            val dist = kotlin.math.sqrt(distSq)
            val signX = nx / dist
            val signY = ny / dist
            // Normal points from box (A) to circle (B).
            out.set(-signX, -signY, circle.radius - dist, bx + closestX, by + closestY)
            return true
        }

        // Circle center inside the box: push out along the minimum axis.
        val overlapX = box.halfWidth - kotlin.math.abs(dx) + circle.radius
        val overlapY = box.halfHeight - kotlin.math.abs(dy) + circle.radius
        return if (overlapX < overlapY) {
            val sx = if (dx < 0f) -1f else 1f
            out.set(-sx, 0f, overlapX, bx + sx * box.halfWidth, cy)
            true
        } else {
            val sy = if (dy < 0f) -1f else 1f
            out.set(0f, -sy, overlapY, cx, by + sy * box.halfHeight)
            true
        }
    }
}
