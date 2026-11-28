package com.twodzone.engine.graphics.backend

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.view.Surface
import android.view.SurfaceHolder
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Texture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.IdentityHashMap

/**
 * GPU-accelerated renderer: OpenGL ES 2.0 with automatic sprite batching.
 *
 * All primitives (sprites, rects, lines, circles, text) are batched into
 * indexed triangle lists and flushed only when the texture changes or the
 * buffer fills — a scene of thousands of sprites renders in a handful of draw
 * calls. Text is rasterized once into textures and cached.
 *
 * Vertex colors are premultiplied; blending is premultiplied-alpha.
 */
class GLBackend(private val holder: SurfaceHolder) : RenderBackend {

    companion object {
        private const val MAX_QUADS = 2048
        private const val FLOATS_PER_VERT = 8          // x y u v r g b a
        private const val MAX_VERTS = MAX_QUADS * 4
        private const val MAX_INDICES = MAX_QUADS * 6
        private const val TEXT_CACHE_LIMIT = 192

        private const val VERTEX_SHADER = """
            attribute vec2 a_pos;
            attribute vec2 a_uv;
            attribute vec4 a_color;
            uniform mat4 u_mvp;
            varying vec2 v_uv;
            varying vec4 v_color;
            void main() {
                gl_Position = u_mvp * vec4(a_pos, 0.0, 1.0);
                v_uv = a_uv;
                v_color = a_color;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 v_uv;
            varying vec4 v_color;
            uniform sampler2D u_tex;
            void main() {
                gl_FragColor = texture2D(u_tex, v_uv) * v_color;
            }
        """
    }

    // ------------------------------------------------------------------ state

    private val egl = EGLWindow()
    private var glReady = false

    private var program = 0
    private var aPos = 0
    private var aUv = 0
    private var aColor = 0
    private var uMvp = 0
    private var uTex = 0
    private var whiteTexture = 0

    private val vertexData = FloatArray(MAX_VERTS * FLOATS_PER_VERT)
    private val indexData = ShortArray(MAX_INDICES)
    private val vertexBuffer: java.nio.FloatBuffer =
        ByteBuffer.allocateDirect(vertexData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val indexBuffer: java.nio.ShortBuffer =
        ByteBuffer.allocateDirect(indexData.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer()
    private val mvpArray = FloatArray(16)

    private var vertIndex = 0
    private var indexCount = 0
    private var currentTexture = -1

    private val matrixStack = ArrayList<Matrix32>()
    private val textureIds = IdentityHashMap<Texture, Int>()
    private val textCache = LinkedHashMap<String, TextEntry>(64, 0.75f, true)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
    }

    private var frameOpen = false

    override var drawCalls: Int = 0
        private set

    override val isValid: Boolean
        get() = glReady && egl.isValid

    private class TextEntry(val texId: Int, val width: Float, val height: Float, val baseline: Float)

    // ------------------------------------------------------------ lifecycle

    /** Creates (or re-attaches) the EGL window surface. Safe across recreation. */
    fun attachSurface(surface: Surface): Boolean {
        return try {
            egl.create(surface)
        } catch (_: Exception) {
            false
        }
    }

    override fun shutdown() {
        if (glReady) {
            try {
                if (egl.makeCurrent()) {
                    for (id in textureIds.values) {
                        GLES20.glDeleteTextures(1, intArrayOf(id), 0)
                    }
                    for (entry in textCache.values) {
                        GLES20.glDeleteTextures(1, intArrayOf(entry.texId), 0)
                    }
                    if (whiteTexture != 0) GLES20.glDeleteTextures(1, intArrayOf(whiteTexture), 0)
                    if (program != 0) GLES20.glDeleteProgram(program)
                }
            } catch (_: Exception) {
            }
        }
        textureIds.clear()
        textCache.clear()
        glReady = false
        program = 0
        whiteTexture = 0
        egl.destroy()
    }

    private fun ensureGL(): Boolean {
        if (glReady) return true
        if (!egl.makeCurrent()) return false
        if (program == 0) {
            program = linkProgram()
            if (program == 0) return false
            aPos = GLES20.glGetAttribLocation(program, "a_pos")
            aUv = GLES20.glGetAttribLocation(program, "a_uv")
            aColor = GLES20.glGetAttribLocation(program, "a_color")
            uMvp = GLES20.glGetUniformLocation(program, "u_mvp")
            uTex = GLES20.glGetUniformLocation(program, "u_tex")
            whiteTexture = createTexture(
                Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
                    setPixel(0, 0, android.graphics.Color.WHITE)
                },
                linear = true
            )
            // Fixed pixel -> NDC ortho (y flipped).
            mvpArray.fill(0f)
            mvpArray[0] = 2f
            mvpArray[5] = -2f
            mvpArray[10] = 1f
            mvpArray[15] = 1f
        }
        glReady = true
        return true
    }

