package com.twodzone.engine.core

import android.content.Context
import org.json.JSONObject

/**
 * Persistent key-value storage (SharedPreferences-backed) for settings,
 * high scores, unlocked levels and small JSON documents.
 */
class SaveSystem(context: Context, name: String = "2dzone-save") {

    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getString(key: String, default: String = ""): String =
        prefs.getString(key, default) ?: default

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, default: Int = 0): Int = prefs.getInt(key, default)

    fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    fun getFloat(key: String, default: Float = 0f): Float = prefs.getFloat(key, default)

    fun putBool(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getBool(key: String, default: Boolean = false): Boolean = prefs.getBoolean(key, default)

    fun putJSON(key: String, obj: JSONObject) {
        putString(key, obj.toString())
    }

    fun getJSON(key: String): JSONObject? {
        val raw = getString(key)
        if (raw.isEmpty()) return null
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun contains(key: String): Boolean = prefs.contains(key)

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
