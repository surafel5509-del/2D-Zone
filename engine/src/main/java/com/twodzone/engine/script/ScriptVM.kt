package com.twodzone.engine.script

/**
 * The engine-facing contract a scripted entity provides. [ScriptNode]
 * implements this over a physics body; tests provide a fake.
 */
interface ScriptHost {
    var x: Float
    var y: Float
    var vx: Float
    var vy: Float
    var gravityScale: Float

    val onFloor: Boolean
    val onWall: Boolean
    val onCeiling: Boolean
    val facingRight: Boolean

    fun setFacing(right: Boolean)
    fun playAnim(name: String)
    fun playSound(name: String)
    fun floorAhead(): Boolean
    fun inputPressed(action: String): Boolean

    /** Player position, or NaN when there is no player in the scene. */
    fun playerX(): Float
    fun playerY(): Float

    val time: Float
    fun destroy()
    fun print(message: String)
}

/**
 * Executes a [ScriptProgram] against a [ScriptHost].
 *
 * Handler semantics: `update` runs every frame; `ready` once; `hit` on
 * demand; `timer N` every N seconds. `wait N` sleeps the *handler* for N
 * seconds (its remaining statements resume after the pause).
 */
class ScriptRuntime(val program: ScriptProgram, val host: ScriptHost) {

    val vars = HashMap<String, Float>(program.initialVars)

    /** Seconds the currently-executing handler should sleep after this pass. */
    var sleepSeconds = 0f
        internal set

    private class HandlerState(val handler: ScriptHandler) {
        var sleepUntil = 0f
        var timerAccum = 0f
        var resumeIndex = 0
    }

    private val states = ArrayList<HandlerState>()
    private var now = 0f

    init {
        for (h in program.handlers) states.add(HandlerState(h))
    }

    /** Runs the `ready` handler. */
    fun start() {
        runEvent("ready")
    }

    /** Advances time, runs `update` and periodic `timer` handlers. */
    fun update(delta: Float) {
        now += delta
        for (state in states) {
            when (state.handler.event) {
                "update" -> runState(state)
                "timer" -> {
                    state.timerAccum += delta
                    if (state.timerAccum >= state.handler.arg) {
                        state.timerAccum = 0f
                        runState(state)
                    }
                }
            }
        }
    }

    /** Fires a one-shot event (`hit`, or any custom name). */
    fun runEvent(event: String) {
        for (state in states) {
            if (state.handler.event == event) runState(state)
        }
    }

    private fun runState(state: HandlerState) {
        if (now < state.sleepUntil) return
        sleepSeconds = 0f
        val body = state.handler.body
        var i = state.resumeIndex
        state.resumeIndex = 0
        while (i < body.size) {
            val keepGoing = body[i].exec(this)
            i++
            if (!keepGoing) {
                // `wait` blocks the rest of the handler this pass.
                if (sleepSeconds > 0f) {
                    state.sleepUntil = now + sleepSeconds
                    state.resumeIndex = i
                }
                return
            }
        }
    }

    // ------------------------------------------------------------ expressions

    fun lookup(name: String): Float {
        return when (name) {
            "self.x" -> host.x
            "self.y" -> host.y
            "self.vx" -> host.vx
            "self.vy" -> host.vy
            "player.x" -> host.playerX()
            "player.y" -> host.playerY()
            "time" -> host.time
            "rand" -> Math.random().toFloat()
            else -> vars[name] ?: 0f
        }
    }

    // ------------------------------------------------------------ conditions

    fun testFlag(name: String): Boolean = when (name) {
        "wall" -> host.onWall
        "floor", "on_floor" -> host.onFloor
        "ceiling" -> host.onCeiling
        "edge" -> !host.floorAhead()
        "key_left" -> host.inputPressed("left")
        "key_right" -> host.inputPressed("right")
        "key_jump" -> host.inputPressed("jump")
        "key_attack" -> host.inputPressed("attack")
        "player_left" -> host.playerX() < host.x
        "player_right" -> host.playerX() > host.x
        "facing_left" -> !host.facingRight
        "facing_right" -> host.facingRight
        else -> false
    }

    fun testNear(radius: Float): Boolean {
        val px = host.playerX()
        val py = host.playerY()
        if (px.isNaN()) return false
        val dx = px - host.x
        val dy = py - host.y
        return dx * dx + dy * dy <= radius * radius
    }
}
