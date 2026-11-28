package com.twodzone.sample.entities

import com.twodzone.engine.graphics.AnimatedSprite2D
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.math.Rect2
import com.twodzone.engine.physics.CollisionShape
import com.twodzone.engine.physics.KinematicBody2D
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * The hero: run, jump (coyote time + jump buffering + variable height),
 * attack, stomp enemies, take damage with knockback and i-frames, die and
 * respawn at the last checkpoint.
 *
 * Defaults match classic platformer tuning: speed 150, jump 350.
 */
class Player(private val level: LevelScene) : KinematicBody2D("Player") {

    companion object {
        const val RUN_SPEED = 150f
        const val ACCEL_GROUND = 1500f
        const val ACCEL_AIR = 950f
        const val FRICTION = 1700f
        const val JUMP_VELOCITY = -350f
        const val JUMP_CUT = 0.42f
        const val MAX_FALL = 620f
        const val COYOTE_TIME = 0.10f
        const val JUMP_BUFFER = 0.12f
        const val ATTACK_TIME = 0.25f
        const val ATTACK_COOLDOWN = 0.40f
        const val INVULN_TIME = 1.2f
        const val KNOCKBACK_X = 190f
        const val KNOCKBACK_Y = -250f
        const val STOMP_BOUNCE = -265f
    }

    enum class State { IDLE, RUN, JUMP, FALL, ATTACK, HURT, DEAD }

    var state: State = State.IDLE
        private set

    var facingRight: Boolean = true
        private set

    /** Health pool (engine Health component). */
    val health = com.twodzone.engine.gameplay.Health(3)

    /** Receives damage from enemy [com.twodzone.engine.gameplay.Hitbox]s. */
    val hurtbox = com.twodzone.engine.gameplay.Hurtbox("PlayerHurtbox")

    /** Dev-console invulnerability. */
    var godMode: Boolean = false

    /** Dev-console movement multiplier. */
    var speedScale: Float = 1f

    private val sprite = AnimatedSprite2D("PlayerSprite")

    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var attackTimer = 0f
    private var attackCooldown = 0f
    private var invulnTimer = 0f
    private var hurtTimer = 0f
    private var deadTimer = 0f
    private var wasOnFloor = true

    private val tmpRect = Rect2()

    init {
        shape = CollisionShape.Box(5f, 7f)
        layer = 1
        gravityScale = 1f
        zIndex = 10
        addChild(sprite)
        addChild(hurtbox)
        hurtbox.shape = CollisionShape.Box(5f, 7f)
    }

    override fun onReady() {
        super.onReady()
        val gfx = (game as PlatformerGame).gfx
        sprite.addAnimation("idle", gfx.heroIdle, 3f)
        sprite.addAnimation("run", gfx.heroRun, 10f)
        sprite.addAnimation("jump", listOf(gfx.heroJump), 1f)
        sprite.addAnimation("fall", listOf(gfx.heroFall), 1f)
        sprite.addAnimation("attack", gfx.heroAttack, 9f, loop = false)
        sprite.addAnimation("hurt", listOf(gfx.heroHurt), 1f)
        sprite.play("idle")

        // Combat: enemy hitboxes damage us through the hurtbox.
        hurtbox.hit.connect { hitbox ->
            hurt(hitbox.globalPosition().x)
        }
    }

    // ---------------------------------------------------------------- update

    override fun process(delta: Float) {
        if (state == State.DEAD) {
            velocity.x *= 0.985f
            applyGravity(delta)
            deadTimer -= delta
            if (deadTimer <= 0f) level.respawnPlayer()
            return
        }

        val input = game.input

        // ---- movement
        val move = input.axis("left", "right")
        if (move != 0f) facingRight = move > 0f

        val accel = if (isOnFloor) ACCEL_GROUND else ACCEL_AIR
        velocity.x = Mathf.moveToward(velocity.x, move * RUN_SPEED * speedScale, accel * delta)
        if (isOnFloor && move == 0f) {
            velocity.x = Mathf.moveToward(velocity.x, 0f, FRICTION * delta)
        }

        applyGravity(delta)

        // ---- jump: coyote time + buffering + variable height
        if (isOnFloor) coyoteTimer = COYOTE_TIME else coyoteTimer -= delta
        if (input.isActionJustPressed("jump")) jumpBufferTimer = JUMP_BUFFER else jumpBufferTimer -= delta

        if (jumpBufferTimer > 0f && coyoteTimer > 0f && hurtTimer <= 0f) {
            velocity.y = JUMP_VELOCITY
            jumpBufferTimer = 0f
            coyoteTimer = 0f
            level.playSound("jump")
            level.fx.dustAt(position.x, position.y + 7f, 6)
        }
        if (input.isActionJustReleased("jump") && velocity.y < 0f) {
            velocity.y *= JUMP_CUT
        }

        // ---- attack
        attackCooldown -= delta
        if (attackTimer > 0f) {
            attackTimer -= delta
            checkAttackHits()
        }
        if (input.isActionJustPressed("attack") && attackCooldown <= 0f && hurtTimer <= 0f) {
            attackTimer = ATTACK_TIME
            attackCooldown = ATTACK_TIME + ATTACK_COOLDOWN
            level.playSound("attack")
        }

        // ---- timers
        if (invulnTimer > 0f) invulnTimer -= delta
        if (hurtTimer > 0f) {
            hurtTimer -= delta
            if (hurtTimer <= 0f) state = State.IDLE
        }

        // ---- enemy contact (stomp or damage)
        checkEnemyContact()

        // ---- spike tiles
        checkHazards()

        // ---- landing dust
        if (!wasOnFloor && isOnFloor && velocity.y >= 0f) {
            level.fx.dustAt(position.x, position.y + 7f, 8)
        }
        wasOnFloor = isOnFloor

        updateAnimation()
    }

