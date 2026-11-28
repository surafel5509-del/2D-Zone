package com.twodzone.engine.graphics

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.twodzone.engine.core.EngineConfig
import com.twodzone.engine.core.ResizeMode
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.math.Vector2

/**
 * Canvas-based renderer with a virtual-resolution viewport and camera
 * transforms. All engine drawing goes through this class.
 *
 * Transform stack contract:
 *  - [beginFrame] / [endFrame] wrap the whole frame
 *  - [pushWorld] / [pop] apply the camera transform (world space)
 *  - [pushScreen] / [pop] apply the viewport transform (virtual screen space)
 */
class Renderer(val config: EngineConfig) {

    private lateinit var canvas: Canvas

    /** Draw calls issued this frame (for the debug overlay). */
    var drawCalls: Int = 0
        private set

    /** The camera currently applied by [pushWorld], if any. */
    var camera: Camera2D? = null
        private set

    /** World-space rectangle currently visible (for culling). */
    val viewRect = Rect2()

    /** Device screen size in pixels. */
    var screenWidth: Int = 0
        private set
    var screenHeight: Int = 0
        private set

    /** Virtual screen size (game resolution). */
    val virtualWidth: Float get() = config.virtualWidth.toFloat()
    val virtualHeight: Float get() = config.virtualHeight.toFloat()

