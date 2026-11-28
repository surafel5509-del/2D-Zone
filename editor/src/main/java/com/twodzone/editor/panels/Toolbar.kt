package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.Tool
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer

/**
 * The top toolbar: file operations, tools, grid/snap toggles, zoom,
 * undo/redo and play controls.
 */
class Toolbar(val session: EditorSession) : PanelNode("Toolbar") {

    var onNew: () -> Unit = {}
    var onOpen: () -> Unit = {}
    var onSave: () -> Unit = {}
    var onSaveAs: () -> Unit = {}
    var onZoom: (Float) -> Unit = {}
    var onPlay: () -> Unit = {}
    var onStop: () -> Unit = {}
    var playing: () -> Boolean = { false }

    init {
        position.set(0f, 0f)

        button("NEW", 8f, 8f, 54f) { onNew() }
        button("OPEN", 66f, 8f, 54f) { onOpen() }
        button("SAVE", 124f, 8f, 54f) { onSave() }
        button("SAVE AS", 182f, 8f, 66f) { onSaveAs() }

        button("SELECT", 262f, 8f, 60f, toggled = { session.tool == Tool.SELECT }) {
            session.tool = Tool.SELECT
        }
        button("TILE", 326f, 8f, 52f, toggled = { session.tool == Tool.TILE }) {
            session.tool = Tool.TILE
        }
        button("ERASE", 382f, 8f, 54f, toggled = { session.tool == Tool.ERASE }) {
            session.tool = Tool.ERASE
        }
        button("PAN", 440f, 8f, 48f, toggled = { session.tool == Tool.PAN }) {
            session.tool = Tool.PAN
        }

        button("GRID", 502f, 8f, 50f, toggled = { session.gridVisible }) {
            session.gridVisible = !session.gridVisible
        }
        button("SNAP", 556f, 8f, 50f, toggled = { session.snap }) {
            session.snap = !session.snap
        }

        button("-", 620f, 8f, 26f) { onZoom(1f / 1.25f) }
        button("+", 650f, 8f, 26f) { onZoom(1.25f) }

        button("UNDO", 690f, 8f, 54f) { session.undo() }
        button("REDO", 748f, 8f, 54f) { session.redo() }

        button("PLAY", 820f, 8f, 58f, toggled = { playing() }) { onPlay() }
        button("STOP", 882f, 8f, 58f) { onStop() }
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(0f, 0f, 1280f, 40f, Colors.rgb(38, 40, 52), alpha)
        r.drawLine(0f, 40f, 1280f, 40f, Colors.withAlpha(Colors.WHITE, 0.15f), 1f, alpha)
        drawButtons(r)

        val title = buildString {
            append(session.currentFile)
            if (session.dirty) append(" *")
        }
        r.drawText(title, 1270f, 25f, 11f, Colors.rgb(210, 214, 226), Paint.Align.RIGHT, alpha)
    }
}
