package com.twodzone.editor

import com.twodzone.engine.core.Game
import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.scene.Signal0
import org.json.JSONObject
import java.io.File

/** Active editor tool. */
enum class Tool { MOVE, ROTATE, SCALE, PAN, TILE, ERASE }

/**
 * The editor's document model: the scene being edited (a detached node tree),
 * the selection, the active tool, undo/redo and the on-disk project.
 */
class EditorSession(val game: Game) {

    /** The detached tree being edited — never attached to a running scene. */
    var sceneRoot: Node2D = Node2D("Scene")

    var selected: Node? = null

    var tool: Tool = Tool.MOVE

    /** Brush tile id for TILE/ERASE tools. */
    var brush: Int = 1

    var snap: Boolean = true
    var gridVisible: Boolean = true
    var currentFile: String = "untitled.json"
    var dirty: Boolean = false

    /** Fires when the selection changes. */
    val selectionChanged = Signal0()

    /** Fires when the scene tree is mutated (add/delete/undo/load). */
    val treeChanged = Signal0()

    private val undoStack = ArrayList<String>()
    private val redoStack = ArrayList<String>()

    val rootDir: File
        get() = File(game.view.context.filesDir, "z2project")

    val scenesDir: File
        get() = File(rootDir, "scenes")

    fun init() {
        scenesDir.mkdirs()
    }

    // ------------------------------------------------------------- selection

    fun select(node: Node?) {
        if (selected === node) return
        selected = node
        selectionChanged.emit()
    }

    // ----------------------------------------------------------- undo / redo

    fun snapshot(): String = SceneIO.save(sceneRoot).toString()

    fun pushUndo() {
        undoStack.add(snapshot())
        if (undoStack.size > 60) undoStack.removeAt(0)
        redoStack.clear()
        dirty = true
    }

    fun restore(json: String) {
        val loaded = SceneIO.load(JSONObject(json)) as? Node2D ?: return
        sceneRoot = loaded
        selected = null
        selectionChanged.emit()
        treeChanged.emit()
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.add(snapshot())
        restore(undoStack.removeAt(undoStack.size - 1))
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.add(snapshot())
        restore(redoStack.removeAt(redoStack.size - 1))
        return true
    }

    // ------------------------------------------------------------------ files

    fun sceneFile(name: String): File = File(scenesDir, name)

    fun listScenes(): List<String> =
        scenesDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()

    fun save(name: String = currentFile) {
        currentFile = name
        SceneIO.saveToFile(sceneFile(name), sceneRoot)
        dirty = false
        treeChanged.emit()
    }

    fun load(name: String): Boolean {
        val f = sceneFile(name)
        if (!f.exists()) return false
        val loaded = try {
            SceneIO.load(JSONObject(f.readText()))
        } catch (e: Exception) {
            game.console.log("load failed: ${e.message}")
            null
        } as? Node2D ?: return false
        sceneRoot = loaded
        selected = null
        currentFile = name
        undoStack.clear()
        redoStack.clear()
        dirty = false
        selectionChanged.emit()
        treeChanged.emit()
        return true
    }

    fun deleteScene(name: String) {
        sceneFile(name).delete()
        treeChanged.emit()
    }

    fun newScene() {
        sceneRoot = Node2D("Scene")
        selected = null
        currentFile = "untitled.json"
        undoStack.clear()
        redoStack.clear()
        dirty = false
        selectionChanged.emit()
        treeChanged.emit()
    }
}
