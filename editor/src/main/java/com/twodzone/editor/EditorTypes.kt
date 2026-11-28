package com.twodzone.editor

import com.twodzone.engine.core.SceneIO
import com.twodzone.engine.core.SerializableNode
import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.graphics.AssetRegistry
import com.twodzone.engine.graphics.Camera2D
import com.twodzone.engine.graphics.Sprite2D
import com.twodzone.engine.graphics.TextLabel
import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.graphics.TileSet
import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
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
 * properties the Inspector exposes for each (grouped in collapsible sections).
 */
object EditorTypes {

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

        /** Read-only row. */
        class Info(override val label: String, val value: () -> String) : Prop(label)
    }

    /** A collapsible inspector section. */
    data class Section(val title: String, val props: List<Prop>)

    /** Display name → factory, shown in the Add-Node dialog. */
    val creatable = LinkedHashMap<String, () -> Node>()

    fun init() {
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

    // ------------------------------------------------------------- inspector

    /** Property sections for [node] — the Node header block is drawn separately. */
    fun sectionsFor(node: Node): List<Section> {
        val sections = ArrayList<Section>()

        if (node is Node2D) {
            val transform = ArrayList<Prop>()
            transform.add(Prop.Num("x", { node.position.x }, { node.position.x = it }, 2f))
            transform.add(Prop.Num("y", { node.position.y }, { node.position.y = it }, 2f))
            transform.add(
                Prop.Num(
                    "rotation°",
                    { (node.rotation * 180f / PI).toFloat() },
                    { node.rotation = it * PI.toFloat() / 180f },
                    5f
                )
            )
            transform.add(Prop.Num("scale x", { node.scale.x }, { node.scale.x = it }, 0.1f))
            transform.add(Prop.Num("scale y", { node.scale.y }, { node.scale.y = it }, 0.1f))
            sections.add(Section("Transform", transform))
        }

        when (node) {
            is Sprite2D -> {
                val props = ArrayList<Prop>()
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
                props.add(Prop.Bool("flip x", { node.flipX }, { node.flipX = it }))
                props.add(Prop.Bool("flip y", { node.flipY }, { node.flipY = it }))
                sections.add(Section("Sprite", props))
            }
            is TextLabel -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Text("text", { node.text }, { node.text = it }))
                props.add(Prop.Num("font size", { node.fontSize }, { node.fontSize = it }, 1f))
                props.add(Prop.Num("shadow", { node.shadow }, { node.shadow = it }, 0.5f))
                sections.add(Section("Text", props))
            }
            is TileMap -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Num("cell size", { node.cellSize }, { node.cellSize = it.coerceAtLeast(4f) }, 2f))
                sections.add(Section("TileMap", props))
            }
            is Camera2D -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Num("zoom", { node.zoom }, { node.zoom = it.coerceAtLeast(0.05f) }, 0.1f))
                sections.add(Section("Camera", props))
            }
            is ScriptNode -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Text("code", { node.code }, { node.code = it }))
                props.add(Prop.Num("half width", { node.shapeWidth }, {
                    node.shapeWidth = it; node.shape = CollisionShape.Box(it, node.shapeHeight)
                }, 2f))
                props.add(Prop.Num("half height", { node.shapeHeight }, {
                    node.shapeHeight = it; node.shape = CollisionShape.Box(node.shapeWidth, it)
                }, 2f))
                props.add(Prop.Num("gravity", { node.gravityScale }, { node.gravityScale = it }, 0.1f))
                sections.add(Section("Script", props))
            }
            is Body2D -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Num("half width", { node.shape.halfExtentsX }, {
                    node.shape = CollisionShape.Box(it, node.shape.halfExtentsY)
                }, 2f))
                props.add(Prop.Num("half height", { node.shape.halfExtentsY }, {
                    node.shape = CollisionShape.Box(node.shape.halfExtentsX, it)
                }, 2f))
                props.add(Prop.Num("vel x", { node.velocity.x }, { node.velocity.x = it }, 5f))
                props.add(Prop.Num("vel y", { node.velocity.y }, { node.velocity.y = it }, 5f))
                props.add(Prop.Num("gravity", { node.gravityScale }, { node.gravityScale = it }, 0.1f))
                sections.add(Section("Body", props))
            }
            is StaticBody2D -> {
                val props = ArrayList<Prop>()
                props.add(Prop.Num("move vx", { node.velocity.x }, { node.velocity.x = it }, 5f))
                props.add(Prop.Num("move vy", { node.velocity.y }, { node.velocity.y = it }, 5f))
                sections.add(Section("Body", props))
            }
        }

        if (node is Node2D) {
            val appearance = ArrayList<Prop>()
            appearance.add(Prop.Num("alpha", { node.alpha }, { node.alpha = it.coerceIn(0f, 1f) }, 0.1f))
            appearance.add(Prop.Bool("screen space", { node.screenSpace }, { node.screenSpace = it }))
            sections.add(Section("Node", appearance))
        }
        return sections
    }
}
