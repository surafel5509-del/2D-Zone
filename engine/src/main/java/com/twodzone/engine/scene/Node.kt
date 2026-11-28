package com.twodzone.engine.scene

import com.twodzone.engine.core.Game
import com.twodzone.engine.core.Scene

/**
 * Base node of the scene tree (Godot-style). A [Scene] is the root node.
 *
 * Lifecycle:
 *  - [onReady]  when the node enters a running scene tree
 *  - [process]  every frame while [active]
 *  - [onRemoved] when the node leaves the tree
 */
open class Node(var name: String = "Node") {

    /** Free-form editor tag (persisted by SceneIO). */
    var tag: String = "Untagged"

    var parent: Node? = null
        internal set

    private val childList = ArrayList<Node>()
    val children: List<Node> get() = childList

    /** When false, [process] is skipped for this node and its subtree. */
    var active: Boolean = true

    /** Visibility hint (rendering nodes honour it). */
    var visible: Boolean = true

    val scene: Scene?
        get() {
            var n: Node? = this
            while (n != null) {
                if (n is Scene) return n
                n = n.parent
            }
            return null
        }

    /** The game this node belongs to (resolves through the scene root). */
    open val game: Game
        get() {
            var n: Node? = parent
            while (n != null) {
                if (n is Scene) return n.game
                n = n.parent
            }
            error("Node '$name' is not attached to a running Scene")
        }

    // ------------------------------------------------------------------ tree

    fun addChild(node: Node): Node {
        require(node !== this) { "A node cannot be its own child" }
        node.parent?.removeChild(node)
        childList.add(node)
        node.parent = this
        if (scene != null) {
            node.runReady()
        }
        return node
    }

    fun addChildren(vararg nodes: Node): Node {
        for (n in nodes) addChild(n)
        return this
    }

    fun removeChild(node: Node) {
        if (childList.remove(node)) {
            // Notify while the node can still resolve its scene through parents.
            node.runRemoved()
            node.parent = null
        }
    }

    fun removeFromParent() {
        parent?.removeChild(this)
    }

    /** Removes this node at the end of the current frame (safe during callbacks). */
    fun queueFree() {
        scene?.queueFree(this) ?: removeFromParent()
    }

    fun findNode(nodeName: String): Node? {
        if (name == nodeName) return this
        for (child in childList) {
            val found = child.findNode(nodeName)
            if (found != null) return found
        }
        return null
    }

    inline fun <reified T : Node> findNodeOfType(): T? {
        val all = ArrayList<Node>()
        collectSubtree(all)
        for (n in all) {
            if (n is T) return n
        }
        return null
    }

    fun collectSubtree(out: MutableList<Node>) {
        out.add(this)
        for (child in childList) child.collectSubtree(out)
    }

    // ------------------------------------------------------------- lifecycle

    /** Called once when the node (and its subtree) enters a running scene. */
    open fun onReady() {}

    /** Called every frame while [active]. */
    open fun process(delta: Float) {}

    /** Called when the node leaves the tree. */
    open fun onRemoved() {}

    // ------------------------------------------------------------- traversal

    internal fun runReady() {
        onReady()
        for (child in ArrayList(childList)) child.runReady()
    }

    internal fun runProcess(delta: Float) {
        if (!active) return
        process(delta)
        for (child in ArrayList(childList)) child.runProcess(delta)
    }

    internal fun runRemoved() {
        for (child in ArrayList(childList)) child.runRemoved()
        onRemoved()
    }

    internal fun detachChildren() {
        // Lifecycle callbacks were already delivered by runRemoved(); this
        // only breaks references when a scene leaves the stack.
        for (child in ArrayList(childList)) {
            child.parent = null
        }
        childList.clear()
    }
}
