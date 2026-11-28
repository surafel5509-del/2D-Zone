package com.twodzone.editor

import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.core.SerializableNode
import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Sprite2D
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.graphics.TileSet
import com.twodzone.engine.graphics.AssetRegistry
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.KinematicBody2D
import com.twodzone.engine.physics.RigidBody2D
import com.twodzone.engine.physics.StaticBody2D
import com.twodzone.engine.scene.Node
import com.twodzone.engine.scene.Node2D
import com.twodzone.engine.script.ScriptNode
import com.twodzone.engine.ui.UIButton
import com.twodzone.engine.ui.UIPanel
import kotlin.math.PI

/**
 * Editor-side knowledge of engine node types: which types can be created from
 * the Add-Node menu, how they are registered with [SceneIO], and which
 * properties the Inspector exposes for each.
 */
object EditorTypes {

    /** One inspector row. */
    sealed class Prop(open val label: String) {
        class Num(
            override val label: String,
            val get: () -> Float,
            val set: (Float) -> Unit,
            val step: Float = 1f
        ) : Prop(label)

        class Bool(
            override val label: String,
            val get: () -> Boolean,
            val set: (Boolean) -> Unit
        ) : Prop(label)

        class Text(
            override val label: String,
            val get: () -> String,
            val set: (String) -> Unit
        ) : Prop(label)

        class Choice(
            override val label: String,
            val options: List<String>,
            val get: () -> Int,
            val set: (Int) -> Unit
        ) : Prop(label)
    }

    /** Display name → factory, shown in the Add-Node dialog. */
    val creatable = LinkedHashMap<String, () -> Node>()

    fun init() {
        // Register engine types with SceneIO (so scenes round-trip) and with
        // the Add-Node menu.
        fun <T : Node> reg(name: String, factory: () -> T) {
            SceneIO.register(name, factory)
            creatable[name] = factory
        }

        reg("Node2D") { Node2D() }
        reg("Sprite2D") { Sprite2D() }
        reg("AnimatedSprite2D") { AnimatedSprite2D() }
        reg("TextLabel") { TextLabel() }
        reg("TileMap") { TileMap().also { applyDefaultTileSet(it) } }
        reg("StaticBody2D") { StaticBody2D("StaticBody2D").also { it.shape = CollisionShape.Box(16f, 16f) } }
        reg("KinematicBody2D") { KinematicBody2D("KinematicBody2D").also { it.shape = CollisionShape.Box(8f, 8f) } }
        reg("RigidBody2D") { RigidBody2D("RigidBody2D").also { it.shape = CollisionShape.Box(8f, 8f) } }
        reg("Area2D") { Area2D("Area2D").also { it.shape = CollisionShape.Box(8f, 8f) } }
        reg("Camera2D") { Camera2D() }
        reg("UIButton") { UIButton() }
        reg("UIPanel") { UIPanel() }
        reg("ScriptNode") { ScriptNode() }
    }

    /** Gives a TileMap a full procedural palette (used by new + loaded maps). */
    fun applyDefaultTileSet(map: TileMap) {
        val ts = TileSet()
        for (key in EditorAssets.tileKeys) {
            ts.add(
                AssetRegistry.regionFor(key),
                solid = EditorAssets.isSolid(key),
                oneWay = EditorAssets.isOneWay(key),
                hazard = false,
                key = key
            )
        }
        map.tileSet = ts
    }

    fun displayNameOf(node: Node): String {
        val type = node::class.java.simpleName
        return if (node.name == type) type else "${node.name}  ($type)"
    }

    // ---------------------------------------------------------------- inspector

