package com.twodzone.engine.graphics

import com.twodzone.engine.math.Mathf
import com.twodzone.engine.scene.Node2D

/**
 * A pooled 2D particle emitter. Emits soft-edged squares (or a texture region)
 * with configurable velocity, lifetime, size and color curves.
 */
open class ParticleSystem2D(name: String = "Particles") : Node2D(name) {

    private class Particle {
        var x = 0f; var y = 0f
        var vx = 0f; var vy = 0f
        var life = 0f; var maxLife = 1f
        var size0 = 1f; var size1 = 1f
        var rotation = 0f; var spin = 0f
    }

    // ---------------------------------------------------------------- config

    /** Continuous emission while true. */
    var emitting: Boolean = false

    /** Particles per second while [emitting]. */
    var emissionRate: Float = 20f

    var maxParticles: Int = 256

    var lifetimeMin: Float = 0.4f
    var lifetimeMax: Float = 0.9f

    var speedMin: Float = 20f
    var speedMax: Float = 60f

    /** Emission direction in radians + spread (radians). 0 = right. */
    var direction: Float = 0f
    var spread: Float = Mathf.TAU

    var gravityX: Float = 0f
    var gravityY: Float = 0f

    var sizeMin: Float = 3f
    var sizeMax: Float = 6f
    var endScale: Float = 0.2f   // size multiplier at end of life

    var startColor: Int = Colors.WHITE
    var endColor: Int = Colors.WHITE
    var startAlpha: Float = 1f
    var endAlpha: Float = 0f

    var spinMin: Float = -4f
    var spinMax: Float = 4f

    /** Optional particle sprite; null = solid squares. */
    var texture: TextureRegion? = null

    private val particles = ArrayList<Particle>()
    private val pool = ArrayList<Particle>()
    private var emissionAccumulator = 0f

    val aliveCount: Int get() = particles.size

    // ----------------------------------------------------------------- emit

    /** Immediately spawns [count] particles at the emitter origin. */
    fun emit(count: Int) {
        for (i in 0 until count) {
            if (particles.size >= maxParticles) break
            spawn()
        }
    }

    private fun spawn() {
        val p = if (pool.isNotEmpty()) pool.removeAt(pool.size - 1) else Particle()
        p.x = 0f
        p.y = 0f
        p.maxLife = Mathf.random(lifetimeMin, lifetimeMax)
        p.life = p.maxLife
        val angle = direction + Mathf.random(-spread * 0.5f, spread * 0.5f)
        val speed = Mathf.random(speedMin, speedMax)
        p.vx = kotlin.math.cos(angle) * speed
        p.vy = kotlin.math.sin(angle) * speed
        p.size0 = Mathf.random(sizeMin, sizeMax)
        p.size1 = p.size0 * endScale
        p.rotation = Mathf.random(0f, Mathf.TAU)
        p.spin = Mathf.random(spinMin, spinMax)
        particles.add(p)
    }

    fun clear() {
        pool.addAll(particles)
        particles.clear()
    }

    // --------------------------------------------------------------- update

    override fun process(delta: Float) {
        if (emitting && emissionRate > 0f) {
            emissionAccumulator += emissionRate * delta
            while (emissionAccumulator >= 1f) {
                emissionAccumulator -= 1f
                if (particles.size < maxParticles) spawn()
            }
        }

        var i = 0
        while (i < particles.size) {
            val p = particles[i]
            p.life -= delta
            if (p.life <= 0f) {
                particles.removeAt(i)
                pool.add(p)
                continue
            }
            p.vx += gravityX * delta
            p.vy += gravityY * delta
            p.x += p.vx * delta
            p.y += p.vy * delta
            p.rotation += p.spin * delta
            i++
        }
    }

    // ----------------------------------------------------------------- draw

    override fun draw(r: Renderer) {
        if (particles.isEmpty()) return
        val g = globalPosition()
        val gs = globalScale()
        for (p in particles) {
            val t = 1f - (p.life / p.maxLife)   // 0 at spawn, 1 at death
            val size = Mathf.lerp(p.size0, p.size1, t) * gs.x
            val color = Colors.lerp(startColor, endColor, t)
            val a = Mathf.lerp(startAlpha, endAlpha, t) * alpha
            val x = g.x + p.x * gs.x - size * 0.5f
            val y = g.y + p.y * gs.y - size * 0.5f
            val tex = texture
            if (tex != null) {
                r.drawRegion(
                    tex, x, y, size, size,
                    rotationRad = p.rotation,
                    color = color,
                    alpha = a
                )
            } else {
                r.drawSolidRect(x, y, size, size, color, a)
            }
        }
    }
}
