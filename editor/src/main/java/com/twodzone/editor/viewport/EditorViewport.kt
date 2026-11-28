package com.twodzone.editor.viewport

import com.twodzone.editor.EditorSession
import com.twodzone.editor.Tool
import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.graphics.Sprite2D
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.input.TouchListener
import com.twodzone.engine.math.Vector2
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.script.ScriptNode
import com.twodzone.engine.ui.UIButton
import com.twodzone.engine.ui.UIPanel
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * The 2D scene viewport: renders the edited (detached) tree through the editor
 * camera, draws the grid, world axes, camera bounds and transform gizmos
 * (move arrows / rotate ring / scale handles), and implements the tools.
 *
 * World→screen mapping mirrors Camera2D: the editor camera is positioned so
 * that [cam].position sits at the viewport centre, i.e.
 * `screen = (world - cam.position) * zoom + viewportCentre`.
 */
class EditorViewport(
    val session: EditorSession,
    val cam: Camera2D
) : Node2D("EditorViewport"), TouchListener {

    val vpX = 270f
    val vpY = 46f
    val vpW = 700f
    val vpH = 474f

    private val vcx get() = vpX + vpW * 0.5f
    private val vcy get() = vpY + vpH * 0.5f

    private enum class Drag { NONE, MOVE_FREE, MOVE_X, MOVE_Y, ROTATE, SCALE }

    private val activePointers = HashSet<Int>()
    private var panLastX = 0f
    private var panLastY = 0f

    private var dragMode = Drag.NONE
    private var dragNode: Node2D? = null
    private var dragOffX = 0f
    private var dragOffY = 0f
    private var painted = false

    private var rotateStart = 0f
    private var rotateBase = 0f
    private var scaleStartDist = 0f
    private var scaleBaseX = 1f
    private var scaleBaseY = 1f

    private val tmpA = Vector2()
    private val tmpB = Vector2()

    override fun onReady() {
        super.onReady()
        game.input.addTouchListener(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.game?.input?.removeTouchListener(this)
    }

    // ------------------------------------------------------------ camera math

    fun worldToScreenX(wx: Float): Float = (wx - cam.position.x) * cam.zoom + vcx
    fun worldToScreenY(wy: Float): Float = (wy - cam.position.y) * cam.zoom + vcy
    fun screenToWorldX(sx: Float): Float = (sx - vcx) / cam.zoom + cam.position.x
    fun screenToWorldY(sy: Float): Float = (sy - vcy) / cam.zoom + cam.position.y

    fun centreOn(wx: Float, wy: Float) {
        cam.position.set(wx, wy)
    }

    fun zoomBy(factor: Float) {
        cam.zoom = (cam.zoom * factor).coerceIn(0.15f, 6f)
    }

    private fun inViewport(x: Float, y: Float): Boolean =
        x >= vpX && x <= vpX + vpW && y >= vpY && y <= vpY + vpH

    // -------------------------------------------------------------- touch UI

    override fun onTouchDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (!inViewport(x, y)) return false
        activePointers.add(pointerId)

        if (activePointers.size >= 2) {
            dragMode = Drag.NONE
            panLastX = x
            panLastY = y
            return true
        }

        val wx = screenToWorldX(x)
        val wy = screenToWorldY(y)

        when (session.tool) {
            Tool.PAN -> {
                panLastX = x
                panLastY = y
            }
            Tool.TILE -> {
                painted = false
                paintAt(wx, wy, erase = false)
            }
            Tool.ERASE -> {
                painted = false
                paintAt(wx, wy, erase = true)
            }
            Tool.MOVE -> beginMove(wx, wy, x, y)
            Tool.ROTATE -> beginRotate(wx, wy)
            Tool.SCALE -> beginScale(wx, wy)
        }
        return true
    }

    override fun onTouchMove(pointerId: Int, x: Float, y: Float) {
        if (!activePointers.contains(pointerId)) return

        if (activePointers.size >= 2 || session.tool == Tool.PAN) {
            pan(x, y)
            return
        }

        val wx = screenToWorldX(x)
        val wy = screenToWorldY(y)

        when (session.tool) {
            Tool.TILE -> paintAt(wx, wy, erase = false)
            Tool.ERASE -> paintAt(wx, wy, erase = true)
            Tool.MOVE -> {
                val node = dragNode ?: return
                when (dragMode) {
                    Drag.MOVE_X -> node.position.x = snapIt(wx - dragOffX)
                    Drag.MOVE_Y -> node.position.y = snapIt(wy - dragOffY)
                    Drag.MOVE_FREE -> {
                        node.position.x = snapIt(wx - dragOffX)
                        node.position.y = snapIt(wy - dragOffY)
                    }
                    else -> Unit
                }
                if (dragMode != Drag.NONE) session.dirty = true
            }
            Tool.ROTATE -> {
                val node = dragNode ?: return
                if (dragMode == Drag.ROTATE) {
                    val angle = atan2(
                        (wy - node.position.y).toDouble(),
                        (wx - node.position.x).toDouble()
                    )
                    node.rotation = rotateBase + (angle - rotateStart).toFloat()
                    session.dirty = true
                }
            }
            Tool.SCALE -> {
                val node = dragNode ?: return
                if (dragMode == Drag.SCALE) {
                    val dx = wx - node.position.x
                    val dy = wy - node.position.y
                    val dist = sqrt(dx * dx + dy * dy)
                    val factor = (dist / scaleStartDist).coerceIn(0.05f, 40f)
                    node.scale.x = scaleBaseX * factor
                    node.scale.y = scaleBaseY * factor
                    session.dirty = true
                }
            }
            else -> Unit
        }
    }

    override fun onTouchUp(pointerId: Int) {
        activePointers.remove(pointerId)
        if (activePointers.isEmpty()) {
            dragMode = Drag.NONE
            dragNode = null
        }
    }

    private fun snapIt(v: Float): Float =
        if (session.snap) (v / 8f).toInt() * 8f else v

    private fun pan(x: Float, y: Float) {
        val dx = (x - panLastX) / cam.zoom
        val dy = (y - panLastY) / cam.zoom
        cam.position.set(cam.position.x - dx, cam.position.y - dy)
        panLastX = x
        panLastY = y
    }

    // ---------------------------------------------------------- tool gestures

    private fun beginMove(wx: Float, wy: Float, sx: Float, sy: Float) {
        val node = session.selected as? Node2D
        dragMode = Drag.NONE

        // gizmo arrows take priority over hit-testing
        if (node != null) {
            val px = worldToScreenX(node.position.x)
            val py = worldToScreenY(node.position.y)
            val arrowLen = 64f
            if (sx >= px && sx <= px + arrowLen && sy >= py - 10f && sy <= py + 10f) {
                dragMode = Drag.MOVE_X
                dragNode = node
                dragOffX = wx - node.position.x
                dragOffY = wy - node.position.y
                session.pushUndo()
                return
            }
            if (sy <= py && sy >= py - arrowLen && sx >= px - 10f && sx <= px + 10f) {
                dragMode = Drag.MOVE_Y
                dragNode = node
                dragOffX = wx - node.position.x
                dragOffY = wy - node.position.y
                session.pushUndo()
                return
            }
        }

        val hit = hitTest(wx, wy)
        if (hit != null) {
            session.select(hit)
            session.pushUndo()
            dragMode = Drag.MOVE_FREE
            dragNode = hit
            dragOffX = wx - hit.position.x
            dragOffY = wy - hit.position.y
        } else {
            session.select(null)
        }
    }

    private fun beginRotate(wx: Float, wy: Float) {
        val node = session.selected as? Node2D
        dragMode = Drag.NONE
        if (node == null) return
        val distScreen = sqrt(
            (worldToScreenX(wx) - worldToScreenX(node.position.x)).let { it * it } +
                (worldToScreenY(wy) - worldToScreenY(node.position.y)).let { it * it }
        )
        // ring at 60px radius, or handle at the ring edge
        if (distScreen > 44f && distScreen < 80f) {
            session.pushUndo()
            dragMode = Drag.ROTATE
            dragNode = node
            rotateStart = atan2(
                (wy - node.position.y).toDouble(),
                (wx - node.position.x).toDouble()
            ).toFloat()
            rotateBase = node.rotation
        } else {
            val hit = hitTest(wx, wy)
            if (hit != null) session.select(hit)
        }
    }

    private fun beginScale(wx: Float, wy: Float) {
        val node = session.selected as? Node2D
        dragMode = Drag.NONE
        if (node == null) {
            val hit = hitTest(wx, wy)
            if (hit != null) session.select(hit)
            return
        }
        boundsOf(node, tmpA, tmpB)
        val sx = worldToScreenX(wx)
        val sy = worldToScreenY(wy)
        val corners = arrayOf(
            floatArrayOf(worldToScreenX(tmpA.x), worldToScreenY(tmpA.y)),
            floatArrayOf(worldToScreenX(tmpB.x), worldToScreenY(tmpA.y)),
            floatArrayOf(worldToScreenX(tmpA.x), worldToScreenY(tmpB.y)),
            floatArrayOf(worldToScreenX(tmpB.x), worldToScreenY(tmpB.y))
        )
        for (corner in corners) {
            val dx = sx - corner[0]
            val dy = sy - corner[1]
            if (dx * dx + dy * dy < 16f * 16f) {
                session.pushUndo()
                dragMode = Drag.SCALE
                dragNode = node
                val sdx = wx - node.position.x
                val sdy = wy - node.position.y
                scaleStartDist = sqrt(sdx * sdx + sdy * sdy).coerceAtLeast(0.001f)
                scaleBaseX = node.scale.x
                scaleBaseY = node.scale.y
                return
            }
        }
        val hit = hitTest(wx, wy)
        if (hit != null) {
            session.select(hit)
        }
    }

    // -------------------------------------------------------------- tile paint

    private fun targetMap(): TileMap? {
        val sel = session.selected
        if (sel is TileMap) return sel
        if (sel != null) return findTileMap(sel)
        return findTileMap(session.sceneRoot)
    }

    private fun findTileMap(node: Node): TileMap? {
        if (node is TileMap) return node
        for (child in node.children) {
            val found = findTileMap(child)
            if (found != null) return found
        }
        return null
    }

    private fun paintAt(wx: Float, wy: Float, erase: Boolean) {
        val map = targetMap() ?: return
        if (!painted) {
            session.pushUndo()
            painted = true
        }
        val cx = map.worldToCellX(wx)
        val cy = map.worldToCellY(wy)
        if (cx < 0 || cx >= map.columns || cy < 0 || cy >= map.rows) return
        val newId = if (erase) 0 else session.brush
        if (map.getTile(cx, cy) != newId) {
            map.setTile(cx, cy, newId)
            session.dirty = true
        }
    }

    // -------------------------------------------------------------- hit tests

    private fun hitTest(wx: Float, wy: Float): Node2D? {
        val results = ArrayList<Node2D>()
        collectVisible(session.sceneRoot, results)
        for (i in results.size - 1 downTo 0) {
            val node = results[i]
            if (boundsOf(node, tmpA, tmpB)) {
                if (wx >= tmpA.x && wx <= tmpB.x && wy >= tmpA.y && wy <= tmpB.y) return node
            }
        }
        return null
    }

    private fun boundsOf(node: Node2D, min: Vector2, max: Vector2): Boolean {
        val g = node.globalPosition()
        return when (node) {
            is Sprite2D -> {
                val rect = node.bounds()
                min.set(rect.x, rect.y)
                max.set(rect.x + rect.width, rect.y + rect.height)
                true
            }
            is TileMap -> {
                min.set(node.position.x, node.position.y)
                max.set(node.position.x + node.columns * node.cellSize, node.position.y + node.rows * node.cellSize)
                true
            }
            is TextLabel -> {
                val w = scene?.game?.renderer?.measureText(node.text, node.fontSize) ?: 80f
                min.set(g.x, g.y - node.fontSize * node.scale.y)
                max.set(g.x + w * node.scale.x, g.y + 4f * node.scale.y)
                true
            }
            is UIPanel -> {
                min.set(node.position.x - node.width * 0.5f, node.position.y - node.height * 0.5f)
                max.set(node.position.x + node.width * 0.5f, node.position.y + node.height * 0.5f)
                true
            }
            is UIButton -> {
                min.set(node.position.x - node.width * 0.5f, node.position.y - node.height * 0.5f)
                max.set(node.position.x + node.width * 0.5f, node.position.y + node.height * 0.5f)
                true
            }
            is Body2D -> {
                min.set(g.x - node.shape.halfExtentsX, g.y - node.shape.halfExtentsY)
                max.set(g.x + node.shape.halfExtentsX, g.y + node.shape.halfExtentsY)
                true
            }
            is Area2D -> {
                min.set(g.x - node.shape.halfExtentsX, g.y - node.shape.halfExtentsY)
                max.set(g.x + node.shape.halfExtentsX, g.y + node.shape.halfExtentsY)
                true
            }
            is ScriptNode -> {
                min.set(g.x - node.shapeWidth, g.y - node.shapeHeight)
                max.set(g.x + node.shapeWidth, g.y + node.shapeHeight)
                true
            }
            else -> {
                min.set(g.x - 8f, g.y - 8f)
                max.set(g.x + 8f, g.y + 8f)
                true
            }
        }
    }

    private fun collectVisible(node: Node, out: MutableList<Node2D>) {
        if (node is Node2D && node.visible && node !== session.sceneRoot) {
            out.add(node)
        }
        val children = node.children
        val sorted = if (children.size > 1) {
            val copy = ArrayList(children)
            copy.sortedBy { if (it is Node2D) it.zIndex else 0 }
        } else children
        for (child in sorted) {
            collectVisible(child, out)
        }
    }

    // ------------------------------------------------------------------ draw

    override fun draw(r: Renderer) {
        if (session.gridVisible) drawGrid(r)
        drawAxes(r)
        drawTree(r, session.sceneRoot)
        drawCameraBounds(r)
        drawSelectionGizmo(r)
    }

    private fun drawGrid(r: Renderer) {
        val x0 = screenToWorldX(vpX)
        val x1 = screenToWorldX(vpX + vpW)
        val y0 = screenToWorldY(vpY)
        val y1 = screenToWorldY(vpY + vpH)
        val step = 16f
        val stroke = 1f / cam.zoom
        val minor = Colors.withAlpha(Colors.WHITE, 0.07f)
        val major = Colors.withAlpha(Colors.WHITE, 0.16f)

        var x = (x0 / step).toInt() * step
        while (x <= x1) {
            val isMajor = x % 64f == 0f
            r.drawLine(x, y0, x, y1, if (isMajor) major else minor, stroke)
            x += step
        }
        var y = (y0 / step).toInt() * step
        while (y <= y1) {
            val isMajor = y % 64f == 0f
            r.drawLine(x0, y, x1, y, if (isMajor) major else minor, stroke)
            y += step
        }
    }

    /** World origin axes — red X, green Y. */
    private fun drawAxes(r: Renderer) {
        val x0 = screenToWorldX(vpX)
        val x1 = screenToWorldX(vpX + vpW)
        val y0 = screenToWorldY(vpY)
        val y1 = screenToWorldY(vpY + vpH)
        val stroke = 1.5f / cam.zoom
        r.drawLine(x0, 0f, x1, 0f, Colors.withAlpha(Colors.rgb(255, 90, 90), 0.5f), stroke)
        r.drawLine(0f, y0, 0f, y1, Colors.withAlpha(Colors.rgb(110, 230, 110), 0.5f), stroke)
    }

    /** White outline of each Camera2D's view rect. */
    private fun drawCameraBounds(r: Renderer) {
        val cams = ArrayList<Camera2D>()
        collectCameras(session.sceneRoot, cams)
        val config = game.config
        for (camera in cams) {
            if (!camera.visible) continue
            val w = config.virtualWidth / camera.zoom
            val h = config.virtualHeight / camera.zoom
            r.drawRectOutline(
                camera.position.x - w * 0.5f, camera.position.y - h * 0.5f,
                w, h,
                Colors.withAlpha(Colors.WHITE, 0.7f), 1.5f / cam.zoom
            )
        }
    }

    private fun collectCameras(node: Node, out: MutableList<Camera2D>) {
        if (node is Camera2D) out.add(node)
        for (child in node.children) collectCameras(child, out)
    }

    private fun drawTree(r: Renderer, node: Node) {
        if (node !== session.sceneRoot && node is Node2D) {
            if (node.visible && !node.screenSpace) {
                drawPlaceholder(r, node)
                node.draw(r)
            }
        }
        val children = node.children
        val sorted = if (children.size > 1) {
            val copy = ArrayList(children)
            copy.sortedBy { if (it is Node2D) it.zIndex else 0 }
        } else children
        for (child in sorted) {
            drawTree(r, child)
        }
    }

    private fun drawPlaceholder(r: Renderer, node: Node2D) {
        if (hasVisual(node)) return
        if (boundsOf(node, tmpA, tmpB)) {
            val color = when (node) {
                is Area2D -> Colors.withAlpha(Colors.rgb(120, 200, 255), 0.8f)
                is Body2D -> Colors.withAlpha(Colors.rgb(255, 120, 120), 0.8f)
                is Camera2D -> Colors.withAlpha(Colors.rgb(255, 230, 120), 0.8f)
                else -> Colors.withAlpha(Colors.WHITE, 0.5f)
            }
            r.drawRectOutline(tmpA.x, tmpA.y, tmpB.x - tmpA.x, tmpB.y - tmpA.y, color, 1.2f / cam.zoom)
            r.drawText(node.name, tmpA.x, tmpA.y - 3f, 8f / cam.zoom, color)
        }
        if (node is Camera2D) {
            val g = node.globalPosition()
            r.drawLine(g.x - 10f, g.y, g.x + 10f, g.y, Colors.rgb(255, 230, 120), 1.2f / cam.zoom)
            r.drawLine(g.x, g.y - 10f, g.x, g.y + 10f, Colors.rgb(255, 230, 120), 1.2f / cam.zoom)
        }
    }

    private fun hasVisual(node: Node2D): Boolean = when (node) {
        is Sprite2D -> node.region != null
        is AnimatedSprite2D -> true
        is TileMap -> true
        is TextLabel -> true
        is UIPanel -> true
        is UIButton -> true
        is ScriptNode -> false
        else -> false
    }

    // ------------------------------------------------------------- gizmos

    private fun drawSelectionGizmo(r: Renderer) {
        val node = session.selected as? Node2D ?: return
        val stroke = 1.5f / cam.zoom
        val color = Colors.rgb(255, 180, 60)

        if (boundsOf(node, tmpA, tmpB)) {
            r.drawRectOutline(tmpA.x, tmpA.y, tmpB.x - tmpA.x, tmpB.y - tmpA.y, color, stroke)
        }

        when (session.tool) {
            Tool.MOVE -> drawMoveGizmo(r, node)
            Tool.ROTATE -> drawRotateGizmo(r, node)
            Tool.SCALE -> drawScaleGizmo(r, node)
            else -> Unit
        }

        // name + position label
        if (boundsOf(node, tmpA, tmpB)) {
            r.drawText(node.name, tmpA.x, tmpA.y - 6f, 8f / cam.zoom, color)
            r.drawText(
                "(%.0f, %.0f)".format(node.position.x, node.position.y),
                tmpA.x, tmpB.y + 12f, 8f / cam.zoom, color
            )
        }
    }

    /** Red X arrow + green Y arrow from the node origin. */
    private fun drawMoveGizmo(r: Renderer, node: Node2D) {
        val px = node.position.x
        val py = node.position.y
        val len = 48f / cam.zoom
        val stroke = 2.5f / cam.zoom
        val red = Colors.rgb(255, 80, 80)
        val green = Colors.rgb(90, 220, 90)

        r.drawLine(px, py, px + len, py, red, stroke)
        r.drawLine(px + len, py, px + len - 9f / cam.zoom, py - 5f / cam.zoom, red, stroke)
        r.drawLine(px + len, py, px + len - 9f / cam.zoom, py + 5f / cam.zoom, red, stroke)

        r.drawLine(px, py, px, py - len, green, stroke)
        r.drawLine(px, py - len, px - 5f / cam.zoom, py - len + 9f / cam.zoom, green, stroke)
        r.drawLine(px, py - len, px + 5f / cam.zoom, py - len + 9f / cam.zoom, green, stroke)

        r.drawSolidRect(px - 4f / cam.zoom, py - 4f / cam.zoom, 8f / cam.zoom, 8f / cam.zoom, Colors.WHITE)
    }

    private fun drawRotateGizmo(r: Renderer, node: Node2D) {
        val radius = 60f / cam.zoom
        val px = node.position.x
        val py = node.position.y
        val ring = Colors.withAlpha(Colors.rgb(120, 200, 255), 0.9f)
        val segments = 40
        val stroke = 1.5f / cam.zoom
        var prevX = px + radius
        var prevY = py
        for (i in 1..segments) {
            val a = i * 2.0 * Math.PI / segments
            val x = px + radius * kotlin.math.cos(a).toFloat()
            val y = py + radius * kotlin.math.sin(a).toFloat()
            r.drawLine(prevX, prevY, x, y, ring, stroke)
            prevX = x
            prevY = y
        }
        // handle at the current angle
        val angle = node.rotation
        val hx = px + radius * kotlin.math.cos(angle.toDouble()).toFloat()
        val hy = py + radius * kotlin.math.sin(angle.toDouble()).toFloat()
        r.drawSolidRect(hx - 5f / cam.zoom, hy - 5f / cam.zoom, 10f / cam.zoom, 10f / cam.zoom, ring)
        r.drawText("%.0f°".format(node.rotation * 180f / Math.PI.toFloat()), px + radius + 8f / cam.zoom, py, 9f / cam.zoom, ring)
    }

    private fun drawScaleGizmo(r: Renderer, node: Node2D) {
        if (!boundsOf(node, tmpA, tmpB)) return
        val s = 6f / cam.zoom
        val white = Colors.rgb(240, 240, 240)
        for (hx in floatArrayOf(tmpA.x, tmpB.x)) {
            for (hy in floatArrayOf(tmpA.y, tmpB.y)) {
                r.drawSolidRect(hx - s, hy - s, s * 2, s * 2, white)
            }
        }
    }
}
