package com.irl.app.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView

/** The screen is recorded once as a display list. Glass consumers replay just their own clipped region. */
internal class GlassBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Unspecified)
        private set

    fun capture(): Modifier = Modifier
        .onGloballyPositioned { origin = it.positionInRoot() }
        .drawWithCache {
            onDrawWithContent {
                layer.record { this@onDrawWithContent.drawContent() }
                drawLayer(layer)
            }
        }
}

@Composable
internal fun rememberGlassBackdrop(): GlassBackdrop? {
    if (Build.VERSION.SDK_INT < 33 || !LocalView.current.isHardwareAccelerated) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

@Composable
internal fun rememberGlassRefraction(backdrop: GlassBackdrop?, selection: Boolean = false): Modifier {
    if (Build.VERSION.SDK_INT < 33 || backdrop == null) return Modifier
    return remember(backdrop, selection) { glassRefraction(backdrop, selection) }
}

@RequiresApi(33)
private fun glassRefraction(backdrop: GlassBackdrop, selection: Boolean): Modifier {
    val shader = runCatching { RuntimeShader(LENS) }.getOrNull() ?: return Modifier
    var sampleOrigin by mutableStateOf(Offset.Unspecified)
    var previousSize = androidx.compose.ui.geometry.Size.Zero
    var effect: androidx.compose.ui.graphics.RenderEffect? = null
    return Modifier
        .onGloballyPositioned { sampleOrigin = it.positionInRoot() }
        .graphicsLayer {
            if (size != previousSize && size.width > 0f && size.height > 0f) {
                previousSize = size
                shader.setFloatUniform("extent", size.width, size.height)
                shader.setFloatUniform("bend", (if (selection) 9f else 5f) * density)
                effect = RenderEffect.createRuntimeShaderEffect(shader, "behind").asComposeRenderEffect()
            }
            renderEffect = effect
            clip = true
        }
        .drawWithCache {
            onDrawBehind {
                val origin = backdrop.origin
                val target = sampleOrigin
                if (origin == Offset.Unspecified || target == Offset.Unspecified) return@onDrawBehind
                val offset = origin - target
                translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
            }
        }
}

private const val LENS = """
    uniform shader behind;
    uniform float2 extent;
    uniform float bend;

    half4 main(float2 pixel) {
        float radius = min(extent.x, extent.y) * 0.5;
        float2 xy = pixel - extent * 0.5;
        float2 axis = float2(clamp(xy.x, -extent.x * 0.5 + radius, extent.x * 0.5 - radius), 0.0);
        float2 normal = xy - axis;
        float distanceFromAxis = length(normal);
        float2 direction = normal / max(distanceFromAxis, 1.0);
        float rim = smoothstep(radius * 0.57, radius, distanceFromAxis);
        float2 sampleAt = pixel - direction * bend * rim;
        float2 edge = extent - 0.5;
        float softness = bend * 0.55;
        half4 color = behind.eval(clamp(sampleAt, float2(0.5), edge)) * 0.4;
        color += behind.eval(clamp(sampleAt + float2(softness, softness), float2(0.5), edge)) * 0.15;
        color += behind.eval(clamp(sampleAt + float2(-softness, softness), float2(0.5), edge)) * 0.15;
        color += behind.eval(clamp(sampleAt + float2(softness, -softness), float2(0.5), edge)) * 0.15;
        color += behind.eval(clamp(sampleAt - float2(softness, softness), float2(0.5), edge)) * 0.15;
        half4 warm = behind.eval(clamp(sampleAt + direction * rim * 1.7, float2(0.5), edge));
        half4 cool = behind.eval(clamp(sampleAt - direction * rim * 1.7, float2(0.5), edge));
        color.r = mix(color.r, warm.r, half(0.27 * rim));
        color.b = mix(color.b, cool.b, half(0.27 * rim));
        float highlight = rim * rim * clamp(-direction.y, 0.0, 1.0) * 0.11;
        return mix(color, half4(0.86, 0.98, 1.0, 1.0), half(highlight));
    }
"""
