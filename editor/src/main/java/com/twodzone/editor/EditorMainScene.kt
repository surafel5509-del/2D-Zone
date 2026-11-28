package com.twodzone.editor

import com.twodzone.editor.panels.BottomPanel
import com.twodzone.editor.panels.FileSystemPanel
import com.twodzone.editor.panels.InspectorPanel
import com.twodzone.editor.panels.SceneTreePanel
import com.twodzone.editor.panels.Toolbar
import com.twodzone.editor.viewport.EditorViewport
import com.twodzone.engine.core.Scene
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D

/**
 * The main editor scene: lays out the docks, owns the editor camera and
 * wires all editor actions (add/rename/delete nodes, file dialogs, play).
 */
class EditorMainScene(private val app: EditorApp) : Scene("Editor") {

    private val session get() = app.session

    private lateinit var toolbar: Toolbar
    private lateinit var treePanel: SceneTreePanel
    private lateinit var inspector: InspectorPanel
    private lateinit var files: FileSystemPanel
    private lateinit var bottom: BottomPanel
    private lateinit var dialogs: DialogOverlay
    private lateinit var viewport: EditorViewport
    private lateinit var editorCam: Camera2D

    override fun onEnter() {
        backgroundColor = Colors.rgb(30, 32, 44)
        drawsBackground = true

        editorCam = Camera2D("EditorCamera")
        addChild(editorCam)
        camera = editorCam

        viewport = EditorViewport(session, editorCam)
        addChild(viewport)

        toolbar = Toolbar(session)
        addChild(toolbar)

        treePanel = SceneTreePanel(session)
        addChild(treePanel)

        inspector = InspectorPanel(session)
        addChild(inspector)

        files = FileSystemPanel(session)
        addChild(files)

        bottom = BottomPanel(session)
        addChild(bottom)

        dialogs = DialogOverlay()
        addChild(dialogs)

        // ---- toolbar wiring -----------------------------------------
        toolbar.onNew = {
            session.pushUndo()
            session.newScene()
            files.refresh()
            log("new scene")
        }
        toolbar.onOpen = {
            dialogs.showList("Open scene", session.listScenes()) { name -> openScene(name) }
        }
        toolbar.onSave = {
            session.save()
            files.refresh()
            log("saved ${session.currentFile}")
        }
        toolbar.onSaveAs = {
            dialogs.showInput("Save as (json)", session.currentFile) { name ->
                val file = if (name.endsWith(".json")) name else "$name.json"
                session.save(file)
                files.refresh()
                log("saved $file")
            }
        }
        toolbar.onZoom = { factor -> viewport.zoomBy(factor) }
        toolbar.onPlay = { play() }
        toolbar.onStop = { stop() }
        toolbar.playing = {
            session.game.sceneManager.activeScene()?.name == "Play"
        }

        // ---- tree wiring ---------------------------------------------
        treePanel.onAddNode = {
            dialogs.showList("Add node", EditorTypes.creatable.keys.toList()) { type ->
                addNode(type)
            }
        }
        treePanel.onRename = {
            val node = session.selected
            if (node == null) {
                log("nothing selected")
            } else {
                dialogs.showInput("Rename '${node.name}'", node.name) { name ->
                    if (name.isNotBlank()) {
                        session.pushUndo()
                        node.name = name.trim()
                        session.dirty = true
                        session.treeChanged.emit()
                    }
                }
            }
        }

        // ---- file panel wiring ---------------------------------------
        files.onOpen = { name -> openScene(name) }
        files.onNew = {
            session.pushUndo()
            session.newScene()
            files.refresh()
        }
        files.onDelete = { name ->
            session.deleteScene(name)
            files.refresh()
            log("deleted $name")
        }

        // ---- inspector wiring ----------------------------------------
        inspector.onEditText = { prop ->
            dialogs.showInput(prop.label, prop.get()) { value ->
                session.pushUndo()
                prop.set(value)
                session.dirty = true
            }
        }

        // ---- keep tree synced ----------------------------------------
        session.treeChanged.connect {
            treePanel.refresh()
            inspector.reload()
        }

        treePanel.refresh()
        files.refresh()
        viewport.centreOn(384f, 240f)
        log("2D-Zone Editor — scene '${session.currentFile}' ready")
    }

    // --------------------------------------------------------------- actions

    fun log(message: String) {
        bottom.log(message)
        game.console.log(message)
    }

    private fun openScene(name: String) {
        if (session.load(name)) {
            files.refresh()
            viewport.centreOn(384f, 240f)
            log("opened $name")
        }
    }

    private fun addNode(type: String) {
        val factory = EditorTypes.creatable[type] ?: return
        session.pushUndo()
        val node = factory()
        node.name = uniqueName(type)
        if (node is Node2D) {
            node.position.set(editorCam.position.x, editorCam.position.y)
            if (session.snap) {
                node.position.set(
                    (node.position.x / 8f).toInt() * 8f,
                    (node.position.y / 8f).toInt() * 8f
                )
            }
        }
        val parent: Node = (session.selected as? Node2D) ?: session.sceneRoot
        parent.addChild(node)
        session.select(node)
        session.treeChanged.emit()
        log("added $type")
    }

    private fun uniqueName(base: String): String {
        var i = 1
        while (session.sceneRoot.findNode("$base$i") != null) i++
        return "$base$i"
    }

    private fun play() {
        session.save() // play the persisted state; keeps the file fresh too
        files.refresh()
        val json = session.snapshot()
        game.sceneManager.push(PlayScene(json))
        log("playing ${session.currentFile}")
    }

    private fun stop() {
        if (game.sceneManager.activeScene()?.name == "Play") {
            game.sceneManager.pop()
            log("stopped")
        }
    }
}
