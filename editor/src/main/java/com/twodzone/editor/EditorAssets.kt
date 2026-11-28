package com.twodzone.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import com.twodzone.engine.graphics.AssetRegistry
import com.twodzone.engine.graphics.Texture
import com.twodzone.engine.graphics.TextureRegion

/**
 * Procedural editor assets: a palette of tile skins drawn pixel-by-pixel at
 * startup (zero binary assets, like everything in 2D-Zone).
 */
object EditorAssets {

    /** Tile skins usable in the editor palette, keyed `tile.<name>`. */
    val tileKeys = listOf(
        "tile.grass", "tile.dirt", "tile.stone", "tile.wood",
        "tile.water", "tile.sand", "tile.brick", "tile.ice"
    )

    /** Solid-ness presets matching the skins (brick/stone/wood/ice solid). */
    fun isSolid(key: String): Boolean = when (key) {
        "tile.stone", "tile.wood", "tile.brick", "tile.ice", "tile.dirt" -> true
        else -> false
    }

    fun isOneWay(key: String): Boolean = key == "tile.wood"

    lateinit var tileRegions: List<TextureRegion>
        private set

    fun init() {
        val regions = ArrayList<TextureRegion>()
        for (key in tileKeys) {
            val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            paintTile(bitmap, key)
            val region = TextureRegion.of(Texture(bitmap))
            regions.add(region)
            val captured = region
            AssetRegistry.register(key) { captured }
        }
        tileRegions = regions
    }

    private fun paintTile(bitmap: Bitmap, key: String) {
        val c = Canvas(bitmap)
        val p = Paint()
        p.style = Paint.Style.FILL

        val base = when (key) {
            "tile.grass" -> AColor.rgb(96, 170, 70)
            "tile.dirt" -> AColor.rgb(130, 92, 60)
            "tile.stone" -> AColor.rgb(128, 132, 140)
            "tile.wood" -> AColor.rgb(150, 110, 66)
            "tile.water" -> AColor.rgb(60, 120, 210)
            "tile.sand" -> AColor.rgb(222, 202, 128)
            "tile.brick" -> AColor.rgb(170, 80, 64)
            else -> AColor.rgb(170, 210, 235) // ice
        }
        c.drawRect(0f, 0f, 16f, 16f, p.apply { color = base })

        // texture noise
        p.color = darken(base, 0.85f)
        for (i in 0 until 10) {
            val x = ((i * 7 + key.length * 3) % 16).toFloat()
            val y = ((i * 11 + key.length * 5) % 16).toFloat()
            c.drawRect(x, y, x + 2f, y + 2f, p)
        }
        p.color = lighten(base, 1.12f)
        for (i in 0 until 5) {
            val x = ((i * 13 + key.length * 7) % 14).toFloat()
            val y = ((i * 5 + key.length * 2) % 14).toFloat()
            c.drawRect(x, y, x + 2f, y + 2f, p)
        }

        when (key) {
            "tile.grass" -> {
                // grass top highlight
                p.color = AColor.rgb(140, 210, 96)
                c.drawRect(0f, 0f, 16f, 3f, p)
            }
            "tile.brick" -> {
                p.color = AColor.rgb(220, 210, 195)
                for (row in 0 until 2) {
                    val y = row * 8f
                    c.drawRect(0f, y, 16f, y + 1f, p)
                    val off = if (row % 2 == 0) 0f else 8f
                    for (bx in 0..1) {
                        val x = off + bx * 8f
                        if (x < 16f) c.drawRect(x, y, x + 1f, y + 8f, p)
                    }
                }
            }
            "tile.wood" -> {
                p.color = darken(base, 0.75f)
                for (gy in intArrayOf(3, 8, 13)) {
                    c.drawRect(0f, gy.toFloat(), 16f, gy + 1f, p)
                }
            }
            "tile.water" -> {
                p.color = lighten(base, 1.25f)
                c.drawRect(0f, 2f, 7f, 3f, p)
                c.drawRect(9f, 6f, 16f, 7f, p)
                c.drawRect(2f, 11f, 10f, 12f, p)
            }
            "tile.stone" -> {
                p.color = darken(base, 0.8f)
                c.drawRect(0f, 7f, 16f, 8f, p)
                c.drawRect(7f, 0f, 8f, 16f, p)
            }
            else -> Unit
        }

        // frame
        p.style = Paint.Style.STROKE
        p.color = darken(base, 0.7f)
        p.strokeWidth = 1f
        c.drawRect(0.5f, 0.5f, 15.5f, 15.5f, p)
    }

    private fun darken(color: Int, f: Float): Int = AColor.rgb(
        (AColor.red(color) * f).toInt().coerceIn(0, 255),
        (AColor.green(color) * f).toInt().coerceIn(0, 255),
        (AColor.blue(color) * f).toInt().coerceIn(0, 255)
    )

    private fun lighten(color: Int, f: Float): Int = AColor.rgb(
        (AColor.red(color) * f).toInt().coerceIn(0, 255),
        (AColor.green(color) * f).toInt().coerceIn(0, 255),
        (AColor.blue(color) * f).toInt().coerceIn(0, 255)
    )
}
