package com.irl.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File

internal enum class RankShareFormat(val width: Int, val height: Int, val label: String) {
    Square(1080, 1080, "Square (1:1)"),
    Story(1080, 1920, "Story (9:16)"),
}

@Composable
internal fun RankSharePreviewDialog(rank: UiRankProgress, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var format by rememberSaveable { mutableStateOf(RankShareFormat.Square) }
    val bitmap = remember(rank, format) { createRankShareBitmap(rank, format) }

    IrlDialog("Share rank", null, onDismiss) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "${format.width} by ${format.height} preview of your ${rank.tierName} rank card",
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(if (format == RankShareFormat.Square) 0.85f else 0.64f)
                .heightIn(max = 360.dp)
                .clip(GlassShape)
                .align(Alignment.CenterHorizontally),
            contentScale = ContentScale.Fit,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            RankShareFormat.entries.forEach { option ->
                IrlButton(
                    label = option.label,
                    onClick = { format = option },
                    filled = format == option,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        DialogActions("Share image", onDismiss, onAccept = {
            shareRankCard(context, bitmap)
            onDismiss()
        })
    }
}

internal fun createRankShareBitmap(
    rank: UiRankProgress,
    format: RankShareFormat = RankShareFormat.Square,
): Bitmap = drawRankCard(rank, format)

private fun drawRankCard(rank: UiRankProgress, format: RankShareFormat): Bitmap {
    val width = format.width
    val height = format.height
    val story = format == RankShareFormat.Story
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF0E1318.toInt())
    val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f,
            height * (if (story) 0.34f else 0.40f),
            width * 0.95f,
            intArrayOf(0xFF2B3847.toInt(), 0xFF141B23.toInt(), 0xFF0B0F14.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

    val accent = rank.tierColor.toInt()
    val centerX = width / 2f
    val brandY = if (story) 220f else 128f
    val emblemY = if (story) 790f else 486f
    val emblemSize = if (story) 510f else 420f
    val rankNameY = if (story) 1210f else 825f
    val footerLineY = if (story) 1690f else 926f
    val footerTextY = if (story) 1775f else 992f

    drawText(canvas, "irl.", centerX, brandY, 64f, 0xFFD2DCE6.toInt(), bold = true)
    drawText(canvas, "MY RANK", centerX, emblemY - emblemSize * 0.62f, 24f, 0xFFAAB6C4.toInt(), letterSpacing = 5f)

    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            centerX,
            emblemY,
            emblemSize * 0.72f,
            intArrayOf((accent and 0x00FFFFFF) or 0x55000000, 0x000E1318),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(centerX, emblemY, emblemSize * 0.72f, halo)

    val shape = RankArt.shape(rank.tierName)
    val emblem = shape.androidPaths(centerX, emblemY, emblemSize)
    val darkValley = androidx.core.graphics.ColorUtils.blendARGB(accent, 0xFF000000.toInt(), 0.70f)
    val brightCrest = androidx.core.graphics.ColorUtils.blendARGB(accent, 0xFFFFFFFF.toInt(), 0.88f)
    val midShadow = androidx.core.graphics.ColorUtils.blendARGB(accent, 0xFF000000.toInt(), 0.42f)
    val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            centerX - emblemSize * 0.5f,
            emblemY - emblemSize * 0.5f,
            centerX + emblemSize * 0.5f,
            emblemY + emblemSize * 0.5f,
            intArrayOf(darkValley, accent, brightCrest, midShadow, accent, darkValley),
            floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    emblem.forEach { canvas.drawPath(it, metalPaint) }
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brightCrest
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeJoin = Paint.Join.ROUND
    }
    emblem.forEach { canvas.drawPath(it, rim) }

    drawText(canvas, rank.tierName, centerX, rankNameY, if (story) 104f else 88f, 0xFFF3F6FA.toInt(), bold = true)
    canvas.drawRoundRect(
        RectF(width * 0.28f, footerLineY, width * 0.72f, footerLineY + 4f),
        2f,
        2f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55D2DCE6 },
    )
    drawText(canvas, "More life. Less scrolling.", centerX, footerTextY, 28f, 0xFFD2DCE6.toInt())
    return bitmap
}

private fun drawText(
    canvas: Canvas,
    text: String,
    centerX: Float,
    baseline: Float,
    textSize: Float,
    color: Int,
    bold: Boolean = false,
    letterSpacing: Float = 0f,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        this.letterSpacing = letterSpacing / textSize
    }
    canvas.drawText(text, centerX, baseline, paint)
}

private fun shareRankCard(context: Context, bitmap: Bitmap) {
    sharePngBitmap(
        context = context,
        bitmap = bitmap,
        subdir = "rank-share",
        filename = "irl-rank.png",
        chooserTitle = "Share your IRL rank",
        failureMessage = "The rank card could not be shared.",
    )
}

internal fun sharePngBitmap(
    context: Context,
    bitmap: Bitmap,
    subdir: String,
    filename: String,
    chooserTitle: String,
    failureMessage: String,
) {
    runCatching {
        val directory = File(context.cacheDir, subdir).apply { mkdirs() }
        val image = File(directory, filename)
        image.outputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", image)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }.onFailure {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
    }
}
