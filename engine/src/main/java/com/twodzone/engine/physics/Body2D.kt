package com.twodzone.engine.physics

import com.twodzone.engine.math.Rect2
import com.twodzone.engine.math.Vector2
import com.twodzone.engine.scene.Node2D

/**
 * Base class for all physics bodies. Bodies must live under the scene root
 * (their [position] is used directly as world position by the solver).
 *
 * [layer] is the bit this body belongs to; [mask] is the bits it collides
 * with. Two bodies interact when `(a.layer and b.mask) != 0` and vice versa.
 */
abstract class Body2D(name: String = "Body2D") : Node2D(name) {

    var shape: CollisionShape = CollisionShape.Box(8f, 8f)

    val velocity = Vector2()

    /** Collision layer bits (default layer 0). */
    var layer: Int = 1

    /** Collision mask bits (default: everything). */
    var mask: Int = 0xFFFF

    var gravityScale: Float = 1f

    /** Coulomb-ish friction for dynamic resolution (0 = frictionless). */
    var friction: Float = 0.15f

    /** Bounciness (0 = no bounce, 1 = perfect). */
    var restitution: Float = 0f

    /** One-way platform: only blocks bodies moving downward onto its top. */
    var oneWay: Boolean = false

    /**
     * When true, this area also detects other areas (hitbox/hurtbox pairs).
     * Area-vs-area detection happens if either side sets this flag.
     */
    var detectAreas: Boolean = false

    fun collidesWith(other: Body2D): Boolean =
        (layer and other.mask) != 0 && (other.layer and mask) != 0

    /** Current axis-aligned bounding box in world space. */
    fun getAABB(out: Rect2 = Rect2()): Rect2 {
        val hx = shape.halfExtentsX
        val hy = shape.halfExtentsY
        return out.set(position.x - hx, position.y - hy, hx * 2f, hy * 2f)
    }

    /** Convenience: axis-aligned overlap with another body. */
    fun aabbOverlaps(other: Body2D): Boolean {
        val a = getAABB()
        val b = other.getAABB()
        return a.intersects(b)
    }

    override fun onReady() {
        super.onReady()
        scene?.physics?.addBody(this)
    }

    override fun onRemoved() {
        super.onRemoved()
        scene?.physics?.removeBody(this)
    }
}

/**
 * An immovable body — except when it has a non-zero [velocity], in which case
 * it becomes a *mover* (moving platform): kinematic bodies standing on it
 * inherit its [velocity] as [KinematicBody2D.groundVelocity].
 */
open class StaticBody2D(name: String = "StaticBody2D") : Body2D(name)

/** A contact recorded by [KinematicBody2D.moveAndSlide]. */
class KinematicHit(
    /** Contact normal pointing away from the collider. */
    val normalX: Float,
    val normalY: Float,
    /** The body hit, or null when the collider was a tile. */
    val collider: Body2D?,
    /** The tile rect hit, or null when the collider was a body. */
    val tile: Rect2?
) {
    val isFloor: Boolean get() = normalY < -0.5f
    val isCeiling: Boolean get() = normalY > 0.5f
    val isWall: Boolean get() = kotlin.math.abs(normalY) <= 0.5f
}

/**
 * A body moved by setting [velocity] (or by calling [moveAndSlide] manually).
 * The physics world performs move-and-slide for every kinematic body each
 * step, so games only need to set [velocity].
 */
open class KinematicBody2D(name: String = "KinematicBody2D") : Body2D(name) {

    var isOnFloor: Boolean = false
        internal set
    var isOnWall: Boolean = false
        internal set
    var isOnCeiling: Boolean = false
        internal set

    /** Velocity of the mover platform currently under the feet (else zero). */
    val groundVelocity = Vector2()

    /** Contacts from the most recent move. */
    val hits = ArrayList<KinematicHit>()

    /** Manual move: slides [displacement] against the world. */
    fun moveAndSlide(displacement: Vector2): KinematicBody2D {
        val world = scene?.physics
        if (world != null) {
            world.moveAndSlide(this, displacement.x, displacement.y)
        } else {
            position.add(displacement.x, displacement.y)
        }
        return this
    }
}

/**
 * A dynamic body integrated by the physics solver with gravity, impulses,
 * friction and restitution. Rotation is not simulated.
 */
open class RigidBody2D(name: String = "RigidBody2D") : Body2D(name) {

    var mass: Float = 1f
        set(value) {
            field = value.coerceAtLeast(0.0001f)
        }

    val invMass: Float get() = 1f / mass

    /** Velocity damping per second (0 = none). */
    var linearDamping: Float = 0f

    var useGravity: Boolean = true

    /** When true, the body never receives impulses (infinite mass). */
    var frozen: Boolean = false

    override fun process(delta: Float) {
        super.process(delta)
        // Integration happens in PhysicsWorld2D.step.
    }
}

/**
 * A sensor volume: detects bodies entering/leaving its shape, without any
 * physical response.
 */
open class Area2D(name: String = "Area2D") : Body2D(name) {

    /** Emitted when a matching body starts overlapping. */
    val bodyEntered = com.twodzone.engine.scene.Signal<Body2D>()

    /** Emitted when a matching body stops overlapping. */
    val bodyExited = com.twodzone.engine.scene.Signal<Body2D>()

    private val overlapping = ArrayList<Body2D>()

    fun isOverlapping(body: Body2D): Boolean = overlapping.contains(body)

    fun overlappingBodies(): List<Body2D> = overlapping

    /** Called by the physics world every step. */
    internal fun updateOverlaps(allBodies: List<Body2D>) {
        // Detect exits.
        var i = 0
        while (i < overlapping.size) {
            val other = overlapping[i]
            if (other.scene == null || !other.active || !overlapsNow(other)) {
                overlapping.removeAt(i)
                bodyExited.emit(other)
                continue
            }
            i++
        }
        // Detect enters.
        for (other in allBodies) {
            if (other === this || other is Area2D && !detectAreas && !other.detectAreas) continue
            if (!other.active || other.scene == null) continue
            if (!collidesWith(other)) continue
            if (!overlapping.contains(other) && overlapsNow(other)) {
                overlapping.add(other)
                bodyEntered.emit(other)
            }
        }
    }

    private fun overlapsNow(other: Body2D): Boolean {
        // Areas are sensor-only; use global positions so they can be parented
        // to moving entities. Other bodies are root-level (world = position).
        val a = shape
        val b = other.shape
        val gp = globalPosition()
        val op = if (other is Area2D) other.globalPosition() else other.position
        return Collisions.overlaps(a, gp.x, gp.y, b, op.x, op.y)
    }

    fun clearOverlaps() {
        overlapping.clear()
    }
}
