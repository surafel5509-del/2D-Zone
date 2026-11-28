package com.twodzone.engine.tween

import com.twodzone.engine.math.Easing

/**
 * A single tween: interpolates 0..1 through [easing] over [duration] seconds,
 * calling [update] every engine tick.
 */
class TweenHandle internal constructor(
    duration: Float,
    private val easing: (Float) -> Float,
    private val update: (Float) -> Unit
) {
    private val duration = duration.coerceAtLeast(0.0001f)
    private var elapsed = 0f
    private var completeHandler: (() -> Unit)? = null

    var finished: Boolean = false
        private set
    var cancelled: Boolean = false
        private set

    val progress: Float
        get() = (elapsed / duration).coerceIn(0f, 1f)

    /** Called when the tween reaches its end (also fires if already finished). */
    fun onComplete(block: () -> Unit): TweenHandle {
        completeHandler = block
        if (finished) block()
        return this
    }

    fun cancel() {
        cancelled = true
    }

    internal fun step(dt: Float) {
        if (finished || cancelled) return
        elapsed += dt
        val t = (elapsed / duration).coerceIn(0f, 1f)
        update(easing(t))
        if (t >= 1f) {
            finished = true
            completeHandler?.invoke()
        }
    }
}

/** Runs and tracks tweens; owned by [com.twodzone.engine.core.Game]. */
class TweenManager {

    private val tweens = ArrayList<TweenHandle>()

    /** Starts a tween: `tween(0.5f, Easing.quadOut) { t -> sprite.alpha = t }`. */
    fun tween(
        duration: Float,
        easing: (Float) -> Float = Easing.linear,
        update: (Float) -> Unit
    ): TweenHandle {
        val handle = TweenHandle(duration, easing, update)
        tweens.add(handle)
        return handle
    }

    /** Runs [block] after [duration] seconds. */
    fun delay(duration: Float, block: () -> Unit): TweenHandle =
        tween(duration) { }.onComplete(block)

    fun update(delta: Float) {
        var i = 0
        while (i < tweens.size) {
            val t = tweens[i]
            t.step(delta)
            if (t.finished || t.cancelled) {
                tweens.removeAt(i)
            } else {
                i++
            }
        }
    }

    fun cancelAll() {
        for (t in tweens) t.cancel()
        tweens.clear()
    }

    val activeCount: Int get() = tweens.size
}