    private fun applyGravity(delta: Float) {
        val phys = scene?.physics ?: return
        velocity.y += phys.gravityY * gravityScale * delta
        if (velocity.y > MAX_FALL) velocity.y = MAX_FALL
    }

    private fun attackRect(): Rect2 {
        val g = globalPosition()
        val w = 15f
        return tmpRect.set(
            if (facingRight) g.x + 3f else g.x - 3f - w,
            g.y - 7f,
            w,
            14f
        )
    }

    private fun checkAttackHits() {
        val rect = attackRect()
        for (enemy in level.enemies) {
            if (enemy.dead) continue
            if (rect.intersects(enemy.getAABB())) {
                enemy.squash()
                level.addScore(250)
            }
        }
        // Launch physics crates.
        val dir = if (facingRight) 1f else -1f
        for (crate in level.crates) {
            if (rect.intersects(crate.getAABB())) {
                crate.launch(dir)
            }
        }
    }

    private fun checkEnemyContact() {
        // Stomp detection only — side damage flows through the Hurtbox.
        val pb = getAABB()
        for (enemy in level.enemies) {
            if (enemy.dead) continue
            val eb = enemy.getAABB()
            if (!pb.intersects(eb)) continue
            if (velocity.y > 40f && pb.bottom < eb.top + 8f) {
                // Stomp!
                enemy.squash()
                velocity.y = STOMP_BOUNCE
                level.addScore(250)
                level.playSound("stomp")
                level.fx.dustAt(enemy.position.x, enemy.position.y, 10)
            }
        }
    }

    private fun checkHazards() {
        val map = level.tileMap
        val g = globalPosition()
        // Feet strip: detects hazard tiles the player stands on or walks into.
        val feet = Rect2(g.x - 4f, g.y + 3f, 8f, 5f)
        map.forEachTileIn(feet) { col, _, tile ->
            if (tile.hazard) {
                hurt(map.cellToWorldX(col))
            }
        }
    }

    private fun updateAnimation() {
        val anim = when {
            state == State.DEAD -> "hurt"
            attackTimer > 0f -> "attack"
            state == State.HURT -> "hurt"
            !isOnFloor -> if (velocity.y < 0f) "jump" else "fall"
            kotlin.math.abs(velocity.x) > 10f -> "run"
            else -> "idle"
        }
        // "attack" is non-looping: don't restart it while the timer runs.
        if (anim == "attack" && sprite.currentAnimation == "attack") {
            // keep playing (or finished pose)
        } else {
            sprite.play(anim)
        }
        sprite.flipX = !facingRight

        // Invulnerability blink.
        sprite.alpha = if (invulnTimer > 0f && ((invulnTimer * 14f).toInt() % 2 == 0)) {
            0.35f
        } else {
            1f
        }
    }

    // ------------------------------------------------------------- reactions

    fun hurt(fromX: Float) {
        if (godMode || invulnTimer > 0f || state == State.DEAD) return

        health.damage(1)
        level.onPlayerHurt(health.current)
        if (health.isDead) {
            kill()
            return
        }

        invulnTimer = INVULN_TIME
        hurtTimer = 0.32f
        state = State.HURT
        val away = if (position.x < fromX) -KNOCKBACK_X else KNOCKBACK_X
        velocity.set(away, KNOCKBACK_Y)
        level.playSound("hurt")
        level.camera?.shake(7f, 0.28f)
    }

    fun kill() {
        if (godMode || state == State.DEAD) return
        state = State.DEAD
        deadTimer = 1.1f
        velocity.set(0f, -290f)
        health.kill()
        level.onPlayerHurt(0)
        level.playSound("hurt")
        level.camera?.shake(9f, 0.35f)
    }

    fun respawnAt(x: Float, y: Float) {
        position.set(x, y)
        velocity.setZero()
        health.reset()
        state = State.IDLE
        invulnTimer = 1.5f
        hurtTimer = 0f
        attackTimer = 0f
        wasOnFloor = false
        sprite.alpha = 1f
    }
}
