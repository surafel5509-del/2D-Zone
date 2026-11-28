package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Renderer
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.RigidBody2D
import com.twodzone.sample.PlatformerGame

/**
 * A pushable wooden crate — a dynamic rigid body. The player can shove it by
 * walking into it (kinematic→dynamic push) or launch it with an attack.
 * Showcases the engine's impulse physics.
 */
class PhysicsCrate(x: Float, y: Float) : RigidBody2D("Crate") {

    private var launchCooldown = 0f

    init {
        position.set(x, y)
        shape = CollisionShape.Box(7f, 7f)
        mass = 0.9f
        friction = 0.35f
        restitution = 0.04f
        linearDamping = 0.5f
        layer = 16
        zIndex = 7
    }

    /** Knocked away by a player attack. */
    fun launch(direction: Float) {
        if (launchCooldown > 0f) return
        launchCooldown = 0.6f
        velocity.x += direction * 240f
        velocity.y = -230f
    }

    override fun process(delta: Float) {
        super.process(delta)
        if (launchCooldown > 0f) launchCooldown -= delta
    }

    override fun draw(r: Renderer) {
        val gfx = (game as PlatformerGame).gfx
        r.drawRegion(gfx.crate, position.x - 7f, position.y - 7f, 14f, 14f, alpha = alpha)
    }
}
