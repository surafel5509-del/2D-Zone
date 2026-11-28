package com.twodzone.editor

import com.twodzone.engine.core.Game

/**
 * The 2D-Zone editor application: a full editor UI (scene tree, inspector,
 * filesystem, output/script, 2D viewport) built on the engine UI toolkit.
 * Virtual resolution 1280x720 landscape.
 */
class EditorApp : Game() {

    lateinit var session: EditorSession
        private set

    override fun onCreate() {
        config.virtualWidth = 1280
        config.virtualHeight = 720
        config.targetFps = 60
        config.debugOverlay = false

        EditorTypes.init()
        EditorAssets.init()

        session = EditorSession(this)
        session.init()

        // First launch: generate the demo project.
        if (session.listScenes().isEmpty()) {
            DemoScene.create(session)
            console.log("demo project created at z2project/scenes/demo.json")
        } else {
            session.load(session.listScenes().first())
        }

        sceneManager.switch(EditorMainScene(this))
    }
}
