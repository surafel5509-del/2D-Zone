package com.twodzone.engine.graphics.backend

/**
 * A 2D affine transform (a c e / b d f), same convention as android Matrix:
 * x' = a*x + c*y + e, y' = b*x + d*y + f. Used by the OpenGL backend to
 * compose camera/viewport transforms on the CPU.
 */
class Matrix32 {

    @JvmField var a = 1f
    @JvmField var b = 0f
    @JvmField var c = 0f
    @JvmField var d = 1f
    @JvmField var e = 0f
    @JvmField var f = 0f

    fun setIdentity(): Matrix32 {
        a = 1f; b = 0f; c = 0f; d = 1f; e = 0f; f = 0f
        return this
    }

    fun set(other: Matrix32): Matrix32 {
        a = other.a; b = other.b; c = other.c
        d = other.d; e = other.e; f = other.f
        return this
    }

    /** Post-multiplies a translation (this = this * T). */
    fun translate(tx: Float, ty: Float): Matrix32 {
        e += a * tx + c * ty
        f += b * tx + d * ty
        return this
    }

    /** Post-multiplies a scale (this = this * S). */
    fun scale(sx: Float, sy: Float): Matrix32 {
        a *= sx; b *= sx
        c *= sy; d *= sy
        return this
    }

    /** Post-multiplies a rotation (this = this * R), radians. */
    fun rotate(rad: Float): Matrix32 {
        val cos = kotlin.math.cos(rad)
        val sin = kotlin.math.sin(rad)
        val na = a * cos + c * sin
        val nb = b * cos + d * sin
        val nc = -a * sin + c * cos
        val nd = -b * sin + d * cos
        a = na; b = nb; c = nc; d = nd
        return this
    }

    /** Transforms a point. */
    fun applyX(x: Float, y: Float): Float = a * x + c * y + e

    fun applyY(x: Float, y: Float): Float = b * x + d * y + f
}
