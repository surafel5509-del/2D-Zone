package com.twodzone.editor

import android.graphics.Paint
import com.twodzone.editor.panels.PanelNode
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.ui.UIList
import com.twodzone.engine.ui.UITextEdit

/**
 * A modal overlay for list picks (Add Node, Open) and text input
 * (rename, save-as, property text). Hidden until [showList] or [showInput].
 */
class DialogOverlay : PanelNode("Dialog") {

    private var title = ""
    private var mode = Mode.HIDDEN
    private enum class Mode { HIDDEN, LIST, INPUT }

    private val list = UIList("DialogList")
    private val input = UITextEdit("DialogInput")
    private var onPick: (String) -> Unit = {}
    private var onSubmit: (String) -> Unit = {}
    private var items: List<String> = emptyList()

    init {
        zIndex = 9000
        list.position.set(470f, 190f)
        list.width = 340f
        list.height = 280f
        addChild(list)
        list.onSelected.connect { index ->
            // Double duty: picking a row confirms immediately.
            val value = items.getOrNull(index) ?: return@connect
            hide()
            onPick(value)
        }

        input.position.set(470f, 300f)
        input.width = 340f
        input.height = 30f
        input.singleLine = true
        addChild(input)

        button("OK", 470f, 420f, 100f, 26f) {
            if (mode == Mode.INPUT) {
                val value = input.text.trim()
                hide()
                onSubmit(value)
            }
        }
        button("CANCEL", 584f, 420f, 100f, 26f) { hide() }

        hide()
    }

    fun showList(newTitle: String, values: List<String>, pick: (String) -> Unit) {
        title = newTitle
        items = values
        onPick = pick
        mode = Mode.LIST
        list.setItems(values)
        list.selectedIndex = -1
        visible = true
        active = true
    }

    fun showInput(newTitle: String, initial: String, submit: (String) -> Unit) {
        title = newTitle
        onSubmit = submit
        mode = Mode.INPUT
        input.text = initial
        input.setFocused(true)
        visible = true
        active = true
    }

    fun hide() {
        mode = Mode.HIDDEN
        input.setFocused(false)
        visible = false
        active = false
    }

    val isShown: Boolean get() = mode != Mode.HIDDEN

    override fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean = isShown

    override fun draw(r: Renderer) {
        if (mode == Mode.HIDDEN) return
        r.drawSolidRect(0f, 0f, 1280f, 720f, Colors.withAlpha(Colors.BLACK, 0.45f), alpha)
        r.drawSolidRect(450f, 150f, 380f, 330f, Colors.rgb(46, 50, 66), alpha)
        r.drawRectOutline(450f, 150f, 380f, 330f, Colors.withAlpha(Colors.WHITE, 0.3f), 1f, alpha)
        r.drawText(title, 470f, 176f, 13f, Colors.WHITE, alpha = alpha)
        drawButtons(r)
    }
}
