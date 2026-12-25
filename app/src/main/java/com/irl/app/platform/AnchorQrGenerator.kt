package com.irl.app.platform

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.irl.app.data.IrlSpace
import com.irl.app.data.WorldAnchor
import java.io.File

internal object AnchorQrGenerator {
    fun encodeQrMatrix(anchorId: String, sizePx: Int = 560): BitMatrix? {
        val uri = AnchorUriParser.formatUri(anchorId) ?: return null
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        return QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    }

    fun createQrBitmap(anchorId: String, sizePx: Int = 560): Bitmap? {
        val matrix = encodeQrMatrix(anchorId, sizePx) ?: return null
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        val ink = 0xFF0E1318.toInt()
        val paper = 0xFFF8FAFC.toInt()
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) ink else paper
            }
        }
        return createBitmap(width, height).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun createPrintableAnchorCardBitmap(anchor: WorldAnchor): Bitmap? {
        val qrBitmap = createQrBitmap(anchor.id, 540) ?: return null
        val size = 1080
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFF0E1318.toInt())

        val backdrop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f,
                size * 0.38f,
                size * 0.9f,
                intArrayOf(0xFF2B3847.toInt(), 0xFF141B23.toInt(), 0xFF0B0F14.toInt()),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), backdrop)

        val centerX = size / 2f
        val space = IrlSpace.fromId(anchor.spaceId)

        drawCenteredText(canvas, "irl.", centerX, 112f, 54f, 0xFFD2DCE6.toInt(), bold = true)
        drawCenteredText(canvas, space.label, centerX, 166f, 28f, 0xFFAAB6C4.toInt())

        val cardRect = RectF(230f, 210f, 850f, 830f)
        canvas.drawRoundRect(
            cardRect,
            40f,
            40f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8FAFC.toInt() },
        )
        canvas.drawBitmap(qrBitmap, 270f, 250f, null)

        drawCenteredText(canvas, anchor.label, centerX, 916f, 48f, 0xFFF3F6FA.toInt(), bold = true)
        val detail = if (anchor.taskTitle.isNotBlank()) {
            "${anchor.taskTitle} (${anchor.durationMinutes} min)"
        } else {
            "Scan in IRL to toggle ${space.label}"
        }
        drawCenteredText(canvas, detail, centerX, 976f, 28f, 0xFFD2DCE6.toInt())
        qrBitmap.recycle()
        return bitmap
    }

    fun shareAnchorCard(context: Context, anchor: WorldAnchor): Boolean {
        val card = createPrintableAnchorCardBitmap(anchor) ?: return false
        return runCatching {
            val directory = File(context.cacheDir, "anchor-cards").apply { mkdirs() }
            val image = File(directory, "anchor-${anchor.id}.png")
            image.outputStream().use { stream ->
                check(card.compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", image)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "IRL anchor card", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share IRL Anchor card"))
            true
        }.onFailure {
            Toast.makeText(context, "The Anchor card could not be shared.", Toast.LENGTH_SHORT).show()
        }.getOrDefault(false).also {
            card.recycle()
        }
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baseline: Float,
        textSize: Float,
        color: Int,
        bold: Boolean = false,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        canvas.drawText(text, centerX, baseline, paint)
    }
}
