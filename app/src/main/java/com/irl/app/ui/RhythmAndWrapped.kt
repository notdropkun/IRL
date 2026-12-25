package com.irl.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.irl.app.data.WrappedSummary

internal fun WrappedSummary.Companion.fromUiState(state: IrlUiState): WrappedSummary = compute(
    tierName = state.rewards.rank.tierName,
    rankPoints = state.rewards.rank.points,
    tierColor = state.rewards.rank.tierColor,
    completeDays = state.days.filter { it.complete }.map { it.totalMillis },
    validWeeksReclaimedMillis = state.rewards.recaps.filter { it.valid }.map { it.reclaimedMillis },
    validWeekImprovements = state.rewards.recaps.filter { it.valid }.mapNotNull { it.improvementPercent },
    completedTaskCount = state.tasks.count { it.status == UiTaskStatus.Completed },
    anchorTriggerCounts = state.anchors.map { it.triggerCount },
)

@Composable
internal fun HourlyRhythmStrip(
    rows: List<UiHourlyRhythm>,
    selectedHour: Int?,
    colors: IrlColors,
    onSelectHour: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byHour = remember(rows) {
        val lookup = HashMap<Int, UiHourlyRhythm>(24)
        rows.forEach { if (it.hour in 0..23) lookup[it.hour] = it }
        lookup
    }
    val maxActive = remember(byHour) {
        byHour.values.maxOfOrNull { it.activeMillis }?.coerceAtLeast(30 * 60_000L) ?: (30 * 60_000L)
    }
    val summaryDescription = remember(byHour) {
        val peak = byHour.values.maxByOrNull { it.activeMillis }?.takeIf { it.activeMillis > 0L }
        if (peak == null) {
            "24-hour rhythm chart with no active hours recorded yet."
        } else {
            val totalBouts = byHour.values.sumOf { it.scrollBoutCount }
            "24-hour rhythm chart. Peak hour ${formatHourRange(peak.hour)} with " +
                "${formatUsage(peak.activeMillis)} active and $totalBouts scroll bouts today."
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .semantics { contentDescription = summaryDescription }
                .pointerInput(byHour, selectedHour) {
                    detectTapGestures { offset ->
                        if (size.width <= 0) return@detectTapGestures
                        val slot = ((offset.x / size.width.toFloat()) * 24f).toInt().coerceIn(0, 23)
                        onSelectHour(if (selectedHour == slot) null else slot)
                    }
                }
                .drawWithCache {
                    val count = 24
                    val gap = 3.dp.toPx()
                    val markerRadius = 2.dp.toPx()
                    val topSpace = 8.dp.toPx()
                    val bottomSpace = 6.dp.toPx()
                    val slotWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                    val corner = CornerRadius(slotWidth * 0.45f, slotWidth * 0.45f)
                    val trackColor = colors.mutedFill
                    val activeColor = colors.accentText
                    val quietColor = colors.secondaryText.copy(alpha = 0.42f)
                    val strokeSpec = Stroke(width = 1.4.dp.toPx())
                    val usableHeight = (size.height - topSpace - bottomSpace).coerceAtLeast(8f)

                    onDrawBehind {
                        for (hour in 0 until count) {
                            val left = hour * (slotWidth + gap)
                            val row = byHour[hour]
                            val activeMillis = row?.activeMillis ?: 0L
                            val hasMarker = (row?.scrollBoutCount ?: 0) > 0 || (row?.emptyPickupCount ?: 0) >= 2
                            val isSelected = selectedHour == hour
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(left, topSpace),
                                size = Size(slotWidth, usableHeight),
                                cornerRadius = corner,
                            )
                            if (activeMillis > 0L) {
                                val fraction = (activeMillis.toFloat() / maxActive.toFloat()).coerceIn(0.14f, 1f)
                                val barHeight = usableHeight * fraction
                                val barTop = topSpace + usableHeight - barHeight
                                val barColor = if ((row?.scrollBoutCount ?: 0) > 0 || isSelected) {
                                    activeColor
                                } else {
                                    quietColor
                                }
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(left, barTop),
                                    size = Size(slotWidth, barHeight),
                                    cornerRadius = corner,
                                )
                            }
                            if (hasMarker) {
                                drawCircle(
                                    color = activeColor,
                                    radius = markerRadius,
                                    center = Offset(left + slotWidth * 0.5f, 3.dp.toPx()),
                                )
                            }
                            if (isSelected) {
                                drawRoundRect(
                                    color = colors.primaryText,
                                    topLeft = Offset(left - 1f, topSpace - 1f),
                                    size = Size(slotWidth + 2f, usableHeight + 2f),
                                    cornerRadius = corner,
                                    style = strokeSpec,
                                )
                            }
                        }
                    }
                },
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { marker ->
                Text(marker, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            }
        }
        val chosen = selectedHour?.let { byHour[it] ?: UiHourlyRhythm("", it, "", 0L, 0L, 0, 0, 0, 0L) }
        if (chosen != null) {
            val boutsLabel = if (chosen.scrollBoutCount == 1) "1 scroll bout" else "${chosen.scrollBoutCount} scroll bouts"
            val pickupLabel = if (chosen.emptyPickupCount == 1) "1 empty pickup" else "${chosen.emptyPickupCount} empty pickups"
            Text(
                "${formatHourRange(chosen.hour)}: ${formatUsage(chosen.activeMillis)} active, $boutsLabel, $pickupLabel.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accentText,
            )
        } else {
            Text(
                "Tap any bar for an hour breakdown. Dots mark hours with scroll bouts or repeated pickups.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
internal fun IrlWrappedPreviewDialog(
    state: IrlUiState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val summary = remember(state.days, state.tasks, state.anchors, state.rewards) {
        WrappedSummary.fromUiState(state)
    }
    var format by rememberSaveable { mutableStateOf(RankShareFormat.Square) }
    var includeExactScreenTime by rememberSaveable { mutableStateOf(false) }
    val showExact = includeExactScreenTime && summary.verifiedCompleteDays > 0
    val bitmap = remember(summary, format, showExact) {
        createWrappedBitmap(summary, format, includeExactScreenTime = showExact)
    }

    IrlDialog(
        "IRL Wrapped",
        "Built strictly from verified complete days and comparable weeks on this device.",
        onDismiss,
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "${format.width} by ${format.height} IRL Wrapped card preview",
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(if (format == RankShareFormat.Square) 0.85f else 0.62f)
                .heightIn(max = 330.dp)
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
        ToggleRow(
            "Include exact screen time",
            if (summary.verifiedCompleteDays > 0) {
                "Off by default. Shows verified complete-day average on the exported card."
            } else {
                "Unlocks after your first complete verified day."
            },
            includeExactScreenTime,
        ) { includeExactScreenTime = it }
        summary.privacySafeHighlights(showExact).forEach { line ->
            Text(
                line,
                style = MaterialTheme.typography.bodySmall,
                color = irlColors.secondaryText,
            )
        }
        DialogActions(
            label = "Share card",
            onDismiss = onDismiss,
            enabled = summary.hasVerifiedHistory,
            onAccept = {
                sharePngBitmap(
                    context = context,
                    bitmap = bitmap,
                    subdir = "wrapped-share",
                    filename = "irl-wrapped.png",
                    chooserTitle = "Share your IRL Wrapped card",
                    failureMessage = "The IRL Wrapped card could not be shared.",
                )
                onDismiss()
            },
        )
    }
}

internal fun createWrappedBitmap(
    summary: WrappedSummary,
    format: RankShareFormat = RankShareFormat.Square,
    includeExactScreenTime: Boolean = false,
): Bitmap {
    val width = format.width
    val height = format.height
    val story = format == RankShareFormat.Story
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF0E1318.toInt())

    val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f,
            height * (if (story) 0.28f else 0.34f),
            width * 0.96f,
            intArrayOf(0xFF283544.toInt(), 0xFF131A22.toInt(), 0xFF0A0E13.toInt()),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

    val accent = summary.tierColor.toInt()
    val centerX = width * 0.5f
    drawWrappedText(canvas, "irl.", centerX, if (story) 200f else 120f, 60f, 0xFFD2DCE6.toInt(), bold = true)
    drawWrappedText(canvas, "IRL WRAPPED", centerX, if (story) 270f else 178f, 24f, 0xFFAAB6C4.toInt(), letterSpacing = 4f)

    val emblemY = if (story) 510f else 338f
    val emblemSize = if (story) 250f else 210f
    val shape = RankArt.shape(summary.tierName)
    val paths = shape.androidPaths(centerX, emblemY, emblemSize)
    val darkValley = ColorUtils.blendARGB(accent, 0xFF000000.toInt(), 0.70f)
    val brightCrest = ColorUtils.blendARGB(accent, 0xFFFFFFFF.toInt(), 0.88f)
    val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            centerX - emblemSize * 0.5f,
            emblemY - emblemSize * 0.5f,
            centerX + emblemSize * 0.5f,
            emblemY + emblemSize * 0.5f,
            intArrayOf(darkValley, accent, brightCrest, accent, darkValley),
            floatArrayOf(0f, 0.25f, 0.50f, 0.78f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    paths.forEach { canvas.drawPath(it, metalPaint) }

    val cardTop = if (story) 700f else 500f
    val cardBottom = if (story) 1520f else 895f
    val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC182029.toInt() }
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44D2DCE6
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val rect = RectF(width * 0.09f, cardTop, width * 0.91f, cardBottom)
    canvas.drawRoundRect(rect, 36f, 36f, panelPaint)
    canvas.drawRoundRect(rect, 36f, 36f, rimPaint)

    val highlights = summary.privacySafeHighlights(includeExactScreenTime)
    drawWrappedText(
        canvas,
        "${summary.tierName} tier",
        centerX,
        cardTop + (if (story) 115f else 88f),
        if (story) 58f else 48f,
        0xFFF3F6FA.toInt(),
        bold = true,
    )
    var lineY = cardTop + (if (story) 245f else 175f)
    val stepY = if (story) 130f else 72f
    highlights.take(4).forEach { line ->
        drawWrappedText(canvas, line, centerX, lineY, if (story) 38f else 30f, 0xFFD2DCE6.toInt())
        lineY += stepY
    }

    val footerY = if (story) 1740f else 985f
    drawWrappedText(canvas, "More life. Less scrolling.", centerX, footerY, 28f, 0xFFAAB6C4.toInt())
    return bitmap
}

private fun drawWrappedText(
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
        if (letterSpacing > 0f) this.letterSpacing = letterSpacing / textSize
    }
    canvas.drawText(text, centerX, baseline, paint)
}

internal fun formatHourRange(hour: Int): String {
    val safe = hour.coerceIn(0, 23)
    val next = (safe + 1) % 24
    return "${formatCompactHour(safe)} to ${formatCompactHour(next)}"
}

private fun formatCompactHour(hour: Int): String {
    val twelve = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }
    val suffix = if (hour < 12) "AM" else "PM"
    return "$twelve $suffix"
}
