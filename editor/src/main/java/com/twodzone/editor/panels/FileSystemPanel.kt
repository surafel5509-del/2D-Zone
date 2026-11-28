package com.twodzone.editor.panels

import com.twodzone.editor.EditorSession
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.ui.UIList

/** The FileSystem dock: scene files in the project's scenes folder. */
class FileSystemPanel(val session: EditorSession) : PanelNode("FileSystem") {

    private val list = UIList("Files")
    var onOpen: (String) -> Unit = {}
    var onDelete: (String) -> Unit = {}
    var onNew: () -> Unit = {}

    init {
        list.position.set(6f, 506f)
        list.width = 238f
        list.height = 170f
        addChild(list)

        list.onSelected.connect { index ->
            val name = list.items.getOrNull(index) ?: return@connect
            onOpen(name)
        }

        button("NEW", 6f, 682f, 56f) { onNew() }
        button("DEL", 66f, 682f, 52f) {
            val index = list.selectedIndex
            val name = list.items.getOrNull(index) ?: return@button
            onDelete(name)
        }
        button("REFRESH", 122f, 682f, 72f) { refresh() }
    }

    fun refresh() {
        list.setItems(session.listScenes())
        val i = list.items.indexOf(session.currentFile)
        list.selectedIndex = if (i >= 0) i else -1
    }

    override fun draw(r: Renderer) {
        r.drawSolidRect(0f, 480f, 250f, 240f, Colors.rgb(42, 45, 58), alpha)
        drawHeader(r, "FILES  —  ${session.scenesDir.name}/", 8f, 498f)
        drawButtons(r)
    }
}
