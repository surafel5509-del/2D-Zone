package com.twodzone.engine.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import java.io.File

/**
 * Sound effects (SoundPool, low latency) and streamed music (MediaPlayer),
 * with mixing buses (MASTER / SFX / MUSIC / UI). Sounds are loaded from WAV
 * files — see [WavSynth] for procedural generation.
 */
class AudioEngine(private val context: Context) {

    enum class AudioBus { MASTER, SFX, MUSIC, UI }

    private val soundPool: SoundPool
    private val sounds = HashMap<String, Int>()
    private val busOfSound = HashMap<String, AudioBus>()
    private var music: MediaPlayer? = null

    private val busVolume = HashMap<AudioBus, Float>()

    var sfxVolume: Float
        get() = busVolume[AudioBus.SFX] ?: 1f
        set(value) {
            busVolume[AudioBus.SFX] = value
        }

    var musicVolume: Float
        get() = busVolume[AudioBus.MUSIC] ?: 0.7f
        set(value) {
            busVolume[AudioBus.MUSIC] = value
        }

    init {
        busVolume[AudioBus.MASTER] = 1f
        busVolume[AudioBus.SFX] = 1f
        busVolume[AudioBus.MUSIC] = 0.7f
        busVolume[AudioBus.UI] = 1f

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()
    }

    fun setBusVolume(bus: AudioBus, volume: Float) {
        busVolume[bus] = volume.coerceIn(0f, 1f)
    }

    fun getBusVolume(bus: AudioBus): Float = busVolume[bus] ?: 1f

    private fun busGain(bus: AudioBus): Float =
        (busVolume[bus] ?: 1f) * (busVolume[AudioBus.MASTER] ?: 1f)

    /** Loads a WAV file and registers it under [name]. */
    fun loadSound(name: String, file: File, bus: AudioBus = AudioBus.SFX): Int {
        val id = soundPool.load(file.absolutePath, 1)
        sounds[name] = id
        busOfSound[name] = bus
        return id
    }

    /** Plays a registered sound. [pan] in -1 (left) .. 1 (right). */
    fun play(name: String, volume: Float = 1f, pitch: Float = 1f, pan: Float = 0f) {
        val id = sounds[name] ?: return
        val bus = busOfSound[name] ?: AudioBus.SFX
        val v = (volume * busGain(bus)).coerceIn(0f, 1f)
        val p = pan.coerceIn(-1f, 1f)
        val left = v * (1f - p.coerceAtLeast(0f))
        val right = v * (1f + p.coerceAtMost(0f))
        soundPool.play(id, left, right, 1, 0, pitch.coerceIn(0.5f, 2f))
    }

    /**
     * Positional playback: volume and stereo pan are derived from the world
     * position relative to [camera] (falls back to simple distance when the
     * camera is null).
     */
    fun playAt(
        name: String,
        x: Float,
        y: Float,
        camera: com.twodzone.engine.graphics.Camera2D?,
        maxDistance: Float = 420f,
        pitch: Float = 1f
    ) {
        val camX = camera?.renderX ?: 0f
        val camY = camera?.renderY ?: 0f
        val dx = x - camX
        val dy = y - camY
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        val volume = (1f - dist / maxDistance).coerceIn(0f, 1f)
        if (volume <= 0.01f) return
        val pan = (dx / maxDistance).coerceIn(-1f, 1f)
        play(name, volume, pitch, pan)
    }

    /** Plays (and loops) a music file. Replaces any current music. */
    fun playMusic(file: File, loop: Boolean = true, volume: Float = 1f) {
        stopMusic()
        val mp = MediaPlayer()
        try {
            mp.setDataSource(file.absolutePath)
            mp.isLooping = loop
            val v = (volume * musicVolume).coerceIn(0f, 1f)
            mp.setVolume(v, v)
            mp.setOnPreparedListener { it.start() }
            mp.prepareAsync()
            music = mp
        } catch (_: Exception) {
            mp.release()
        }
    }

    fun stopMusic() {
        val m = music ?: return
        try {
            if (m.isPlaying) m.stop()
        } catch (_: Exception) {
        }
        m.release()
        music = null
    }

    fun pauseMusic() {
        val m = music ?: return
        try {
            if (m.isPlaying) m.pause()
        } catch (_: Exception) {
        }
    }

    fun resumeMusic() {
        val m = music ?: return
        try {
            if (!m.isPlaying) m.start()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopMusic()
        soundPool.release()
    }
}
