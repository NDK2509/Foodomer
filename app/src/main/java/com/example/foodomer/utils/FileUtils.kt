package com.example.foodomer.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI

private const val MAX_IMAGE_DIMENSION = 1080
private const val JPEG_QUALITY = 88

/**
 * Safely decodes, downsamples, applies EXIF orientation, and saves a picked image URI
 * into app-private pictures storage on [Dispatchers.IO]. Returns null if decoding or saving fails.
 */
suspend fun saveUriIntoExternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // Pass 1: Read bounds only to compute sample size without OOM.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsRead = try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
                true
            } ?: false
        } catch (_: SecurityException) {
            return@withContext null
        } catch (_: IOException) {
            return@withContext null
        }
        if (!boundsRead || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return@withContext null
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION)

        // Read EXIF orientation safely (some providers may not include EXIF headers).
        val orientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        // Pass 2: Decode downsampled bitmap.
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IOException) {
            null
        } ?: return@withContext null

        var rotatedBitmap: Bitmap? = null
        val pictureDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: context.filesDir
        val newFile = File(pictureDir, "foodomer-${System.currentTimeMillis()}.jpg")

        try {
            rotatedBitmap = applyExifOrientation(decoded, orientation)
            if (!pictureDir.exists()) {
                pictureDir.mkdirs()
            }
            FileOutputStream(newFile).use { out ->
                val compressed = rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.flush()
                if (!compressed) {
                    newFile.delete()
                    return@withContext null
                }
            }
            newFile.toUri().toString()
        } catch (_: IOException) {
            newFile.delete()
            null
        } catch (_: SecurityException) {
            newFile.delete()
            null
        } finally {
            if (rotatedBitmap != null && rotatedBitmap !== decoded && !rotatedBitmap.isRecycled) {
                rotatedBitmap.recycle()
            }
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var inSampleSize = 1
    while (width / inSampleSize > maxDimension || height / inSampleSize > maxDimension) {
        inSampleSize *= 2
    }
    return inSampleSize.coerceAtLeast(1)
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return try {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: OutOfMemoryError) {
        bitmap
    }
}

/**
 * Safely deletes a local file URI if it points to an existing local file.
 */
fun deleteImageByUri(uriStr: String?): Boolean {
    if (uriStr.isNullOrBlank()) return false
    return try {
        val file = when {
            uriStr.startsWith("file://") -> File(URI.create(uriStr))
            uriStr.startsWith("/") -> File(uriStr)
            else -> return false
        }
        file.exists() && file.delete()
    } catch (_: Exception) {
        false
    }
}

/**
 * Creates a temporary FileProvider content URI in app cache for direct camera capture.
 */
fun createTempCameraPhotoUri(context: Context): Uri {
    val captureDir = File(context.cacheDir, "camera_captures")
    if (!captureDir.exists()) {
        captureDir.mkdirs()
    }
    val photoFile = File(captureDir, "camera-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}
