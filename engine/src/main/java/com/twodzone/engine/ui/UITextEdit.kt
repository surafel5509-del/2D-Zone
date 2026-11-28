package com.twodzone.engine.ui

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.Input
import com.twodzone.engine.input.KeyChars
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal0
import android.view.KeyEvent

/**
 * A multi-line text editor (script editor, console output, name fields).
 * (x, y) is the TOP-LEFT corner.
 *
 * Tap to focus and place the cursor, type on a hardware/Bluetooth keyboard,
 * drag the right-edge strip to scroll. [readOnly] renders as a log view.
 * [onChanged] fires after every edit; [onSubmit] fires on Enter in
 * single-line mode.
 */
open class UITextEdit(name: String = "TextEdit") : Node2D(name), TouchListener, Input.KeyListener {

    val lines = ArrayList<String>()

    var cursorRow = 0
        private set
    var cursorCol = 0
        private set

    var width: Float = 300f
    var height: Float = 120f
    var fontSize: Float = 9f
    var readOnly: Boolean = false
    var singleLine: Boolean = false
    var focused: Boolean = false
        private set

    var backgroundColor: Int = Colors.withAlpha(Colors.rgb(24, 26, 34), 0.98f)
    var textColor: Int = Colors.rgb(220, 222, 228)
    var caretColor: Int = Colors.YELLOW
    var gutterColor: Int = Colors.withAlpha(Colors.WHITE, 0.35f)
    var borderColor: Int = Colors.withAlpha(Colors.WHITE, 0.25f)
    var borderColorFocused: Int = Colors.rgb(120, 170, 255)

    /** Fired after text changes. */
    val onChanged = Signal0()

    /** Fired when Enter is pressed in single-line mode. */
    val onSubmit = Signal0()

    /** Fired on focus change (true = focused). */
    val onFocusChanged = Signal0()

    private var scrollRow = 0
    private var scrollX = 0f
    private var draggingBar = false
    private var shiftDown = false

    init {
        screenSpace = true
        zIndex = 400
        lines.add("")
    }

    // ------------------------------------------------------------------ text

    var text: String
        get() = lines.joinToString("\n")
        set(value) {
            lines.clear()
            lines.addAll(value.split('\n'))
            if (lines.isEmpty()) lines.add("")
            cursorRow = 0
            cursorCol = 0
            scrollRow = 0
            scrollX = 0f
            clampCursor()
        }

    fun appendLine(line: String) {
        if (singleLine) {
            lines[0] = line
        } else {
            if (lines.size == 1 && lines[0].isEmpty()) lines[0] = line else lines.add(line)
            cursorRow = lines.size - 1
            cursorCol = lines[cursorRow].length
        }
        clampScroll()
    }

    fun clearText() {
        lines.clear()
        lines.add("")
        cursorRow = 0
        cursorCol = 0
        onChanged.emit()
    }

    private val lineCount: Int get() = lines.size

    private fun clampCursor() {
        cursorRow = cursorRow.coerceIn(0, lines.size - 1)
        cursorCol = cursorCol.coerceIn(0, lines[cursorRow].length)
    }

    // ----------------------------------------------------------------- focus

    fun setFocused(value: Boolean) {
        if (focused == value) return
        focused = value
        val input = scene?.game?.input ?: return
        if (value) input.addKeyListener(this) else input.removeKeyListener(this)
        onFocusChanged.emit()
    }

    // ------------------------------------------------------------- editing

    private fun changed() {
        clampCursor()
        onChanged.emit()
    }

    private fun insertChar(c: Char) {
        if (readOnly) return
        val line = lines[cursorRow]
        lines[cursorRow] = line.substring(0, cursorCol) + c + line.substring(cursorCol)
        cursorCol++
        changed()
    }

    private fun newline() {
        if (readOnly || singleLine) return
        val line = lines[cursorRow]
        val left = line.substring(0, cursorCol)
        val right = line.substring(cursorCol)
        lines[cursorRow] = left
        lines.add(cursorRow + 1, right)
        cursorRow++
        cursorCol = 0
        changed()
    }

    private fun backspace() {
        if (readOnly) return
        if (cursorCol > 0) {
            val line = lines[cursorRow]
            lines[cursorRow] = line.substring(0, cursorCol - 1) + line.substring(cursorCol)
            cursorCol--
            changed()
        } else if (cursorRow > 0 && !singleLine) {
            val prev = lines[cursorRow - 1]
            cursorCol = prev.length
            lines[cursorRow - 1] = prev + lines[cursorRow]
            lines.removeAt(cursorRow)
            cursorRow--
            changed()
        }
    }

    private fun deleteForward() {
        if (readOnly) return
        val line = lines[cursorRow]
        if (cursorCol < line.length) {
            lines[cursorRow] = line.substring(0, cursorCol) + line.substring(cursorCol + 1)
            changed()
        } else if (cursorRow < lines.size - 1 && !singleLine) {
            lines[cursorRow] = line + lines[cursorRow + 1]
            lines.removeAt(cursorRow + 1)
            changed()
        }
    }

    private fun moveCursor(dr: Int, dc: Int) {
        cursorRow += dr
        clampCursor()
        if (dc != 0) {
            cursorCol += dc
            clampCursor()
        }
    }

