package com.twodzone.engine.gameplay

import com.twodzone.engine.physics.Area2D
import com.twodzone.engine.physics.Body2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.scene.Signal
import com.twodzone.engine.scene.Signal0

/**
 * A health pool with damage/heal events — attach to players, enemies, crates.
 */
class Health(val max: Int = 3) {

    var current: Int = max
        private set

    val isDead: Boolean get() = current <= 0

    /** Emitted with the new health whenever it changes. */
    val changed = Signal<Int>()

    /** Emitted when health reaches zero. */
    val died = Signal0()

    /** Returns true if the damage killed this health pool. */
    fun damage(amount: Int = 1): Boolean {
        if (isDead) return true
        current = (current - amount).coerceAtLeast(0)
        changed.emit(current)
        if (current == 0) died.emit()
        return isDead
    }

    fun heal(amount: Int = 1) {
        if (isDead) return
        current = (current + amount).coerceAtMost(max)
        changed.emit(current)
    }

    fun kill() {
        if (isDead) return
        current = 0
        changed.emit(0)
        died.emit()
    }

    fun reset() {
        current = max
        changed.emit(current)
    }
}

/**
 * A damage source volume (a weapon swing, a projectile, a hazard).
 * Pair with [Hurtbox]s: when an enabled [Hitbox] overlaps a [Hurtbox], the
 * hurtbox emits [Hurtbox.hit].
 *
 * Defaults: hitbox layer 64 / mask 128, hurtbox layer 128 / mask 64 — so only
 * hitbox↔hurtbox pairs interact (change layers to filter teams).
 */
open class Hitbox(name: String = "Hitbox") : Area2D(name) {

    var damage: Int = 1

    /** Disabled hitboxes are ignored (e.g. while a dead enemy is squashed). */
    var enabled: Boolean = true

    init {
        shape = CollisionShape.Box(6f, 6f)
        layer = 64
        mask = 128
        detectAreas = true
    }
}

/**
 * A damage receiver volume. Emits [hit] the first time an enabled [Hitbox]
 * overlaps it; re-emits if the same hitbox leaves and enters again.
 */
open class Hurtbox(name: String = "Hurtbox") : Area2D(name) {

    /** Emitted when a new [Hitbox] starts overlapping. */
    val hit = Signal<Hitbox>()

    private val reported = ArrayList<Hitbox>()

    init {
        shape = CollisionShape.Box(6f, 6f)
        layer = 128
        mask = 64
        detectAreas = true
    }

    override fun process(delta: Float) {
        super.process(delta)
        // Drop stale reports.
        var i = 0
        while (i < reported.size) {
            val hb = reported[i]
            if (!isOverlapping(hb) || !hb.enabled || hb.scene == null) {
                reported.removeAt(i)
            } else {
                i++
            }
        }
        // Detect new hitboxes.
        for (body in overlappingBodies()) {
            val hb = body as? Hitbox ?: continue
            if (!hb.enabled || hb.scene == null) continue
            if (!reported.contains(hb)) {
                reported.add(hb)
                hit.emit(hb)
            }
        }
    }

    fun clearReports() {
        reported.clear()
    }
}

/** Convenience: is [other] on the same "team" (layer overlap)? */
fun Body2D.isHostileTo(other: Body2D): Boolean = collidesWith(other)
