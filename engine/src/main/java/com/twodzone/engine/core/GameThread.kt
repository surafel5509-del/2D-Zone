package com.twodzone.engine.core

import android.view.SurfaceHolder

/**
 * The engine's game loop thread: fixed-timestep simulation with an
 * accumulator, plus a frame limiter and fps metering.
 */
internal class GameThread(
    private val holder: SurfaceHolder,
    private val game: Game
) : Thread("2DZone-GameLoop") {

    @Volatile
    private var running = false

    @Volatile
    var paused = false

    private var targetFps: Int = 60

    fun startLoop() {
        targetFps = game.config.targetFps
        running = true
        start()
    }

    fun stopLoop() {
        running = false
        try {
            join(1500)
        } catch (_: InterruptedException) {
        }
    }

    override fun run() {
        var lastTime = System.nanoTime()
        var accumulator = 0f
        val fixedDt = 1f / game.config.fixedStepHz
        var fpsTimer = 0f
        var fpsFrames = 0

        while (running) {
            if (paused) {
                sleep(30)
                lastTime = System.nanoTime()
                continue
            }

            val frameStart = System.nanoTime()
            var frameDt = (frameStart - lastTime) / 1_000_000_000f
            lastTime = frameStart
            if (frameDt > 0.25f) frameDt = 0.25f   // avoid spiral of death
            game.stats.frameMs = frameDt * 1000f

            // --- fixed-timestep updates
            val updateStart = System.nanoTime()
            accumulator += frameDt
            var steps = 0
            while (accumulator >= fixedDt && steps < 8) {
                game.tickUpdate(fixedDt)
                accumulator -= fixedDt
                steps++
            }
            if (steps == 8) accumulator = 0f
            val updateMs = (System.nanoTime() - updateStart) / 1_000_000f
            game.stats.updateMs = game.stats.updateMs * 0.9f + updateMs * 0.1f

            // --- render (Canvas or OpenGL backend)
            val renderStart = System.nanoTime()
            try {
                game.tickRenderFrame()
            } catch (_: Exception) {
            }
            val renderMs = (System.nanoTime() - renderStart) / 1_000_000f
            game.stats.renderMs = game.stats.renderMs * 0.9f + renderMs * 0.1f

            // --- fps meter
            fpsTimer += frameDt
            fpsFrames++
            if (fpsTimer >= 0.5f) {
                game.stats.fps = fpsFrames / fpsTimer
                fpsTimer = 0f
                fpsFrames = 0
            }

            // --- frame limiter
            if (targetFps > 0) {
                val elapsed = (System.nanoTime() - frameStart) / 1_000_000_000f
                val target = 1f / targetFps
                if (elapsed < target) {
                    sleep(((target - elapsed) * 1000f).toLong().coerceAtLeast(1))
                }
            }
        }
    }
}
