package com.twodzone.engine.graphics

import android.graphics.Paint
import com.twodzone.engine.scene.Node2D

/** Simple text node (monospace bitmap font via Android text rendering). */
open class TextLabel(name: String = "Label") : Node2D(name), com.twodzone.engine.core.SerializableNode {

    enum class Align { LEFT, CENTER, RIGHT }

    var text: String = ""

    /** Text size in world units (virtual pixels). */
    var fontSize: Float = 8f

    var color: Int = Colors.WHITE

    var align: Align = Align.LEFT

    /** Optional drop shadow offset (0 = none). */
    var shadow: Float = 0f
    var shadowColor: Int = Colors.BLACK

    fun setText(value: String): TextLabel {
        text = value
        return this
    }

    override fun saveState(obj: org.json.JSONObject) {
        obj.put("text", text)
        obj.put("fontSize", fontSize.toDouble())
        obj.put("color", color)
        obj.put("align", align.ordinal)
        obj.put("shadow", shadow.toDouble())
        obj.put("shadowColor", shadowColor)
    }

    override fun loadState(obj: org.json.JSONObject) {
        text = obj.optString("text", "")
        fontSize = obj.optDouble("fontSize", 8.0).toFloat()
        color = obj.optInt("color", Colors.WHITE)
        val a = obj.optInt("align", 0)
        align = Align.entries.getOrElse(a) { Align.LEFT }
        shadow = obj.optDouble("shadow", 0.0).toFloat()
        shadowColor = obj.optInt("shadowColor", Colors.BLACK)
    }

    override fun draw(r: Renderer) {
        if (text.isEmpty()) return
        val g = globalPosition()
        val gs = globalScale()
        val size = fontSize * gs.x
        val paintAlign = when (align) {
            Align.LEFT -> Paint.Align.LEFT
            Align.CENTER -> Paint.Align.CENTER
            Align.RIGHT -> Paint.Align.RIGHT
        }
        if (shadow > 0f) {
            r.drawText(text, g.x + shadow, g.y + shadow, size, shadowColor, paintAlign, alpha)
        }
        r.drawText(text, g.x, g.y, size, color, paintAlign, alpha)
    }
}
