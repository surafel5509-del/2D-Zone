package com.twodzone.sample.entities

import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.KinematicBody2D
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * A walking blob enemy: patrols ledges, chases the player when close,
 * can be stomped or cut down with the attack. Carries a [Hitbox] so player
 * [Hurtbox]s take damage on contact.
 */
open class Enemy(
    private val level: LevelScene,
    startX: Float,
    startY: Float
) : KinematicBody2D("Enemy") {

    companion object {
        const val PATROL_SPEED = 45f
        const val CHASE_SPEED = 88f
        const val CHASE_RANGE_X = 110f
        const val CHASE_RANGE_Y = 28f
        const val MAX_FALL = 500f
    }

    var dead: Boolean = false
        private set

    protected val sprite = AnimatedSprite2D("EnemySprite")
    protected var dir = -1f
    protected var deadTimer = 0f

    /** Damage source for the player's [com.twodzone.engine.gameplay.Hurtbox]. */
    val hitbox = com.twodzone.engine.gameplay.Hitbox("EnemyHitbox")

    init {
        position.set(startX, startY)
        shape = CollisionShape.Box(5.5f, 4.5f)
        layer = 2
        gravityScale = 1f
        zIndex = 8
        addChild(sprite)
        addChild(hitbox)
        hitbox.shape = CollisionShape.Box(5.5f, 4.5f)
        hitbox.damage = 1
    }

    override fun onReady() {
        super.onReady()
        val gfx = (game as PlatformerGame).gfx
        sprite.addAnimation("walk", gfx.enemyWalk, 5f)
        sprite.play("walk")
    }

    override fun process(delta: Float) {
        if (dead) {
            deadTimer -= delta
            if (deadTimer <= 0f) queueFree()
            return
        }

        // Gravity.
        val phys = scene?.physics
        if (phys != null) {
            velocity.y += phys.gravityY * gravityScale * delta
            if (velocity.y > MAX_FALL) velocity.y = MAX_FALL
        }

        // Chase the player when nearby.
        val player = level.player
        val dx = player.position.x - position.x
        val dy = player.position.y - position.y
        val chasing = player.state != Player.State.DEAD &&
            kotlin.math.abs(dx) < CHASE_RANGE_X &&
            kotlin.math.abs(dy) < CHASE_RANGE_Y

        if (chasing) {
            dir = if (dx > 0f) 1f else -1f
        }

        velocity.x = dir * (if (chasing) CHASE_SPEED else PATROL_SPEED)

        // Turn at walls.
        if (isOnWall) {
            dir = -dir
        }

        // Turn at ledges (raycast just past the feet).
        if (isOnFloor) {
            val aheadX = position.x + dir * 9f
            val hit = scene?.physics?.raycast(
                aheadX, position.y + 2f,
                aheadX, position.y + 16f
            )
            if (hit == null) {
                dir = -dir
            }
        }

        sprite.flipX = dir > 0f
    }

    /** Squashed by a stomp or attack. */
    fun squash() {
        if (dead) return
        dead = true
        deadTimer = 0.45f
        velocity.setZero()
        shape = CollisionShape.Box(6f, 2f)
        hitbox.enabled = false
        sprite.region = (game as PlatformerGame).gfx.enemyFlat
        level.playSound("stomp")
    }
}
