package com.irl.app.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.test.filters.SdkSuppress
import org.junit.Test

class GlassLensTest {
    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun dockGlassCompilesWithItsProductionUniforms() {
        val shader = RuntimeShader(DOCK_GLASS_SHADER)
        shader.setFloatUniform("extent", 300f, 56f)
        shader.setFloatUniform("bend", 5f)
        RenderEffect.createRuntimeShaderEffect(shader, "behind")
    }
}
