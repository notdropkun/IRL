package com.irl.app.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The scrolling screen content recorded once without floating headers or dock chrome, enabling
 * real optical refraction, edge dispersion, and lens magnification behind every glass surface.
 */
internal val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }

/** Records a reusable GraphicsLayer display list of underlying content for liquid glass sampling. */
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
internal fun rememberGlassRefraction(
    backdrop: GlassBackdrop?,
    selection: Boolean = false,
    cornerRadius: Dp = 28.dp,
    frost: Float = if (selection) 0.18f else 0.35f,
    magnification: Float = if (selection) 0.055f else 0.025f,
    dispersion: Float = if (selection) 0.24f else 0.14f,
    touchPos: Offset = Offset(-1f, -1f),
    touchStrength: Float = 0f,
): Modifier {
    if (Build.VERSION.SDK_INT < 33 || backdrop == null) return Modifier
    return remember(backdrop, selection, cornerRadius, frost, dispersion) {
        glassRefraction(backdrop, selection, cornerRadius, frost, magnification, dispersion)
    }.then(
        if (touchStrength > 0.005f) Modifier.drawWithContent {
            drawContent()
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f * touchStrength), Color.Transparent),
                    center = Offset(
                        (touchPos.x.takeIf { it in 0f..1f } ?: 0.5f) * size.width,
                        (touchPos.y.takeIf { it in 0f..1f } ?: 0.5f) * size.height,
                    ),
                    radius = size.maxDimension * 0.62f,
                ),
            )
        } else Modifier,
    )
}

