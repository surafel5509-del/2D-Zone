package com.twodzone.editor.panels

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.EditorTypes
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer

/**
 * INSPECTOR dock: a node header block (enabled checkbox + name field,
 * tag + order fields, parent) above collapsible property sections.
 * Numeric values are drag-scrubbed, text fields open the input dialog.
 */
class InspectorPanel(val session: EditorSession) : PanelNode("Inspector") {

    var onEditText: (String, String, (String) -> Unit) -> Unit = { _, _, _ -> }

    private var sections: List<EditorTypes.Section> = emptyList()
    private val collapsed = HashSet<String>()
    private var scrollRow = 0

    private var scrubGet: (() -> Float)? = null
    private var scrubSet: ((Float) -> Unit)? = null
    private var scrubStep = 1f
    private var scrubX = 0f
    private var draggingBar = false

    private val rowH = 22f
    private val listTop = 186f
    private val listBottom = 712f

    init {
        session.selectionChanged.connect { reload() }
        reload()
    }

    fun reload() {
        sections = session.selected?.let { EditorTypes.sectionsFor(it) } ?: emptyList()
        scrollRow = 0
    }

    /** Flattened visible rows: null = section header, else a property. */
    private fun flatRows(): List<Any?> {
        val out = ArrayList<Any?>()
        for (section in sections) {
            out.add(section)
            if (!collapsed.contains(section.title)) {
                out.addAll(section.props)
            }
        }
        return out
    }

    private val visibleRows: Int get() = ((listBottom - listTop) / rowH).toInt()

    // ------------------------------------------------------------- touching

    override fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean {
        if (x < 970f || x > 1280f || y < 46f || y > 720f) return false

        val node = session.selected

        // ---- node header block -------------------------------------
        if (node != null && y >= 62f && y < 172f) {
            when {
                x in 982f..1012f && y in 66f..94f -> { // enabled checkbox
                    session.pushUndo()
                    node.active = !node.active
                    session.dirty = true
                }
                x in 1020f..1270f && y in 66f..94f -> { // name field
                    onEditText("name", node.name) { value ->
                        if (value.isNotBlank()) {
                            session.pushUndo()
                            node.name = value.trim()
                            session.dirty = true
                            session.treeChanged.emit()
                        }
                    }
                }
                x in 1042f..1156f && y in 100f..128f -> { // tag field
                    onEditText("tag", node.tag) { value ->
                        session.pushUndo()
                        node.tag = value
                        session.dirty = true
                    }
                }
                x in 1186f..1270f && y in 100f..128f -> { // order field (drag-scrub)
                    if (node is com.twodzone.engine.scene.Node2D) {
                        session.pushUndo()
                        scrubGet = { node.zIndex.toFloat() }
                        scrubSet = { node.zIndex = it.toInt() }
                        scrubStep = 1f
                        scrubX = x
                    }
                }
                x in 1042f..1270f && y in 136f..164f -> { // parent field (read-only)
                    // no-op
                }
            }
            return true
        }

        // scrollbar
        if (x >= 1272f && y >= listTop) {
            draggingBar = true
            return true
        }

        // ---- rows ---------------------------------------------------
        if (y < listTop) return true
        val rows = flatRows()
        val index = scrollRow + ((y - listTop) / rowH).toInt()
        val entry = rows.getOrNull(index) ?: return true

        when (entry) {
            is EditorTypes.Section -> {
                if (collapsed.contains(entry.title)) collapsed.remove(entry.title)
                else collapsed.add(entry.title)
            }
            is EditorTypes.Prop.Num -> {
                if (x >= 1096f) {
                    scrubGet = entry.get
                    scrubSet = entry.set
                    scrubStep = entry.step
                    scrubX = x
                }
            }
            is EditorTypes.Prop.Bool -> {
                session.pushUndo()
                entry.set(!entry.get())
                session.dirty = true
            }
            is EditorTypes.Prop.Text -> {
                onEditText(entry.label, entry.get()) { value ->
                    session.pushUndo()
                    entry.set(value)
                    session.dirty = true
                }
            }
            is EditorTypes.Prop.Choice -> {
                session.pushUndo()
                entry.set((entry.get() + 1) % entry.options.size)
                session.dirty = true
            }
            is EditorTypes.Prop.Info -> Unit
        }
        return true
    }

    override fun onPanelMove(pointerId: Int, x: Float, y: Float) {
        if (draggingBar) {
            val rows = flatRows()
            val frac = ((y - listTop) / (listBottom - listTop)).coerceIn(0f, 1f)
            val maxScroll = (rows.size - visibleRows).coerceAtLeast(0)
            scrollRow = (frac * rows.size).toInt().coerceIn(0, maxScroll)
            return
        }
        val set = scrubSet ?: return
        val get = scrubGet ?: return
        val dx = x - scrubX
        scrubX = x
        val mult = if (kotlin.math.abs(dx) > 24f) 4f else 1f
        set(get() + dx * 0.1f * scrubStep * mult)
        session.dirty = true
    }

    override fun onPanelUp(pointerId: Int) {
        scrubGet = null
        scrubSet = null
        draggingBar = false
    }

    // ---------------------------------------------------------------- draw

