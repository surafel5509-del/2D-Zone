package com.twodzone.sample.audio

import android.content.Context
import com.twodzone.engine.audio.AudioEngine
import com.twodzone.engine.audio.WavSynth
import com.twodzone.engine.audio.WavSynth.Wave
import java.io.File

/**
 * Generates every sound effect and the game music at runtime (WAV synthesis)
 * and registers them with the engine's [AudioEngine].
 */
class GameAudio(context: Context, private val audio: AudioEngine) {

    val musicFile: File

    init {
        val dir = File(context.cacheDir, "2dzone-sfx")
        dir.mkdirs()

        fun gen(name: String, samples: ShortArray) {
            val file = File(dir, "$name.wav")
            if (!file.exists()) {
                WavSynth.writeWav(file, samples)
            }
            audio.loadSound(name, file)
        }

        gen(
            "jump",
            WavSynth.mixAt(
                WavSynth.tone(420f, 0.07f, Wave.SQUARE, 0.50f, 2.5f),
                WavSynth.tone(640f, 0.09f, Wave.SQUARE, 0.45f, 2.5f),
                0.05f
            )
        )
        gen(
            "coin",
            WavSynth.append(
                WavSynth.tone(988f, 0.05f, Wave.SQUARE, 0.40f, 2f),
                WavSynth.tone(1319f, 0.12f, Wave.SQUARE, 0.40f, 2.2f)
            )
        )
        gen(
            "hurt",
            WavSynth.mix(
                WavSynth.tone(240f, 0.18f, Wave.SAW, 0.50f, 2.2f),
                WavSynth.tone(180f, 0.22f, Wave.SQUARE, 0.40f, 2.2f)
            )
        )
        gen(
            "stomp",
            WavSynth.mix(
                WavSynth.noise(0.10f, 0.45f, 3.5f),
                WavSynth.tone(160f, 0.16f, Wave.SQUARE, 0.55f, 3f)
            )
        )
        gen("attack", WavSynth.noise(0.09f, 0.35f, 4f))
        gen(
            "win",
            WavSynth.append(
                WavSynth.tone(523f, 0.12f, Wave.SQUARE, 0.45f, 1.5f),
                WavSynth.tone(659f, 0.12f, Wave.SQUARE, 0.45f, 1.5f),
                WavSynth.tone(784f, 0.12f, Wave.SQUARE, 0.45f, 1.5f),
                WavSynth.tone(1046f, 0.32f, Wave.SQUARE, 0.50f, 1.2f)
            )
        )
        gen(
            "checkpoint",
            WavSynth.append(
                WavSynth.tone(660f, 0.08f, Wave.TRIANGLE, 0.50f, 2f),
                WavSynth.tone(880f, 0.16f, Wave.TRIANGLE, 0.50f, 2f)
            )
        )
        gen("pause", WavSynth.tone(440f, 0.08f, Wave.SQUARE, 0.35f, 3f))

        musicFile = File(dir, "music.wav")
        if (!musicFile.exists()) {
            WavSynth.writeWav(musicFile, Chiptune.compose())
        }
    }

    fun play(name: String, volume: Float = 1f, pitch: Float = 1f) {
        audio.play(name, volume, pitch)
    }

    /** Positional playback: volume and stereo pan follow the world position. */
    fun playAt(
        name: String,
        x: Float,
        y: Float,
        camera: com.twodzone.engine.graphics.Camera2D?
    ) {
        audio.playAt(name, x, y, camera)
    }

    fun startMusic() {
        audio.playMusic(musicFile, loop = true, volume = 0.85f)
    }

    fun stopMusic() {
        audio.stopMusic()
    }

    fun pauseMusic() {
        audio.pauseMusic()
    }

    fun resumeMusic() {
        audio.resumeMusic()
    }
}