    // Letterbox mapping device pixels -> virtual pixels.
    private var vpScale = 1f
    private var vpOffX = 0f
    private var vpOffY = 0f

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }
    private val matrix = Matrix()
    private val srcRect = Rect()
    private val dstRect = RectF()

    // ------------------------------------------------------------- viewport

    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        val sx = width / virtualWidth
        val sy = height / virtualHeight
        vpScale = if (config.resizeMode == ResizeMode.STRETCH) {
            // Non-uniform: emulate by min scale (uniform) + letterbox still looks
            // better for pixel art; STRETCH fills the screen using max scale and
            // lets drawing overflow be clipped.
            Math.max(sx, sy)
        } else {
            Math.min(sx, sy)
        }
        vpOffX = (width - virtualWidth * vpScale) * 0.5f
        vpOffY = (height - virtualHeight * vpScale) * 0.5f
    }

    /** Converts device screen pixels to virtual screen pixels. */
    fun deviceToVirtual(dx: Float, dy: Float, out: Vector2): Vector2 {
        out.x = (dx - vpOffX) / vpScale
        out.y = (dy - vpOffY) / vpScale
        return out
    }

    /** Converts virtual screen pixels to device screen pixels. */
    fun virtualToDevice(vx: Float, vy: Float, out: Vector2): Vector2 {
        out.x = vpOffX + vx * vpScale
        out.y = vpOffY + vy * vpScale
        return out
    }

    // --------------------------------------------------------------- frame

    fun beginFrame(canvas: Canvas) {
        this.canvas = canvas
        drawCalls = 0
        canvas.drawColor(Colors.BLACK)
    }

    fun endFrame() {
        // Nothing to finalize with Canvas rendering; kept for symmetry/backends.
    }

    /** Fills the whole device screen (ignores transforms; covers letterbox bars). */
    fun drawDeviceBackground(color: Int) {
        canvas.drawColor(color)
    }

    // ---------------------------------------------------------- transforms

    fun pushWorld(camera: Camera2D?) {
        canvas.save()
        this.camera = camera
        canvas.translate(vpOffX, vpOffY)
        canvas.scale(vpScale, vpScale)
        if (camera != null) {
            val zoomX = camera.zoom
            val zoomY = camera.zoom
            canvas.translate(virtualWidth * 0.5f, virtualHeight * 0.5f)
            canvas.scale(zoomX, zoomY)
            canvas.translate(-camera.renderX, -camera.renderY)

            val halfW = virtualWidth * 0.5f / zoomX
            val halfH = virtualHeight * 0.5f / zoomY
            viewRect.set(camera.renderX - halfW, camera.renderY - halfH, halfW * 2f, halfH * 2f)
        } else {
            viewRect.set(0f, 0f, virtualWidth, virtualHeight)
        }
    }

    fun pushScreen() {
        canvas.save()
        this.camera = null
        canvas.translate(vpOffX, vpOffY)
        canvas.scale(vpScale, vpScale)
        viewRect.set(0f, 0f, virtualWidth, virtualHeight)
    }

    fun pop() {
        canvas.restore()
    }

    // ------------------------------------------------------------ world<->screen

    fun worldToScreen(wx: Float, wy: Float, out: Vector2): Vector2 {
        val cam = camera
        var vx: Float
        var vy: Float
        if (cam != null) {
            vx = virtualWidth * 0.5f + cam.zoom * (wx - cam.renderX)
            vy = virtualHeight * 0.5f + cam.zoom * (wy - cam.renderY)
        } else {
            vx = wx
            vy = wy
        }
        out.x = vpOffX + vx * vpScale
        out.y = vpOffY + vy * vpScale
        return out
    }

    fun screenToWorld(sx: Float, sy: Float, out: Vector2): Vector2 {
        val vx = (sx - vpOffX) / vpScale
        val vy = (sy - vpOffY) / vpScale
        val cam = camera
        if (cam != null) {
            out.x = cam.renderX + (vx - virtualWidth * 0.5f) / cam.zoom
            out.y = cam.renderY + (vy - virtualHeight * 0.5f) / cam.zoom
        } else {
            out.x = vx
            out.y = vy
        }
        return out
    }

    // --------------------------------------------------------------- drawing

    /**
     * Draws a texture region into the rect (x, y, width, height), optionally
     * rotated around (x + originX, y + originY) and/or flipped.
     */
    fun drawRegion(
        region: TextureRegion?,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        rotationRad: Float = 0f,
        originX: Float = width * 0.5f,
        originY: Float = height * 0.5f,
        flipX: Boolean = false,
        flipY: Boolean = false,
        color: Int = Colors.WHITE,
        alpha: Float = 1f
    ) {
        if (region == null || width <= 0f || height <= 0f) return
        val bitmap = region.texture.bitmap
        if (bitmap.isRecycled) return

        bitmapPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        bitmapPaint.colorFilter = if (color != Colors.WHITE) {
            PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY)
        } else {
            null
        }

        matrix.reset()
        matrix.postTranslate(-originX, -originY)
        if (flipX || flipY) {
            matrix.postScale(if (flipX) -1f else 1f, if (flipY) -1f else 1f)
        }
        if (rotationRad != 0f) {
            matrix.postRotate(Mathf.radToDeg(rotationRad))
        }
        matrix.postTranslate(x + originX, y + originY)

        srcRect.set(region.srcX, region.srcY, region.srcX + region.srcWidth, region.srcY + region.srcHeight)
        dstRect.set(0f, 0f, width, height)

        canvas.save()
        canvas.concat(matrix)
        canvas.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)
        canvas.restore()
        drawCalls++
    }

    fun drawSolidRect(x: Float, y: Float, width: Float, height: Float, color: Int, alpha: Float = 1f) {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color
        fillPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        fillPaint.colorFilter = null
        canvas.drawRect(x, y, x + width, y + height, fillPaint)
        drawCalls++
    }

    fun drawRectOutline(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int,
        strokeWidth: Float = 1f,
        alpha: Float = 1f
    ) {
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        strokePaint.strokeWidth = strokeWidth
        strokePaint.colorFilter = null
        canvas.drawRect(x, y, x + width, y + height, strokePaint)
        drawCalls++
    }

    fun drawCircle(x: Float, y: Float, radius: Float, color: Int, alpha: Float = 1f, filled: Boolean = true) {
        val paint = if (filled) fillPaint else strokePaint
        paint.style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
        paint.color = color
        paint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        paint.colorFilter = null
        if (!filled) paint.strokeWidth = 1.5f
        canvas.drawCircle(x, y, radius, paint)
        drawCalls++
    }

    fun drawLine(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Int,
        strokeWidth: Float = 1f,
        alpha: Float = 1f
    ) {
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        strokePaint.strokeWidth = strokeWidth
        strokePaint.colorFilter = null
        canvas.drawLine(x1, y1, x2, y2, strokePaint)
        drawCalls++
    }

    fun drawText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        align: Paint.Align = Paint.Align.LEFT,
        alpha: Float = 1f
    ) {
        textPaint.style = Paint.Style.FILL
        textPaint.textSize = size
        textPaint.textAlign = align
        textPaint.color = color
        textPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        textPaint.colorFilter = null
        canvas.drawText(text, x, y, textPaint)
        drawCalls++
    }

    fun measureText(text: String, size: Float): Float {
        textPaint.textSize = size
        return textPaint.measureText(text)
    }
}
