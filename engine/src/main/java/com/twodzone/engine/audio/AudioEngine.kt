package com.twodzone.engine.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import java.io.File

/**
 * Sound effects (SoundPool, low latency) and streamed music (MediaPlayer).
 * Sounds are loaded from WAV files — see [WavSynth] for procedural generation.
 */
class AudioEngine(private val context: Context) {

    private val soundPool: SoundPool
    private val sounds = HashMap<String, Int>()
    private var music: MediaPlayer? = null

    var sfxVolume: Float = 1f
    var musicVolume: Float = 0.7f

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()
    }

    /** Loads a WAV file and registers it under [name]. */
    fun loadSound(name: String, file: File): Int {
        val id = soundPool.load(file.absolutePath, 1)
        sounds[name] = id
        return id
    }

    /** Plays a registered sound. */
    fun play(name: String, volume: Float = 1f, pitch: Float = 1f) {
        val id = sounds[name] ?: return
        val v = (volume * sfxVolume).coerceIn(0f, 1f)
        soundPool.play(id, v, v, 1, 0, pitch.coerceIn(0.5f, 2f))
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
