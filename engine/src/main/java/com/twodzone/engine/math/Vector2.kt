package com.twodzone.engine.math

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A mutable 2D vector. Methods mutate the receiver and return it for chaining,
 * unless the name says otherwise (e.g. [copy], [plus], [minus]).
 */
class Vector2(@JvmField var x: Float = 0f, @JvmField var y: Float = 0f) {

    fun set(x: Float, y: Float): Vector2 {
        this.x = x
        this.y = y
        return this
    }

    fun set(other: Vector2): Vector2 = set(other.x, other.y)

    fun setZero(): Vector2 = set(0f, 0f)

    fun copy(): Vector2 = Vector2(x, y)

    fun add(dx: Float, dy: Float): Vector2 {
        x += dx
        y += dy
        return this
    }

    fun add(v: Vector2): Vector2 = add(v.x, v.y)

    fun sub(dx: Float, dy: Float): Vector2 {
        x -= dx
        y -= dy
        return this
    }

    fun sub(v: Vector2): Vector2 = sub(v.x, v.y)

    fun scale(s: Float): Vector2 {
        x *= s
        y *= s
        return this
    }

    fun mul(sx: Float, sy: Float): Vector2 {
        x *= sx
        y *= sy
        return this
    }

    fun length(): Float = sqrt(x * x + y * y)

    fun lengthSquared(): Float = x * x + y * y

    fun normalize(): Vector2 {
        val len = length()
        if (len > 1e-6f) scale(1f / len) else setZero()
        return this
    }

    fun normalizedCopy(): Vector2 = copy().normalize()

    fun dot(v: Vector2): Float = x * v.x + y * v.y

    /** 2D cross product (z component of the 3D cross product). */
    fun cross(v: Vector2): Float = x * v.y - y * v.x

    fun distanceTo(v: Vector2): Float {
        val dx = x - v.x
        val dy = y - v.y
        return sqrt(dx * dx + dy * dy)
    }

    fun distanceSquaredTo(v: Vector2): Float {
        val dx = x - v.x
        val dy = y - v.y
        return dx * dx + dy * dy
    }

    fun lerp(target: Vector2, t: Float): Vector2 {
        x += (target.x - x) * t
        y += (target.y - y) * t
        return this
    }

    fun rotate(radians: Float): Vector2 {
        val c = cos(radians)
        val s = sin(radians)
        val nx = x * c - y * s
        val ny = x * s + y * c
        x = nx
        y = ny
        return this
    }

    fun angle(): Float = kotlin.math.atan2(y, x)

    fun isZero(): Boolean = abs(x) < 1e-6f && abs(y) < 1e-6f

    operator fun plus(v: Vector2): Vector2 = Vector2(x + v.x, y + v.y)

    operator fun minus(v: Vector2): Vector2 = Vector2(x - v.x, y - v.y)

    operator fun times(s: Float): Vector2 = Vector2(x * s, y * s)

    operator fun unaryMinus(): Vector2 = Vector2(-x, -y)

    override fun toString(): String = "Vector2($x, $y)"

    companion object {
        fun zero(): Vector2 = Vector2(0f, 0f)
        fun one(): Vector2 = Vector2(1f, 1f)
        fun up(): Vector2 = Vector2(0f, -1f)     // y grows downward on screen
        fun down(): Vector2 = Vector2(0f, 1f)
        fun left(): Vector2 = Vector2(-1f, 0f)
        fun right(): Vector2 = Vector2(1f, 0f)
    }
}
