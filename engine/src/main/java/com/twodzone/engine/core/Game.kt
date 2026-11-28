package com.twodzone.engine.core

import com.twodzone.engine.assets.Assets
import com.twodzone.engine.audio.AudioEngine
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.input.Input
import com.twodzone.engine.tween.TweenManager

/**
 * Subclass [Game], build your scenes, and host a [GameView] in your Activity.
 *
 * ```
 * class MyGame : Game() {
 *     override fun onCreate() { sceneManager.switch(LevelScene()) }
 * }
 * ```
 */
abstract class Game {

    lateinit var view: GameView
        internal set

    lateinit var renderer: Renderer
        internal set

    lateinit var audio: AudioEngine
        internal set

    /** Engine configuration (virtual resolution, debug flags, ...). */
    val config = EngineConfig()

    /** Input state: actions, keys and touches. */
    val input = Input()

    /** Tween animations. */
    val tweens = TweenManager()

    /** Scene stack manager. */
    val sceneManager = SceneManager(this)

    /** Texture/asset helpers. */
    val assets = Assets()

    /** Frame statistics (fps, counters). */
    val stats = GameStats()

    /** Built-in developer console (commands + history). See tools.DevConsole. */
    val console = com.twodzone.engine.tools.Console()

    /**
     * Scales simulation speed (0.5 = slow motion, 2 = fast). Rendering is
     * unaffected. Set from the dev console or game code.
     */
    var timeScale: Float = 1f

    /** Called once when the game view is created. */
    open fun onCreate() {}

    /** Called when the surface size changes (device pixels). */
    open fun onResize(width: Int, height: Int) {}

    /** Called when the app is backgrounded. */
    open fun onPause() {}

    /** Called when the app returns to the foreground. */
    open fun onResume() {}

    /** Called when the game view is destroyed. */
    open fun onDispose() {}

    /** Finishes the hosting activity. */
    fun quit() {
        val v = view
        v.post {
            (v.context as? android.app.Activity)?.finish()
        }
    }

    // ------------------------------------------------------ engine internals

    internal fun tickUpdate(dt: Float) {
        input.dispatchPending()
        val scaledDt = dt * timeScale.coerceIn(0f, 10f)
        tweens.update(scaledDt)
        sceneManager.update(scaledDt)
        input.endFrame()
        stats.updateCount++
    }

    internal fun tickRenderFrame() {
        renderer.beginFrame()
        sceneManager.render(renderer)
        renderer.endFrame()
        stats.frameCount++
    }
}
