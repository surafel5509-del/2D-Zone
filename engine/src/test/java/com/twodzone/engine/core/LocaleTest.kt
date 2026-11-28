package com.twodzone.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocaleTest {

    @Before
    fun resetLanguage() {
        Locale.language = "en"
    }

    @Test
    fun translatesInCurrentLanguage() {
        Locale.addLanguage("en", mapOf("play" to "PLAY"))
        Locale.addLanguage("am", mapOf("play" to "ጨዋታ"))
        assertEquals("PLAY", Locale.tr("play"))
        Locale.language = "am"
        assertEquals("ጨዋታ", Locale.tr("play"))
    }

    @Test
    fun fallsBackToEnglish() {
        Locale.addLanguage("en", mapOf("only_en" to "hello"))
        Locale.addLanguage("fr", mapOf("other" to "salut"))
        Locale.language = "fr"
        assertEquals("hello", Locale.tr("only_en"))
    }

    @Test
    fun fallsBackToKey() {
        Locale.addLanguage("en", mapOf("known" to "OK"))
        assertEquals("missing_key_xyz", Locale.tr("missing_key_xyz"))
    }

    @Test
    fun formatsNumbers() {
        Locale.addLanguage("en", mapOf("score" to "Score: %d"))
        assertEquals("Score: 1200", Locale.tr("score", 1200))
    }

    @Test
    fun hasAndAvailableLanguages() {
        Locale.addLanguage("en", mapOf("a" to "A"))
        Locale.addLanguage("am", mapOf("a" to "አ"))
        Locale.language = "en"
        assertTrue(Locale.has("a"))
        assertFalse(Locale.has("b"))
        // singleton state can include languages from other tests — just require ours
        assertTrue(Locale.availableLanguages.containsAll(listOf("am", "en")))
    }
}
