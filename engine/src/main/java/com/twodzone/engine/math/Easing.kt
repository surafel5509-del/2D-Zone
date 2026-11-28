package com.twodzone.engine.math

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Easing curves for tweening. Input and output are both in the 0..1 range. */
object Easing {
    val linear: (Float) -> Float = { t -> t }

    val quadIn: (Float) -> Float = { t -> t * t }
    val quadOut: (Float) -> Float = { t -> t * (2f - t) }
    val quadInOut: (Float) -> Float = { t ->
        if (t < 0.5f) 2f * t * t else -1f + (4f - 2f * t) * t
    }

    val cubicIn: (Float) -> Float = { t -> t * t * t }
    val cubicOut: (Float) -> Float = { t ->
        val u = t - 1f
        u * u * u + 1f
    }
    val cubicInOut: (Float) -> Float = { t ->
        if (t < 0.5f) 4f * t * t * t else (t - 1f) * (2f * t - 2f) * (2f * t - 2f) + 1f
    }

    val sineInOut: (Float) -> Float = { t ->
        (-(cos(Math.PI.toFloat() * t) - 1f)) / 2f
    }

    val backOut: (Float) -> Float = { t ->
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val u = t - 1f
        1f + c3 * u * u * u + c1 * u * u
    }

    val elasticOut: (Float) -> Float = { t ->
        if (t <= 0f) 0f
        else if (t >= 1f) 1f
        else {
            val c4 = (2f * Math.PI.toFloat()) / 3f
            Math.pow(2.0, (-10f * t).toDouble()).toFloat() * sin((t * 10f - 0.75f) * c4) + 1f
        }
    }

    val bounceOut: (Float) -> Float = { t ->
        val n1 = 7.5625f
        val d1 = 2.75f
        when {
            t < 1f / d1 -> n1 * t * t
            t < 2f / d1 -> {
                val u = t - 1.5f / d1
                n1 * u * u + 0.75f
            }
            t < 2.5f / d1 -> {
                val u = t - 2.25f / d1
                n1 * u * u + 0.9375f
            }
            else -> {
                val u = t - 2.625f / d1
                n1 * u * u + 0.984375f
            }
        }
    }

    fun pow(exponent: Float): (Float) -> Float = { t -> t.pow(exponent) }

    /** Flips an easing curve so it decelerates instead of accelerating. */
    fun reverse(ease: (Float) -> Float): (Float) -> Float = { t -> 1f - ease(1f - t) }
}
