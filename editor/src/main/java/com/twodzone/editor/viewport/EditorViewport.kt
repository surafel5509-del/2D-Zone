package com.twodzone.editor.viewport

import android.graphics.Paint
import com.twodzone.editor.EditorSession
import com.twodzone.editor.EditorTypes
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
import kotlin.math.abs

/**
 * The 2D scene viewport: renders the edited (detached) tree through the editor
 * camera, draws the grid and gizmos, and implements SELECT (drag), TILE/ERASE
 * (paint) and PAN (single- or two-finger).
 *
 * World→screen mapping mirrors Camera2D: the editor camera is positioned so
 * that [cam].position sits at the viewport centre, i.e.
 * `screen = (world - cam.position) * zoom + viewportCentre`.
 */
class EditorViewport(
    val session: EditorSession,
    val cam: Camera2D
) : Node2D("EditorViewport"), TouchListener {

    val vpX = 250f
    val vpY = 40f
    val vpW = 740f
    val vpH = 500f

    private val vcx get() = vpX + vpW * 0.5f
    private val vcy get() = vpY + vpH * 0.5f

    private val activePointers = HashSet<Int>()
    private var panLastX = 0f
    private var panLastY = 0f
    private var dragNode: Node2D? = null
    private var dragOffX = 0f
    private var dragOffY = 0f
    private var painted = false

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
            // second finger: cancel gesture, switch to pan
            dragNode = null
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
            Tool.SELECT -> {
                val hit = hitTest(wx, wy)
                if (hit != null) {
                    session.select(hit)
                    session.pushUndo()
                    dragNode = hit
                    dragOffX = wx - hit.position.x
                    dragOffY = wy - hit.position.y
                } else {
                    session.select(null)
                }
            }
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
            Tool.SELECT -> {
                val node = dragNode ?: return
                var nx = wx - dragOffX
                var ny = wy - dragOffY
                if (session.snap) {
                    nx = (nx / 8f).toInt() * 8f
                    ny = (ny / 8f).toInt() * 8f
                }
                node.position.set(nx, ny)
                session.dirty = true
            }
            else -> Unit
        }
    }

    override fun onTouchUp(pointerId: Int) {
        activePointers.remove(pointerId)
        if (activePointers.isEmpty()) {
            dragNode = null
        }
    }

    private fun pan(x: Float, y: Float) {
        val dx = (x - panLastX) / cam.zoom
        val dy = (y - panLastY) / cam.zoom
        cam.position.set(cam.position.x - dx, cam.position.y - dy)
        panLastX = x
        panLastY = y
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
        // topmost = last drawn = end of list
        for (i in results.size - 1 downTo 0) {
            val node = results[i]
            if (boundsOf(node, tmpA, tmpB)) {
                if (wx >= tmpA.x && wx <= tmpB.x && wy >= tmpA.y && wy <= tmpB.y) return node
            }
        }
        return null
    }

    /** World-space bounds of a node; false if unknown. */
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
                val s = node.shape
                min.set(g.x - s.halfExtentsX, g.y - s.halfExtentsY)
                max.set(g.x + s.halfExtentsX, g.y + s.halfExtentsY)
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

    /** Z-sorted draw-order walk so hit tests match what the user sees. */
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
        drawTree(r, session.sceneRoot)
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

    /** Marks editor-only the outline of nodes with no rendered art. */
    private fun drawPlaceholder(r: Renderer, node: Node2D) {
        if (hasVisual(node)) return
        val g = node.globalPosition()
        if (boundsOf(node, tmpA, tmpB)) {
            val color = when (node) {
                is Body2D -> Colors.withAlpha(Colors.rgb(255, 120, 120), 0.8f)
                is Area2D -> Colors.withAlpha(Colors.rgb(120, 200, 255), 0.8f)
                is Camera2D -> Colors.withAlpha(Colors.rgb(255, 230, 120), 0.8f)
                is ScriptNode -> Colors.withAlpha(Colors.rgb(190, 140, 255), 0.9f)
                else -> Colors.withAlpha(Colors.WHITE, 0.5f)
            }
            r.drawRectOutline(tmpA.x, tmpA.y, tmpB.x - tmpA.x, tmpB.y - tmpA.y, color, 1.2f / cam.zoom)
            r.drawText(node.name, tmpA.x, tmpA.y - 3f, 8f / cam.zoom, color)
        }
        if (node is Camera2D) {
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

    private fun drawSelectionGizmo(r: Renderer) {
        val node = session.selected as? Node2D ?: return
        if (!boundsOf(node, tmpA, tmpB)) return
        val color = Colors.rgb(255, 180, 60)
        val w = tmpB.x - tmpA.x
        val h = tmpB.y - tmpA.y
        r.drawRectOutline(tmpA.x, tmpA.y, w, h, color, 1.5f / cam.zoom)
        // handles
        val hs = 3f / cam.zoom
        for (hx in floatArrayOf(tmpA.x, tmpB.x)) {
            for (hy in floatArrayOf(tmpA.y, tmpB.y)) {
                r.drawSolidRect(hx - hs, hy - hs, hs * 2, hs * 2, color)
            }
        }
        r.drawText(node.name, tmpA.x, tmpA.y - 6f, 8f / cam.zoom, color)
        r.drawText(
            "(%.0f, %.0f)".format(node.position.x, node.position.y),
            tmpA.x, tmpB.y + 12f, 8f / cam.zoom, color
        )
    }
}
