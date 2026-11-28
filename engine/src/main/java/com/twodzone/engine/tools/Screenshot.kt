package com.twodzone.engine.tools

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import java.io.File
import java.io.FileOutputStream

/**
 * Screenshot capture tool (API 26+, PixelCopy). Saves a PNG into the app's
 * external Pictures directory and reports the file back.
 */
object Screenshot {

    /**
     * Captures the surface view's current frame. Calls [onDone] with the saved
     * file (or null on failure) on the main thread.
     */
    fun capture(view: SurfaceView, onDone: (File?) -> Unit) {
        val finish: (File?) -> Unit = { file ->
            view.post { onDone(file) }
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            finish(null)
            return
        }
        try {
            val w = view.width
            val h = view.height
            if (w <= 0 || h <= 0) {
                finish(null)
                return
            }
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            PixelCopy.request(
                view,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        finish(savePng(view, bitmap))
                    } else {
                        finish(null)
                    }
                    bitmap.recycle()
                },
                Handler(Looper.getMainLooper())
            )
        } catch (_: Exception) {
            finish(null)
        }
    }

    private fun savePng(view: SurfaceView, bitmap: Bitmap): File? {
        return try {
            val dir = view.context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: return null
            dir.mkdirs()
            val file = File(dir, "2dzone-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file
        } catch (_: Exception) {
            null
        }
    }

    /** Decodes a saved screenshot back into a texture-ready bitmap. */
    fun load(file: File): Bitmap? = BitmapFactory.decodeFile(file.absolutePath)
}
