package com.twodzone.sample.entities

import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.graphics.ParticleSystem2D

/**
 * The game's particle effects system (one pooled emitter, reconfigured per
 * effect): run/land dust and coin sparkles.
 */
class GameFX : ParticleSystem2D("FX") {

    init {
        maxParticles = 300
        zIndex = 5
    }

    /** Dust puff (jump, land, stomp). */
    fun dustAt(x: Float, y: Float, count: Int = 8) {
        position.set(x, y)
        startColor = Colors.rgb(196, 184, 168)
        endColor = Colors.rgb(160, 148, 132)
        startAlpha = 0.8f
        endAlpha = 0f
        gravityX = 0f
        gravityY = 160f
        direction = -Math.PI.toFloat() / 2f
        spread = Math.PI.toFloat()
        speedMin = 18f
        speedMax = 55f
        sizeMin = 2f
        sizeMax = 4.5f
        endScale = 0.25f
        lifetimeMin = 0.30f
        lifetimeMax = 0.55f
        texture = null
        emit(count)
    }

    /** Golden sparkle burst (coin pickup). */
    fun coinAt(x: Float, y: Float, count: Int = 12) {
        position.set(x, y)
        startColor = Colors.rgb(255, 224, 96)
        endColor = Colors.rgb(255, 156, 40)
        startAlpha = 1f
        endAlpha = 0f
        gravityX = 0f
        gravityY = -60f
        direction = -Math.PI.toFloat() / 2f
        spread = Math.PI.toFloat() * 2f
        speedMin = 26f
        speedMax = 85f
        sizeMin = 1.5f
        sizeMax = 3f
        endScale = 0.1f
        lifetimeMin = 0.25f
        lifetimeMax = 0.5f
        texture = null
        emit(count)
    }
}
