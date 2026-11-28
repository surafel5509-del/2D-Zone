package com.twodzone.engine.physics

import com.twodzone.engine.graphics.TileMap
import com.twodzone.engine.math.Rect2
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The physics simulation: gravity, move-and-slide for kinematic bodies,
 * impulse resolution for dynamic bodies, tilemap/static colliders, mover
 * platforms (static bodies with velocity) and sensor areas.
 *
 * Coordinate system: y grows downward; gravity defaults to (0, +980).
 */
class PhysicsWorld2D {

    var gravityX: Float = 0f
    var gravityY: Float = 980f

    private val bodies = ArrayList<Body2D>()
    private val tileMaps = ArrayList<TileMap>()

    /** Broadphase: uniform grid rebuilt each step for near-O(n) pair finding. */
    private val broadphase = SpatialHash<Body2D>()
    private val queryScratch = ArrayList<Body2D>()
    private val rigidIndices = java.util.IdentityHashMap<Body2D, Int>()

    private val candidates = ArrayList<Candidate>()
    private val tmpRectA = Rect2()
    private val tmpRectB = Rect2()
    private val tmpRectC = Rect2()
    private val tmpRectD = Rect2()
    private val manifold = Manifold()

    val bodyCount: Int get() = bodies.size

    /** Read-only access to all registered bodies (debug drawing, queries). */
    val allBodies: List<Body2D> get() = bodies

    // -------------------------------------------------------------- registry

    fun addBody(body: Body2D) {
        if (!bodies.contains(body)) bodies.add(body)
    }

    fun removeBody(body: Body2D) {
        bodies.remove(body)
    }

    fun addTileMap(map: TileMap) {
        if (!tileMaps.contains(map)) tileMaps.add(map)
    }

    fun removeTileMap(map: TileMap) {
        tileMaps.remove(map)
    }

    fun clear() {
        bodies.clear()
        tileMaps.clear()
    }

    // ------------------------------------------------------------------ step

    fun step(dt: Float) {
        if (dt <= 0f) return

        // 1. Movers: static bodies with velocity (moving platforms).
        for (b in bodies) {
            if (b is StaticBody2D && b.active) {
                if (b.velocity.x != 0f || b.velocity.y != 0f) {
                    b.position.add(b.velocity.x * dt, b.velocity.y * dt)
                }
            }
        }

        // Rebuild the broadphase at current positions.
        broadphase.clear()
        for (b in bodies) {
            if (!b.active || b is Area2D) continue
            broadphase.insert(b.getAABB(tmpRectA), b)
        }

        // 2. Kinematic bodies: velocity-driven move-and-slide.
        for (b in bodies) {
            if (b is KinematicBody2D && b.active) {
                val dx = (b.velocity.x + b.groundVelocity.x) * dt
                val dy = (b.velocity.y + b.groundVelocity.y) * dt
                b.groundVelocity.setZero()
                moveAndSlide(b, dx, dy)
            }
        }

        // 3. Dynamic bodies: integrate, then resolve contacts.
        for (b in bodies) {
            if (b is RigidBody2D && b.active && !b.frozen) {
                if (b.useGravity) {
                    b.velocity.add(gravityX * b.gravityScale * dt, gravityY * b.gravityScale * dt)
                }
                if (b.linearDamping > 0f) {
                    b.velocity.scale(1f / (1f + b.linearDamping * dt))
                }
                b.position.add(b.velocity.x * dt, b.velocity.y * dt)
            }
        }
        resolveRigidBodies()

        // 4. Sensor areas.
        for (b in bodies) {
            if (b is Area2D && b.active) {
                b.updateOverlaps(bodies)
            }
        }
    }

    // --------------------------------------------------------- move and slide

