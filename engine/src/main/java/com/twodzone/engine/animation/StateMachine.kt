package com.twodzone.engine.animation

/**
 * A finite state machine for gameplay logic (player states, AI, menus...).
 *
 * ```
 * val sm = StateMachine()
 * sm.addState("idle", onUpdate = { ... })
 * sm.addState("run", onEnter = { anim.play("run") }, onUpdate = { ... })
 * sm.addTransition("idle", "run") { input.isActionPressed("right") }
 * sm.addTransition("run", "idle") { !input.isActionPressed("right") }
 * ...
 * sm.update(delta)
 * ```
 */
class StateMachine {

    class State(
        val name: String,
        val onEnter: () -> Unit = {},
        val onUpdate: (Float) -> Unit = {},
        val onExit: () -> Unit = {}
    )

    private class Transition(
        val from: String,
        val to: String,
        val condition: () -> Boolean
    )

    private val states = LinkedHashMap<String, State>()
    private val transitions = ArrayList<Transition>()

    var currentState: State? = null
        private set

    val stateName: String
        get() = currentState?.name ?: ""

    fun addState(
        name: String,
        onEnter: () -> Unit = {},
        onUpdate: (Float) -> Unit = {},
        onExit: () -> Unit = {}
    ): StateMachine {
        states[name] = State(name, onEnter, onUpdate, onExit)
        return this
    }

    /** Adds a transition evaluated after each update: when [condition] holds, switch to [to]. */
    fun addTransition(from: String, to: String, condition: () -> Boolean): StateMachine {
        transitions.add(Transition(from, to, condition))
        return this
    }

    /** Immediately enters [name] (running its exit/enter hooks). */
    fun forceState(name: String) {
        val next = states[name] ?: return
        val current = currentState
        if (current?.name == name) return
        current?.onExit?.invoke()
        currentState = next
        next.onEnter()
    }

    fun update(delta: Float) {
        currentState?.onUpdate?.invoke(delta)
        for (t in transitions) {
            if (t.from == stateName && t.condition()) {
                forceState(t.to)
                break
            }
        }
    }
}
