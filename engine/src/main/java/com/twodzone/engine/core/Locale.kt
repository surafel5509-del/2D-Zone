package com.twodzone.engine.core

import org.json.JSONObject

/**
 * Tiny localization system: string tables per language with fallback.
 *
 * ```
 * Locale.addLanguage("en", mapOf("play" to "PLAY"))
 * Locale.addLanguage("am", mapOf("play" to "ጨዋታ"))
 * Locale.language = "am"
 * Locale.tr("play")  // -> "ጨዋታ"
 * ```
 */
object Locale {

    private val tables = HashMap<String, Map<String, String>>()

    /** Current language code (e.g. "en", "am"). */
    var language: String = "en"

    val availableLanguages: List<String> get() = tables.keys.sorted()

    fun addLanguage(code: String, strings: Map<String, String>) {
        tables[code] = strings
    }

    /** Adds strings from a JSON object ({key: value, ...}). */
    fun addLanguage(code: String, json: JSONObject) {
        val map = HashMap<String, String>()
        for (key in json.keys()) {
            map[key] = json.optString(key, key)
        }
        tables[code] = map
    }

    /** Looks up [key] in the current language, falling back to "en", then the key. */
    fun tr(key: String): String {
        return tables[language]?.get(key)
            ?: tables["en"]?.get(key)
            ?: key
    }

    /** Looks up a key with a numeric parameter (replaces the first "%d"). */
    fun tr(key: String, number: Int): String = tr(key).replace("%d", number.toString())

    fun has(key: String): Boolean = tables[language]?.containsKey(key) == true
}