    /**
     * Slides [body] by (dx, dy) against statics, tiles, frozen/dynamic bodies
     * and one-way platforms. Updates [KinematicBody2D.hits], [isOnFloor],
     * [isOnWall], [isOnCeiling] and [groundVelocity].
     */
    fun moveAndSlide(body: KinematicBody2D, dx: Float, dy: Float) {
        val hits = body.hits
        hits.clear()
        val wasOnFloor = body.isOnFloor
        val pushVX = body.velocity.x
        val pushVY = body.velocity.y
        body.isOnFloor = false
        body.isOnWall = false
        body.isOnCeiling = false

        val hx = body.shape.halfExtentsX
        val hy = body.shape.halfExtentsY
        val eps = 0.01f

        // Candidate colliders around the swept path.
        val start = body.getAABB(tmpRectA)
        val sweepLeft = min(start.x, start.x + dx) - 2f
        val sweepTop = min(start.y, start.y + dy) - 2f
        tmpRectB.set(
            sweepLeft,
            sweepTop,
            start.width + abs(dx) + 4f,
            start.height + abs(dy) + 4f
        )
        candidates.clear()
        gatherCandidates(tmpRectB, body, candidates)
        if (candidates.isEmpty() && dx == 0f && dy == 0f) return

        // ---- X axis
        if (dx != 0f) {
            body.position.x += dx
            var aabb = body.getAABB(tmpRectA)
            for (c in candidates) {
                if (c.oneWay) continue
                if (!aabb.intersects(c.rect)) continue
                body.position.x =
                    if (dx > 0f) c.rect.left - hx - eps else c.rect.right + hx + eps
                body.velocity.x = 0f
                body.isOnWall = true
                // Kinematic bodies push dynamic bodies they run into.
                val pushedX = c.body as? RigidBody2D
                if (pushedX != null && !pushedX.frozen) {
                    pushedX.velocity.x += pushVX * 0.6f
                }
                hits.add(
                    KinematicHit(
                        if (dx > 0f) -1f else 1f, 0f,
                        c.body, if (c.body == null) c.rect.copy() else null
                    )
                )
                aabb = body.getAABB(tmpRectA)
            }
        }

        // ---- Y axis
        val bottomBefore = body.getAABB(tmpRectA).bottom
        if (dy != 0f) {
            body.position.y += dy
            var aabb = body.getAABB(tmpRectA)
            for (c in candidates) {
                if (!aabb.intersects(c.rect)) continue
                if (c.oneWay) {
                    if (dy <= 0f) continue
                    if (bottomBefore > c.rect.top + 0.5f) continue
                }
                if (dy > 0f) {
                    body.position.y = c.rect.top - hy - eps
                    body.velocity.y = 0f
                    body.isOnFloor = true
                    val mover = c.body as? StaticBody2D
                    if (mover != null) body.groundVelocity.set(mover.velocity)
                    val pushedY = c.body as? RigidBody2D
                    if (pushedY != null && !pushedY.frozen) {
                        pushedY.velocity.y += pushVY * 0.25f
                    }
                    hits.add(
                        KinematicHit(
                            0f, -1f,
                            c.body, if (c.body == null) c.rect.copy() else null
                        )
                    )
                } else {
                    body.position.y = c.rect.bottom + hy + eps
                    body.velocity.y = 0f
                    body.isOnCeiling = true
                    hits.add(
                        KinematicHit(
                            0f, 1f,
                            c.body, if (c.body == null) c.rect.copy() else null
                        )
                    )
                }
                aabb = body.getAABB(tmpRectA)
            }
        }

        // ---- Floor snap: keeps the body glued to platforms/ground while walking
        //      (and while riding movers that move down), without affecting jumps.
        if (wasOnFloor && !body.isOnFloor && body.velocity.y >= 0f && dy >= 0f) {
            val snap = 4f
            body.position.y += snap
            val aabb = body.getAABB(tmpRectA)
            for (c in candidates) {
                if (!aabb.intersects(c.rect)) continue
                body.position.y = c.rect.top - hy - eps
                body.velocity.y = 0f
                body.isOnFloor = true
                val mover = c.body as? StaticBody2D
                if (mover != null) body.groundVelocity.set(mover.velocity)
                hits.add(
                    KinematicHit(
                        0f, -1f,
                        c.body, if (c.body == null) c.rect.copy() else null
                    )
                )
                break
            }
            if (!body.isOnFloor) {
                body.position.y -= snap
            }
        }
    }

