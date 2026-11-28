package com.twodzone.engine.math

/**
 * A sampled curve (Unity-style AnimationCurve): keyframes with tangents,
 * interpolated with cubic hermite splines. Useful for camera motion, damage
 * falloff, spawn ramps, ...
 */
class Curve {

    class Key(
        val time: Float,
        val value: Float,
        val inTangent: Float = 0f,
        val outTangent: Float = 0f
    )

    private val keys = ArrayList<Key>()

    val duration: Float
        get() = if (keys.isEmpty()) 0f else keys[keys.size - 1].time

    fun addKey(time: Float, value: Float, tangent: Float = 0f): Curve {
        keys.add(Key(time, value, tangent, tangent))
        keys.sortBy { it.time }
        return this
    }

    fun sample(t: Float): Float {
        if (keys.isEmpty()) return 0f
        if (keys.size == 1) return keys[0].value
        if (t <= keys[0].time) return keys[0].value
        if (t >= keys[keys.size - 1].time) return keys[keys.size - 1].value

        for (i in 0 until keys.size - 1) {
            val a = keys[i]
            val b = keys[i + 1]
            if (t >= a.time && t <= b.time) {
                val span = (b.time - a.time).coerceAtLeast(1e-6f)
                val u = (t - a.time) / span
                return hermite(a.value, a.outTangent * span, b.value, b.inTangent * span, u)
            }
        }
        return keys[keys.size - 1].value
    }

    private fun hermite(p0: Float, m0: Float, p1: Float, m1: Float, u: Float): Float {
        val u2 = u * u
        val u3 = u2 * u
        return (2f * u3 - 3f * u2 + 1f) * p0 +
            (u3 - 2f * u2 + u) * m0 +
            (-2f * u3 + 3f * u2) * p1 +
            (u3 - u2) * m1
    }

    companion object {
        /** Evaluates a cubic bezier curve (0,0)->(x3,y3) with control points. */
        fun bezier(
            x1: Float, y1: Float,
            x2: Float, y2: Float,
            x3: Float, y3: Float,
            t: Float
        ): FloatArray {
            val u = t.coerceIn(0f, 1f)
            val v = 1f - u
            val x = 3f * v * v * u * x1 + 3f * v * u * u * x2 + u * u * u * x3
            val y = 3f * v * v * u * y1 + 3f * v * u * u * y2 + u * u * u * y3
            return floatArrayOf(x, y)
        }

        /** A smooth ease-in-out curve over 0..1. */
        fun smoothStep(): Curve = Curve()
            .addKey(0f, 0f)
            .addKey(0.5f, 0.5f)
            .addKey(1f, 1f)
    }
}
