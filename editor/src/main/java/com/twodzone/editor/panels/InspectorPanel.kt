package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.EditorTypes
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer

/**
 * The Inspector dock: property rows for the selected node. Numeric values
 * are drag-scrubbed, booleans toggle on tap, text opens the input dialog.
 */
class InspectorPanel(val session: EditorSession) : PanelNode("Inspector") {

    var onEditText: (EditorTypes.Prop.Text) -> Unit = {}

    private var props: List<EditorTypes.Prop> = emptyList()
    private var scrollRow = 0

    private var scrubProp: EditorTypes.Prop.Num? = null
    private var scrubX = 0f
    private var scrubbing = false
    private var draggingBar = false

    private val rowH = 21f
    private val top = 66f

    init {
        session.selectionChanged.connect { reload() }
        reload()
    }

    fun reload() {
        props = session.selected?.let { EditorTypes.propsFor(it) } ?: emptyList()
        scrollRow = 0
    }

    private val visibleRows: Int get() = ((710f - top) / rowH).toInt()

    private fun rowAt(y: Float): Int = scrollRow + ((y - top) / rowH).toInt()

    override fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean {
        if (x < 990f || x > 1280f || y < 40f || y > 720f) return false
        if (x >= 1272f) {
            draggingBar = true
            return true
        }
        val index = rowAt(y)
        if (index !in props.indices) return true
        when (val prop = props[index]) {
            is EditorTypes.Prop.Num -> {
                if (x >= 1104f) {
                    session.pushUndo()
                    scrubProp = prop
                    scrubX = x
                    scrubbing = true
                }
            }
            is EditorTypes.Prop.Bool -> {
                session.pushUndo()
                prop.set(!prop.get())
                session.dirty = true
            }
            is EditorTypes.Prop.Text -> onEditText(prop)
            is EditorTypes.Prop.Choice -> {
                session.pushUndo()
                val next = (prop.get() + 1) % prop.options.size
                prop.set(next)
                session.dirty = true
            }
        }
        return true
    }

    override fun onPanelMove(pointerId: Int, x: Float, y: Float) {
        if (draggingBar) {
            val frac = ((y - top) / (710f - top)).coerceIn(0f, 1f)
            scrollRow = (frac * props.size).toInt().coerceIn(0, (props.size - visibleRows).coerceAtLeast(0))
            return
        }
        val prop = scrubProp ?: return
        if (!scrubbing) return
        val dx = x - scrubX
        scrubX = x
        val mult = if (kotlin.math.abs(dx) > 24f) 4f else 1f
        prop.set(prop.get() + dx * 0.1f * prop.step * mult)
        session.dirty = true
    }

    override fun onPanelUp(pointerId: Int) {
        scrubProp = null
        scrubbing = false
        draggingBar = false
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(990f, 40f, 290f, 680f, Colors.rgb(42, 45, 58), alpha)
        val node = session.selected
        val header = if (node == null) "INSPECTOR" else "INSPECTOR — ${node::class.java.simpleName}"
        drawHeader(r, header, 998f, 58f)
        drawButtons(r)

        for (i in 0 until visibleRows) {
            val index = scrollRow + i
            if (index >= props.size) break
            val prop = props[index]
            val y = top + i * rowH

            if (i % 2 == 0) {
                r.drawSolidRect(994f, y, 276f, rowH, Colors.withAlpha(Colors.WHITE, 0.03f), alpha)
            }
            r.drawText(prop.label, 1000f, y + 14f, 9f, Colors.rgb(196, 200, 212), alpha = alpha)

            when (prop) {
                is EditorTypes.Prop.Num ->
                    r.drawText(format(prop.get()), 1266f, y + 14f, 9f, Colors.rgb(255, 214, 120), Paint.Align.RIGHT, alpha)
                is EditorTypes.Prop.Bool -> {
                    val on = prop.get()
                    val bx = 1246f
                    r.drawRectOutline(bx, y + 4f, 13f, 13f, Colors.rgb(150, 158, 178), 1f, alpha)
                    if (on) r.drawSolidRect(bx + 3f, y + 7f, 7f, 7f, Colors.rgb(120, 220, 140), alpha)
                }
                is EditorTypes.Prop.Text -> {
                    val value = prop.get()
                    val short = if (value.length > 22) value.substring(0, 22) + "…" else value
                    r.drawText(short, 1266f, y + 14f, 9f, Colors.rgb(150, 200, 255), Paint.Align.RIGHT, alpha)
                }
                is EditorTypes.Prop.Choice -> {
                    val label = prop.options.getOrElse(prop.get()) { "?" }
                    r.drawText(label, 1266f, y + 14f, 9f, Colors.rgb(150, 200, 255), Paint.Align.RIGHT, alpha)
                }
            }
        }

        if (props.size > visibleRows) {
            val barX = 1274f
            val thumbH = ((710f - top) * visibleRows / props.size).coerceAtLeast(12f)
            val maxScroll = (props.size - visibleRows).coerceAtLeast(1)
            val thumbY = top + (710f - top - thumbH) * scrollRow / maxScroll
            r.drawSolidRect(barX, top, 4f, 710f - top, Colors.withAlpha(Colors.BLACK, 0.4f), alpha)
            r.drawSolidRect(barX, thumbY, 4f, thumbH, Colors.withAlpha(Colors.WHITE, 0.5f), alpha)
        }

        if (props.isEmpty()) {
            r.drawText("select a node", 1135f, 120f, 10f, Colors.withAlpha(Colors.WHITE, 0.4f), Paint.Align.CENTER, alpha)
        }
    }

    private fun format(v: Float): String {
        val i = v.toInt()
        return if (kotlin.math.abs(v - i) < 0.005f) i.toString()
        else String.format("%.2f", v)
    }
}
