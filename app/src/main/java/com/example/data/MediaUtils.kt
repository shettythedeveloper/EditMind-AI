package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object MediaUtils {
    private const val TAG = "MediaUtils"

    fun drawableForKey(key: String): Int = when (key) {
        "sunset" -> R.drawable.img_sample_sunset
        "neon" -> R.drawable.img_sample_neon
        "portrait" -> R.drawable.img_sample_portrait
        else -> R.drawable.img_hero_studio
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int = 768): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                    scaleDown(raw, maxDim)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode URI bitmap", e)
                null
            }
        }

    suspend fun loadDrawableBitmap(context: Context, @DrawableRes resId: Int, maxDim: Int = 768): Bitmap =
        withContext(Dispatchers.IO) {
            val raw = BitmapFactory.decodeResource(context.resources, resId)
            scaleDown(raw, maxDim)
        }

    suspend fun extractVideoFrame(context: Context, uri: Uri, maxDim: Int = 768): Bitmap? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                frame?.let { scaleDown(it, maxDim) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to extract video frame", e)
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h)
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    fun buildColorMatrix(
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float = 0f
    ): ColorMatrix {
        val cm = ColorMatrix()
        cm.setSaturation(saturation.coerceIn(0f, 2f))

        val b = brightness * 255f
        val c = contrast.coerceIn(0.4f, 2.2f)
        val t = (1f - c) * 128f + b
        val rWarm = warmth * 28f
        val bCool = -warmth * 22f

        val contrastWarmMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t + rWarm,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t + bCool,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastWarmMatrix)
        return cm
    }

    fun renderFilteredBitmap(
        source: Bitmap,
        adjustments: ColorAdjustments
    ): Bitmap {
        val matrix = Matrix().apply {
            postRotate(adjustments.rotationDeg)
            postScale(
                if (adjustments.flipHorizontal) -1f else 1f,
                if (adjustments.flipVertical) -1f else 1f
            )
        }
        val transformed = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        val output = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                buildColorMatrix(
                    brightness = adjustments.brightness + adjustments.exposure,
                    contrast = adjustments.contrast,
                    saturation = adjustments.saturation,
                    warmth = adjustments.warmth
                )
            )
        }
        canvas.drawBitmap(transformed, 0f, 0f, paint)
        return output
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val isPng = format.equals("PNG", ignoreCase = true)
            val mime = if (isPng) "image/png" else "image/jpeg"
            val ext = if (isPng) "png" else "jpg"
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "editflow_export" }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "${safeName}_${System.currentTimeMillis()}.$ext")
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/EditFlowAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create MediaStore record.")
            resolver.openOutputStream(uri)?.use { out ->
                val compressFormat = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                bitmap.compress(compressFormat, if (isPng) 100 else 95, out)
            } ?: throw IOException("Could not open MediaStore stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Gallery export failed", e)
            Result.failure(e)
        }
    }
}
