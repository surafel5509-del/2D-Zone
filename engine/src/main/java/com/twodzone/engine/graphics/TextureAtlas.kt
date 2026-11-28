package com.twodzone.engine.graphics

import android.graphics.Canvas

/**
 * Runtime texture atlas packer (shelf packing): combines many small textures
 * into one large texture so the renderer batches them in a single draw call.
 */
object TextureAtlas {

    class Packed(
        val texture: Texture,
        val regions: List<TextureRegion>
    )

    /**
     * Packs [textures] into one atlas. Regions are returned in the same order
     * as the input textures.
     */
    fun pack(textures: List<Texture>, padding: Int = 1): Packed {
        require(textures.isNotEmpty()) { "Nothing to pack" }

        // Estimate atlas width from the total area.
        var area = 0
        for (t in textures) area += (t.width + padding) * (t.height + padding)
        var atlasW = kotlin.math.ceil(kotlin.math.sqrt(area.toDouble())).toInt()
        atlasW = nextPow2(atlasW.coerceAtLeast(textures.maxOf { it.width + padding }))

        // Shelf packing: tallest first.
        val order = textures.withIndex().sortedByDescending { it.value.height }

        var shelfY = padding
        var shelfH = 0
        var cursorX = padding
        var atlasH = padding

        val rects = Array(textures.size) { IntArray(4) } // x, y, w, h

        for (item in order) {
            val t = item.value
            val w = t.width
            val h = t.height
            if (cursorX + w + padding > atlasW) {
                shelfY += shelfH + padding
                shelfH = 0
                cursorX = padding
            }
            rects[item.index] = intArrayOf(cursorX, shelfY, w, h)
            cursorX += w + padding
            if (h > shelfH) shelfH = h
            if (shelfY + h + padding > atlasH) atlasH = shelfY + h + padding
        }
        atlasH = nextPow2(atlasH)

        // Render into one bitmap.
        val atlasTexture = Texture.create(atlasW, atlasH)
        val canvas = Canvas(atlasTexture.bitmap)
        val regions = ArrayList<TextureRegion>(textures.size)
        for (i in textures.indices) {
            val t = textures[i]
            val r = rects[i]
            canvas.drawBitmap(t.bitmap, r[0].toFloat(), r[1].toFloat(), null)
            regions.add(TextureRegion.of(atlasTexture, r[0], r[1], r[2], r[3]))
        }
        return Packed(atlasTexture, regions)
    }

    private fun nextPow2(v: Int): Int {
        var n = 1
        while (n < v) n = n shl 1
        return n
    }
}
