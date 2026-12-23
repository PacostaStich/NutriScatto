package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object ImageUtils {

    private const val MAX_DIMENSION_PX = 1024

    fun createTempCameraUri(context: Context): Uri {
        val photosDir = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File(photosDir, "scan_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height)
                    if (longest > MAX_DIMENSION_PX) {
                        val scale = MAX_DIMENSION_PX.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (width * scale).roundToInt().coerceAtLeast(1),
                            (height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                decodeLegacyScaledBitmap(context, uri)
            } ?: return@withContext null

            if (rawBitmap.config == Bitmap.Config.ARGB_8888) {
                rawBitmap
            } else {
                rawBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: rawBitmap
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeLegacyScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origWidth = boundsOptions.outWidth
        val origHeight = boundsOptions.outHeight
        if (origWidth <= 0 || origHeight <= 0) return null

        var inSampleSize = 1
        val longest = max(origWidth, origHeight)
        while (longest / inSampleSize > MAX_DIMENSION_PX * 2) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val sampledLongest = max(sampled.width, sampled.height)
        if (sampledLongest <= MAX_DIMENSION_PX) return sampled

        val scale = MAX_DIMENSION_PX.toFloat() / sampledLongest.toFloat()
        val targetW = (sampled.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (sampled.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
        if (scaled != sampled) {
            sampled.recycle()
        }
        return scaled
    }

    suspend fun saveLogThumbnail(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val thumbsDir = File(context.filesDir, "log_thumbs").apply { mkdirs() }
            val file = File(thumbsDir, "thumb_${UUID.randomUUID()}.jpg")
            val maxThumbPx = 320
            val longest = max(bitmap.width, bitmap.height)
            val thumbBitmap = if (longest > maxThumbPx) {
                val scale = maxThumbPx.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                    (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            file.outputStream().use { out ->
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (thumbBitmap != bitmap) {
                thumbBitmap.recycle()
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadThumbnail(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyThumbnail(context: Context, sourcePath: String?): String? = withContext(Dispatchers.IO) {
        if (sourcePath.isNullOrBlank()) return@withContext null
        try {
            val source = File(sourcePath)
            if (!source.exists()) return@withContext null
            val thumbsDir = File(context.filesDir, "log_thumbs").apply { mkdirs() }
            val dest = File(thumbsDir, "thumb_${UUID.randomUUID()}.jpg")
            source.copyTo(dest, overwrite = true)
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteThumbnail(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        try {
            File(path).delete()
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }
}