    // ---------------------------------------------------------- KeyListener

    override fun onKeyDown(keyCode: Int): Boolean {
        if (!focused) return false
        when (keyCode) {
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                shiftDown = true
                return true
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (singleLine) onSubmit.emit() else newline()
                return true
            }
            KeyEvent.KEYCODE_DEL -> {
                backspace()
                return true
            }
            KeyEvent.KEYCODE_FORWARD_DEL -> {
                deleteForward()
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (cursorCol == 0 && cursorRow > 0) {
                    cursorRow--
                    cursorCol = lines[cursorRow].length
                } else moveCursor(0, -1)
                return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (cursorCol >= lines[cursorRow].length && cursorRow < lines.size - 1) {
                    cursorRow++
                    cursorCol = 0
                } else moveCursor(0, 1)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                moveCursor(-1, 0)
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                moveCursor(1, 0)
                return true
            }
            KeyEvent.KEYCODE_MOVE_HOME, KeyEvent.KEYCODE_PAGE_UP -> {
                if (keyCode == KeyEvent.KEYCODE_PAGE_UP) moveCursor(-10, 0) else cursorCol = 0
                return true
            }
            KeyEvent.KEYCODE_MOVE_END, KeyEvent.KEYCODE_PAGE_DOWN -> {
                if (keyCode == KeyEvent.KEYCODE_PAGE_DOWN) moveCursor(10, 0)
                else cursorCol = lines[cursorRow].length
                return true
            }
            KeyEvent.KEYCODE_TAB -> {
                insertChar(' ')
                insertChar(' ')
                return true
            }
        }
        val c = KeyChars.charForKey(keyCode, shiftDown) ?: return false
        insertChar(c)
        return true
    }

    override fun onKeyUp(keyCode: Int): Boolean {
        if (!focused) return false
        if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            shiftDown = false
            return true
        }
        return false
    }

    // -------------------------------------------------------- TouchListener

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible || !active) return false
        if (x < position.x || x > position.x + width || y < position.y || y > position.y + height) {
            return false
        }
        if (x >= position.x + width - 8f) {
            draggingBar = true
            setFocused(true)
            return true
        }
        setFocused(true)
        // Place the cursor where tapped.
        val row = scrollRow + ((y - position.y) / lineHeight()).toInt()
        if (row in lines.indices) {
            cursorRow = row
            val line = lines[row]
            cursorCol = line.length
            // walk back to the closest character boundary
            for (i in line.indices) {
                val w = scene?.game?.renderer?.measureText(line.substring(0, i + 1), fontSize) ?: 0f
                if (position.x + 4f + w - scrollX > x) {
                    cursorCol = i
                    break
                }
            }
        }
        clampCursor()
        return true
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        if (!draggingBar) return
        val rows = visibleRows
        val frac = ((y - position.y) / height).coerceIn(0f, 1f)
        scrollRow = (frac * lineCount).toInt().coerceIn(0, (lineCount - rows).coerceAtLeast(0))
    }

    override fun onTouchUp(pointerId: Int) {
        draggingBar = false
    }

    // ------------------------------------------------------------- drawing

    private fun lineHeight(): Float = fontSize + 4f

    private val visibleRows: Int get() = (height / lineHeight()).toInt().coerceAtLeast(1)

    private fun clampScroll() {
        val rows = visibleRows
        scrollRow = scrollRow.coerceIn(0, (lineCount - rows).coerceAtLeast(0))
    }

    override fun draw(r: Renderer) {
        clampCursor()
        clampScroll()
        val x = position.x
        val y = position.y
        val lh = lineHeight()
        r.drawSolidRect(x, y, width, height, backgroundColor, alpha)
        r.drawRectOutline(
            x, y, width, height,
            if (focused) borderColorFocused else borderColor, 1f, alpha
        )

        val rows = visibleRows
        val r0 = scrollRow
        for (i in 0 until rows) {
            val lineIndex = r0 + i
            if (lineIndex >= lines.size) break
            val ly = y + i * lh
            r.drawText(lines[lineIndex], x + 4f - scrollX, ly + fontSize, fontSize, textColor, alpha = alpha)

            if (focused && lineIndex == cursorRow && !readOnly) {
                val before = lines[lineIndex].substring(0, cursorCol.coerceAtMost(lines[lineIndex].length))
                val cx = x + 4f + (scene?.game?.renderer?.measureText(before, fontSize) ?: 0f) - scrollX
                if (cx >= x && cx <= x + width) {
                    r.drawLine(cx, ly + 1f, cx, ly + lh - 2f, caretColor, 1f, alpha)
                }
            }
        }

        if (lines.size > rows) {
            val barX = x + width - 6f
            val thumbH = (height * rows / lines.size).coerceAtLeast(10f)
            val maxScroll = (lines.size - rows).coerceAtLeast(1)
            val thumbY = y + (height - thumbH) * scrollRow / maxScroll
            r.drawSolidRect(barX, y + 1f, 4f, height - 2f, Colors.withAlpha(Colors.BLACK, 0.4f), alpha)
            r.drawSolidRect(barX, thumbY, 4f, thumbH, Colors.withAlpha(Colors.WHITE, 0.5f), alpha)
        }
    }
}