    private class Candidate(
        val body: Body2D?,
        val rect: Rect2,
        val oneWay: Boolean
    )

    private fun gatherCandidates(area: Rect2, self: Body2D, out: MutableList<Candidate>) {
        queryScratch.clear()
        broadphase.query(area, queryScratch)
        for (b in queryScratch) {
            if (b === self || !b.active) continue
            if (b is Area2D || b is KinematicBody2D) continue
            if (!self.collidesWith(b)) continue
            val aabb = b.getAABB(tmpRectC)
            if (aabb.intersects(area)) {
                out.add(Candidate(b, aabb.copy(), b.oneWay))
            }
        }
        for (map in tileMaps) {
            if (!map.visible) continue
            map.forEachTileIn(area) { col, row, tile ->
                if (tile.solid) {
                    out.add(Candidate(null, map.cellRect(col, row), tile.oneWay))
                }
            }
        }
    }

    // -------------------------------------------------------- rigid dynamics

    private fun resolveRigidBodies() {
        val rigid = ArrayList<RigidBody2D>()
        rigidIndices.clear()
        for (b in bodies) {
            if (b is RigidBody2D && b.active && !b.frozen) {
                rigidIndices[b] = rigid.size
                rigid.add(b)
            }
        }

        // Rebuild the broadphase after integration (positions changed).
        broadphase.clear()
        for (b in bodies) {
            if (!b.active || b is Area2D) continue
            broadphase.insert(b.getAABB(tmpRectA), b)
        }

        for (r in rigid) {
            // Against tiles.
            val aabb = r.getAABB(tmpRectA).copy()
            for (map in tileMaps) {
                if (!map.visible) continue
                map.forEachTileIn(aabb) { col, row, tile ->
                    if (tile.solid) {
                        val rect = map.cellRect(col, row)
                        val cx = rect.centerX
                        val cy = rect.centerY
                        val tileShape = CollisionShape.Box(rect.width * 0.5f, rect.height * 0.5f)
                        if (Collisions.collide(
                                r.shape, r.position.x, r.position.y,
                                tileShape, cx, cy, manifold
                            )
                        ) {
                            applyRigidContact(r, null, 0f, 0f, 0f, 0f)
                        }
                    }
                }
            }

            // Against neighbours from the broadphase.
            queryScratch.clear()
            broadphase.query(aabb, queryScratch)
            for (b in queryScratch) {
                if (b === r || !b.active) continue
                if (b is Area2D) continue

                val pairIndex = rigidIndices[b]
                if (pairIndex != null) {
                    // Rigid vs rigid pair — process each pair once.
                    if (pairIndex > (rigidIndices[r] ?: -1) && r.collidesWith(b)) {
                        if (Collisions.collide(
                                r.shape, r.position.x, r.position.y,
                                b.shape, b.position.x, b.position.y, manifold
                            )
                        ) {
                            applyRigidPair(r, b as RigidBody2D)
                        }
                    }
                    continue
                }

                // Static / kinematic obstacle (immovable).
                if (!r.collidesWith(b)) continue
                if (Collisions.collide(
                        r.shape, r.position.x, r.position.y,
                        b.shape, b.position.x, b.position.y, manifold
                    )
                ) {
                    applyRigidContact(r, b, b.velocity.x, b.velocity.y, b.restitution, b.friction)
                }
            }
        }
    }

