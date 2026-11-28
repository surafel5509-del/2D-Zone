package com.twodzone.editor

import com.twodzone.engine.core.Scene
import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.ui.UIButton
import org.json.JSONObject

/**
 * Play-testing: loads a scene from its saved JSON into a live scene and runs
 * it. Scripts execute, physics run, the STOP button pops back to the editor.
 */
class PlayScene(private val json: String) : Scene("Play") {

    override fun onEnter() {
        backgroundColor = com.twodzone.engine.graphics.Colors.rgb(30, 32, 44)
        drawsBackground = true

        val root = try {
            SceneIO.load(JSONObject(json))
        } catch (e: Exception) {
            game.console.log("play failed: ${e.message}")
            null
        }
        if (root != null) {
            addChild(root)
        }

        val stop = UIButton("StopButton")
        stop.text = "STOP"
        stop.position.set(48f, 26f)
        stop.width = 76f
        stop.height = 24f
        stop.onClick.connect {
            game.sceneManager.pop()
        }
        addChild(stop)
    }
}