    override fun draw(r: Renderer) {
        r.drawSolidRect(970f, 46f, 310f, 674f, Colors.rgb(42, 45, 58), alpha)
        r.drawText("INSPECTOR", 982f, 60f, 11f, Colors.rgb(196, 202, 218), alpha = alpha)

        val node = session.selected
        if (node == null) {
            r.drawText("select a node", 1125f, 140f, 11f, Colors.withAlpha(Colors.WHITE, 0.4f), Paint.Align.CENTER, alpha)
            drawButtons(r)
            return
        }

        // ---- header block ---------------------------------------------
        // enabled checkbox + name field
        val cbX = 982f
        r.drawRectOutline(cbX, 70f, 24f, 24f, Colors.rgb(150, 158, 178), 1.5f, alpha)
        if (node.active) {
            r.drawSolidRect(cbX + 3f, 73f, 18f, 18f, Colors.rgb(80, 130, 235), alpha)
        }
        fieldBox(r, 1020f, 66f, 250f, 28f, node.name)

        // tag + order
        r.drawText("Tag", 982f, 118f, 10f, Colors.rgb(196, 202, 218), alpha = alpha)
        fieldBox(r, 1042f, 100f, 114f, 28f, node.tag)
        r.drawText("Order", 1162f, 118f, 10f, Colors.rgb(196, 202, 218), alpha = alpha)
        val order = if (node is com.twodzone.engine.scene.Node2D) node.zIndex.toString() else "0"
        fieldBox(r, 1186f, 100f, 84f, 28f, order)

        // parent
        r.drawText("Parent", 982f, 154f, 10f, Colors.rgb(196, 202, 218), alpha = alpha)
        fieldBox(r, 1042f, 136f, 228f, 28f, node.parent?.name ?: "(none)")

        r.drawLine(978f, 176f, 1272f, 176f, Colors.withAlpha(Colors.WHITE, 0.12f), 1f, alpha)

        // ---- sections -------------------------------------------------
        val rows = flatRows()
        for (i in 0 until visibleRows) {
            val index = scrollRow + i
            if (index >= rows.size) break
            val entry = rows[index]
            val y = listTop + i * rowH

            when (entry) {
                is EditorTypes.Section -> {
                    r.drawSolidRect(976f, y + 1f, 296f, rowH - 2f, Colors.rgb(52, 56, 74), alpha)
                    val arrow = if (collapsed.contains(entry.title)) "▸" else "▾"
                    r.drawText("$arrow  ${entry.title}", 988f, y + 15f, 10f, Colors.rgb(232, 235, 244), alpha = alpha)
                }
                is EditorTypes.Prop -> {
                    if (i % 2 == 0) {
                        r.drawSolidRect(976f, y, 296f, rowH, Colors.withAlpha(Colors.WHITE, 0.03f), alpha)
                    }
                    r.drawText(entry.label, 996f, y + 15f, 9.5f, Colors.rgb(196, 200, 212), alpha = alpha)
                    drawValue(r, entry, y)
                }
                else -> Unit
            }
        }

        // scrollbar
        if (rows.size > visibleRows) {
            val maxScroll = (rows.size - visibleRows).coerceAtLeast(1)
            val thumbH = ((listBottom - listTop) * visibleRows / rows.size).coerceAtLeast(12f)
            val thumbY = listTop + (listBottom - listTop - thumbH) * scrollRow / maxScroll
            r.drawSolidRect(1274f, listTop, 4f, listBottom - listTop, Colors.withAlpha(Colors.BLACK, 0.4f), alpha)
            r.drawSolidRect(1274f, thumbY, 4f, thumbH, Colors.withAlpha(Colors.WHITE, 0.5f), alpha)
        }

        drawButtons(r)
    }

    private fun fieldBox(r: Renderer, x: Float, y: Float, w: Float, h: Float, text: String) {
        r.drawSolidRect(x, y, w, h, Colors.rgb(32, 34, 46), alpha)
        r.drawRectOutline(x, y, w, h, Colors.withAlpha(Colors.WHITE, 0.18f), 1f, alpha)
        val short = if (text.length > (w / 6.2f).toInt()) text.substring(0, (w / 6.2f).toInt()) + "…" else text
        r.drawText(short, x + 8f, y + h * 0.68f, 10f, Colors.rgb(228, 231, 240), alpha = alpha)
    }

    private fun drawValue(r: Renderer, prop: EditorTypes.Prop, y: Float) {
        when (prop) {
            is EditorTypes.Prop.Num ->
                r.drawText(format(prop.get()), 1266f, y + 15f, 9.5f, Colors.rgb(255, 214, 120), Paint.Align.RIGHT, alpha)
            is EditorTypes.Prop.Bool -> {
                val on = prop.get()
                r.drawRectOutline(1244f, y + 5f, 13f, 13f, Colors.rgb(150, 158, 178), 1f, alpha)
                if (on) r.drawSolidRect(1247f, y + 8f, 7f, 7f, Colors.rgb(120, 220, 140), alpha)
            }
            is EditorTypes.Prop.Text -> {
                val value = prop.get()
                val short = if (value.length > 24) value.substring(0, 24) + "…" else value
                r.drawText(short, 1266f, y + 15f, 9.5f, Colors.rgb(150, 200, 255), Paint.Align.RIGHT, alpha)
            }
            is EditorTypes.Prop.Choice -> {
                val label = prop.options.getOrElse(prop.get()) { "?" }
                r.drawText(label, 1266f, y + 15f, 9.5f, Colors.rgb(150, 200, 255), Paint.Align.RIGHT, alpha)
            }
            is EditorTypes.Prop.Info ->
                r.drawText(prop.value(), 1266f, y + 15f, 9.5f, Colors.rgb(180, 186, 200), Paint.Align.RIGHT, alpha)
        }
    }

    private fun format(v: Float): String {
        val i = v.toInt()
        return if (kotlin.math.abs(v - i) < 0.005f) i.toString()
        else String.format("%.2f", v)
    }
}
