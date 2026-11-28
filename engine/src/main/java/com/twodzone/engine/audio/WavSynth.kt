package com.twodzone.engine.audio

import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * A tiny procedural audio synthesizer: generates PCM sample buffers and
 * writes standard 16-bit mono WAV files. Used to create game sound effects
 * and music at runtime — no binary assets required.
 */
object WavSynth {

    const val SAMPLE_RATE = 22050

    enum class Wave { SQUARE, SAW, TRIANGLE, SINE, NOISE }

    /** Generates a tone with an exponential decay envelope. */
    fun tone(
        freq: Float,
        seconds: Float,
        wave: Wave = Wave.SQUARE,
        volume: Float = 0.5f,
        decay: Float = 2f
    ): ShortArray {
        val n = (seconds * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val phase = freq * t
            val env = (1f - t / seconds).coerceIn(0f, 1f).pow(decay)
            val s = when (wave) {
                Wave.SQUARE -> if ((phase % 1f) < 0.5f) 1f else -1f
                Wave.SAW -> 2f * (phase % 1f) - 1f
                Wave.TRIANGLE -> 4f * abs((phase % 1f) - 0.5f) - 1f
                Wave.SINE -> sin(phase * Math.PI.toFloat() * 2f)
                Wave.NOISE -> (kotlin.random.Random.nextFloat() * 2f - 1f)
            }
            out[i] = (s * volume * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /** A short noise burst (impacts, explosions). */
    fun noise(seconds: Float, volume: Float = 0.5f, decay: Float = 3f): ShortArray =
        tone(0f, seconds, Wave.NOISE, volume, decay)

    fun silence(seconds: Float): ShortArray =
        ShortArray((seconds * SAMPLE_RATE).toInt().coerceAtLeast(1))

    /** Overlays [b] onto [a] starting at [offsetSeconds]; result length fits both. */
    fun mixAt(a: ShortArray, b: ShortArray, offsetSeconds: Float = 0f): ShortArray {
        val offset = (offsetSeconds * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val len = maxOf(a.size, offset + b.size)
        val out = ShortArray(len)
        for (i in 0 until len) {
            var v = 0
            if (i < a.size) v += a[i].toInt()
            val j = i - offset
            if (j in b.indices) v += b[j].toInt()
            out[i] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun mix(vararg parts: ShortArray): ShortArray {
        var out = ShortArray(0)
        for (p in parts) out = mixAt(out, p)
        return out
    }

    /** Concatenates buffers back to back. */
    fun append(vararg parts: ShortArray): ShortArray {
        val total = parts.sumOf { it.size }
        val out = ShortArray(total)
        var off = 0
        for (p in parts) {
            System.arraycopy(p, 0, out, off, p.size)
            off += p.size
        }
        return out
    }

    /** Scales volume. */
    fun scale(a: ShortArray, factor: Float): ShortArray {
        val out = ShortArray(a.size)
        for (i in a.indices) {
            out[i] = (a[i] * factor).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // ---------------------------------------------------------------- WAV I/O

    /** Writes samples as a standard 16-bit mono PCM WAV file. */
    fun writeWav(file: File, samples: ShortArray, sampleRate: Int = SAMPLE_RATE) {
        val dataSize = samples.size * 2
        val header = ByteArray(44)

        fun putStr(off: Int, s: String) {
            for (i in s.indices) header[off + i] = s[i].code.toByte()
        }

        fun putInt(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte()
            header[off + 1] = ((v shr 8) and 0xFF).toByte()
            header[off + 2] = ((v shr 16) and 0xFF).toByte()
            header[off + 3] = ((v shr 24) and 0xFF).toByte()
        }

        fun putShort(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte()
            header[off + 1] = ((v shr 8) and 0xFF).toByte()
        }

        putStr(0, "RIFF")
        putInt(4, 36 + dataSize)
        putStr(8, "WAVE")
        putStr(12, "fmt ")
        putInt(16, 16)            // fmt chunk size
        putShort(20, 1)           // PCM
        putShort(22, 1)           // mono
        putInt(24, sampleRate)
        putInt(28, sampleRate * 2) // byte rate
        putShort(32, 2)           // block align
        putShort(34, 16)          // bits per sample
        putStr(36, "data")
        putInt(40, dataSize)

        FileOutputStream(file).use { out ->
            out.write(header)
            val buf = ByteArray(dataSize)
            for (i in samples.indices) {
                val v = samples[i].toInt()
                buf[i * 2] = (v and 0xFF).toByte()
                buf[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
            }
            out.write(buf)
        }
    }
}