    private fun linkProgram(): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vs == 0 || fs == 0) return 0
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, vs)
        GLES20.glAttachShader(p, fs)
        GLES20.glLinkProgram(p)
        val status = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, status, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(p)
            return 0
        }
        return p
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun createTexture(bitmap: Bitmap, linear: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        val filter = if (linear) GLES20.GL_LINEAR else GLES20.GL_NEAREST
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        return ids[0]
    }

    private fun textureFor(texture: Texture): Int {
        val cached = textureIds[texture]
        if (cached != null) return cached
        val id = createTexture(texture.bitmap, linear = false)
        textureIds[texture] = id
        return id
    }

    // ---------------------------------------------------------------- frame

    override fun beginFrame(viewport: Viewport, clearColor: Int) {
        drawCalls = 0
        frameOpen = false
        if (!ensureGL()) return
        if (!egl.makeCurrent()) return

        GLES20.glViewport(0, 0, viewport.screenW, viewport.screenH)
        val a = ((clearColor ushr 24) and 0xFF) / 255f
        val r = ((clearColor shr 16) and 0xFF) / 255f
        val g = ((clearColor shr 8) and 0xFF) / 255f
        val b = (clearColor and 0xFF) / 255f
        GLES20.glClearColor(r, g, b, a)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Pixel -> NDC ortho; per-vertex transforms happen on the CPU.
        mvpArray[0] = 2f / viewport.screenW.coerceAtLeast(1)
        mvpArray[5] = -2f / viewport.screenH.coerceAtLeast(1)
        mvpArray[12] = -1f
        mvpArray[13] = 1f

        vertIndex = 0
        indexCount = 0
        currentTexture = -1
        frameOpen = true
    }

    override fun endFrame() {
        if (!frameOpen) return
        flushBatch()
        egl.swap()
        frameOpen = false
    }

    override fun drawDeviceBackground(color: Int) {
        if (!frameOpen) return
        flushBatch()
        val a = ((color ushr 24) and 0xFF) / 255f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        GLES20.glClearColor(r, g, b, a)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
    }

    // ----------------------------------------------------------- transforms

    override fun pushWorld(viewport: Viewport, camera: Camera2D?) {
        val m = Matrix32()
        m.translate(viewport.vpOffX, viewport.vpOffY)
        m.scale(viewport.vpScale, viewport.vpScale)
        if (camera != null) {
            m.translate(viewport.virtualW * 0.5f, viewport.virtualH * 0.5f)
            m.scale(camera.zoom, camera.zoom)
            m.translate(-camera.renderX, -camera.renderY)
        }
        matrixStack.add(m)
    }

    override fun pushScreen(viewport: Viewport) {
        val m = Matrix32()
        m.translate(viewport.vpOffX, viewport.vpOffY)
        m.scale(viewport.vpScale, viewport.vpScale)
        matrixStack.add(m)
    }

    override fun pop() {
        if (matrixStack.isNotEmpty()) matrixStack.removeAt(matrixStack.size - 1)
    }

    private fun topMatrix(): Matrix32 =
        if (matrixStack.isNotEmpty()) matrixStack[matrixStack.size - 1] else Matrix32()

    // -------------------------------------------------------------- batching

    private fun flushBatch() {
        if (indexCount == 0) return

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpArray, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, currentTexture)
        GLES20.glUniform1i(uTex, 0)

        vertexBuffer.position(0)
        vertexBuffer.put(vertexData, 0, vertIndex * FLOATS_PER_VERT)
        vertexBuffer.position(0)

        val stride = FLOATS_PER_VERT * 4
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        vertexBuffer.position(2)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        vertexBuffer.position(4)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        indexBuffer.position(0)
        indexBuffer.put(indexData, 0, indexCount)
        indexBuffer.position(0)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aUv)
        GLES20.glDisableVertexAttribArray(aColor)

        vertIndex = 0
        indexCount = 0
        drawCalls++
    }

    private fun ensureRoom(verts: Int, indices: Int) {
        if (vertIndex + verts > MAX_VERTS || indexCount + indices > MAX_INDICES) {
            flushBatch()
        }
    }

    private fun bindTexture(texId: Int) {
        if (texId != currentTexture) {
            flushBatch()
            currentTexture = texId
        }
    }

    private val colorTmp = FloatArray(4)

    private fun premultiply(color: Int, alpha: Float) {
        val a = ((color ushr 24) and 0xFF) / 255f * alpha.coerceIn(0f, 1f)
        colorTmp[0] = ((color shr 16) and 0xFF) / 255f * a
        colorTmp[1] = ((color shr 8) and 0xFF) / 255f * a
        colorTmp[2] = (color and 0xFF) / 255f * a
        colorTmp[3] = a
    }

    private fun emitVertex(x: Float, y: Float, u: Float, v: Float) {
        val m = topMatrix()
        val o = vertIndex * FLOATS_PER_VERT
        vertexData[o] = m.applyX(x, y)
        vertexData[o + 1] = m.applyY(x, y)
        vertexData[o + 2] = u
        vertexData[o + 3] = v
        vertexData[o + 4] = colorTmp[0]
        vertexData[o + 5] = colorTmp[1]
        vertexData[o + 6] = colorTmp[2]
        vertexData[o + 7] = colorTmp[3]
        vertIndex++
    }

    /**
     * Emits a quad. Corner order: 0 = (x0,y0), 1 = (x1,y1), 2 = (x2,y2),
     * 3 = (x3,y3) with triangles (0,1,2) and (2,1,3).
     */
    private fun emitQuad(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        u0: Float, v0: Float,
        u1: Float, v1: Float
    ) {
        ensureRoom(4, 6)
        val base = vertIndex
        emitVertex(x0, y0, u0, v0)
        emitVertex(x1, y1, u1, v0)
        emitVertex(x2, y2, u0, v1)
        emitVertex(x3, y3, u1, v1)
        indexData[indexCount++] = base.toShort()
        indexData[indexCount++] = (base + 1).toShort()
        indexData[indexCount++] = (base + 2).toShort()
        indexData[indexCount++] = (base + 2).toShort()
        indexData[indexCount++] = (base + 1).toShort()
        indexData[indexCount++] = (base + 3).toShort()
    }

    private fun emitTriangle(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float
    ) {
        ensureRoom(3, 3)
        val base = vertIndex
        emitVertex(x0, y0, 0f, 0f)
        emitVertex(x1, y1, 0f, 0f)
        emitVertex(x2, y2, 0f, 0f)
        indexData[indexCount++] = base.toShort()
        indexData[indexCount++] = (base + 1).toShort()
        indexData[indexCount++] = (base + 2).toShort()
    }

    // -------------------------------------------------------------- drawing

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
        if (!frameOpen || width <= 0f || height <= 0f) return
        bindTexture(textureFor(texture))
        premultiply(color, alpha)

        val texW = texture.width.toFloat()
        val texH = texture.height.toFloat()
        var u0 = srcX / texW
        var v0 = srcY / texH
        var u1 = (srcX + srcW) / texW
        var v1 = (srcY + srcH) / texH
        if (flipX) { val t = u0; u0 = u1; u1 = t }
        if (flipY) { val t = v0; v0 = v1; v1 = t }

        // Corners around the pivot, rotated in local space.
        val cos = if (rotationRad != 0f) kotlin.math.cos(rotationRad) else 1f
        val sin = if (rotationRad != 0f) kotlin.math.sin(rotationRad) else 0f
        val pivotX = x + originX
        val pivotY = y + originY

        fun corner(dx: Float, dy: Float, out: FloatArray, i: Int) {
            val rx = dx * cos - dy * sin
            val ry = dx * sin + dy * cos
            out[i] = pivotX + rx
            out[i + 1] = pivotY + ry
        }

        val pts = FloatArray(8)
        corner(-originX, -originY, pts, 0)
        corner(width - originX, -originY, pts, 2)
        corner(-originX, height - originY, pts, 4)
        corner(width - originX, height - originY, pts, 6)

        emitQuad(
            pts[0], pts[1], pts[2], pts[3], pts[4], pts[5], pts[6], pts[7],
            u0, v0, u1, v1
        )
    }

    override fun drawSolidRect(x: Float, y: Float, width: Float, height: Float, color: Int, alpha: Float) {
        if (!frameOpen) return
        bindTexture(whiteTexture)
        premultiply(color, alpha)
        emitQuad(x, y, x + width, y, x, y + height, x + width, y + height, 0f, 0f, 1f, 1f)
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
        drawLine(x, y, x + width, y, color, strokeWidth, alpha)
        drawLine(x + width, y, x + width, y + height, color, strokeWidth, alpha)
        drawLine(x + width, y + height, x, y + height, color, strokeWidth, alpha)
        drawLine(x, y + height, x, y, color, strokeWidth, alpha)
    }

    override fun drawCircle(x: Float, y: Float, radius: Float, color: Int, alpha: Float, filled: Boolean) {
        if (!frameOpen || radius <= 0f) return
        if (filled) {
            bindTexture(whiteTexture)
            premultiply(color, alpha)
            val segments = 24
            val step = (Math.PI * 2.0 / segments).toFloat()
            var angle = 0f
            for (i in 0 until segments) {
                val a0 = angle
                val a1 = angle + step
                emitTriangle(
                    x, y,
                    x + kotlin.math.cos(a0) * radius, y + kotlin.math.sin(a0) * radius,
                    x + kotlin.math.cos(a1) * radius, y + kotlin.math.sin(a1) * radius
                )
                angle = a1
            }
        } else {
            val segments = 24
            val step = (Math.PI * 2.0 / segments).toFloat()
            var angle = 0f
            for (i in 0 until segments) {
                val a0 = angle
                val a1 = angle + step
                drawLine(
                    x + kotlin.math.cos(a0) * radius, y + kotlin.math.sin(a0) * radius,
                    x + kotlin.math.cos(a1) * radius, y + kotlin.math.sin(a1) * radius,
                    color, 1.5f, alpha
                )
                angle = a1
            }
        }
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
        if (!frameOpen) return
        bindTexture(whiteTexture)
        premultiply(color, alpha)

        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val half = strokeWidth * 0.5f
        val nx = -dy / len * half
        val ny = dx / len * half

        emitQuad(
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x1 - nx, y1 - ny,
            x2 - nx, y2 - ny,
            0f, 0f, 1f, 1f
        )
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
        if (!frameOpen || text.isEmpty()) return
        val entry = textEntry(text, size, color)
        bindTexture(entry.texId)
        premultiply(android.graphics.Color.WHITE, alpha)

        val pad = 2f
        val x0 = when (align) {
            Paint.Align.LEFT -> x - pad
            Paint.Align.CENTER -> x - entry.width * 0.5f
            Paint.Align.RIGHT -> x - entry.width + pad
        }
        val y0 = y - entry.baseline
        emitQuad(
            x0, y0,
            x0 + entry.width, y0,
            x0, y0 + entry.height,
            x0 + entry.width, y0 + entry.height,
            0f, 0f, 1f, 1f
        )
    }

    override fun measureText(text: String, size: Float): Float {
        textPaint.textSize = size
        return textPaint.measureText(text)
    }

    // ----------------------------------------------------------- text cache

    private fun textEntry(text: String, size: Float, color: Int): TextEntry {
        val key = "$text|$size|$color"
        textCache[key]?.let { return it }

        textPaint.textSize = size
        textPaint.color = color
        textPaint.textAlign = Paint.Align.LEFT

        val textW = kotlin.math.ceil(textPaint.measureText(text).toDouble()).toInt().coerceAtLeast(1)
        val pad = 2
        val w = textW + pad * 2
        val h = kotlin.math.ceil(size * 1.45).toInt().coerceAtLeast(1)
        val baseline = kotlin.math.ceil(size * 1.12).toFloat()

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawText(text, pad.toFloat(), baseline, textPaint)
        val texId = createTexture(bitmap, linear = true)
        bitmap.recycle()

        val entry = TextEntry(texId, w.toFloat(), h.toFloat(), baseline)
        textCache[key] = entry

        if (textCache.size > TEXT_CACHE_LIMIT) {
            val iterator = textCache.entries.iterator()
            var evict = TEXT_CACHE_LIMIT / 2
            while (iterator.hasNext() && evict > 0) {
                GLES20.glDeleteTextures(1, intArrayOf(iterator.next().value.texId), 0)
                iterator.remove()
                evict--
            }
        }
        return entry
    }
}
