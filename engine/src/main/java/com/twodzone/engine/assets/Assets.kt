package com.twodzone.engine.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.twodzone.engine.graphics.Texture
import java.io.File

/** Texture loading helpers. */
class Assets {

    fun loadTexture(context: Context, resId: Int): Texture {
        val bitmap = BitmapFactory.decodeResource(context.resources, resId)
            ?: error("Could not decode resource $resId")
        return Texture(bitmap)
    }

    fun loadTexture(file: File): Texture {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            ?: error("Could not decode file $file")
        return Texture(bitmap)
    }

    fun textureFromBitmap(bitmap: Bitmap): Texture = Texture(bitmap)
}