    /**
     * Resolves contact between [rigid] (shape A) and an immovable obstacle
     * (shape B, infinite mass). The manifold normal points from A to B.
     */
    private fun applyRigidContact(
        rigid: RigidBody2D,
        obstacle: Body2D?,
        obstacleVX: Float,
        obstacleVY: Float,
        obstacleRestitution: Float,
        obstacleFriction: Float
    ) {
        // Positional correction: push A out along -normal (B is immovable).
        val percent = 0.7f
        val slop = 0.2f
        val correction = max(manifold.depth - slop, 0f) * percent
        rigid.position.x -= manifold.normalX * correction
        rigid.position.y -= manifold.normalY * correction

        val rvx = obstacleVX - rigid.velocity.x
        val rvy = obstacleVY - rigid.velocity.y
        val velAlongNormal = rvx * manifold.normalX + rvy * manifold.normalY
        if (velAlongNormal > 0f) return

        val e = min(rigid.restitution, obstacleRestitution)
        val invMassSum = rigid.invMass   // obstacle is immovable (infinite mass)
        if (invMassSum <= 0f) return
        val j = -(1f + e) * velAlongNormal / invMassSum

        rigid.velocity.x -= j * manifold.normalX * rigid.invMass
        rigid.velocity.y -= j * manifold.normalY * rigid.invMass

        // Friction.
        var tx = rvx - velAlongNormal * manifold.normalX
        var ty = rvy - velAlongNormal * manifold.normalY
        val tLen = kotlin.math.sqrt(tx * tx + ty * ty)
        if (tLen > 1e-5f) {
            tx /= tLen
            ty /= tLen
            val jt = -(rvx * tx + rvy * ty) / invMassSum
            val mu = (rigid.friction + obstacleFriction) * 0.5f
            val maxF = j * mu
            val frictionImpulse = if (kotlin.math.abs(jt) < maxF) jt else maxF * kotlin.math.sign(jt)
            rigid.velocity.x -= frictionImpulse * tx * rigid.invMass
            rigid.velocity.y -= frictionImpulse * ty * rigid.invMass
        }
    }

    private fun applyRigidPair(a: RigidBody2D, b: RigidBody2D) {
        val percent = 0.7f
        val slop = 0.2f
        val invMassSum = a.invMass + b.invMass
        if (invMassSum <= 0f) return

        val correction = max(manifold.depth - slop, 0f) * percent / invMassSum
        a.position.x -= manifold.normalX * correction * a.invMass
        a.position.y -= manifold.normalY * correction * a.invMass
        b.position.x += manifold.normalX * correction * b.invMass
        b.position.y += manifold.normalY * correction * b.invMass

        val rvx = b.velocity.x - a.velocity.x
        val rvy = b.velocity.y - a.velocity.y
        val velAlongNormal = rvx * manifold.normalX + rvy * manifold.normalY
        if (velAlongNormal > 0f) return

        val e = min(a.restitution, b.restitution)
        val j = -(1f + e) * velAlongNormal / invMassSum

        a.velocity.x -= j * manifold.normalX * a.invMass
        a.velocity.y -= j * manifold.normalY * a.invMass
        b.velocity.x += j * manifold.normalX * b.invMass
        b.velocity.y += j * manifold.normalY * b.invMass

        var tx = rvx - velAlongNormal * manifold.normalX
        var ty = rvy - velAlongNormal * manifold.normalY
        val tLen = kotlin.math.sqrt(tx * tx + ty * ty)
        if (tLen > 1e-5f) {
            tx /= tLen
            ty /= tLen
            val jt = -(rvx * tx + rvy * ty) / invMassSum
            val mu = (a.friction + b.friction) * 0.5f
            val maxF = j * mu
            val frictionImpulse = if (kotlin.math.abs(jt) < maxF) jt else maxF * kotlin.math.sign(jt)
            a.velocity.x -= frictionImpulse * tx * a.invMass
            a.velocity.y -= frictionImpulse * ty * a.invMass
            b.velocity.x += frictionImpulse * tx * b.invMass
            b.velocity.y += frictionImpulse * ty * b.invMass
        }
    }

