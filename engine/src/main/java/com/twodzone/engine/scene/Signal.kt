package com.twodzone.engine.scene

/**
 * Minimal observer/signal system. Connect handlers and emit events.
 * [connect] returns a lambda that disconnects the handler again.
 */
class Signal<T> {
    private val handlers = ArrayList<(T) -> Unit>()

    fun connect(handler: (T) -> Unit): () -> Unit {
        handlers.add(handler)
        return { handlers.remove(handler) }
    }

    fun emit(value: T) {
        // Copy so handlers may connect/disconnect during emission.
        for (handler in ArrayList(handlers)) handler(value)
    }

    fun clear() {
        handlers.clear()
    }

    val handlerCount: Int get() = handlers.size
}

/** A signal without payload. */
class Signal0 {
    private val handlers = ArrayList<() -> Unit>()

    fun connect(handler: () -> Unit): () -> Unit {
        handlers.add(handler)
        return { handlers.remove(handler) }
    }

    fun emit() {
        for (handler in ArrayList(handlers)) handler()
    }

    fun clear() {
        handlers.clear()
    }

    val handlerCount: Int get() = handlers.size
}
