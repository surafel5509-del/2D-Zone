package com.twodzone.engine.util

/**
 * A simple object pool to avoid allocation churn (particles, bullets, ...).
 *
 * ```
 * val pool = Pool { Bullet() }
 * val bullet = pool.obtain()
 * ...
 * pool.release(bullet)
 * ```
 */
class Pool<T>(private val factory: () -> T) {

    private val free = ArrayList<T>()

    val availableCount: Int get() = free.size

    fun obtain(): T {
        return if (free.isEmpty()) factory() else free.removeAt(free.size - 1)
    }

    fun release(item: T) {
        free.add(item)
    }

    fun clear() {
        free.clear()
    }
}
