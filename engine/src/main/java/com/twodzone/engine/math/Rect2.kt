package com.twodzone.engine.math

/**
 * Axis-aligned rectangle. (x, y) is the top-left corner; width/height extend
 * to the right and downward (screen/world space is y-down).
 */
class Rect2(
    @JvmField var x: Float = 0f,
    @JvmField var y: Float = 0f,
    @JvmField var width: Float = 0f,
    @JvmField var height: Float = 0f
) {

    val left: Float get() = x
    val top: Float get() = y
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width * 0.5f
    val centerY: Float get() = y + height * 0.5f

    fun set(x: Float, y: Float, width: Float, height: Float): Rect2 {
        this.x = x
        this.y = y
        this.width = width
        this.height = height
        return this
    }

    fun set(other: Rect2): Rect2 = set(other.x, other.y, other.width, other.height)

    fun copy(): Rect2 = Rect2(x, y, width, height)

    fun contains(px: Float, py: Float): Boolean =
        px >= x && px < x + width && py >= y && py < y + height

    fun contains(v: Vector2): Boolean = contains(v.x, v.y)

    fun intersects(o: Rect2): Boolean =
        x < o.x + o.width && x + width > o.x && y < o.y + o.height && y + height > o.y

    /** Overlap test with a circle. */
    fun intersectsCircle(cx: Float, cy: Float, radius: Float): Boolean {
        val nx = Mathf.clamp(cx, x, x + width)
        val ny = Mathf.clamp(cy, y, y + height)
        val dx = cx - nx
        val dy = cy - ny
        return dx * dx + dy * dy <= radius * radius
    }

    fun expand(dx: Float, dy: Float): Rect2 {
        x -= dx
        y -= dy
        width += dx * 2f
        height += dy * 2f
        return this
    }

    fun grow(amount: Float): Rect2 = expand(amount, amount)

    fun center(): Vector2 = Vector2(centerX, centerY)

    override fun toString(): String = "Rect2($x, $y, $width, $height)"
}