@RequiresApi(33)
private fun glassRefraction(
    backdrop: GlassBackdrop,
    selection: Boolean,
    cornerRadius: Dp,
    frost: Float,
    magnification: Float,
    dispersion: Float,
): Modifier {
    val shader = runCatching { RuntimeShader(DOCK_GLASS_SHADER) }.getOrNull() ?: return Modifier
    var sampleOrigin by mutableStateOf(Offset.Unspecified)
    var previousSize = Size.Zero
    var previousCorner = -1f
    var effect: androidx.compose.ui.graphics.RenderEffect? = null
    return Modifier
        .onGloballyPositioned { sampleOrigin = it.positionInRoot() }
        .graphicsLayer {
            val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f)
            if ((size != previousSize || radiusPx != previousCorner) && size.width > 0f && size.height > 0f) {
                previousSize = size
                previousCorner = radiusPx
                shader.setFloatUniform("extent", size.width, size.height)
                shader.setFloatUniform("cornerRadius", radiusPx.coerceAtLeast(1f))
                shader.setFloatUniform("bend", (if (selection) 10.5f else 6.5f) * density)
                shader.setFloatUniform("frost", frost)
                shader.setFloatUniform("magnify", magnification)
                shader.setFloatUniform("dispersion", dispersion)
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

/**
 * Renders the optical liquid-glass backdrop/tint/rim INSIDE a dedicated background sibling layer
 * so foreground text, icons, and vectors placed above it remain completely sharp (never blurred by
 * the container's RuntimeShader RenderEffect).
 */
@Composable
internal fun LiquidGlassContainer(
    shape: Shape,
    cornerRadius: Dp = 28.dp,
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    selection: Boolean = false,
    touchPos: Offset = Offset(-1f, -1f),
    touchStrength: Float = 0f,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = irlColors
    val darkMode = colors.background.luminance() < 0.5f
    val tint = if (backdrop == null) {
        colors.glass.copy(alpha = if (darkMode) 0.72f else 0.84f)
    } else if (selection) {
        if (darkMode) Color(0x28D2DCE6) else Color(0x4CFFFFFF)
    } else {
        if (darkMode) Color(0x2A141C24) else Color(0x46F5F8FC)
    }
    val edge = Brush.verticalGradient(
        listOf(
            colors.highlight.copy(alpha = if (selection) 0.76f else 0.58f),
            colors.rim.copy(alpha = if (selection) 0.44f else 0.28f),
            colors.highlight.copy(alpha = 0.24f),
        ),
    )
    val specularFill = Brush.linearGradient(
        colors = listOf(
            colors.highlight.copy(alpha = if (darkMode) 0.12f else 0.26f),
            tint,
            if (darkMode) Color(0x200B1016) else Color(0x20DCE4EE),
        ),
    )
    Box(modifier.clip(shape).border(0.9.dp, edge, shape)) {
        Box(
            Modifier.matchParentSize().then(
                rememberGlassRefraction(
                    backdrop = backdrop,
                    selection = selection,
                    cornerRadius = cornerRadius,
                    touchPos = touchPos,
                    touchStrength = touchStrength,
                ),
            ),
        )
        Box(Modifier.matchParentSize().background(specularFill))
        Box(Modifier.matchParentSize(), contentAlignment = contentAlignment, content = content)
    }
}

/** Background-only glass layer modifier for intrinsic-sized containers (pills, speech bubbles). */
@Composable
internal fun BoxScope.LiquidGlassBacking(
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    cornerRadius: Dp = 24.dp,
    selection: Boolean = false,
    touchPos: Offset = Offset(-1f, -1f),
    touchStrength: Float = 0f,
) {
    val colors = irlColors
    val darkMode = colors.background.luminance() < 0.5f
    val tint = if (backdrop == null) {
        colors.glass.copy(alpha = if (darkMode) 0.72f else 0.84f)
    } else if (selection) {
        if (darkMode) Color(0x28D2DCE6) else Color(0x4CFFFFFF)
    } else {
        if (darkMode) Color(0x2A141C24) else Color(0x46F5F8FC)
    }
    val specularFill = Brush.linearGradient(
        colors = listOf(
            colors.highlight.copy(alpha = if (darkMode) 0.12f else 0.26f),
            tint,
            if (darkMode) Color(0x200B1016) else Color(0x20DCE4EE),
        ),
    )
    Box(
        Modifier.matchParentSize().then(
            rememberGlassRefraction(
                backdrop = backdrop,
                selection = selection,
                cornerRadius = cornerRadius,
                touchPos = touchPos,
                touchStrength = touchStrength,
            ),
        ),
    )
    Box(Modifier.matchParentSize().background(specularFill))
}

internal fun liquidGlassEdge(colors: IrlColors, selection: Boolean = false): Brush = Brush.verticalGradient(
    listOf(
        colors.highlight.copy(alpha = if (selection) 0.76f else 0.58f),
        colors.rim.copy(alpha = if (selection) 0.44f else 0.28f),
        colors.highlight.copy(alpha = 0.24f),
    ),
)

internal const val DOCK_GLASS_SHADER = """
    uniform shader behind;
    uniform float2 extent;
    uniform float cornerRadius;
    uniform float bend;
    uniform float frost;
    uniform float magnify;
    uniform float dispersion;

    float sdRoundedRect(float2 p, float2 halfExtents, float r) {
        float2 q = abs(p) - halfExtents + r;
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    float2 sdfNormal(float2 p, float2 halfExtents, float r) {
        float eps = 1.5;
        float dx = sdRoundedRect(p + float2(eps, 0.0), halfExtents, r) -
                   sdRoundedRect(p - float2(eps, 0.0), halfExtents, r);
        float dy = sdRoundedRect(p + float2(0.0, eps), halfExtents, r) -
                   sdRoundedRect(p - float2(0.0, eps), halfExtents, r);
        float2 n = float2(dx, dy);
        float len = length(n);
        return len > 0.001 ? n / len : float2(0.0, 1.0);
    }

    half4 main(float2 pixel) {
        float2 center = extent * 0.5;
        float2 p = pixel - center;
        float r = min(cornerRadius, min(center.x, center.y));
        float dist = sdRoundedRect(p, center, r);
        float inside = max(-dist, 0.0);
        float2 normal = sdfNormal(p, center, r);

        float edgeBand = max(r * 0.60, 6.0);
        float rim = 1.0 - smoothstep(0.0, edgeBand, inside);
        float2 magnified = center + p * (1.0 - magnify * (1.0 - rim));
        float2 sampleAt = magnified - normal * bend * (rim * rim * 0.85 + rim * 0.15);

        float2 edge = extent - 0.5;
        float softness = max(bend * 0.35 * frost, 0.5);
        float2 radial = normal;
        float2 tangent = float2(-radial.y, radial.x);
        float2 d1 = (radial + tangent) * softness;
        float2 d2 = (radial - tangent) * softness;

        half4 core = behind.eval(clamp(sampleAt, float2(0.5), edge));
        half4 blurA = (behind.eval(clamp(sampleAt + d1, float2(0.5), edge)) +
                       behind.eval(clamp(sampleAt + d2, float2(0.5), edge))) * 0.5;
        half4 blurB = (behind.eval(clamp(sampleAt - d1, float2(0.5), edge)) +
                       behind.eval(clamp(sampleAt - d2, float2(0.5), edge))) * 0.5;
        half4 color = mix(core, core * 0.42 + (blurA + blurB) * 0.29, half(clamp(frost, 0.10, 0.65)));

        float2 chromOffset = normal * bend * dispersion * rim;
        half4 rSample = behind.eval(clamp(sampleAt + chromOffset, float2(0.5), edge));
        half4 bSample = behind.eval(clamp(sampleAt - chromOffset, float2(0.5), edge));
        color.r = mix(color.r, rSample.r, half(0.28 * rim));
        color.b = mix(color.b, bSample.b, half(0.28 * rim));

        float fresnel = pow(rim, 1.85);
        float topLeft = clamp(dot(-normal, normalize(float2(0.62, 0.78))), 0.0, 1.0);
        float bottomRight = clamp(dot(normal, normalize(float2(0.55, 0.83))), 0.0, 1.0);
        float sheen = (0.14 + 0.24 * topLeft + 0.10 * bottomRight) * fresnel;
        color.rgb += half3(0.84, 0.89, 0.96) * half(sheen);
        return color;
    }
"""
