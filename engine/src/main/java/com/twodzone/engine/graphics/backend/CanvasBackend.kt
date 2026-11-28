package com.twodzone.engine.graphics.backend

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.view.SurfaceHolder
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Texture
import com.twodzone.engine.math.Mathf

/**
 * Software renderer: draws with android.graphics.Canvas on the SurfaceView's
 * surface. Reliable everywhere; used automatically when the OpenGL backend
 * cannot initialize.
 */
class CanvasBackend(private val holder: SurfaceHolder) : RenderBackend {

    override var drawCalls: Int = 0
        private set

    override var isValid: Boolean = true

    private var canvas: Canvas? = null

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }
    private val matrix = Matrix()
    private val srcRect = Rect()
    private val dstRect = RectF()

    // ------------------------------------------------------------ frame

    override fun beginFrame(viewport: Viewport, clearColor: Int) {
        drawCalls = 0
        canvas = try {
            holder.lockCanvas()
        } catch (_: Exception) {
            null
        }
        canvas?.drawColor(clearColor)
    }

    override fun endFrame() {
        val c = canvas ?: return
        canvas = null
        try {
            holder.unlockCanvasAndPost(c)
        } catch (_: Exception) {
        }
    }

    override fun drawDeviceBackground(color: Int) {
        canvas?.drawColor(color)
    }

    // ------------------------------------------------------- transforms

    override fun pushWorld(viewport: Viewport, camera: Camera2D?) {
        val c = canvas ?: return
        c.save()
        c.translate(viewport.vpOffX, viewport.vpOffY)
        c.scale(viewport.vpScale, viewport.vpScale)
        if (camera != null) {
            c.translate(viewport.virtualW * 0.5f, viewport.virtualH * 0.5f)
            c.scale(camera.zoom, camera.zoom)
            c.translate(-camera.renderX, -camera.renderY)
        }
    }

    override fun pushScreen(viewport: Viewport) {
        val c = canvas ?: return
        c.save()
        c.translate(viewport.vpOffX, viewport.vpOffY)
        c.scale(viewport.vpScale, viewport.vpScale)
    }

    override fun pop() {
        canvas?.restore()
    }

    // ---------------------------------------------------------- drawing

    override fun drawRegion(
        texture: Texture,
        srcX: Int,
        srcY: Int,
        srcW: Int,
        srcH: Int,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        rotationRad: Float,
        originX: Float,
        originY: Float,
        flipX: Boolean,
        flipY: Boolean,
        color: Int,
        alpha: Float
    ) {
        val c = canvas ?: return
        val bitmap = texture.bitmap
        if (bitmap.isRecycled) return

        bitmapPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        bitmapPaint.colorFilter = if (color != com.twodzone.engine.graphics.Colors.WHITE) {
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

        srcRect.set(srcX, srcY, srcX + srcW, srcY + srcH)
        dstRect.set(0f, 0f, width, height)

        c.save()
        c.concat(matrix)
        c.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)
        c.restore()
        drawCalls++
    }

    override fun drawSolidRect(x: Float, y: Float, width: Float, height: Float, color: Int, alpha: Float) {
        val c = canvas ?: return
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color
        fillPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        fillPaint.colorFilter = null
        c.drawRect(x, y, x + width, y + height, fillPaint)
        drawCalls++
    }

    override fun drawRectOutline(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int,
        strokeWidth: Float,
        alpha: Float
    ) {
        val c = canvas ?: return
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        strokePaint.strokeWidth = strokeWidth
        strokePaint.colorFilter = null
        c.drawRect(x, y, x + width, y + height, strokePaint)
        drawCalls++
    }

    override fun drawCircle(x: Float, y: Float, radius: Float, color: Int, alpha: Float, filled: Boolean) {
        val c = canvas ?: return
        val paint = if (filled) fillPaint else strokePaint
        paint.style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
        paint.color = color
        paint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        paint.colorFilter = null
        if (!filled) paint.strokeWidth = 1.5f
        c.drawCircle(x, y, radius, paint)
        drawCalls++
    }

    override fun drawLine(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Int,
        strokeWidth: Float,
        alpha: Float
    ) {
        val c = canvas ?: return
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        strokePaint.strokeWidth = strokeWidth
        strokePaint.colorFilter = null
        c.drawLine(x1, y1, x2, y2, strokePaint)
        drawCalls++
    }

    override fun drawText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        align: Paint.Align,
        alpha: Float
    ) {
        val c = canvas ?: return
        textPaint.style = Paint.Style.FILL
        textPaint.textSize = size
        textPaint.textAlign = align
        textPaint.color = color
        textPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        textPaint.colorFilter = null
        c.drawText(text, x, y, textPaint)
        drawCalls++
    }

    override fun measureText(text: String, size: Float): Float {
        textPaint.textSize = size
        return textPaint.measureText(text)
    }

    override fun shutdown() {
        canvas = null
    }
}
