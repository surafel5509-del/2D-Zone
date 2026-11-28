package com.twodzone.engine.ai

import com.twodzone.engine.math.Vector2

/**
 * Steering behaviors for AI movement (Craig Reynolds style). Each function
 * writes a desired velocity into [out] and returns it.
 */
object Steering2D {

    /** Full-speed movement toward [target]. */
    fun seek(position: Vector2, target: Vector2, maxSpeed: Float, out: Vector2): Vector2 {
        out.set(target.x - position.x, target.y - position.y)
        if (!out.isZero()) out.normalize()
        return out.scale(maxSpeed)
    }

    /** Full-speed movement away from [target]. */
    fun flee(position: Vector2, target: Vector2, maxSpeed: Float, out: Vector2): Vector2 {
        out.set(position.x - target.x, position.y - target.y)
        if (!out.isZero()) out.normalize()
        return out.scale(maxSpeed)
    }

    /** Seek that slows down inside [slowRadius] (smooth arrivals). */
    fun arrive(
        position: Vector2,
        target: Vector2,
        maxSpeed: Float,
        slowRadius: Float,
        out: Vector2
    ): Vector2 {
        out.set(target.x - position.x, target.y - position.y)
        val dist = out.length()
        if (dist < 1e-4f) {
            out.setZero()
            return out
        }
        val speed = if (dist < slowRadius) maxSpeed * (dist / slowRadius) else maxSpeed
        return out.scale(speed / dist)
    }

    /**
     * Perlin-free wander: a jittering target on a circle ahead of the agent.
     * [state] carries the wander angle (pass a fresh FloatArray(1)).
     */
    fun wander(
        position: Vector2,
        facing: Vector2,
        maxSpeed: Float,
        jitter: Float,
        radius: Float,
        distance: Float,
        state: FloatArray,
        out: Vector2
    ): Vector2 {
        state[0] += (Math.random().toFloat() * 2f - 1f) * jitter
        val angle = state[0]
        val forwardX = if (facing.isZero()) 1f else facing.x
        val forwardY = facing.y
        val len = kotlin.math.sqrt(forwardX * forwardX + forwardY * forwardY).coerceAtLeast(1e-4f)
        val cx = position.x + forwardX / len * distance + kotlin.math.cos(angle) * radius
        val cy = position.y + forwardY / len * distance + kotlin.math.sin(angle) * radius
        return seek(position, Vector2(cx, cy), maxSpeed, out)
    }

    /** Caps a velocity to [maxSpeed]. */
    fun limit(velocity: Vector2, maxSpeed: Float): Vector2 {
        if (velocity.lengthSquared() > maxSpeed * maxSpeed) {
            velocity.normalize().scale(maxSpeed)
        }
        return velocity
    }
}
