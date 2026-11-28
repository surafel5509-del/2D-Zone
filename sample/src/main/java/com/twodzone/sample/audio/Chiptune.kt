package com.twodzone.sample.audio

import com.twodzone.engine.audio.WavSynth
import com.twodzone.engine.audio.WavSynth.Wave
import kotlin.math.pow

/**
 * A procedural chiptune: square lead + triangle bass over a I-vi-IV-V style
 * progression, written to a WAV for the engine's music player.
 */
object Chiptune {

    private fun freq(semitoneFromA3: Int): Float =
        (220.0 * 2.0.pow(semitoneFromA3 / 12.0)).toFloat()

    // 8 bars x 8 eighth notes. -1 = rest. (A3=0, C4=3, E4=7, ...)
    private val leadMelody = arrayOf(
        intArrayOf(7, -1, 7, -1, 10, -1, 12, -1),
        intArrayOf(7, -1, 5, -1, 3, -1, -1, -1),
        intArrayOf(8, -1, 8, -1, 12, -1, 15, -1),
        intArrayOf(12, -1, 10, -1, 8, -1, -1, -1),
        intArrayOf(3, -1, 7, -1, 10, -1, 15, -1),
        intArrayOf(12, -1, 10, -1, 7, -1, -1, -1),
        intArrayOf(10, -1, 10, -1, 14, -1, 17, -1),
        intArrayOf(14, -1, 12, -1, 10, -1, -1, -1)
    )

    // Bass roots per bar (A2, F2, C3, G2).
    private val bassRoots = intArrayOf(-12, -12, -15, -15, -9, -9, -14, -14)

    fun compose(): ShortArray {
        val bpm = 132
        val eighth = 60f / bpm / 2f
        val total = ((64 * eighth + 0.7f) * WavSynth.SAMPLE_RATE).toInt()
        val out = ShortArray(total)

        for (bar in 0 until 8) {
            for (step in 0 until 8) {
                val t = (bar * 8 + step) * eighth
                val offset = (t * WavSynth.SAMPLE_RATE).toInt()

                val note = leadMelody[bar][step]
                if (note >= 0) {
                    mixInto(
                        out,
                        WavSynth.tone(freq(note), eighth * 1.7f, Wave.SQUARE, 0.30f, 1.5f),
                        offset
                    )
                }

                if (step % 2 == 0) {
                    val b = bassRoots[bar] + if (step == 4) 12 else 0
                    mixInto(
                        out,
                        WavSynth.tone(freq(b), eighth * 1.5f, Wave.TRIANGLE, 0.42f, 1.3f),
                        offset
                    )
                }
            }
        }
        return out
    }

    private fun mixInto(target: ShortArray, src: ShortArray, offset: Int) {
        for (i in src.indices) {
            val j = i + offset
            if (j >= target.size) break
            val v = target[j].toInt() + src[i].toInt()
            target[j] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
