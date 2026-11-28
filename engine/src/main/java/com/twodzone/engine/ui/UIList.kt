package com.twodzone.engine.ui

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal

/**
 * A scrollable, selectable list (file browsers, node pickers, palettes).
 * (x, y) is the TOP-LEFT corner. Tap an item to select it — [onSelected]
 * fires with the item index. Drag the right-edge scrollbar to scroll.
 */
open class UIList(name: String = "List") : Node2D(name), TouchListener {

    val items = ArrayList<String>()

    /** Selected item index, or -1. */
    var selectedIndex: Int = -1

    var width: Float = 160f
    var height: Float = 120f
    var itemHeight: Float = 15f
    var fontSize: Float = 9f

    var backgroundColor: Int = Colors.withAlpha(Colors.rgb(32, 34, 44), 0.96f)
    var itemColor: Int = Colors.WHITE
    var selectedColor: Int = Colors.rgb(70, 110, 190)
    var hoverColor: Int = Colors.withAlpha(Colors.WHITE, 0.08f)
    var borderColor: Int = Colors.withAlpha(Colors.WHITE, 0.25f)

    /** Fired when an item is tapped (with its index). */
    val onSelected = Signal<Int>()

    private var scrollRow = 0
    private var draggingBar = false
    private val pointer = IntArray(2)

    init {
        screenSpace = true
        zIndex = 300
    }

    fun setItems(list: List<String>) {
        items.clear()
        items.addAll(list)
        if (selectedIndex >= items.size) selectedIndex = items.size - 1
        clampScroll()
    }

    private val visibleRows: Int get() = (height / itemHeight).toInt().coerceAtLeast(1)

    private fun clampScroll() {
        val max = (items.size - visibleRows).coerceAtLeast(0)
        scrollRow = scrollRow.coerceIn(0, max)
    }

    private fun itemAt(y: Float): Int {
        val row = scrollRow + ((y - position.y) / itemHeight).toInt()
        return if (row in items.indices) row else -1
    }

    private fun onScrollBar(x: Float): Boolean = x >= position.x + width - 8f

    override fun onReady() {
        super.onReady()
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
        pointer[0] = x.toInt()
        pointer[1] = y.toInt()
        if (onScrollBar(x)) {
            draggingBar = true
            return true
        }
        val index = itemAt(y)
        if (index >= 0) {
            selectedIndex = index
            onSelected.emit(index)
        }
        return true
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        if (!draggingBar) return
        val frac = ((y - position.y) / height).coerceIn(0f, 1f)
        scrollRow = (frac * items.size).toInt()
        clampScroll()
    }

    override fun onTouchUp(pointerId: Int) {
        draggingBar = false
    }

    override fun draw(r: Renderer) {
        val x = position.x
        val y = position.y
        r.drawSolidRect(x, y, width, height, backgroundColor, alpha)
        r.drawRectOutline(x, y, width, height, borderColor, 1f, alpha)

        val rows = visibleRows
        for (i in 0 until rows) {
            val index = scrollRow + i
            if (index >= items.size) break
            val ry = y + i * itemHeight
            if (index == selectedIndex) {
                r.drawSolidRect(x + 1f, ry, width - 9f, itemHeight, selectedColor, alpha)
            }
            r.drawText(
                items[index], x + 5f, ry + itemHeight * 0.72f,
                fontSize, itemColor, alpha = alpha
            )
        }

        // scrollbar
        if (items.size > rows) {
            val barX = x + width - 6f
            val thumbH = (height * rows / items.size).coerceAtLeast(10f)
            val maxScroll = (items.size - rows).coerceAtLeast(1)
            val thumbY = y + (height - thumbH) * scrollRow / maxScroll
            r.drawSolidRect(barX, y + 1f, 4f, height - 2f, Colors.withAlpha(Colors.BLACK, 0.4f), alpha)
            r.drawSolidRect(barX, thumbY, 4f, thumbH, Colors.withAlpha(Colors.WHITE, 0.5f), alpha)
        }
    }
}
