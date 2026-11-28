package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.EditorTypes
import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal0

/**
 * HIERARCHY dock: the scene tree as flat rows with per-type icons,
 * indent guides, expand/collapse arrows and per-node visibility eyes —
 * laid out like a professional mobile engine editor.
 */
class SceneTreePanel(val session: EditorSession) : PanelNode("Hierarchy") {

    var onAddNode: () -> Unit = {}
    var onRename: () -> Unit = {}

    /** Fires when the tree is mutated by panel actions. */
    val mutated = Signal0()

    private data class Row(val node: Node, val depth: Int, val expandable: Boolean)

    private val rows = ArrayList<Row>()
    private val expanded = HashSet<Node>()
    private var scrollY = 0f

    private val left = 0f
    private val width = 270f
    private val topRows = 92f
    private val bottomRows = 682f
    private val rowH = 28f

    // drag-scroll bookkeeping
    private var touchY = 0f
    private var scrollStart = 0f
    private var dragging = false

    init {
        expanded.add(session.sceneRoot)

        button("＋ ADD", 8f, 690f, 62f, 24f) { onAddNode() }
        button("DEL", 76f, 690f, 50f, 24f) { deleteSelected() }
        button("DUP", 130f, 690f, 50f, 24f) { duplicateSelected() }
        button("REN", 184f, 690f, 50f, 24f) { onRename() }
        button("+", 238f, 52f, 24f, 24f) { onAddNode() }
    }

    // ------------------------------------------------------------ row model

    fun refresh() {
        rows.clear()
        buildRows(session.sceneRoot, 0)
    }

    private fun buildRows(node: Node, depth: Int) {
        for (child in node.children) {
            val expandable = child.children.isNotEmpty()
            rows.add(Row(child, depth, expandable))
            if (expandable && expanded.contains(child)) {
                buildRows(child, depth + 1)
            }
        }
    }

    private fun iconColor(node: Node): Int = when (node) {
        is com.twodzone.engine.graphics.Camera2D -> Colors.rgb(255, 210, 90)
        is com.twodzone.engine.graphics.TileMap -> Colors.rgb(110, 200, 120)
        is com.twodzone.engine.graphics.Sprite2D,
        is com.twodzone.engine.graphics.AnimatedSprite2D -> Colors.rgb(110, 170, 255)
        is com.twodzone.engine.graphics.TextLabel -> Colors.rgb(235, 235, 235)
        is com.twodzone.engine.script.ScriptNode -> Colors.rgb(190, 140, 255)
        is com.twodzone.engine.physics.Area2D -> Colors.rgb(120, 200, 255)
        is com.twodzone.engine.physics.Body2D -> Colors.rgb(255, 130, 130)
        is com.twodzone.engine.ui.UIButton,
        is com.twodzone.engine.ui.UIPanel -> Colors.rgb(255, 170, 100)
        else -> Colors.rgb(150, 160, 180)
    }

    // ------------------------------------------------------------- touching

    override fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean {
        if (x < left || x > left + width || y < 46f || y > 720f) return false
        touchY = y
        scrollStart = scrollY
        dragging = false

        if (y >= topRows && y < bottomRows) {
            val index = ((y - topRows + scrollY) / rowH).toInt()
            val row = rows.getOrNull(index)
            if (row != null) {
                // eye zone toggles visibility
                if (x >= 232f) {
                    session.pushUndo()
                    row.node.visible = !row.node.visible
                    session.dirty = true
                    mutated.emit()
                    return true
                }
                // expander zone
                val indent = 30f + row.depth * 14f
                if (row.expandable && x >= indent - 16f && x < indent) {
                    if (expanded.contains(row.node)) expanded.remove(row.node)
                    else expanded.add(row.node)
                    refresh()
                    return true
                }
                session.select(row.node)
                return true
            }
        }
        return true
    }

    override fun onPanelMove(pointerId: Int, x: Float, y: Float) {
        val dy = y - touchY
        if (!dragging && kotlin.math.abs(dy) > 6f) dragging = true
        if (dragging) {
            val maxScroll = (rows.size * rowH - (bottomRows - topRows)).coerceAtLeast(0f)
            scrollY = (scrollStart - dy).coerceIn(0f, maxScroll)
        }
    }

    override fun onPanelUp(pointerId: Int) {
        dragging = false
    }

    // ----------------------------------------------------------------- ops

    private fun deleteSelected() {
        val n = session.selected ?: return
        if (n === session.sceneRoot) return
        session.pushUndo()
        n.removeFromParent()
        session.select(null)
        mutated.emit()
    }

    private fun duplicateSelected() {
        val n = session.selected ?: return
        session.pushUndo()
        val copy = SceneIO.load(SceneIO.save(n)) ?: return
        copy.name = n.name + "_copy"
        (n.parent ?: session.sceneRoot).addChild(copy)
        session.select(copy)
        mutated.emit()
    }

    // ---------------------------------------------------------------- draw

    override fun draw(r: Renderer) {
        r.drawSolidRect(left, 46f, width, 674f, Colors.rgb(42, 45, 58), alpha)

        // header
        r.drawText("HIERARCHY", 12f, 72f, 12f, Colors.rgb(196, 202, 218), alpha = alpha)
        r.drawLine(left, 84f, left + width, 84f, Colors.withAlpha(Colors.WHITE, 0.12f), 1f, alpha)

        drawButtons(r)

        // rows
        var y = topRows
        for (i in rows.indices) {
            val rowY = topRows + i * rowH - scrollY
            if (rowY + rowH < topRows || rowY > bottomRows) continue
            val row = rows[i]
            val selected = session.selected === row.node

            if (selected) {
                r.drawSolidRect(left + 2f, rowY + 1f, width - 4f, rowH - 2f, Colors.rgb(62, 102, 180), alpha)
            } else if (i % 2 == 0) {
                r.drawSolidRect(left + 2f, rowY + 1f, width - 4f, rowH - 2f, Colors.withAlpha(Colors.WHITE, 0.03f), alpha)
            }

            val indent = 30f + row.depth * 14f

            // expander
            if (row.expandable) {
                val arrow = if (expanded.contains(row.node)) "▾" else "▸"
                r.drawText(arrow, indent - 12f, rowY + 19f, 10f, Colors.rgb(180, 188, 205), alpha = alpha)
            }

            // icon
            val iconColor = iconColor(row.node)
            r.drawSolidRect(indent, rowY + 9f, 10f, 10f, iconColor, alpha)

            // name (dim when hidden)
            val nameColor = if (row.node.visible) Colors.rgb(228, 231, 240)
            else Colors.withAlpha(Colors.WHITE, 0.35f)
            val label = row.node.name
            r.drawText(label, indent + 16f, rowY + 19f, 11f, nameColor, alpha = alpha)

            // eye
            val eyeX = 246f
            if (row.node.visible) {
                r.drawRectOutline(eyeX, rowY + 8f, 14f, 11f, Colors.rgb(180, 200, 235), 1.2f, alpha)
                r.drawSolidRect(eyeX + 5f, rowY + 11f, 4f, 4f, Colors.rgb(180, 200, 235), alpha)
            } else {
                r.drawLine(eyeX, rowY + 8f, eyeX + 14f, rowY + 19f, Colors.withAlpha(Colors.WHITE, 0.3f), 1.2f, alpha)
            }

            y = rowY + rowH
        }

        if (rows.isEmpty()) {
            r.drawText("empty scene — press ＋ ADD", 130f, 160f, 10f, Colors.withAlpha(Colors.WHITE, 0.4f), Paint.Align.CENTER, alpha)
        }
    }
}
