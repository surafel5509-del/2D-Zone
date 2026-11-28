package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.Tool
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer

/**
 * The top bar: project/scene title, main menu, transform tools
 * (move / rotate / scale / pan), tile tools, grid/snap, play / pause / stop
 * and undo / redo — laid out like a professional mobile engine editor.
 */
class Toolbar(val session: EditorSession) : PanelNode("Toolbar") {

    var onMenu: () -> Unit = {}
    var onZoom: (Float) -> Unit = {}
    var onPlay: () -> Unit = {}
    var onPause: () -> Unit = {}
    var onStop: () -> Unit = {}
    var playing: () -> Boolean = { false }
    var paused: () -> Boolean = { false }

    init {
        position.set(0f, 0f)

        button("≡ MENU", 286f, 10f, 68f, 26f) { onMenu() }

        button("MOVE", 362f, 10f, 58f, 26f, toggled = { session.tool == Tool.MOVE }) {
            session.tool = Tool.MOVE
        }
        button("ROTATE", 424f, 10f, 66f, 26f, toggled = { session.tool == Tool.ROTATE }) {
            session.tool = Tool.ROTATE
        }
        button("SCALE", 494f, 10f, 62f, 26f, toggled = { session.tool == Tool.SCALE }) {
            session.tool = Tool.SCALE
        }
        button("PAN", 560f, 10f, 50f, 26f, toggled = { session.tool == Tool.PAN }) {
            session.tool = Tool.PAN
        }

        button("TILE", 618f, 10f, 50f, 26f, toggled = { session.tool == Tool.TILE }) {
            session.tool = Tool.TILE
        }
        button("ERASE", 672f, 10f, 58f, 26f, toggled = { session.tool == Tool.ERASE }) {
            session.tool = Tool.ERASE
        }
        button("GRID", 738f, 10f, 52f, 26f, toggled = { session.gridVisible }) {
            session.gridVisible = !session.gridVisible
        }
        button("SNAP", 794f, 10f, 52f, 26f, toggled = { session.snap }) {
            session.snap = !session.snap
        }

        button("▶", 858f, 10f, 40f, 26f, toggled = { playing() }) { onPlay() }
        button("❚❚", 902f, 10f, 40f, 26f, toggled = { paused() }) { onPause() }
        button("■", 946f, 10f, 40f, 26f) { onStop() }

        button("↶", 998f, 10f, 40f, 26f) { session.undo() }
        button("↷", 1042f, 10f, 40f, 26f) { session.redo() }
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(0f, 0f, 1280f, 46f, Colors.rgb(38, 40, 52), alpha)
        r.drawLine(0f, 46f, 1280f, 46f, Colors.withAlpha(Colors.WHITE, 0.15f), 1f, alpha)
        drawButtons(r)

        val sceneName = session.currentFile.removeSuffix(".json")
        val title = "z2project / $sceneName" + if (session.dirty) " *" else ""
        r.drawText(title, 16f, 29f, 13f, Colors.rgb(225, 228, 238), Paint.Align.LEFT, alpha)
    }
}
