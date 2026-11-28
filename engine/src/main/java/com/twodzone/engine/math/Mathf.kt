package com.twodzone.engine.math

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Static math helpers used throughout the engine. */
object Mathf {
    const val PI = Math.PI.toFloat()
    const val TAU = PI * 2f
    const val DEG_TO_RAD = PI / 180f
    const val RAD_TO_DEG = 180f / PI
    const val EPSILON = 1e-5f

    fun clamp(value: Float, minV: Float, maxV: Float): Float =
        if (value < minV) minV else if (value > maxV) maxV else value

    fun clamp(value: Int, minV: Int, maxV: Int): Int =
        if (value < minV) minV else if (value > maxV) maxV else value

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /** Frame-rate independent lerp factor for smoothing. */
    fun damp(a: Float, b: Float, smoothing: Float, dt: Float): Float {
        if (smoothing <= 0f) return b
        return lerp(a, b, 1f - Math.pow(smoothing.toDouble(), dt.toDouble()).toFloat())
    }

    fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        if (abs(target - current) <= maxDelta) return target
        return current + kotlin.math.sign(target - current) * maxDelta
    }

    fun sign(v: Float): Float = when {
        v > 0f -> 1f
        v < 0f -> -1f
        else -> 0f
    }

    fun approxEquals(a: Float, b: Float, epsilon: Float = EPSILON): Boolean = abs(a - b) <= epsilon

    fun wrap(value: Float, minV: Float, maxV: Float): Float {
        val range = maxV - minV
        if (range <= 0f) return minV
        var v = (value - minV) % range
        if (v < 0f) v += range
        return v + minV
    }

    fun floor(v: Float): Int = kotlin.math.floor(v.toDouble()).toInt()

    fun ceil(v: Float): Int = kotlin.math.ceil(v.toDouble()).toInt()

    fun random(minV: Float, maxV: Float): Float = minV + (maxV - minV) * kotlin.random.Random.nextFloat()

    fun randomInt(minV: Int, maxV: Int): Int = kotlin.random.Random.nextInt(minV, maxV + 1)

    fun randomSign(): Float = if (kotlin.random.Random.nextBoolean()) 1f else -1f

    /** Converts degrees to radians. */
    fun degToRad(degrees: Float): Float = degrees * DEG_TO_RAD

    fun radToDeg(radians: Float): Float = radians * RAD_TO_DEG
}
