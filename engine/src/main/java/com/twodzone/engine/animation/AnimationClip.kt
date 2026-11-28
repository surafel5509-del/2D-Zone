package com.twodzone.engine.animation

import com.twodzone.engine.math.Easing
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Signal0

/**
 * A keyframe animation: named tracks of (time, value) keyframes that drive any
 * Float-valued property through an apply lambda.
 *
 * ```
 * val clip = AnimationClip("door", duration = 1f)
 * clip.addTrack({ v -> door.position.y = v }, 0f to 0f, 1f to 120f)
 * ```
 */
class AnimationClip(
    val name: String,
    val duration: Float,
    val loop: Boolean = true
) {

    class Keyframe(
        val time: Float,
        val value: Float,
        val easing: (Float) -> Float
    )

    class Track(
        val apply: (Float) -> Unit,
        val keyframes: List<Keyframe>
    )

    private val tracks = ArrayList<Track>()

    val trackCount: Int get() = tracks.size

    /** Adds a linear track from pairs of (time, value). */
    fun addTrack(apply: (Float) -> Unit, vararg keys: Pair<Float, Float>): AnimationClip {
        val frames = keys
            .map { Keyframe(it.first, it.second, Easing.linear) }
            .sortedBy { it.time }
        if (frames.isNotEmpty()) tracks.add(Track(apply, frames))
        return this
    }

    /** Adds a track whose segment easings are set per keyframe (time, value, easing). */
    fun addTrackEased(
        apply: (Float) -> Unit,
        vararg keys: Triple<Float, Float, (Float) -> Float>
    ): AnimationClip {
        val frames = keys
            .map { Keyframe(it.first, it.second, it.third) }
            .sortedBy { it.time }
        if (frames.isNotEmpty()) tracks.add(Track(apply, frames))
        return this
    }

    /** Samples every track at [time] (seconds). */
    fun sample(time: Float) {
        for (track in tracks) {
            sampleTrack(track, time)
        }
    }

    private fun sampleTrack(track: Track, time: Float) {
        val keys = track.keyframes
        if (keys.isEmpty()) return
        if (time <= keys.first().time) {
            track.apply(keys.first().value)
            return
        }
        if (time >= keys.last().time) {
            track.apply(keys.last().value)
            return
        }
        for (i in 0 until keys.size - 1) {
            val a = keys[i]
            val b = keys[i + 1]
            if (time >= a.time && time <= b.time) {
                val span = (b.time - a.time).coerceAtLeast(1e-6f)
                val u = b.easing((time - a.time) / span)
                track.apply(Mathf.lerp(a.value, b.value, u))
                return
            }
        }
    }
}

/**
 * Plays [AnimationClip]s in the scene tree.
 */
class AnimationPlayer(name: String = "AnimationPlayer") : Node(name) {

    private val clips = HashMap<String, AnimationClip>()

    var speed: Float = 1f

    var currentClip: String = ""
        private set

    var isPlaying: Boolean = false
        private set

    /** Emitted when a non-looping clip reaches its end. */
    val finished = Signal0()

    private var time = 0f

    fun addClip(clip: AnimationClip): AnimationPlayer {
        clips[clip.name] = clip
        return this
    }

    fun hasClip(name: String): Boolean = clips.containsKey(name)

    fun play(clipName: String, restart: Boolean = false, speed: Float = 1f) {
        if (clipName == currentClip && isPlaying && !restart) {
            this.speed = speed
            return
        }
        if (!clips.containsKey(clipName)) return
        currentClip = clipName
        this.speed = speed
        time = 0f
        isPlaying = true
    }

    fun stop() {
        isPlaying = false
    }

    override fun process(delta: Float) {
        if (!isPlaying) return
        val clip = clips[currentClip] ?: return
        time += delta * speed

        if (clip.loop) {
            time = Mathf.wrap(time, 0f, clip.duration)
            clip.sample(time)
        } else if (time >= clip.duration) {
            time = clip.duration
            clip.sample(time)
            isPlaying = false
            finished.emit()
        } else {
            clip.sample(time)
        }
    }
}
