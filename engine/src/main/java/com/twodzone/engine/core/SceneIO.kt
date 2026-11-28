package com.twodzone.engine.core

import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.ui.UIButton
import com.twodzone.engine.ui.UIPanel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Nodes that persist custom properties through [SceneIO] implement this.
 */
interface SerializableNode {
    fun saveState(obj: JSONObject)
    fun loadState(obj: JSONObject)
}

/**
 * JSON serialization of node trees — save/load levels, UI layouts or
 * prefabs built at runtime.
 *
 * Register your own node types:
 * ```
 * SceneIO.register("Enemy") { Enemy() }
 * ```
 * Standard engine nodes (Node2D, TextLabel, UIPanel, UIButton) are registered
 * automatically.
 */
object SceneIO {

    private val factories = HashMap<String, () -> Node>()
    private val typeNames = HashMap<Class<*>, String>()

    init {
        register("Node2D") { Node2D() }
        register("TextLabel") { TextLabel() }
        register("UIPanel") { UIPanel() }
        register("UIButton") { UIButton() }
    }

    fun register(type: String, factory: () -> Node) {
        factories[type] = factory
        try {
            typeNames[factory()::class.java] = type
        } catch (_: Exception) {
        }
    }

    // ---------------------------------------------------------------- save

    fun save(node: Node): JSONObject {
        val obj = JSONObject()
        obj.put("type", typeNameOf(node))
        obj.put("name", node.name)
        obj.put("tag", node.tag)
        obj.put("visible", node.visible)
        obj.put("active", node.active)
        if (node is Node2D) {
            obj.put("x", node.position.x.toDouble())
            obj.put("y", node.position.y.toDouble())
            obj.put("rotation", node.rotation.toDouble())
            obj.put("scaleX", node.scale.x.toDouble())
            obj.put("scaleY", node.scale.y.toDouble())
            obj.put("zIndex", node.zIndex)
            obj.put("alpha", node.alpha.toDouble())
            obj.put("screenSpace", node.screenSpace)
        }
        if (node is SerializableNode) {
            node.saveState(obj)
        }
        if (node.children.isNotEmpty()) {
            val arr = JSONArray()
            for (child in node.children) {
                arr.put(save(child))
            }
            obj.put("children", arr)
        }
        return obj
    }

    fun saveToFile(file: File, node: Node) {
        file.writeText(save(node).toString(2))
    }

    // ---------------------------------------------------------------- load

    fun load(obj: JSONObject): Node? {
        val type = obj.optString("type", "")
        val factory = factories[type] ?: return null
        val node = factory()
        node.name = obj.optString("name", node.name)
        node.tag = obj.optString("tag", "Untagged")
        node.visible = obj.optBoolean("visible", true)
        node.active = obj.optBoolean("active", true)
        if (node is Node2D) {
            node.position.set(
                obj.optDouble("x", 0.0).toFloat(),
                obj.optDouble("y", 0.0).toFloat()
            )
            node.rotation = obj.optDouble("rotation", 0.0).toFloat()
            node.scale.set(
                obj.optDouble("scaleX", 1.0).toFloat(),
                obj.optDouble("scaleY", 1.0).toFloat()
            )
            node.zIndex = obj.optInt("zIndex", 0)
            node.alpha = obj.optDouble("alpha", 1.0).toFloat()
            node.screenSpace = obj.optBoolean("screenSpace", false)
        }
        if (node is SerializableNode) {
            node.loadState(obj)
        }
        val children = obj.optJSONArray("children")
        if (children != null) {
            for (i in 0 until children.length()) {
                val childObj = children.optJSONObject(i) ?: continue
                val child = load(childObj) ?: continue
                node.addChild(child)
            }
        }
        return node
    }

    fun loadFromFile(file: File): Node? {
        return try {
            load(JSONObject(file.readText()))
        } catch (_: Exception) {
            null
        }
    }

    private fun typeNameOf(node: Node): String {
        var cls: Class<*>? = node.javaClass
        while (cls != null) {
            val name = typeNames[cls]
            if (name != null) return name
            cls = cls.superclass
        }
        return node.javaClass.simpleName
    }
}
