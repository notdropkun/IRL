package com.irl.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File

internal data class RankShareOptions(
    val points: Boolean = false,
    val goalWeeks: Boolean = false,
    val improvementWeeks: Boolean = false,
)

@Composable
internal fun RankSharePreviewDialog(rank: UiRankProgress, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var includePoints by rememberSaveable { mutableStateOf(false) }
    var includeGoalWeeks by rememberSaveable { mutableStateOf(false) }
    var includeImprovementWeeks by rememberSaveable { mutableStateOf(false) }
    val options = RankShareOptions(includePoints, includeGoalWeeks, includeImprovementWeeks)
    val bitmap = remember(rank, options) { createRankShareBitmap(rank, options) }

    IrlDialog("Preview rank card",
        mascotCaption("rank_share_preview", "Rank only is selected by default. Choose any verified progress details to include."),
        onDismiss) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "1080 by 1920 preview of your ${rank.tierName} rank card",
            modifier = Modifier.widthIn(max = 240.dp).fillMaxWidth(.68f).heightIn(max = 390.dp).align(Alignment.CenterHorizontally),
            contentScale = ContentScale.Fit,
        )
        ShareOptionRow("Qualification points", includePoints, { includePoints = it })
        ShareOptionRow("Weeks meeting my stable goal", includeGoalWeeks, { includeGoalWeeks = it })
        ShareOptionRow("Sustainable improvement weeks", includeImprovementWeeks, { includeImprovementWeeks = it })
        Text(mascotCaption("rank_share_private", "The card excludes individual app history."),
            style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
        DialogActions("Share image", onDismiss, onAccept = {
            shareRankCard(context, bitmap)
            onDismiss()
        })
    }
}

@Composable
private fun ShareOptionRow(label: String, selected: Boolean, onSelected: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = selected, role = Role.Checkbox, onValueChange = onSelected).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = selected, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = irlColors.primaryText)
    }
}

internal fun createRankShareBitmap(rank: UiRankProgress, options: RankShareOptions = RankShareOptions()): Bitmap =
    drawRankCard(rank, options)

private fun drawRankCard(rank: UiRankProgress, options: RankShareOptions): Bitmap {
    val width = 1080
    val height = 1920
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF111A20.toInt())
    val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(width * .5f, height * .18f, width * .9f,
            intArrayOf(0xFF405867.toInt(), 0xFF18252C.toInt(), 0xFF111A20.toInt()),
            floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

    val accent = rank.tierColor.toInt()
    val centerX = width / 2f
    drawText(canvas, "irl.", centerX, 210f, 70f, 0xFFC6EFDC.toInt(), bold = true)
    drawText(canvas, "MORE LIFE. LESS SCROLLING.", centerX, 280f, 24f, 0xFFABC1BB.toInt(), letterSpacing = 4f)
    drawText(canvas, "MY RANK", centerX, 460f, 27f, 0xFFABC1BB.toInt(), letterSpacing = 5f)

    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(centerX, 750f, 285f,
            intArrayOf((accent and 0x00FFFFFF) or 0x44000000, 0x00111A20),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawCircle(centerX, 750f, 285f, halo)
    val emblem = Path().apply {
        moveTo(centerX, 525f)
        lineTo(centerX + 198f, 630f)
        lineTo(centerX + 165f, 850f)
        lineTo(centerX, 972f)
        lineTo(centerX - 165f, 850f)
        lineTo(centerX - 198f, 630f)
        close()
    }
    val gemFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(centerX - 50f, 625f, 480f,
            intArrayOf(accent, 0xFF43545B.toInt()), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawPath(emblem, gemFill)
    canvas.drawPath(emblem, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEAF5F0.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f
    })
    drawText(canvas, rank.emblem, centerX, 770f, 66f, 0xFF182322.toInt(), bold = true)

    drawText(canvas, rank.tierName, centerX, 1130f, 96f, 0xFFF0F5F2.toInt(), bold = true)
    drawText(canvas, "A PERSONAL MILESTONE", centerX, 1190f, 25f, 0xFFABC1BB.toInt(), letterSpacing = 4f)

    var detailY = 1370f
    if (options.points) {
        drawText(canvas, "${rank.points} qualification points", centerX, detailY, 36f, 0xFFE4F0EB.toInt())
        detailY += 66f
    }
    if (options.goalWeeks) {
        drawText(canvas, "${rank.goalWeeks} stable-goal weeks", centerX, detailY, 36f, 0xFFE4F0EB.toInt())
        detailY += 66f
    }
    if (options.improvementWeeks) {
        drawText(canvas, "${rank.improvementWeeks} sustainable improvement weeks", centerX, detailY, 31f, 0xFFE4F0EB.toInt())
    }
    canvas.drawRoundRect(RectF(270f, 1690f, 810f, 1695f), 3f, 3f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x556C8C80 })
    drawText(canvas, "More life. Less scrolling.", centerX, 1785f, 31f, 0xFFC6EFDC.toInt())
    drawText(canvas, "IRL · OFFLINE BY DESIGN", centerX, 1840f, 20f, 0xFF8EA7A0.toInt(), letterSpacing = 3f)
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
    runCatching {
        val directory = File(context.cacheDir, "rank-share").apply { mkdirs() }
        val image = File(directory, "irl-rank.png")
        image.outputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", image)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "IRL rank card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share your IRL rank"))
    }.onFailure {
        Toast.makeText(context, "The rank card could not be shared.", Toast.LENGTH_SHORT).show()
    }
}
