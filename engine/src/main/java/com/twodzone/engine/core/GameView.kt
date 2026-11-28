package com.twodzone.engine.core

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.math.Vector2

/**
 * The engine's surface view: hosts the game loop thread and forwards
 * touch/key events to [Input] (converted to virtual screen coordinates).
 *
 * ```
 * val game = MyGame()
 * val view = GameView(this, game)
 * setContentView(view)
 * ```
 */
class GameView @JvmOverloads constructor(
    context: Context,
    val game: Game,
    attrs: AttributeSet? = null
) : SurfaceView(context), SurfaceHolder.Callback, View.OnTouchListener {

    private var gameThread: GameThread? = null
    private var created = false
    private val tmpVec = Vector2()

    init {
        holder.addCallback(this)
        setOnTouchListener(this)
        isFocusable = true
        isFocusableInTouchMode = true
        game.view = this
        game.renderer = Renderer(game.config, holder)
        game.audio = com.twodzone.engine.audio.AudioEngine(context.applicationContext)
    }

    // -------------------------------------------------------- surface events

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (!created) {
            created = true
            game.onCreate()
        }
        // (Re)initialize the rendering backend for the new surface
        // (OpenGL when available, Canvas fallback).
        game.renderer.initBackend()
        startThread()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        game.renderer.setScreenSize(width, height)
        game.onResize(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopThread()
        game.renderer.shutdownBackend()
    }

    private fun startThread() {
        if (gameThread == null) {
            val t = GameThread(holder, game)
            gameThread = t
            t.startLoop()
        }
    }

    private fun stopThread() {
        gameThread?.stopLoop()
        gameThread = null
    }

    // ------------------------------------------------------ lifecycle hooks

    fun pauseGame() {
        game.onPause()
        gameThread?.paused = true
    }

    fun resumeGame() {
        gameThread?.paused = false
        game.onResume()
    }

    fun destroyGame() {
        stopThread()
        game.renderer.shutdownBackend()
        game.onDispose()
    }

    // ------------------------------------------------------------ input out

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        val renderer = game.renderer
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex
                renderer.deviceToVirtual(event.getX(i), event.getY(i), tmpVec)
                game.input.postTouchDown(event.getPointerId(i), tmpVec.x, tmpVec.y)
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    renderer.deviceToVirtual(event.getX(i), event.getY(i), tmpVec)
                    game.input.postTouchMove(event.getPointerId(i), tmpVec.x, tmpVec.y)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                game.input.postTouchUp(event.getPointerId(event.actionIndex))
            }
            MotionEvent.ACTION_CANCEL -> {
                game.input.postTouchCancel()
            }
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        game.input.postKeyDown(keyCode)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        game.input.postKeyUp(keyCode)
        return true
    }
}
