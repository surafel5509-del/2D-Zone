package com.twodzone.engine.tools

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node2D

/**
 * A rolling frame-time graph (profiler tool). Records raw frame deltas and
 * plots them with a 60 fps target line — instantly shows hitches.
 */
open class PerfGraph(
    private val historySize: Int = 180,
    private var x: Float = 2f,
    private var y: Float = 200f,
    private val width: Float = 120f,
    private val height: Float = 56f
) : Node2D("PerfGraph") {

    private val history = FloatArray(historySize)
    private var head = 0
    private var filled = 0

    init {
        screenSpace = true
        zIndex = 9500
    }

    fun placeAt(x: Float, y: Float) {
        this.x = x
        this.y = y
    }

    override fun draw(r: Renderer) {
        val stats = game.stats

        // Record the latest frame delta.
        history[head] = stats.frameMs
        head = (head + 1) % historySize
        if (filled < historySize) filled++

        val maxMs = 50f
        val bottom = y + height

        r.drawSolidRect(x, y, width, height, Colors.withAlpha(Colors.BLACK, 0.5f))

        // Target lines: 16.7 ms (60 fps) and 33.3 ms (30 fps).
        val y60 = bottom - (16.7f / maxMs) * height
        val y30 = bottom - (33.3f / maxMs) * height
        r.drawLine(x, y60, x + width, y60, Colors.withAlpha(Colors.GREEN, 0.6f), 1f)
        r.drawLine(x, y30, x + width, y30, Colors.withAlpha(Colors.YELLOW, 0.5f), 1f)
        r.drawText("60", x + width - 10f, y60 - 1.5f, 6f, Colors.withAlpha(Colors.GREEN, 0.8f))

        // Plot.
        if (filled > 1) {
            val step = width / (historySize - 1)
            var px = x
            var prevY = 0f
            for (i in 0 until filled) {
                val idx = (head - filled + i + historySize * 2) % historySize
                val ms = history[idx].coerceIn(0f, maxMs)
                val py = bottom - (ms / maxMs) * height
                val color = when {
                    ms <= 17.5f -> Colors.GREEN
                    ms <= 34f -> Colors.YELLOW
                    else -> Colors.RED
                }
                if (i > 0) {
                    r.drawLine(px - step, prevY, px, py, color, 1f)
                }
                prevY = py
                px += step
            }
        }

        r.drawText(
            "%.1fms".format(stats.frameMs),
            x + 3f, y + 8f, 7f, Colors.WHITE
        )
    }
}
