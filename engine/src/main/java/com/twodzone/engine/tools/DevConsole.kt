package com.twodzone.engine.tools

import android.graphics.Paint
import android.view.KeyEvent
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.Input
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D

/**
 * The on-screen developer console: output log, a text input line (hardware
 * keyboard) and tappable quick-command chips (touch). Toggle with the grave
 * key (`) or [toggle].
 *
 * Pair with [Console] (game.console) which holds commands and history.
 */
open class DevConsole(private val console: Console) : Node2D("DevConsole"), TouchListener,
    Input.KeyListener {

    companion object {
        const val HEIGHT = 150f
    }

    var backgroundColor: Int = Colors.withAlpha(Colors.rgb(18, 20, 28), 0.92f)
    var textColor: Int = Colors.rgb(180, 220, 180)
    var inputColor: Int = Colors.WHITE
    var chipColor: Int = Colors.withAlpha(Colors.rgb(60, 70, 96), 0.95f)
    var chipActiveColor: Int = Colors.withAlpha(Colors.CYAN, 0.8f)

    private val chips = ArrayList<Pair<String, String>>()  // (rect key, command)
    private val chipRects = ArrayList<FloatArray>()        // x, y, w, h
    private var shiftDown = false
    private var blink = 0f

    init {
        screenSpace = true
        zIndex = 9000
        visible = false
    }

    fun toggle() {
        visible = !visible
        if (visible) {
            console.log("console ready — 'help' for commands")
        }
    }

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
        game.input.addKeyListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
        scene?.game?.input?.removeKeyListener(this)
    }

    override fun process(delta: Float) {
        blink += delta
    }

    // --------------------------------------------------------- key listener

    override fun onKeyDown(keyCode: Int): Boolean {
        if (keyCode == KeyEvent.KEYCODE_GRAVE) {
            toggle()
            return true
        }
        if (!visible) return false

        when (keyCode) {
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                shiftDown = true
                return true
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                val line = console.inputBuffer
                console.inputBuffer = ""
                if (line.isNotBlank()) console.execute(line)
                return true
            }
            KeyEvent.KEYCODE_DEL -> {
                if (console.inputBuffer.isNotEmpty()) {
                    console.inputBuffer = console.inputBuffer.dropLast(1)
                }
                return true
            }
        }

        val ch = charForKey(keyCode, shiftDown)
        if (ch != null) {
            console.inputBuffer += ch
            return true
        }
        return true // console swallows keys while open
    }

    override fun onKeyUp(keyCode: Int): Boolean {
        if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            shiftDown = false
            return true
        }
        return visible
    }

    private fun charForKey(keyCode: Int, shift: Boolean): Char? {
        val base: Char = when {
            keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
                ('a' + (keyCode - KeyEvent.KEYCODE_A))
            keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                ('0' + (keyCode - KeyEvent.KEYCODE_0))
            keyCode == KeyEvent.KEYCODE_SPACE -> ' '
            keyCode == KeyEvent.KEYCODE_PERIOD -> '.'
            keyCode == KeyEvent.KEYCODE_MINUS -> '-'
            keyCode == KeyEvent.KEYCODE_COMMA -> ','
            keyCode == KeyEvent.KEYCODE_SLASH -> '/'
            keyCode == KeyEvent.KEYCODE_EQUALS -> '='
            else -> return null
        }
        return if (shift && base in 'a'..'z') base.uppercaseChar() else base
    }

    // ---------------------------------------------------------- touch chips

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible) return false
        for (i in chipRects.indices) {
            val r = chipRects[i]
            if (x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]) {
                console.execute(chips[i].second)
                return true
            }
        }
        // Tap inside the console panel: swallow (keep buttons underneath safe).
        return y <= HEIGHT
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {}

    override fun onTouchUp(pointerId: Int) {}

    // ------------------------------------------------------------- drawing

    override fun draw(r: Renderer) {
        val w = r.virtualWidth

        r.drawSolidRect(0f, 0f, w, HEIGHT, backgroundColor)
        r.drawSolidRect(0f, HEIGHT - 1f, w, 1f, Colors.withAlpha(Colors.CYAN, 0.5f))

        // Output lines (newest at the bottom, just above the input line).
        val lineHeight = 9f
        val visibleLines = ((HEIGHT - 46f) / lineHeight).toInt()
        val start = (console.output.size - visibleLines).coerceAtLeast(0)
        var y = 11f
        for (i in start until console.output.size) {
            r.drawText(console.output[i], 6f, y, 8f, textColor)
            y += lineHeight
        }

        // Input line.
        val inputY = HEIGHT - 34f
        r.drawSolidRect(4f, inputY - 9f, w - 8f, 14f, Colors.withAlpha(Colors.BLACK, 0.4f))
        val cursor = if ((blink * 2f).toInt() % 2 == 0) "_" else " "
        r.drawText("> ${console.inputBuffer}$cursor", 8f, inputY, 9f, inputColor)

        // Quick-command chips.
        chipRects.clear()
        chips.clear()
        var cx = 6f
        var cy = HEIGHT - 18f
        val chipH = 14f
        for (quick in console.quickCommands) {
            val chipW = r.measureText(quick, 7f) + 12f
            if (cx + chipW > w - 6f) {
                cx = 6f
                cy -= chipH + 3f
            }
            r.drawSolidRect(cx, cy - chipH + 3f, chipW, chipH, chipColor)
            r.drawText(quick, cx + 6f, cy, 7f, Colors.WHITE)
            chipRects.add(floatArrayOf(cx, cy - chipH + 3f, chipW, chipH))
            chips.add(quick to quick)
            cx += chipW + 4f
        }
    }
}
