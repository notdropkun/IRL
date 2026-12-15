package com.irl.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The eight distinct rank silhouettes transcribed from the creator-approved gallery
 * (IRL_2_0_T3_Handoff/rank_geometry.json). Coordinates are design units with y up;
 * the core hole is subtracted from the first polygon only.
 */
internal class RankShape(
    val name: String,
    val color: Long,
    val tint: FloatArray,
    val parts: List<FloatArray>,
    val hole: FloatArray?,
)

internal object RankArt {
    val shapes: Map<String, RankShape> = mapOf(
        "Bronze" to RankShape(
            name = "Bronze",
            color = 0xFFC99065,
            tint = floatArrayOf(1.25f, 0.76f, 0.48f),
            parts = listOf(
                floatArrayOf(0f, 85f, 36f, 0f, 0f, -82f, -36f, 0f),
                floatArrayOf(40f, 20f, 70f, 38f, 54f, -25f, 26f, -59f),
                floatArrayOf(-40f, 20f, -70f, 38f, -54f, -25f, -26f, -59f),
            ),
            hole = null,
        ),
        "Silver" to RankShape(
            name = "Silver",
            color = 0xFFD1E3E9,
            tint = floatArrayOf(1f, 1f, 1f),
            parts = listOf(
                floatArrayOf(0f, 103f, 35f, 22f, 0f, -65f, -35f, 22f),
                floatArrayOf(41f, 52f, 87f, 72f, 69f, -14f, 24f, -76f),
                floatArrayOf(-41f, 52f, -87f, 72f, -69f, -14f, -24f, -76f),
            ),
            hole = floatArrayOf(0f, 55f, 13f, 22f, 0f, -12f, -13f, 22f),
        ),
        "Gold" to RankShape(
            name = "Gold",
            color = 0xFFEFD18A,
            tint = floatArrayOf(1.28f, 0.83f, 0.34f),
            parts = listOf(
                floatArrayOf(0f, 119f, 40f, 24f, 0f, -86f, -40f, 24f),
                floatArrayOf(44f, 53f, 98f, 82f, 81f, -18f, 27f, -98f),
                floatArrayOf(-44f, 53f, -98f, 82f, -81f, -18f, -27f, -98f),
                floatArrayOf(108f, 48f, 125f, 73f, 113f, -17f, 66f, -65f),
                floatArrayOf(-108f, 48f, -125f, 73f, -113f, -17f, -66f, -65f),
            ),
            hole = floatArrayOf(0f, 64f, 14f, 24f, 0f, -19f, -14f, 24f),
        ),
        "Platinum" to RankShape(
            name = "Platinum",
            color = 0xFFB5DCD3,
            tint = floatArrayOf(0.82f, 1.06f, 1.02f),
            parts = listOf(
                floatArrayOf(0f, 116f, 30f, 17f, 0f, -114f, -30f, 17f),
                floatArrayOf(35f, 79f, 91f, 104f, 72f, 16f, 39f, -8f),
                floatArrayOf(-35f, 79f, -91f, 104f, -72f, 16f, -39f, -8f),
                floatArrayOf(39f, -22f, 91f, 7f, 76f, -66f, 29f, -117f),
                floatArrayOf(-39f, -22f, -91f, 7f, -76f, -66f, -29f, -117f),
            ),
            hole = floatArrayOf(0f, 57f, 10f, 17f, 0f, -52f, -10f, 17f),
        ),
        "Diamond" to RankShape(
            name = "Diamond",
            color = 0xFFA5D9F6,
            tint = floatArrayOf(0.64f, 0.93f, 1.31f),
            parts = listOf(
                floatArrayOf(0f, 129f, 58f, 14f, 0f, -128f, -58f, 14f),
                floatArrayOf(64f, 64f, 108f, 28f, 123f, -18f, 71f, -7f),
                floatArrayOf(-64f, 64f, -108f, 28f, -123f, -18f, -71f, -7f),
                floatArrayOf(70f, -23f, 114f, -32f, 74f, -89f, 19f, -116f),
                floatArrayOf(-70f, -23f, -114f, -32f, -74f, -89f, -19f, -116f),
            ),
            hole = floatArrayOf(0f, 76f, 25f, 14f, 0f, -69f, -25f, 14f),
        ),
        "Ascendant" to RankShape(
            name = "Ascendant",
            color = 0xFF91E1AF,
            tint = floatArrayOf(0.48f, 1.27f, 0.76f),
            parts = listOf(
                floatArrayOf(0f, 143f, 33f, 27f, 0f, -83f, -33f, 27f),
                floatArrayOf(35f, 47f, 84f, 125f, 72f, 12f, 27f, -60f),
                floatArrayOf(-35f, 47f, -84f, 125f, -72f, 12f, -27f, -60f),
                floatArrayOf(86f, 46f, 136f, 98f, 114f, -8f, 61f, -86f),
                floatArrayOf(-86f, 46f, -136f, 98f, -114f, -8f, -61f, -86f),
                floatArrayOf(0f, -94f, 17f, -108f, 0f, -143f, -17f, -108f),
            ),
            hole = floatArrayOf(0f, 79f, 11f, 27f, 0f, -30f, -11f, 27f),
        ),
        "Immortal" to RankShape(
            name = "Immortal",
            color = 0xFFD59BB3,
            tint = floatArrayOf(1.24f, 0.51f, 0.72f),
            parts = listOf(
                floatArrayOf(0f, 101f, 48f, 8f, 0f, -138f, -48f, 8f),
                floatArrayOf(45f, 70f, 76f, 123f, 92f, 44f, 60f, -27f),
                floatArrayOf(-45f, 70f, -76f, 123f, -92f, 44f, -60f, -27f),
                floatArrayOf(96f, 35f, 144f, 61f, 128f, -36f, 62f, -105f),
                floatArrayOf(-96f, 35f, -144f, 61f, -128f, -36f, -62f, -105f),
                floatArrayOf(44f, -46f, 76f, -29f, 62f, -112f, 29f, -144f),
                floatArrayOf(-44f, -46f, -76f, -29f, -62f, -112f, -29f, -144f),
            ),
            hole = floatArrayOf(0f, 58f, 18f, 8f, 0f, -65f, -18f, 8f),
        ),
        "IRL Legend" to RankShape(
            name = "IRL Legend",
            color = 0xFFEBE0C9,
            tint = floatArrayOf(1.1f, 1.03f, 0.91f),
            parts = listOf(
                floatArrayOf(0f, 145f, 38f, 18f, 0f, -142f, -38f, 18f),
                floatArrayOf(40f, 83f, 80f, 132f, 69f, 33f, 43f, -10f),
                floatArrayOf(-40f, 83f, -80f, 132f, -69f, 33f, -43f, -10f),
                floatArrayOf(83f, 105f, 147f, 63f, 123f, 29f, 83f, 56f),
                floatArrayOf(-83f, 105f, -147f, 63f, -123f, 29f, -83f, 56f),
                floatArrayOf(149f, 43f, 142f, -36f, 88f, -81f, 104f, 16f),
                floatArrayOf(-149f, 43f, -142f, -36f, -88f, -81f, -104f, 16f),
                floatArrayOf(82f, -88f, 117f, -58f, 65f, -143f, 39f, -125f),
                floatArrayOf(-82f, -88f, -117f, -58f, -65f, -143f, -39f, -125f),
            ),
            hole = floatArrayOf(0f, 85f, 15f, 18f, 0f, -70f, -15f, 18f),
        ),
    )

