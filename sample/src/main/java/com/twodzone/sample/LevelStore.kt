package com.twodzone.sample

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists the level character grid (terrain + entities) across sessions —
 * backs the in-game level editor.
 */
object LevelStore {

    private const val FILE_NAME = "custom-level.json"

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).exists()

    fun load(context: Context): List<String>? {
        val f = file(context)
        if (!f.exists()) return null
        return try {
            val obj = JSONObject(f.readText())
            val arr = obj.getJSONArray("rows")
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun save(context: Context, rows: List<String>) {
        val arr = JSONArray()
        for (row in rows) arr.put(row)
        val obj = JSONObject()
        obj.put("rows", arr)
        file(context).writeText(obj.toString())
    }

    fun clear(context: Context) {
        file(context).delete()
    }
}
