package com.twodzone.editor

import com.twodzone.editor.panels.BottomPanel
import com.twodzone.editor.panels.InspectorPanel
import com.twodzone.editor.panels.SceneTreePanel
import com.twodzone.editor.panels.Toolbar
import com.twodzone.editor.viewport.EditorViewport
import com.twodzone.editor.viewport.ViewportHud
import com.twodzone.engine.core.Scene
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D

/**
 * The main editor scene: lays out the docks (toolbar, hierarchy, viewport,
 * inspector, console/assets/script/files), owns the editor camera and wires
 * all editor actions — menu, node ops, dialogs, play/pause/stop.
 */
class EditorMainScene(private val app: EditorApp) : Scene("Editor") {

    private val session get() = app.session

    private lateinit var toolbar: Toolbar
    private lateinit var treePanel: SceneTreePanel
    private lateinit var inspector: InspectorPanel
    private lateinit var bottom: BottomPanel
    private lateinit var dialogs: DialogOverlay
    private lateinit var viewport: EditorViewport
    private lateinit var hud: ViewportHud
    private lateinit var editorCam: Camera2D

    override fun onEnter() {
        backgroundColor = Colors.rgb(30, 32, 44)
        drawsBackground = true

        editorCam = Camera2D("EditorCamera")
        addChild(editorCam)
        camera = editorCam

        viewport = EditorViewport(session, editorCam)
        addChild(viewport)

        hud = ViewportHud(session, viewport)
        addChild(hud)

        toolbar = Toolbar(session)
        addChild(toolbar)

        treePanel = SceneTreePanel(session)
        addChild(treePanel)

        inspector = InspectorPanel(session)
        addChild(inspector)

        bottom = BottomPanel(session)
        addChild(bottom)

        dialogs = DialogOverlay()
        addChild(dialogs)

        // ---- toolbar wiring -----------------------------------------
        toolbar.onMenu = { openMenu() }
        toolbar.onZoom = { factor -> viewport.zoomBy(factor) }
        toolbar.onPlay = { play() }
        toolbar.onPause = { pause() }
        toolbar.onStop = { stop() }
        toolbar.playing = { game.sceneManager.activeScene()?.name == "Play" }
        toolbar.paused = { game.timeScale == 0f }

        // ---- hierarchy wiring ----------------------------------------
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
        treePanel.mutated.connect {
            session.dirty = true
            session.treeChanged.emit()
        }

        // ---- inspector wiring ----------------------------------------
        inspector.onEditText = { label, initial, submit ->
            dialogs.showInput(label, initial) { value ->
                submit(value)
            }
        }

        // ---- bottom wiring -------------------------------------------
        bottom.onOpenScene = { name -> openScene(name) }
        bottom.onDeleteScene = { name ->
            session.deleteScene(name)
            bottom.refreshFiles()
            log("deleted $name")
        }
        bottom.onNewScene = {
            session.pushUndo()
            session.newScene()
            bottom.refreshFiles()
            log("new scene")
        }

        // ---- keep tree synced ----------------------------------------
        session.treeChanged.connect {
            treePanel.refresh()
            inspector.reload()
        }

        treePanel.refresh()
        bottom.refreshFiles()
        viewport.centreOn(384f, 240f)
        log("2D-Zone Editor — scene '${session.currentFile}' ready")
    }

    // --------------------------------------------------------------- actions

    fun log(message: String) {
        bottom.log(message)
        game.console.log(message)
    }

    private fun openMenu() {
        val items = listOf(
            "New scene", "Open scene…", "Save", "Save as…", "Delete scene…",
            "Toggle grid", "Toggle snap", "About 2D-Zone"
        )
        dialogs.showList("Menu", items) { choice ->
            when (choice) {
                "New scene" -> {
                    session.pushUndo()
                    session.newScene()
                    bottom.refreshFiles()
                    log("new scene")
                }
                "Open scene…" -> {
                    dialogs.showList("Open scene", session.listScenes()) { name -> openScene(name) }
                }
                "Save" -> {
                    session.save()
                    bottom.refreshFiles()
                    log("saved ${session.currentFile}")
                }
                "Save as…" -> {
                    dialogs.showInput("Save as (json)", session.currentFile) { name ->
                        val file = if (name.endsWith(".json")) name else "$name.json"
                        session.save(file)
                        bottom.refreshFiles()
                        log("saved $file")
                    }
                }
                "Delete scene…" -> {
                    dialogs.showList("Delete scene", session.listScenes()) { name ->
                        session.deleteScene(name)
                        bottom.refreshFiles()
                        log("deleted $name")
                    }
                }
                "Toggle grid" -> session.gridVisible = !session.gridVisible
                "Toggle snap" -> session.snap = !session.snap
                "About 2D-Zone" ->
                    dialogs.showList(
                        "2D-Zone — Kotlin 2D game engine + editor",
                        listOf(
                            "Engine: GLES2 renderer, physics, tilemaps, UI toolkit",
                            "ZScript: built-in scripting with ScriptVM",
                            "Editor: scene tree, inspector, tilemap, play testing",
                            "Tap anywhere to close"
                        )
                    ) { }
            }
        }
    }

    private fun openScene(name: String) {
        if (session.load(name)) {
            bottom.refreshFiles()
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
        if (game.sceneManager.activeScene()?.name == "Play") return
        session.save()
        bottom.refreshFiles()
        val json = session.snapshot()
        game.timeScale = 1f
        game.sceneManager.push(PlayScene(json))
        log("playing ${session.currentFile}")
    }

    private fun pause() {
        if (game.sceneManager.activeScene()?.name != "Play") return
        game.timeScale = if (game.timeScale == 0f) 1f else 0f
        log(if (game.timeScale == 0f) "paused" else "resumed")
    }

    private fun stop() {
        if (game.sceneManager.activeScene()?.name == "Play") {
            game.timeScale = 1f
            game.sceneManager.pop()
            log("stopped")
        }
    }
}
