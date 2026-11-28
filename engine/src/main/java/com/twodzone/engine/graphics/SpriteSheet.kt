package com.twodzone.engine.graphics

/**
 * Slices a [Texture] into uniform frames (row-major) for animation strips.
 */
class SpriteSheet(
    val texture: Texture,
    val frameWidth: Int,
    val frameHeight: Int,
    val spacing: Int = 0,
    val margin: Int = 0
) {
    val columns: Int = maxOf(1, (texture.width - margin + spacing) / (frameWidth + spacing))
    val rows: Int = maxOf(1, (texture.height - margin + spacing) / (frameHeight + spacing))
    val frameCount: Int get() = columns * rows

    /** Frame by linear index (row-major). */
    fun region(index: Int): TextureRegion {
        val col = index % columns
        val row = index / columns
        return region(col, row)
    }

    /** Frame at grid position. */
    fun region(col: Int, row: Int): TextureRegion {
        val x = margin + col * (frameWidth + spacing)
        val y = margin + row * (frameHeight + spacing)
        return TextureRegion.of(texture, x, y, frameWidth, frameHeight)
    }

    /** A full row of frames. */
    fun row(row: Int, count: Int = columns): List<TextureRegion> {
        val list = ArrayList<TextureRegion>(count)
        for (c in 0 until count) list.add(region(c, row))
        return list
    }

    /** All frames. */
    fun all(): List<TextureRegion> {
        val list = ArrayList<TextureRegion>(frameCount)
        for (i in 0 until frameCount) list.add(region(i))
        return list
    }
}
