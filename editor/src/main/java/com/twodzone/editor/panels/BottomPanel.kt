package com.twodzone.editor.panels

import com.twodzone.editor.EditorSession
import com.twodzone.engine.core.SerializableNode
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.script.ScriptNode
import com.twodzone.engine.ui.UITextEdit

/**
 * The bottom dock: an OUTPUT log tab and a SCRIPT tab that edits the selected
 * ScriptNode's code (or a TextLabel's text).
 */
class BottomPanel(val session: EditorSession) : PanelNode("Bottom") {

    private enum class Tab { OUTPUT, SCRIPT }

    private var tab = Tab.OUTPUT
    private val edit = UITextEdit("Editor")
    private val output = StringBuilder()
    private var scriptDraft = ""

    init {
        edit.position.set(256f, 568f)
        edit.width = 728f
        edit.height = 146f
        edit.readOnly = true
        addChild(edit)

        button("OUTPUT", 256f, 544f, 62f, 20f, toggled = { tab == Tab.OUTPUT }) { switchTo(Tab.OUTPUT) }
        button("SCRIPT", 322f, 544f, 62f, 20f, toggled = { tab == Tab.SCRIPT }) { switchTo(Tab.SCRIPT) }
        button("APPLY", 390f, 544f, 56f, 20f) { applyScript() }

        session.selectionChanged.connect {
            if (tab == Tab.SCRIPT) loadScript()
        }
    }

    fun log(line: String) {
        output.append(line).append('\n')
        if (tab == Tab.OUTPUT) {
            edit.text = output.toString()
        }
    }

    private fun switchTo(newTab: Tab) {
        if (tab == Tab.SCRIPT && newTab != Tab.SCRIPT) {
            scriptDraft = edit.text
        }
        tab = newTab
        when (newTab) {
            Tab.OUTPUT -> {
                edit.readOnly = true
                edit.text = output.toString()
            }
            Tab.SCRIPT -> loadScript()
        }
    }

    private fun loadScript() {
        edit.readOnly = false
        val node = session.selected
        edit.text = when (node) {
            is ScriptNode -> node.code
            is TextLabel -> node.text
            else -> "# select a ScriptNode to edit its code\n" + scriptDraft
        }
    }

    private fun applyScript() {
        val node = session.selected
        session.pushUndo()
        when (node) {
            is ScriptNode -> {
                node.code = edit.text
                log("script applied to '${node.name}'")
            }
            is TextLabel -> {
                node.text = edit.text
                log("text applied to '${node.name}'")
            }
            else -> log("nothing selected to apply to")
        }
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(250f, 540f, 740f, 180f, Colors.rgb(36, 38, 50), alpha)
        drawButtons(r)
    }
}
