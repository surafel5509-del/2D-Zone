package com.twodzone.sample.gfx

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.twodzone.engine.graphics.Texture
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural pixel-art generation. Characters/tiles are authored as text
 * "char maps" with a color palette; backgrounds are painted into bitmaps.
 * Everything in this game is generated at runtime — zero binary assets.
 */
object PixelArt {

    /** Builds a [Texture] from rows of palette characters ('.' = transparent). */
    fun sprite(rows: List<String>, palette: Map<Char, Int>): Texture {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val line = rows[y]
            for (x in 0 until line.length) {
                val c = line[x]
                if (c == '.' || c == ' ') continue
                val color = palette[c] ?: continue
                bitmap.setPixel(x, y, color)
            }
        }
        return Texture(bitmap)
    }

    /** Builds a [Texture] by painting with an Android [Canvas]. */
    fun create(w: Int, h: Int, draw: (Canvas, Paint) -> Unit): Texture {
        val texture = Texture.create(w, h)
        val canvas = Canvas(texture.bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        draw(canvas, paint)
        return texture
    }

    /** Deterministic random for reproducible textures. */
    fun seeded(seed: Long): Random = Random(seed)

    // --------------------------------------------------------- backgrounds

    fun skyGradient(width: Int = 32, height: Int = 270): Texture = create(width, height) { canvas, paint ->
        paint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            Color.rgb(94, 156, 232),
            Color.rgb(178, 214, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    fun clouds(width: Int = 256, height: Int = 72): Texture = create(width, height) { canvas, paint ->
        paint.color = Color.argb(200, 255, 255, 255)
        val rnd = seeded(7)
        for (i in 0 until 9) {
            val cx = rnd.nextFloat() * width
            val cy = 12f + rnd.nextFloat() * (height - 30f)
            val s = 8f + rnd.nextFloat() * 14f
            canvas.drawOval(cx - s * 1.8f, cy - s * 0.55f, cx + s * 1.8f, cy + s * 0.55f, paint)
            canvas.drawCircle(cx - s * 0.8f, cy - s * 0.45f, s * 0.7f, paint)
            canvas.drawCircle(cx + s * 0.5f, cy - s * 0.55f, s * 0.85f, paint)
        }
    }

    fun hills(width: Int = 256, height: Int = 96): Texture = create(width, height) { canvas, paint ->
        paint.color = Color.rgb(70, 132, 120)
        val rnd = seeded(21)
        var x = -40f
        while (x < width + 40f) {
            val r = 40f + rnd.nextFloat() * 55f
            canvas.drawCircle(x, height + r * 0.45f, r, paint)
            x += r * 0.9f
        }
        paint.color = Color.rgb(56, 110, 100)
        x = -60f
        while (x < width + 60f) {
            val r = 26f + rnd.nextFloat() * 34f
            canvas.drawCircle(x, height + r * 0.30f, r, paint)
            x += r * 0.75f
        }
    }

    // --------------------------------------------------------------- tiles

    fun tile(width: Int = 16, height: Int = 16, draw: (Canvas, Paint, Random) -> Unit): Texture =
        create(width, height) { canvas, paint ->
            draw(canvas, paint, seeded(42))
        }

    fun grassTile(): Texture = tile { canvas, paint, rnd ->
        // Dirt base with speckles.
        paint.color = Color.rgb(128, 88, 58)
        canvas.drawRect(0f, 0f, 16f, 16f, paint)
        paint.color = Color.rgb(108, 72, 48)
        for (i in 0 until 14) {
            val x = rnd.nextInt(16).toFloat()
            val y = rnd.nextInt(16).toFloat()
            canvas.drawRect(x, y, x + 2f, y + 2f, paint)
        }
        // Grass top with jagged edge.
        paint.color = Color.rgb(92, 176, 88)
        canvas.drawRect(0f, 0f, 16f, 5f, paint)
        for (x in 0 until 16 step 2) {
            val depth = 3 + rnd.nextInt(3)
            canvas.drawRect(x.toFloat(), 4f, x + 2f, 4f + depth, paint)
        }
        paint.color = Color.rgb(130, 210, 120)
        for (i in 0 until 6) {
            val x = rnd.nextInt(15).toFloat()
            canvas.drawRect(x, 0f, x + 2f, 1.6f, paint)
        }
    }

    fun dirtTile(): Texture = tile { canvas, paint, rnd ->
        paint.color = Color.rgb(128, 88, 58)
        canvas.drawRect(0f, 0f, 16f, 16f, paint)
        paint.color = Color.rgb(108, 72, 48)
        for (i in 0 until 18) {
            val x = rnd.nextInt(15).toFloat()
            val y = rnd.nextInt(15).toFloat()
            canvas.drawRect(x, y, x + 2f, y + 2f, paint)
        }
        paint.color = Color.rgb(148, 106, 72)
        for (i in 0 until 10) {
            val x = rnd.nextInt(15).toFloat()
            val y = rnd.nextInt(15).toFloat()
            canvas.drawRect(x, y, x + 1.5f, y + 1.5f, paint)
        }
    }

    fun stoneTile(): Texture = tile { canvas, paint, rnd ->
        paint.color = Color.rgb(124, 124, 138)
        canvas.drawRect(0f, 0f, 16f, 16f, paint)
        paint.color = Color.rgb(102, 102, 116)
        for (i in 0 until 12) {
            val x = rnd.nextInt(15).toFloat()
            val y = rnd.nextInt(15).toFloat()
            canvas.drawRect(x, y, x + 3f, y + 2f, paint)
        }
        paint.color = Color.rgb(148, 148, 162)
        for (i in 0 until 8) {
            val x = rnd.nextInt(15).toFloat()
            val y = rnd.nextInt(15).toFloat()
            canvas.drawRect(x, y, x + 2f, y + 1.5f, paint)
        }
        paint.color = Color.rgb(82, 82, 96)
        canvas.drawLine(2f, 5f, 9f, 7f, paint)
        canvas.drawLine(9f, 7f, 13f, 4f, paint)
        canvas.drawLine(5f, 12f, 11f, 11f, paint)
    }

    fun plankTile(): Texture = tile { canvas, paint, rnd ->
        paint.color = Color.rgb(168, 120, 72)
        canvas.drawRect(0f, 0f, 16f, 16f, paint)
        paint.color = Color.rgb(140, 96, 56)
        for (i in 0 until 6) {
            val y = 2f + i * 2.5f
            canvas.drawRect(0f, y, 16f, y + 1f, paint)
        }
        paint.color = Color.rgb(196, 148, 96)
        canvas.drawRect(0f, 0f, 16f, 2f, paint)
        paint.color = Color.rgb(110, 76, 44)
        canvas.drawRect(0f, 14f, 16f, 16f, paint)
    }

    fun spikeTile(): Texture = create(16, 16) { canvas, paint ->
        paint.color = Color.rgb(90, 90, 104)
        for (i in 0 until 2) {
            val x0 = (i * 8).toFloat()
            canvas.drawCircle(x0 + 4f, 16f, 6f, paint)
        }
        paint.color = Color.rgb(168, 168, 182)
        for (i in 0 until 2) {
            val x0 = (i * 8).toFloat()
            val path = android.graphics.Path()
            path.moveTo(x0 + 1f, 16f)
            path.lineTo(x0 + 4f, 3f)
            path.lineTo(x0 + 7f, 16f)
            path.close()
            canvas.drawPath(path, paint)
        }
        paint.color = Color.rgb(220, 220, 232)
        for (i in 0 until 2) {
            val x0 = (i * 8).toFloat()
            canvas.drawRect(x0 + 3.6f, 5f, x0 + 4.4f, 12f, paint)
        }
    }

    // -------------------------------------------------------------- pieces

    /**
     * A gold coin frame. [phase] in 0..1 rotates the coin (horizontal squash).
     */
    fun coinFrame(phase: Float): Texture = create(8, 8) { canvas, paint ->
        val w = (abs(sin(phase * Math.PI.toFloat())) * 2.6f + 0.9f)
        paint.color = Color.rgb(214, 148, 24)
        canvas.drawOval(4f - w - 0.7f, 0.7f, 4f + w + 0.7f, 7.3f, paint)
        paint.color = Color.rgb(247, 196, 42)
        canvas.drawOval(4f - w, 1.2f, 4f + w, 6.8f, paint)
        if (w > 1.8f) {
            paint.color = Color.rgb(255, 236, 150)
            canvas.drawRect(3.3f, 2.2f, 4.3f, 5.8f, paint)
        }
    }

    fun heart(full: Boolean): Texture {
        val rows = listOf(
            ".kk..kk.",
            "khhkkhhk",
            "khhhhhhk",
            "khhhhhhk",
            ".khhhhk.",
            "..khhk..",
            "...kk...",
            "........"
        )
        val palette = mapOf(
            'k' to (if (full) Color.rgb(130, 24, 40) else Color.rgb(44, 44, 54)),
            'h' to (if (full) Color.rgb(226, 64, 76) else Color.rgb(70, 70, 82))
        )
        return sprite(rows, palette)
    }

    fun flag(): Texture = create(24, 32) { canvas, paint ->
        paint.color = Color.rgb(120, 120, 134)
        canvas.drawRect(3f, 0f, 6f, 32f, paint)
        paint.color = Color.rgb(80, 80, 92)
        canvas.drawRect(3f, 0f, 4.2f, 32f, paint)
        paint.color = Color.rgb(240, 240, 248)
        canvas.drawCircle(4.5f, 2.5f, 2.6f, paint)
        val path = android.graphics.Path()
        path.moveTo(6f, 5f)
        path.lineTo(22f, 10f)
        path.lineTo(6f, 15f)
        path.close()
        paint.color = Color.rgb(226, 64, 76)
        canvas.drawPath(path, paint)
        paint.color = Color.rgb(255, 214, 90)
        canvas.drawRect(6f, 8.6f, 18f, 9.8f, paint)
    }

    fun checkpoint(): Texture = create(16, 24) { canvas, paint ->
        paint.color = Color.rgb(110, 110, 122)
        canvas.drawRect(7f, 0f, 9f, 24f, paint)
        paint.color = Color.rgb(80, 200, 120)
        canvas.drawRect(2f, 2f, 7f, 11f, paint)
        paint.color = Color.rgb(120, 235, 160)
        canvas.drawRect(2f, 2f, 5f, 5f, paint)
    }

    fun crate(): Texture = create(14, 14) { canvas, paint ->
        paint.color = Color.rgb(150, 102, 60)
        canvas.drawRect(0f, 0f, 14f, 14f, paint)
        paint.color = Color.rgb(120, 80, 46)
        canvas.drawRect(0f, 0f, 14f, 1.5f, paint)
        canvas.drawRect(0f, 12.5f, 14f, 14f, paint)
        canvas.drawRect(0f, 0f, 1.5f, 14f, paint)
        canvas.drawRect(12.5f, 0f, 14f, 14f, paint)
        paint.color = Color.rgb(168, 120, 74)
        canvas.drawRect(2f, 2f, 12f, 3.5f, paint)
        canvas.drawRect(2f, 10.5f, 12f, 12f, paint)
        paint.color = Color.rgb(120, 80, 46)
        canvas.drawLine(2f, 2f, 12f, 12f, paint)
        canvas.drawLine(12f, 2f, 2f, 12f, paint)
    }
}
