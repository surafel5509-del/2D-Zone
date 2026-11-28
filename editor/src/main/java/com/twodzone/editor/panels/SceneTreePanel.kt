package com.twodzone.editor.panels

import com.twodzone.editor.EditorSession
import com.twodzone.editor.EditorTypes
import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.scene.Node
import com.twodzone.engine.ui.TreeItem
import com.twodzone.engine.ui.UITree

/** The scene-tree dock: hierarchy of the edited scene + node operations. */
class SceneTreePanel(val session: EditorSession) : PanelNode("SceneTree") {

    private val tree = UITree("Tree")
    var onAddNode: () -> Unit = {}
    var onRename: () -> Unit = {}

    init {
        tree.position.set(6f, 70f)
        tree.width = 238f
        tree.height = 352f
        addChild(tree)

        tree.onSelected.connect { item ->
            session.select(item.data as? Node)
        }

        button("ADD", 6f, 430f, 56f) { onAddNode() }
        button("DEL", 66f, 430f, 52f) { deleteSelected() }
        button("DUP", 122f, 430f, 52f) { duplicateSelected() }
        button("REN", 178f, 430f, 52f) { onRename() }
    }

    /** Rebuilds the tree rows from the edited scene. */
    fun refresh() {
        val rootItem = TreeItem(session.sceneRoot.name + "  (root)", session.sceneRoot)
        buildTree(session.sceneRoot, rootItem)
        tree.root = rootItem
        tree.refresh()
        tree.selected = findItem(rootItem, session.selected)
    }

    private fun buildTree(node: Node, item: TreeItem) {
        for (child in node.children) {
            val childItem = TreeItem(EditorTypes.displayNameOf(child), child)
            item.add(childItem)
            buildTree(child, childItem)
        }
    }

    private fun findItem(item: TreeItem, node: Node?): TreeItem? {
        if (node == null) return null
        if (item.data === node) return item
        for (child in item.children) {
            val found = findItem(child, node)
            if (found != null) return found
        }
        return null
    }

    private fun deleteSelected() {
        val n = session.selected ?: return
        if (n === session.sceneRoot) return
        session.pushUndo()
        n.removeFromParent()
        session.select(null)
        session.treeChanged.emit()
    }

    private fun duplicateSelected() {
        val n = session.selected ?: return
        session.pushUndo()
        val copy = SceneIO.load(SceneIO.save(n)) ?: return
        copy.name = n.name + "_copy"
        (n.parent ?: session.sceneRoot).addChild(copy)
        session.select(copy)
        session.treeChanged.emit()
    }

    override fun draw(r: com.twodzone.engine.graphics.Renderer) {
        r.drawSolidRect(0f, 40f, 250f, 440f, com.twodzone.engine.graphics.Colors.rgb(42, 45, 58), alpha)
        drawHeader(r, "SCENE", 8f, 58f)
        drawButtons(r)
    }
}
