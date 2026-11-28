package com.twodzone.engine.graphics

/**
 * A 9-slice sprite: draws a region scaled to any size with fixed corners and
 * stretched edges — the standard UI panel/box construction.
 */
class NinePatch(
    val region: TextureRegion,
    val marginLeft: Int,
    val marginTop: Int,
    val marginRight: Int,
    val marginBottom: Int
) {

    fun draw(
        r: Renderer,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int = Colors.WHITE,
        alpha: Float = 1f
    ) {
        val sw = region.width
        val sh = region.height
        val ml = marginLeft.toFloat()
        val mt = marginTop.toFloat()
        val mr = marginRight.toFloat()
        val mb = marginBottom.toFloat()

        // Source slices.
        val cx0 = 0
        val cx1 = marginLeft
        val cx2 = sw - marginRight
        val cy0 = 0
        val cy1 = marginTop
        val cy2 = sh - marginBottom

        // Destination slices.
        val dx0 = x
        val dx1 = x + ml
        val dx2 = x + width - mr
        val dy0 = y
        val dy1 = y + mt
        val dy2 = y + height - mb

        fun slice(sx: Int, sy: Int, swid: Int, shei: Int, dx: Float, dy: Float, dw: Float, dh: Float) {
            if (swid <= 0 || shei <= 0 || dw <= 0f || dh <= 0f) return
            r.drawRegion(region.region(sx, sy, swid, shei), dx, dy, dw, dh, color = color, alpha = alpha)
        }

        // Corners.
        slice(cx0, cy0, marginLeft, marginTop, dx0, dy0, ml, mt)
        slice(cx2, cy0, marginRight, marginTop, dx2, dy0, mr, mt)
        slice(cx0, cy2, marginLeft, marginBottom, dx0, dy2, ml, mb)
        slice(cx2, cy2, marginRight, marginBottom, dx2, dy2, mr, mb)

        // Edges.
        slice(cx1, cy0, sw - marginLeft - marginRight, marginTop, dx1, dy0, dx2 - dx1, mt)
        slice(cx1, cy2, sw - marginLeft - marginRight, marginBottom, dx1, dy2, dx2 - dx1, mb)
        slice(cx0, cy1, marginLeft, sh - marginTop - marginBottom, dx0, dy1, ml, dy2 - dy1)
        slice(cx2, cy1, marginRight, sh - marginTop - marginBottom, dx2, dy1, mr, dy2 - dy1)

        // Center.
        slice(
            cx1, cy1,
            sw - marginLeft - marginRight,
            sh - marginTop - marginBottom,
            dx1, dy1, dx2 - dx1, dy2 - dy1
        )
    }
}
