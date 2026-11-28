package com.twodzone.engine.graphics

import android.graphics.Paint
import android.view.SurfaceHolder
import com.twodzone.engine.core.EngineConfig
import com.twodzone.engine.core.ResizeMode
import com.twodzone.engine.graphics.backend.CanvasBackend
import com.twodzone.engine.graphics.backend.GLBackend
import com.twodzone.engine.graphics.backend.RenderBackend
import com.twodzone.engine.graphics.backend.Viewport
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.math.Vector2

/**
 * The engine's renderer façade: virtual-resolution viewport + camera
 * transforms on top of a pluggable [RenderBackend].
 *
 * Backends:
 *  - **OpenGL ES 2.0** ([GLBackend]): GPU batched rendering (default in AUTO mode)
 *  - **Canvas** ([CanvasBackend]): software fallback, used automatically when
 *    the GL context cannot be created
 *
 * Transform stack contract:
 *  - [beginFrame] / [endFrame] wrap the whole frame
 *  - [pushWorld] / [pop] apply the camera transform (world space)
 *  - [pushScreen] / [pop] apply the viewport transform (virtual screen space)
 */
class Renderer(val config: EngineConfig, private val holder: SurfaceHolder) {

    /** Draw calls issued this frame (for the debug overlay). */
    val drawCalls: Int
        get() = backend?.drawCalls ?: 0

    /** Name of the active backend: "OpenGL" or "Canvas". */
    var backendName: String = "Canvas"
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

    val viewport = Viewport()

    private var backend: RenderBackend? = null

    // ------------------------------------------------------------- viewport

    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        val sx = width / virtualWidth
        val sy = height / virtualHeight
        vpScale = if (config.resizeMode == ResizeMode.STRETCH) {
            Math.max(sx, sy)
        } else {
            Math.min(sx, sy)
        }
        vpOffX = (width - virtualWidth * vpScale) * 0.5f
        vpOffY = (height - virtualHeight * vpScale) * 0.5f
    }

    private var vpScale = 1f
    private var vpOffX = 0f
    private var vpOffY = 0f

    private fun updateViewport() {
        viewport.screenW = screenWidth
        viewport.screenH = screenHeight
        viewport.vpScale = vpScale
        viewport.vpOffX = vpOffX
        viewport.vpOffY = vpOffY
        viewport.virtualW = virtualWidth
        viewport.virtualH = virtualHeight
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

    // -------------------------------------------------------------- backend

    /**
     * Initializes the rendering backend for a (re)created surface.
     * Attempts the OpenGL backend first (unless disabled) and falls back to
     * Canvas rendering if the GL context cannot be created.
     */
    fun initBackend(): Boolean {
        shutdownBackend()
        updateViewport()

        var usedGl = false
        if (config.renderBackend != com.twodzone.engine.core.RenderAPI.CANVAS) {
            val gl = GLBackend(holder)
            val ok = holder.surface?.let { gl.attachSurface(it) } ?: false
            if (ok && gl.isValid) {
                backend = gl
                backendName = "OpenGL"
                usedGl = true
            } else {
                gl.shutdown()
            }
        }
        if (!usedGl) {
            backend = CanvasBackend(holder)
            backendName = "Canvas"
        }
        return usedGl
    }

    fun shutdownBackend() {
        backend?.shutdown()
        backend = null
    }

    // --------------------------------------------------------------- frame

    fun beginFrame() {
        updateViewport()
        backend?.beginFrame(viewport, Colors.BLACK)
    }

    fun endFrame() {
        backend?.endFrame()
    }

    /** Fills the whole device screen (ignores transforms; covers letterbox bars). */
    fun drawDeviceBackground(color: Int) {
        backend?.drawDeviceBackground(color)
    }

    // ---------------------------------------------------------- transforms

    fun pushWorld(camera: Camera2D?) {
        this.camera = camera
        if (camera != null) {
            val halfW = virtualWidth * 0.5f / camera.zoom
            val halfH = virtualHeight * 0.5f / camera.zoom
            viewRect.set(
                camera.renderX - halfW,
                camera.renderY - halfH,
                halfW * 2f,
                halfH * 2f
            )
        } else {
            viewRect.set(0f, 0f, virtualWidth, virtualHeight)
        }
        backend?.pushWorld(viewport, camera)
    }

    fun pushScreen() {
        this.camera = null
        viewRect.set(0f, 0f, virtualWidth, virtualHeight)
        backend?.pushScreen(viewport)
    }

    fun pop() {
        backend?.pop()
    }

    // ------------------------------------------------------------ world<->screen

    fun worldToScreen(wx: Float, wy: Float, out: Vector2): Vector2 {
        val cam = camera
        val vx: Float
        val vy: Float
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

    /**
     * Converts *virtual screen* pixels (the coordinates input events use) to
     * world coordinates through [camera] (or identity without one).
     */
    fun virtualToWorld(vx: Float, vy: Float, camera: Camera2D?, out: Vector2): Vector2 {
        if (camera != null) {
            out.x = camera.renderX + (vx - virtualWidth * 0.5f) / camera.zoom
            out.y = camera.renderY + (vy - virtualHeight * 0.5f) / camera.zoom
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
        val r = region ?: return
        if (width <= 0f || height <= 0f) return
        if (r.texture.bitmap.isRecycled) return
        backend?.drawRegion(
            r.texture, r.srcX, r.srcY, r.srcWidth, r.srcHeight,
            x, y, width, height,
            rotationRad, originX, originY,
            flipX, flipY, color, alpha
        )
    }

    fun drawSolidRect(x: Float, y: Float, width: Float, height: Float, color: Int, alpha: Float = 1f) {
        backend?.drawSolidRect(x, y, width, height, color, alpha)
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
        backend?.drawRectOutline(x, y, width, height, color, strokeWidth, alpha)
    }

    fun drawCircle(x: Float, y: Float, radius: Float, color: Int, alpha: Float = 1f, filled: Boolean = true) {
        backend?.drawCircle(x, y, radius, color, alpha, filled)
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
        backend?.drawLine(x1, y1, x2, y2, color, strokeWidth, alpha)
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
        backend?.drawText(text, x, y, size, color, align, alpha)
    }

    fun measureText(text: String, size: Float): Float {
        return backend?.measureText(text, size) ?: 0f
    }
}
