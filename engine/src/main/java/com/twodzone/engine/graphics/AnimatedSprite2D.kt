package com.twodzone.engine.graphics

import com.twodzone.engine.scene.Signal0

/**
 * A sprite that plays named frame animations.
 *
 * ```
 * anim.addAnimation("run", sheet.row(1, 4), fps = 10f)
 * anim.play("run")
 * ```
 */
open class AnimatedSprite2D(name: String = "AnimatedSprite2D") : Sprite2D(name) {

    class Animation(
        val frames: List<TextureRegion>,
        val fps: Float,
        val loop: Boolean
    )

    private val animations = HashMap<String, Animation>()

    var currentAnimation: String = ""
        private set

    var frameIndex: Int = 0
        private set

    var playing: Boolean = false
        private set

    /** Emitted when a non-looping animation reaches its last frame. */
    val animationFinished = Signal0()

    private var current: Animation? = null
    private var time = 0f

    fun addAnimation(
        name: String,
        frames: List<TextureRegion>,
        fps: Float = 8f,
        loop: Boolean = true
    ): AnimatedSprite2D {
        if (frames.isNotEmpty()) {
            animations[name] = Animation(frames, fps, loop)
        }
        return this
    }

    fun hasAnimation(name: String): Boolean = animations.containsKey(name)

    /** Plays an animation. No-op if it is already playing (unless [restart]). */
    fun play(name: String, restart: Boolean = false) {
        if (name == currentAnimation && playing && !restart) return
        val anim = animations[name] ?: return
        current = anim
        currentAnimation = name
        time = 0f
        frameIndex = 0
        playing = true
        region = anim.frames[0]
    }

    fun stop() {
        playing = false
    }

    fun resume() {
        if (current != null) playing = true
    }

    override fun process(delta: Float) {
        super.process(delta)
        if (!playing) return
        val anim = current ?: return
        val frames = anim.frames
        if (frames.isEmpty()) return

        time += delta
        var idx = (time * anim.fps).toInt()
        if (anim.loop) {
            idx %= frames.size
        } else if (idx >= frames.size) {
            idx = frames.size - 1
            playing = false
            region = frames[idx]
            frameIndex = idx
            animationFinished.emit()
            return
        }
        if (idx != frameIndex) {
            frameIndex = idx
            region = frames[idx]
        }
    }
}