    /** Builds the property list for [node] (shared by the Inspector panel). */
    fun propsFor(node: Node): List<Prop> {
        val props = ArrayList<Prop>()

        props.add(Prop.Text("name", { node.name }, { }))
        props.add(Prop.Bool("visible", { node.visible }, { node.visible = it }))
        props.add(Prop.Bool("active", { node.active }, { node.active = it }))

        if (node is Node2D) {
            props.add(Prop.Num("x", { node.position.x }, { node.position.x = it }, 2f))
            props.add(Prop.Num("y", { node.position.y }, { node.position.y = it }, 2f))
            props.add(
                Prop.Num(
                    "rotation°",
                    { (node.rotation * 180f / PI).toFloat() },
                    { node.rotation = it * PI.toFloat() / 180f },
                    5f
                )
            )
            props.add(Prop.Num("scale x", { node.scale.x }, { node.scale.x = it }, 0.1f))
            props.add(Prop.Num("scale y", { node.scale.y }, { node.scale.y = it }, 0.1f))
            props.add(Prop.Num("z-index", { node.zIndex.toFloat() }, { node.zIndex = it.toInt() }))
            props.add(Prop.Num("alpha", { node.alpha }, { node.alpha = it.coerceIn(0f, 1f) }, 0.1f))
            props.add(Prop.Bool("screen space", { node.screenSpace }, { node.screenSpace = it }))
        }

        when (node) {
            is Sprite2D -> {
                props.add(Prop.Bool("flip x", { node.flipX }, { node.flipX = it }))
                props.add(Prop.Bool("flip y", { node.flipY }, { node.flipY = it }))
                val keys = AssetRegistry.keys()
                props.add(
                    Prop.Choice(
                        "texture",
                        listOf("(none)") + keys,
                        {
                            val i = keys.indexOf(node.assetKey)
                            if (i < 0) 0 else i + 1
                        },
                        { index ->
                            node.assetKey = if (index <= 0) "" else keys[index - 1]
                            node.region =
                                if (node.assetKey.isEmpty()) null
                                else AssetRegistry.regionFor(node.assetKey)
                        }
                    )
                )
            }
            is TextLabel -> {
                props.add(Prop.Text("text", { node.text }, { node.text = it }))
                props.add(Prop.Num("font size", { node.fontSize }, { node.fontSize = it }, 1f))
                props.add(Prop.Num("shadow", { node.shadow }, { node.shadow = it }, 0.5f))
            }
            is TileMap -> {
                props.add(Prop.Num("cell size", { node.cellSize }, { node.cellSize = it.coerceAtLeast(4f) }, 2f))
            }
            is Camera2D -> {
                props.add(Prop.Num("zoom", { node.zoom }, { node.zoom = it.coerceAtLeast(0.05f) }, 0.1f))
            }
            is ScriptNode -> {
                props.add(Prop.Text("code", { node.code }, { node.code = it }))
                props.add(Prop.Num("half width", { node.shapeWidth }, { node.shapeWidth = it; node.shape = CollisionShape.Box(it, node.shapeHeight) }, 2f))
                props.add(Prop.Num("half height", { node.shapeHeight }, { node.shapeHeight = it; node.shape = CollisionShape.Box(node.shapeWidth, it) }, 2f))
                props.add(Prop.Num("gravity", { node.gravityScale }, { node.gravityScale = it }, 0.1f))
            }
            is KinematicBody2D -> {
                bodyProps(node, props)
            }
            is RigidBody2D -> {
                bodyProps(node, props)
            }
            is StaticBody2D -> {
                props.add(Prop.Num("move vx", { node.velocity.x }, { node.velocity.x = it }, 5f))
                props.add(Prop.Num("move vy", { node.velocity.y }, { node.velocity.y = it }, 5f))
            }
        }
        return props
    }

    private fun bodyProps(body: com.twodzone.engine.physics.Body2D, props: ArrayList<Prop>) {
        props.add(Prop.Num("half width", { body.shape.halfExtentsX }, {
            body.shape = CollisionShape.Box(it, body.shape.halfExtentsY)
        }, 2f))
        props.add(Prop.Num("half height", { body.shape.halfExtentsY }, {
            body.shape = CollisionShape.Box(body.shape.halfExtentsX, it)
        }, 2f))
        props.add(Prop.Num("vel x", { body.velocity.x }, { body.velocity.x = it }, 5f))
        props.add(Prop.Num("vel y", { body.velocity.y }, { body.velocity.y = it }, 5f))
        props.add(Prop.Num("gravity", { body.gravityScale }, { body.gravityScale = it }, 0.1f))
    }
}
