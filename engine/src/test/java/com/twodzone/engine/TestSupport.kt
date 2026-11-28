package com.twodzone.engine

import org.junit.Assert.assertEquals

/**
 * Float-friendly approx assert for the test suite. JUnit 4's delta overload
 * takes doubles (Kotlin does not widen Float→Double), so tests call this.
 */
fun assertClose(expected: Float, actual: Float, eps: Float = 1e-4f) {
    assertEquals(expected.toDouble(), actual.toDouble(), eps.toDouble())
}

/** Same, with a message. */
fun assertClose(message: String, expected: Float, actual: Float, eps: Float = 1e-4f) {
    assertEquals(message, expected.toDouble(), actual.toDouble(), eps.toDouble())
}
