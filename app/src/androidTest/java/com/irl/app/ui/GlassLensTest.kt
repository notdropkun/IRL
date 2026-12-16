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
        shader.setFloatUniform("cornerRadius", 28f)
        shader.setFloatUniform("bend", 8f)
        shader.setFloatUniform("frost", 0.08f)
        shader.setFloatUniform("magnify", 0.045f)
        shader.setFloatUniform("dispersion", 0.16f)
        shader.setFloatUniform("bgColor", 0.055f, 0.075f, 0.094f)
        RenderEffect.createRuntimeShaderEffect(shader, "behind")
    }
}
