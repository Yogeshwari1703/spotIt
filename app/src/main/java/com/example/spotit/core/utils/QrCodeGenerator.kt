package com.example.spotit.core.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.spotit.core.common.AppConstants
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QrCodeGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val qrDir: File
        get() = File(context.filesDir, AppConstants.QR_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[y * sizePx + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    /**
     * Renders a crisp, print-friendly QR label card with SpotIt branding,
     * the box title, and its opaque QR identifier (never exposing personal item contents).
     */
    fun generatePrintableLabel(title: String, qrId: String, payload: String): Bitmap {
        val width = 760
        val height = 960
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B4D3E")
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawRoundRect(24f, 24f, width - 24f, height - 24f, 36f, 36f, borderPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B4D3E")
            textSize = 42f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SpotIt Storage Label", width / 2f, 108f, brandPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1C19")
            textSize = 46f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title.take(28), width / 2f, 180f, titlePaint)

        val qrBitmap = generateQrBitmap(payload, 540)
        canvas.drawBitmap(qrBitmap, (width - 540) / 2f, 225f, null)
        qrBitmap.recycle()

        val idPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#565B54")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(qrId, width / 2f, 825f, idPaint)

        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#757A73")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Scan inside SpotIt to view contents", width / 2f, 878f, hintPaint)

        return bitmap
    }

    fun sharePrintableLabel(title: String, qrId: String, payload: String) {
        val label = generatePrintableLabel(title, qrId, payload)
        val file = File(qrDir, "label_${qrId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.png")
        FileOutputStream(file).use { fos ->
            label.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        label.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SpotIt Label — $title")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share QR Label").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun deleteAllQrImages() {
        runCatching { qrDir.listFiles()?.forEach { it.delete() } }
    }
}
