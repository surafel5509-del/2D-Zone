package com.twodzone.engine.gameplay

import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Signal0

/**
 * A countdown timer node: fires [timeout] after [duration] seconds.
 *
 * ```
 * val timer = Timer(2f, repeat = true).also { addChild(it) }
 * timer.timeout.connect { spawnEnemy() }
 * ```
 */
class Timer(
    var duration: Float = 1f,
    var repeat: Boolean = false,
    autoStart: Boolean = true
) : Node("Timer") {

    /** Fired when the countdown reaches zero. */
    val timeout = Signal0()

    var running: Boolean = autoStart
        private set

    var elapsed: Float = 0f
        private set

    /** 0..1 progress through the current countdown. */
    val progress: Float
        get() = if (duration <= 0f) 1f else (elapsed / duration).coerceIn(0f, 1f)

    fun start() {
        running = true
    }

    fun stop() {
        running = false
    }

    fun reset() {
        elapsed = 0f
    }

    fun restart() {
        elapsed = 0f
        running = true
    }

    override fun process(delta: Float) {
        if (!running) return
        elapsed += delta
        if (elapsed >= duration) {
            if (repeat) {
                elapsed -= duration
            } else {
                elapsed = duration
                running = false
            }
            timeout.emit()
        }
    }
}
