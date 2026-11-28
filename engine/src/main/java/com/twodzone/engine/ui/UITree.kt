package com.twodzone.engine.ui

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal

/**
 * One row of a [UITree]: a label, optional children and an expand flag.
 * `data` can carry whatever the editor associates with the row.
 */
class TreeItem(var label: String, var data: Any? = null) {
    val children = ArrayList<TreeItem>()
    var parent: TreeItem? = null
        internal set
    var expanded: Boolean = true

    fun add(item: TreeItem): TreeItem {
        item.parent = this
        children.add(item)
        return item
    }

    fun remove(item: TreeItem) {
        if (children.remove(item)) item.parent = null
    }

    fun depth(): Int {
        var d = 0
        var p = parent
        while (p != null) {
            d++
            p = p.parent
        }
        return d
    }
}

/**
 * A hierarchical tree view (scene trees, node pickers). (x, y) is the
 * TOP-LEFT corner. Tap the arrow to expand/collapse, tap a row to select —
 * [onSelected] fires with the item.
 */
open class UITree(name: String = "Tree") : Node2D(name), TouchListener {

    var root: TreeItem? = null
    var selected: TreeItem? = null

    var width: Float = 200f
    var height: Float = 300f
    var rowHeight: Float = 15f
    var indent: Float = 12f
    var fontSize: Float = 9f

    var backgroundColor: Int = Colors.withAlpha(Colors.rgb(32, 34, 44), 0.96f)
    var textColor: Int = Colors.WHITE
    var selectedColor: Int = Colors.rgb(70, 110, 190)
    var lineColor: Int = Colors.withAlpha(Colors.WHITE, 0.18f)
    var borderColor: Int = Colors.withAlpha(Colors.WHITE, 0.25f)

    /** Fired when a row label is tapped. */
    val onSelected = Signal<TreeItem>()

    private val rows = ArrayList<TreeItem>()
    private var scrollRow = 0
    private var draggingBar = false

    init {
        screenSpace = true
        zIndex = 300
    }

    /** Rebuilds the flattened row list from the root. */
    fun refresh() {
        rows.clear()
        val r = root
        if (r != null) collectRows(r)
        if (scrollRow > (rows.size - 1).coerceAtLeast(0)) scrollRow = (rows.size - 1).coerceAtLeast(0)
    }

    private fun collectRows(item: TreeItem) {
        rows.add(item)
        if (item.expanded) {
            for (child in item.children) collectRows(child)
        }
    }

    private val visibleRows: Int get() = (height / rowHeight).toInt().coerceAtLeast(1)

    private fun clampScroll() {
        scrollRow = scrollRow.coerceIn(0, (rows.size - visibleRows).coerceAtLeast(0))
    }

    private fun onScrollBar(x: Float): Boolean = x >= position.x + width - 8f

    override fun onReady() {
        super.onReady()
        refresh()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!visible || !active) return false
        if (x < position.x || x > position.x + width || y < position.y || y > position.y + height) {
            return false
        }
        if (onScrollBar(x)) {
            draggingBar = true
            return true
        }
        val row = scrollRow + ((y - position.y) / rowHeight).toInt()
        if (row !in rows.indices) return true
        val item = rows[row]
        val arrowX = position.x + 3f + item.depth() * indent
        if (item.children.isNotEmpty() && x <= arrowX + 11f) {
            item.expanded = !item.expanded
            refresh()
        } else {
            selected = item
            onSelected.emit(item)
        }
        return true
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        if (!draggingBar) return
        val frac = ((y - position.y) / height).coerceIn(0f, 1f)
        scrollRow = (frac * rows.size).toInt()
        clampScroll()
    }

    override fun onTouchUp(pointerId: Int) {
        draggingBar = false
    }

    override fun draw(r: Renderer) {
        refresh() // rows may change via editor mutations
        clampScroll()
        val x = position.x
        val y = position.y
        r.drawSolidRect(x, y, width, height, backgroundColor, alpha)
        r.drawRectOutline(x, y, width, height, borderColor, 1f, alpha)

        val count = visibleRows
        for (i in 0 until count) {
            val row = scrollRow + i
            if (row >= rows.size) break
            val item = rows[row]
            val ry = y + i * rowHeight
            val depth = item.depth()

            if (item === selected) {
                r.drawSolidRect(x + 1f, ry, width - 9f, rowHeight, selectedColor, alpha)
            }

            val arrowX = x + 3f + depth * indent
            if (item.children.isNotEmpty()) {
                // expand triangle
                val cx = arrowX + 5f
                val cy = ry + rowHeight * 0.5f
                if (item.expanded) {
                    r.drawLine(cx - 3f, cy - 1f, cx + 3f, cy - 1f, textColor, 1f, alpha)
                    r.drawLine(cx - 3f, cy + 1.5f, cx + 3f, cy + 1.5f, textColor, 1f, alpha)
                } else {
                    r.drawLine(cx - 1f, cy - 3f, cx - 1f, cy + 3f, textColor, 1f, alpha)
                    r.drawLine(cx + 1.5f, cy - 3f, cx + 1.5f, cy + 3f, textColor, 1f, alpha)
                }
            }
            if (depth > 0) {
                val guideX = x + 3f + (depth - 0.5f) * indent
                r.drawLine(guideX, ry, guideX, ry + rowHeight, lineColor, 1f, alpha)
            }
            r.drawText(
                item.label, arrowX + 13f, ry + rowHeight * 0.74f,
                fontSize, textColor, alpha = alpha
            )
        }

        if (rows.size > count) {
            val barX = x + width - 6f
            val thumbH = (height * count / rows.size).coerceAtLeast(10f)
            val maxScroll = (rows.size - count).coerceAtLeast(1)
            val thumbY = y + (height - thumbH) * scrollRow / maxScroll
            r.drawSolidRect(barX, y + 1f, 4f, height - 2f, Colors.withAlpha(Colors.BLACK, 0.4f), alpha)
            r.drawSolidRect(barX, thumbY, 4f, thumbH, Colors.withAlpha(Colors.WHITE, 0.5f), alpha)
        }
    }
}
