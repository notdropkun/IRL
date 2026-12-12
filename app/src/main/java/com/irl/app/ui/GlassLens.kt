package com.irl.app.ui

import android.graphics.LinearGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

/** A single-pass lens over the dock's ambient lighting, with no backdrop bitmap or blur pass. */
@Composable
internal fun rememberDockLens(colors: IrlColors): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return Modifier
    return remember(colors) { makeDockLens(colors) }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun makeDockLens(colors: IrlColors): Modifier {
    val shader = runCatching { RuntimeShader(DOCK_LENS) }.getOrNull() ?: return Modifier
    val brush = ShaderBrush(shader)
    return Modifier.drawWithCache {
        val width = size.width.coerceAtLeast(1f)
        val height = size.height.coerceAtLeast(1f)
        shader.setFloatUniform("extent", width, height)
        shader.setInputShader("ambient", LinearGradient(
            0f, height, width, 0f, colors.background.toArgb(), colors.highlight.toArgb(), Shader.TileMode.CLAMP,
        ))
        onDrawBehind { drawRect(brush) }
    }
}

private const val DOCK_LENS = """
    uniform float2 extent;
    uniform shader ambient;

    half4 main(float2 p) {
        float2 uv = p / extent;
        float rim = pow(abs(uv.y * 2.0 - 1.0), 5.0);
        float2 bent = p + float2((uv.x - 0.5) * 32.0, (0.5 - uv.y) * 24.0) * rim;
        half4 light = ambient.eval(bent);
        return light * half(0.035 + 0.165 * rim);
    }
"""