    // --------------------------------------------------------------- raycast

    /**
     * Casts a ray from (fromX, fromY) to (toX, toY) and returns the first hit
     * (bodies and tiles), or null.
     */
    fun raycast(
        fromX: Float,
        fromY: Float,
        toX: Float,
        toY: Float,
        mask: Int = 0xFFFF
    ): RayHit? {
        val dx = toX - fromX
        val dy = toY - fromY

        val left = min(fromX, toX) - 2f
        val top = min(fromY, toY) - 2f
        tmpRectD.set(left, top, abs(dx) + 4f, abs(dy) + 4f)

        var bestT = 2f
        var hitX = 0f
        var hitY = 0f
        var hitNX = 0f
        var hitNY = 0f
        var hitBody: Body2D? = null

        val tOut = FloatArray(1)

        for (b in bodies) {
            if (!b.active || b is Area2D) continue
            if ((b.layer and mask) == 0) continue
            val aabb = b.getAABB(tmpRectC)
            if (!aabb.intersects(tmpRectD)) continue
            if (rayAabb(fromX, fromY, dx, dy, aabb, tOut)) {
                val t = tOut[0]
                if (t in 0f..1f && t < bestT) {
                    bestT = t
                    hitX = fromX + dx * t
                    hitY = fromY + dy * t
                    val n = normalFromPoint(aabb, hitX, hitY)
                    hitNX = n.x
                    hitNY = n.y
                    hitBody = b
                }
            }
        }

        for (map in tileMaps) {
            if (!map.visible) continue
            map.forEachTileIn(tmpRectD) { col, row, tile ->
                if (tile.solid) {
                    val rect = map.cellRect(col, row)
                    if (rayAabb(fromX, fromY, dx, dy, rect, tOut)) {
                        val t = tOut[0]
                        if (t in 0f..1f && t < bestT) {
                            bestT = t
                            hitX = fromX + dx * t
                            hitY = fromY + dy * t
                            val n = normalFromPoint(rect, hitX, hitY)
                            hitNX = n.x
                            hitNY = n.y
                            hitBody = null
                        }
                    }
                }
            }
        }

        return if (bestT <= 1f) {
            RayHit(hitX, hitY, hitNX, hitNY, bestT * kotlin.math.sqrt(dx * dx + dy * dy), hitBody)
        } else {
            null
        }
    }

    private fun rayAabb(px: Float, py: Float, dx: Float, dy: Float, rect: Rect2, outT: FloatArray): Boolean {
        var tMin = 0f
        var tMax = 1f

        if (abs(dx) < 1e-8f) {
            if (px < rect.left || px > rect.right) return false
        } else {
            var t1 = (rect.left - px) / dx
            var t2 = (rect.right - px) / dx
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            if (tMin > tMax) return false
        }

        if (abs(dy) < 1e-8f) {
            if (py < rect.top || py > rect.bottom) return false
        } else {
            var t1 = (rect.top - py) / dy
            var t2 = (rect.bottom - py) / dy
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            if (tMin > tMax) return false
        }

        outT[0] = tMin
        return true
    }

    private fun normalFromPoint(rect: Rect2, px: Float, py: Float): com.twodzone.engine.math.Vector2 {
        val dl = abs(px - rect.left)
        val dr = abs(px - rect.right)
        val dt = abs(py - rect.top)
        val db = abs(py - rect.bottom)
        var minV = dl
        var nx = -1f
        var ny = 0f
        if (dr < minV) { minV = dr; nx = 1f; ny = 0f }
        if (dt < minV) { minV = dt; nx = 0f; ny = -1f }
        if (db < minV) { nx = 0f; ny = 1f }
        return com.twodzone.engine.math.Vector2(nx, ny)
    }
}
