package com.twodzone.editor.panels

import com.twodzone.editor.EditorAssets
import com.twodzone.editor.EditorSession
import com.twodzone.editor.Tool
import com.twodzone.engine.core.SerializableNode
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.script.ScriptNode
import com.twodzone.engine.ui.UIList
import com.twodzone.engine.ui.UITextEdit

/**
 * The bottom dock with four tabs — CONSOLE (editor log), ASSETS (tile
 * palette), SCRIPT (code editor) and FILES (scene documents) — and a
 * CLEAR button, laid out like a professional mobile engine editor.
 */
class BottomPanel(val session: EditorSession) : PanelNode("Bottom") {

    private enum class Tab { CONSOLE, ASSETS, SCRIPT, FILES }

    private var tab = Tab.CONSOLE
    private val edit = UITextEdit("Editor")
    private val fileList = UIList("Files")
    private val output = StringBuilder()
    private var scriptDraft = ""

    var onOpenScene: (String) -> Unit = {}
    var onDeleteScene: (String) -> Unit = {}
    var onNewScene: () -> Unit = {}

    private val left = 270f
    private val top = 520f

    init {
        edit.position.set(278f, 552f)
        edit.width = 684f
        edit.height = 158f
        edit.readOnly = true
        addChild(edit)

        fileList.position.set(278f, 552f)
        fileList.width = 560f
        fileList.height = 158f
        addChild(fileList)
        fileList.onSelected.connect { index ->
            val name = fileList.items.getOrNull(index) ?: return@connect
            onOpenScene(name)
        }

        button("CONSOLE", 282f, 524f, 76f, 22f, toggled = { tab == Tab.CONSOLE }) { switchTo(Tab.CONSOLE) }
        button("ASSETS", 362f, 524f, 70f, 22f, toggled = { tab == Tab.ASSETS }) { switchTo(Tab.ASSETS) }
        button("SCRIPT", 436f, 524f, 66f, 22f, toggled = { tab == Tab.SCRIPT }) { switchTo(Tab.SCRIPT) }
        button("FILES", 506f, 524f, 60f, 22f, toggled = { tab == Tab.FILES }) { switchTo(Tab.FILES) }

        button("APPLY", 580f, 524f, 56f, 22f) { applyScript() }
        button("NEW", 646f, 524f, 50f, 22f) {
            if (tab == Tab.FILES) onNewScene()
        }
        button("DEL", 700f, 524f, 50f, 22f) {
            if (tab == Tab.FILES) {
                val name = fileList.items.getOrNull(fileList.selectedIndex) ?: return@button
                onDeleteScene(name)
            }
        }
        button("CLEAR", 886f, 524f, 66f, 22f) {
            if (tab == Tab.CONSOLE) {
                output.setLength(0)
                edit.text = ""
            }
        }

        session.selectionChanged.connect {
            if (tab == Tab.SCRIPT) loadScript()
        }
    }

    fun log(line: String) {
        output.append(line).append('\n')
        if (tab == Tab.CONSOLE) {
            edit.text = output.toString()
        }
    }

    fun refreshFiles() {
        fileList.setItems(session.listScenes())
        val i = fileList.items.indexOf(session.currentFile)
        fileList.selectedIndex = if (i >= 0) i else -1
    }

    private fun switchTo(newTab: Tab) {
        if (tab == Tab.SCRIPT && newTab != Tab.SCRIPT) {
            scriptDraft = edit.text
        }
        tab = newTab
        edit.visible = newTab == Tab.CONSOLE || newTab == Tab.SCRIPT
        fileList.visible = newTab == Tab.FILES
        when (newTab) {
            Tab.CONSOLE -> {
                edit.readOnly = true
                edit.text = output.toString()
            }
            Tab.SCRIPT -> loadScript()
            Tab.FILES -> refreshFiles()
            Tab.ASSETS -> Unit
        }
    }

    private fun loadScript() {
        edit.visible = true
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

    // ------------------------------------------------------------- assets tab

    private val tileAreaTop = 556f

    override fun onPanelTouch(pointerId: Int, x: Float, y: Float): Boolean {
        if (tab == Tab.ASSETS && y >= tileAreaTop && y <= 640f && x >= 278f) {
            val index = ((x - 278f) / 52f).toInt()
            if (index in EditorAssets.tileRegions.indices) {
                session.brush = index + 1
                session.tool = Tool.TILE
                return true
            }
        }
        return super.onPanelTouch(pointerId, x, y)
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(left, top, 700f, 200f, Colors.rgb(36, 38, 50), alpha)
        drawButtons(r)

        if (tab == Tab.ASSETS) {
            r.drawText("Tile palette — tap to pick the paint brush:", 282f, 572f, 10f, Colors.rgb(196, 202, 218), alpha = alpha)
            for (i in EditorAssets.tileRegions.indices) {
                val x = 282f + i * 52f
                val selected = session.brush == i + 1 && session.tool == Tool.TILE
                if (selected) {
                    r.drawSolidRect(x - 3f, 580f, 50f, 50f, Colors.rgb(74, 116, 200), alpha)
                }
                r.drawRegion(EditorAssets.tileRegions[i], x + 2f, 585f, 42f, 42f, 0f, 21f, 21f)
                r.drawRectOutline(x - 3f, 580f, 50f, 50f, Colors.withAlpha(Colors.WHITE, 0.25f), 1f, alpha)
                val key = EditorAssets.tileKeys[i].removePrefix("tile.")
                r.drawText(key, x + 21f, 645f, 8.5f, Colors.rgb(180, 188, 205), android.graphics.Paint.Align.CENTER, alpha)
            }
            r.drawText("brush id ${session.brush} · tool ${session.tool}", 282f, 690f, 10f, Colors.rgb(255, 214, 120), alpha = alpha)
        }
    }
}
