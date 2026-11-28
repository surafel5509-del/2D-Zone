package com.twodzone.engine.graphics

import android.graphics.Color

/** Common colors (ARGB ints) used by the engine and games built on it. */
object Colors {
    val WHITE: Int = Color.rgb(255, 255, 255)
    val BLACK: Int = Color.rgb(0, 0, 0)
    val TRANSPARENT: Int = Color.TRANSPARENT
    val RED: Int = Color.rgb(230, 57, 70)
    val GREEN: Int = Color.rgb(42, 157, 84)
    val BLUE: Int = Color.rgb(38, 110, 214)
    val YELLOW: Int = Color.rgb(247, 196, 42)
    val ORANGE: Int = Color.rgb(243, 146, 55)
    val PURPLE: Int = Color.rgb(128, 72, 160)
    val CYAN: Int = Color.rgb(64, 224, 208)
    val GRAY: Int = Color.rgb(128, 128, 128)
    val DARK_GRAY: Int = Color.rgb(48, 48, 56)
    val LIGHT_GRAY: Int = Color.rgb(200, 200, 208)

    fun rgb(r: Int, g: Int, b: Int): Int = Color.rgb(r, g, b)

    fun argb(a: Int, r: Int, g: Int, b: Int): Int = Color.argb(a, r, g, b)

    fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        return (a shl 24) or (color and 0x00FFFFFF)
    }

    /** Lerps each channel between two colors. */
    fun lerp(a: Int, b: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        val ar = (a shr 16) and 0xFF; val ag = (a shr 8) and 0xFF; val ab = a and 0xFF
        val br = (b shr 16) and 0xFF; val bg = (b shr 8) and 0xFF; val bb = b and 0xFF
        val r = (ar + (br - ar) * tt).toInt()
        val g = (ag + (bg - ag) * tt).toInt()
        val bl = (ab + (bb - ab) * tt).toInt()
        return Color.rgb(r, g, bl)
    }
}