    fun shape(name: String): RankShape = shapes[name] ?: shapes.getValue("Bronze")
}

private fun RankShape.composePaths(width: Float, height: Float): List<Path> {
    var extent = 1f
    parts.forEach { points -> points.forEach { extent = maxOf(extent, abs(it)) } }
    hole?.forEach { extent = maxOf(extent, abs(it)) }
    val scale = min(width, height) * .5f / extent * .96f
    val cx = width / 2f
    val cy = height / 2f
    fun polygon(points: FloatArray): Path {
        val path = Path()
        var index = 0
        while (index + 1 < points.size) {
            val x = cx + points[index] * scale
            val y = cy - points[index + 1] * scale
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            index += 2
        }
        path.close()
        return path
    }
    return parts.mapIndexed { index, points ->
        val base = polygon(points)
        val cut = hole?.takeIf { index == 0 }
        if (cut == null) base else Path().apply { op(base, polygon(cut), PathOperation.Difference) }
    }
}

@Composable
internal fun RankEmblemArt(name: String, color: Long, modifier: Modifier = Modifier, shimmer: Boolean = false) {
    val shape = RankArt.shape(name)
    val base = Color(shape.color)
    val tint = Color(color)
    val primary = lerp(base, tint, 0.25f)
    val motion = LocalIrlMotion.current
        val phase = if (shimmer && motion) {
        val transition = rememberInfiniteTransition(label = "MetallicPaint")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
            label = "MetallicPhase",
        )
        angle
    } else 0.78f

    Canvas(modifier) {
        val paths = shape.composePaths(size.width, size.height)
        val depth = size.minDimension * 0.052f
        val valley = lerp(primary, Color.Black, 0.72f)
        val midShadow = lerp(primary, Color.Black, 0.44f)
        val crest = lerp(primary, Color.White, 0.88f)
        for (step in 3 downTo 1) {
            translate(0f, depth * step / 3f) {
                paths.forEach { drawPath(it, valley) }
            }
        }
        val sweep = 0.5f + 0.42f * cos(phase)
        val sweepY = 0.5f + 0.36f * sin(phase)
        // Fluid Metallic Paint multi-stop anisotropic reflection: bright highlights + dark reflective valleys
        val metal = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to valley,
                (0.18f * sweep + 0.08f).coerceIn(0.05f, 0.32f) to primary,
                (0.42f * sweep + 0.18f).coerceIn(0.25f, 0.56f) to crest,
                (0.58f * sweep + 0.24f).coerceIn(0.45f, 0.74f) to midShadow,
                0.80f to lerp(primary, Color.White, 0.48f),
                1.00f to valley,
            ),
            start = Offset(0f, size.height * (1f - sweepY) * 0.45f),
            end = Offset(size.width, size.height * (0.55f + sweepY * 0.45f)),
        )
        paths.forEach { drawPath(it, metal) }
        // Secondary cross-specular liquid shimmer
        val sheen = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.38f), primary.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * (0.28f + 0.44f * (0.5f + 0.5f * cos(phase))), size.height * 0.28f),
            radius = size.maxDimension * 0.55f,
        )
        paths.forEach { drawPath(it, sheen) }
        val bevel = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        val highlight = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.86f), primary.copy(alpha = 0.6f), valley),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        paths.forEach { drawPath(it, highlight, style = bevel) }
    }
}

/** Same silhouette for the 9:16 share card, which draws with android.graphics. */
internal fun RankShape.androidPaths(cx: Float, cy: Float, size: Float): List<android.graphics.Path> {
    var extent = 1f
    parts.forEach { points -> points.forEach { extent = maxOf(extent, abs(it)) } }
    hole?.forEach { extent = maxOf(extent, abs(it)) }
    val scale = size * .5f / extent * .96f
    fun polygon(points: FloatArray): android.graphics.Path {
        val path = android.graphics.Path()
        var index = 0
        while (index + 1 < points.size) {
            val x = cx + points[index] * scale
            val y = cy - points[index + 1] * scale
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            index += 2
        }
        path.close()
        return path
    }
    return parts.mapIndexed { index, points ->
        val base = polygon(points)
        val cut = hole?.takeIf { index == 0 }
        if (cut == null) base else android.graphics.Path().apply {
            op(base, polygon(cut), android.graphics.Path.Op.DIFFERENCE)
        }
    }
}
