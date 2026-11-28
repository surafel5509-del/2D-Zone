package com.twodzone.engine.core

import com.twodzone.engine.graphics.Renderer

/**
 * Manages the scene stack: switch scenes, push overlays (pause menus) and pop
 * them again. Only the top scene (and scenes below until one has
 * [Scene.pauseBelow]) update; the whole stack renders bottom-to-top.
 */
class SceneManager(private val game: Game) {

    private val stack = ArrayList<Scene>()

    val currentScene: Scene?
        get() = if (stack.isEmpty()) null else stack[stack.size - 1]

    val sceneCount: Int
        get() = stack.size

    /** Replaces the whole stack with [scene]. */
    fun switch(scene: Scene) {
        while (stack.isNotEmpty()) {
            pop()
        }
        push(scene)
    }

    /** Pushes an overlay scene (e.g. a pause menu) on top. */
    fun push(scene: Scene) {
        stack.add(scene)
        scene.gameRef = game
        scene.runReady()
        scene.onEnter()
    }

    /** Pops the top scene. */
    fun pop() {
        if (stack.isEmpty()) return
        val scene = stack.removeAt(stack.size - 1)
        scene.onExit()
        scene.runRemoved()
        scene.detachChildren()
    }

    /** Clears every scene. */
    fun clear() {
        while (stack.isNotEmpty()) {
            pop()
        }
    }

    /** The topmost running scene (null when the stack is empty). */
    fun activeScene(): Scene? = stack.lastOrNull()

    internal fun update(delta: Float) {
        var i = stack.size - 1
        while (i >= 0) {
            val scene = stack[i]
            scene.tick(delta)
            if (scene.pauseBelow) break
            i--
        }
    }

    internal fun render(renderer: Renderer) {
        for (scene in stack) {
            scene.renderScene(renderer)
        }
    }
}
