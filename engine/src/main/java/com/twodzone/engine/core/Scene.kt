package com.twodzone.engine.core

import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.physics.PhysicsWorld2D
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D

/**
 * The root of a node tree. A game is a stack of scenes ([SceneManager]):
 * gameplay scenes, pause overlays, menus, ...
 *
 * Update order per frame: node [process] methods, then physics, then the
 * camera. Render order: world nodes (camera space), then screen-space nodes
 * (HUD/UI), each sorted by [Node2D.zIndex].
 */
abstract class Scene(name: String = "Scene") : Node(name) {

    internal lateinit var gameRef: Game

    override val game: Game
        get() = gameRef

    /** The physics simulation of this scene. */
    val physics = PhysicsWorld2D()

    /** The active camera (world space). May be null (raw world coords). */
    var camera: Camera2D? = null

    /** Background color when [drawsBackground] is true. */
    var backgroundColor: Int = Colors.BLACK

    /** Set false for overlay scenes (pause menus) that show the scene below. */
    var drawsBackground: Boolean = true

    /** When true, scenes below this one on the stack stop updating (paused). */
    var pauseBelow: Boolean = false

    private val freeQueue = ArrayList<Node>()
    private val drawList = ArrayList<Node2D>()

    /** Called once when the scene becomes active (after [Node.onReady]). */
    open fun onEnter() {}

    /** Called when the scene is popped from the stack. */
    open fun onExit() {}

    // ------------------------------------------------------------- internals

    internal fun queueFree(node: Node) {
        freeQueue.add(node)
    }

    internal fun tick(delta: Float) {
        runProcess(delta)
        physics.step(delta)
        camera?.updateCamera(delta)

        if (freeQueue.isNotEmpty()) {
            val toFree = ArrayList(freeQueue)
            freeQueue.clear()
            for (n in toFree) {
                n.removeFromParent()
            }
        }
    }

    internal fun renderScene(renderer: Renderer) {
        if (drawsBackground) {
            renderer.drawDeviceBackground(backgroundColor)
        }

        // World pass (camera space).
        renderer.pushWorld(camera)
        drawList.clear()
        collectDrawables(this, drawList, screenSpace = false)
        drawList.sortBy { it.zIndex }
        for (n in drawList) {
            if (n.visible && n.alpha > 0f) n.draw(renderer)
        }
        if (game.config.debugPhysics) {
            for (body in physics.allBodies) {
                val aabb = body.getAABB()
                renderer.drawRectOutline(
                    aabb.x, aabb.y, aabb.width, aabb.height,
                    when {
                        body is com.twodzone.engine.physics.Area2D -> Colors.CYAN
                        body is com.twodzone.engine.physics.KinematicBody2D -> Colors.GREEN
                        else -> Colors.RED
                    }
                )
            }
        }
        renderer.pop()

        // Screen pass (HUD/UI).
        renderer.pushScreen()
        drawList.clear()
        collectDrawables(this, drawList, screenSpace = true)
        drawList.sortBy { it.zIndex }
        for (n in drawList) {
            if (n.visible && n.alpha > 0f) n.draw(renderer)
        }
        renderer.pop()
    }

    private fun collectDrawables(node: Node, out: MutableList<Node2D>, screenSpace: Boolean) {
        for (child in node.children) {
            if (!child.visible) continue
            if (child is Node2D && child.screenSpace == screenSpace) {
                out.add(child)
            }
            collectDrawables(child, out, screenSpace)
        }
    }
}
