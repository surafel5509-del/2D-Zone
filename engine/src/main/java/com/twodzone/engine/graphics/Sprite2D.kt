package com.twodzone.engine.graphics

import com.twodzone.engine.math.Vector2
import com.twodzone.engine.scene.Node2D

/**
 * Draws a [TextureRegion]. If [size] is (0, 0) the region's native size is used.
 * The sprite is rotated around its origin ([originX]/[originY] fraction of its size).
 */
open class Sprite2D(name: String = "Sprite2D") : Node2D(name), com.twodzone.engine.core.SerializableNode {

    var region: TextureRegion? = null

    /** Registry key for scene serialization (see [AssetRegistry]). */
    var assetKey: String = ""

    /** Draw size in world units; (0, 0) = native region size. */
    val size = Vector2()

    var flipX: Boolean = false
    var flipY: Boolean = false

    /** Pivot as a fraction of the sprite size (0.5, 0.5 = centered). */
    var originX: Float = 0.5f
    var originY: Float = 0.5f

    /** Color multiplied into the sprite (WHITE = no tint). */
    var tint: Int = Colors.WHITE

    val drawWidth: Float
        get() = if (size.x > 0f) size.x else (region?.width?.toFloat() ?: 0f)

    val drawHeight: Float
        get() = if (size.y > 0f) size.y else (region?.height?.toFloat() ?: 0f)

    fun setSize(w: Float, h: Float): Sprite2D {
        size.set(w, h)
        return this
    }

    override fun saveState(obj: org.json.JSONObject) {
        obj.put("assetKey", assetKey)
        obj.put("flipX", flipX)
        obj.put("flipY", flipY)
        obj.put("w", size.x.toDouble())
        obj.put("h", size.y.toDouble())
        obj.put("originX", originX.toDouble())
        obj.put("originY", originY.toDouble())
        obj.put("tint", tint)
    }

    override fun loadState(obj: org.json.JSONObject) {
        assetKey = obj.optString("assetKey", "")
        if (assetKey.isNotEmpty()) region = AssetRegistry.regionFor(assetKey)
        flipX = obj.optBoolean("flipX", false)
        flipY = obj.optBoolean("flipY", false)
        if (obj.has("w") || obj.has("h")) {
            size.set(obj.optDouble("w", 0.0).toFloat(), obj.optDouble("h", 0.0).toFloat())
        }
        originX = obj.optDouble("originX", 0.5).toFloat()
        originY = obj.optDouble("originY", 0.5).toFloat()
        tint = obj.optInt("tint", com.twodzone.engine.graphics.Colors.WHITE)
    }

    /** World-space bounds (unrotated) — useful for overlap checks. */
    fun bounds(): com.twodzone.engine.math.Rect2 {
        val g = globalPosition()
        val gs = globalScale()
        val w = drawWidth * gs.x
        val h = drawHeight * gs.y
        return com.twodzone.engine.math.Rect2(g.x - w * originX, g.y - h * originY, w, h)
    }

    override fun draw(r: Renderer) {
        val reg = region ?: return
        val g = globalPosition()
        val rot = globalRotation()
        val gs = globalScale()
        val w = drawWidth * gs.x
        val h = drawHeight * gs.y
        val ox = w * originX
        val oy = h * originY
        r.drawRegion(
            reg,
            g.x - ox, g.y - oy, w, h,
            rotationRad = rot,
            originX = ox,
            originY = oy,
            flipX = flipX,
            flipY = flipY,
            color = tint,
            alpha = alpha
        )
    }
}
