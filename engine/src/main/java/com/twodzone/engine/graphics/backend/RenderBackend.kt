package com.twodzone.engine.graphics.backend

import android.graphics.Paint
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Texture

/** The letterbox mapping from virtual screen pixels to device pixels. */
class Viewport {
    var screenW: Int = 0
    var screenH: Int = 0
    var vpScale: Float = 1f
    var vpOffX: Float = 0f
    var vpOffY: Float = 0f
    var virtualW: Float = 480f
    var virtualH: Float = 270f
}

/**
 * A rendering backend. Implementations:
 *  - [CanvasBackend]: software drawing through android.graphics.Canvas
 *  - [GLBackend]: GPU-accelerated OpenGL ES 2.0 with batched quads
 */
interface RenderBackend {

    /** Draw calls issued this frame. */
    val drawCalls: Int

    /** True while the backend can present frames (e.g. EGL surface alive). */
    val isValid: Boolean

    fun beginFrame(viewport: Viewport, clearColor: Int)

    fun endFrame()

    fun pushWorld(viewport: Viewport, camera: Camera2D?)

    fun pushScreen(viewport: Viewport)

    fun pop()

    /** Fills the whole device screen (covers letterbox bars). */
    fun drawDeviceBackground(color: Int)

    fun drawRegion(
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
    )

    fun drawSolidRect(x: Float, y: Float, width: Float, height: Float, color: Int, alpha: Float)

    fun drawRectOutline(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int,
        strokeWidth: Float,
        alpha: Float
    )

    fun drawCircle(x: Float, y: Float, radius: Float, color: Int, alpha: Float, filled: Boolean)

    fun drawLine(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Int,
        strokeWidth: Float,
        alpha: Float
    )

    fun drawText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        align: Paint.Align,
        alpha: Float
    )

    fun measureText(text: String, size: Float): Float

    /** Releases backend resources (GL context, surfaces, caches). */
    fun shutdown()
}
