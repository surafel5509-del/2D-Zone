package com.twodzone.engine.script

import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.KinematicBody2D
import com.twodzone.engine.core.SerializableNode
import com.twodzone.engine.gameplay.Hurtbox
import org.json.JSONObject

/**
 * A scriptable physics entity: give it ZScript [code] and it lives —
 * patrolling, chasing, reacting to hits, playing sounds and animations.
 *
 * ```
 * ScriptNode("Slime").apply {
 *     code = """
 *         var dir -1
 *         on update
 *           speed dir * 50
 *           if wall then set dir 0 - dir
 *         end
 *     """.trimIndent()
 * }
 * ```
 *
 * The node carries a [Hurtbox]; hitbox contact fires the script's `hit`
 * event. Implements [SerializableNode] so scenes round-trip through SceneIO.
 */
open class ScriptNode(name: String = "Script") : KinematicBody2D(name),
    SerializableNode, ScriptHost {

    /** ZScript source code. */
    var code: String = ""

    /** Body half-extents used when building the collision box. */
    var shapeWidth: Float = 12f
    var shapeHeight: Float = 12f

    private var runtime: ScriptRuntime? = null
    private var facingRightFlag = true

    val hurtbox = Hurtbox("Hurtbox")

    init {
        shape = CollisionShape.Box(shapeWidth, shapeHeight)
        addChild(hurtbox)
        hurtbox.shape = CollisionShape.Box(shapeWidth, shapeHeight)
    }

    override fun onReady() {
        super.onReady()
        applyShape()
        val rt = try {
            ScriptRuntime(ScriptParser.parse(code), this)
        } catch (e: Exception) {
            scene?.game?.console?.log("ZScript error in '$name': ${e.message}")
            null
        }
        runtime = rt
        hurtbox.hit.connect { rt?.runEvent("hit") }
        rt?.start()
    }

    override fun process(delta: Float) {
        runtime?.update(delta)
    }

    private fun applyShape() {
        shape = CollisionShape.Box(shapeWidth, shapeHeight)
        hurtbox.shape = CollisionShape.Box(shapeWidth, shapeHeight)
    }

    // ----------------------------------------------------------- ScriptHost

    override var x: Float
        get() = position.x
        set(value) {
            position.x = value
        }

    override var y: Float
        get() = position.y
        set(value) {
            position.y = value
        }

    override var vx: Float
        get() = velocity.x
        set(value) {
            velocity.x = value
        }

    override var vy: Float
        get() = velocity.y
        set(value) {
            velocity.y = value
        }

    override val onFloor: Boolean get() = isOnFloor
    override val onWall: Boolean get() = isOnWall
    override val onCeiling: Boolean get() = isOnCeiling
    override val facingRight: Boolean get() = facingRightFlag

    override fun setFacing(right: Boolean) {
        facingRightFlag = right
        val sprites = ArrayList<com.twodzone.engine.scene.Node>()
        collectSubtree(sprites)
        for (n in sprites) {
            if (n is AnimatedSprite2D) n.flipX = !right
        }
    }

    override fun playAnim(name: String) {
        val all = ArrayList<com.twodzone.engine.scene.Node>()
        collectSubtree(all)
        for (n in all) {
            if (n is AnimatedSprite2D) {
                n.play(name)
                n.flipX = !facingRightFlag
                return
            }
        }
    }

    override fun playSound(name: String) {
        val g = scene?.game ?: return
        runCatching { g.audio.play(name) }
    }

    override fun floorAhead(): Boolean {
        val phys = scene?.physics ?: return true
        val dir = if (facingRightFlag) 1f else -1f
        val fromX = position.x + dir * (shapeWidth + 2f)
        val hit = phys.raycast(
            fromX, position.y,
            fromX, position.y + shapeHeight + 6f
        )
        return hit != null
    }

    override fun inputPressed(action: String): Boolean =
        scene?.game?.input?.isActionPressed(action) == true

    override fun playerX(): Float {
        val p = scene?.findNode("Player") as? com.twodzone.engine.scene.Node2D ?: return Float.NaN
        return p.globalPosition().x
    }

    override fun playerY(): Float {
        val p = scene?.findNode("Player") as? com.twodzone.engine.scene.Node2D ?: return Float.NaN
        return p.globalPosition().y
    }

    override val time: Float
        get() = scene?.game?.stats?.let { it.frameCount / 60f } ?: 0f

    override fun destroy() {
        queueFree()
    }

    override fun print(message: String) {
        scene?.game?.console?.log("[$name] $message")
    }

    // -------------------------------------------------------- SerializableNode

    override fun saveState(obj: JSONObject) {
        obj.put("code", code)
        obj.put("shapeWidth", shapeWidth.toDouble())
        obj.put("shapeHeight", shapeHeight.toDouble())
    }

    override fun loadState(obj: JSONObject) {
        code = obj.optString("code", "")
        shapeWidth = obj.optDouble("shapeWidth", 12.0).toFloat()
        shapeHeight = obj.optDouble("shapeHeight", 12.0).toFloat()
        applyShape()
    }
}
