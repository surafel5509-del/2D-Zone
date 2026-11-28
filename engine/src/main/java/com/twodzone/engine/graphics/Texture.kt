package com.twodzone.engine.graphics

import android.graphics.Bitmap

/** A bitmap texture. Wraps an android Bitmap created by the asset pipeline. */
class Texture(val bitmap: Bitmap) {
    val width: Int get() = bitmap.width
    val height: Int get() = bitmap.height

    companion object {
        fun create(width: Int, height: Int): Texture =
            Texture(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888))
    }
}

/**
 * A rectangular sub-region of a [Texture] (sprite-sheet frame, atlas cell, ...).
 */
class TextureRegion(
    val texture: Texture,
    val srcX: Int,
    val srcY: Int,
    val srcWidth: Int,
    val srcHeight: Int
) {
    val width: Int get() = srcWidth
    val height: Int get() = srcHeight

    fun region(x: Int, y: Int, w: Int, h: Int): TextureRegion =
        TextureRegion(texture, srcX + x, srcY + y, w, h)

    companion object {
        fun of(texture: Texture): TextureRegion =
            TextureRegion(texture, 0, 0, texture.width, texture.height)

        fun of(texture: Texture, x: Int, y: Int, w: Int, h: Int): TextureRegion =
            TextureRegion(texture, x, y, w, h)
    }
}
