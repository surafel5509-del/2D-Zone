package com.twodzone.sample.entities

import com.twodzone.engine.ai.PathFinder
import com.twodzone.engine.ai.Steering2D
import com.twodzone.engine.graphics.Colors
import com.twodzone.engine.math.Mathf
import com.twodzone.engine.math.Vector2
import com.twodzone.sample.PlatformerGame
import com.twodzone.sample.scenes.LevelScene

/**
 * A hunter blob: uses A* pathfinding ([PathFinder]) to route around terrain
 * toward the player, and steering behaviors ([Steering2D]) to follow the
 * path smoothly. Stompable like any enemy.
 */
class Chaser(
    private val levelScene: LevelScene,
    startX: Float,
    startY: Float
) : Enemy(levelScene, startX, startY) {

    companion object {
        const val SPEED = 62f
        const val REPATH_INTERVAL = 0.55f
        const val AGGRO_RANGE = 340f
        const val WAYPOINT_REACH = 7f
    }

    private var path: List<Pair<Int, Int>> = emptyList()
    private var pathIndex = 0
    private var repathTimer = 0f
    private val desired = Vector2()
    private val target = Vector2()

    override fun onReady() {
        super.onReady()
        sprite.tint = Colors.rgb(255, 132, 132)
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

        val player = levelScene.player
        val dx = player.position.x - position.x
        val dy = player.position.y - position.y
        val aggro = player.state != Player.State.DEAD &&
            dx * dx + dy * dy < AGGRO_RANGE * AGGRO_RANGE

        // Repath with A*.
        repathTimer -= delta
        if (aggro && repathTimer <= 0f) {
            repathTimer = REPATH_INTERVAL
            val map = levelScene.tileMap
            val finder = levelScene.pathFinder
            if (finder != null) {
                path = finder.findPath(
                    map.worldToCellX(position.x), map.worldToCellY(position.y),
                    map.worldToCellX(player.position.x), map.worldToCellY(player.position.y)
                ) ?: emptyList()
                pathIndex = 1
            }
        }
        if (!aggro) {
            path = emptyList()
        }

        // Follow the path with an arrive steering behavior.
        var following = false
        while (pathIndex < path.size) {
            val cell = path[pathIndex]
            val cellX = cell.first * levelScene.tileMap.cellSize + levelScene.tileMap.position.x + 8f
            val cellY = cell.second * levelScene.tileMap.cellSize + levelScene.tileMap.position.y + 8f

            // Can't climb more than one tile: stop following (patrol instead).
            if (cellY < position.y - 18f) break

            target.set(cellX, cellY)
            if (kotlin.math.abs(target.x - position.x) < WAYPOINT_REACH &&
                kotlin.math.abs(target.y - position.y) < 20f
            ) {
                pathIndex++
                continue
            }
            Steering2D.arrive(position, target, SPEED, 26f, desired)
            velocity.x = desired.x
            if (kotlin.math.abs(desired.x) > 1f) {
                sprite.flipX = desired.x > 0f
            }
            following = true
            break
        }

        if (!following) {
            velocity.x = Mathf.moveToward(velocity.x, 0f, 240f * delta)
        }
    }
}
