package com.example.spotit.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.example.spotit.core.common.AppConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Manages item photographs inside app-private internal storage.
 * Downscales and compresses images efficiently so large raw images are never stored in Room.
 */
@Singleton
class ImageStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val imageDir: File
        get() = File(context.filesDir, AppConstants.IMAGE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun createCameraCaptureFile(): File =
        File(imageDir, "cam_${UUID.randomUUID()}.jpg")

    fun getFileProviderUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: error("Unable to open image stream")

            val oriented = applyExifRotationFromUri(rawBitmap, uri)
            val scaled = scaleDownIfNeeded(oriented, AppConstants.MAX_IMAGE_DIMENSION_PX)
            val outFile = File(imageDir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, AppConstants.JPEG_QUALITY, fos)
            }
            if (scaled !== oriented) scaled.recycle()
            if (oriented !== rawBitmap) oriented.recycle()
            rawBitmap.recycle()
            outFile.absolutePath
        }
    }

    suspend fun compressCapturedFile(file: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                ?: error("Unable to decode captured image")
            val oriented = applyExifRotationFromFile(bitmap, file)
            val scaled = scaleDownIfNeeded(oriented, AppConstants.MAX_IMAGE_DIMENSION_PX)
            FileOutputStream(file).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, AppConstants.JPEG_QUALITY, fos)
            }
            if (scaled !== oriented) scaled.recycle()
            if (oriented !== bitmap) oriented.recycle()
            bitmap.recycle()
            file.absolutePath
        }
    }

    fun deleteImage(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(imageDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    fun deleteAllImages() {
        runCatching { imageDir.listFiles()?.forEach { it.delete() } }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifRotationFromUri(bitmap: Bitmap, uri: Uri): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return rotateBitmap(bitmap, orientation)
    }

    private fun applyExifRotationFromFile(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return rotateBitmap(bitmap, orientation)
    }

    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
