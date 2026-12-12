package com.irl.app.platform

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationArtAndroidTest {
    @Test
    fun allBundledImagesDecodeThroughAndroidResources() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val images = NotificationArt.packs.flatMap(NotificationImagePack::images)
        assertEquals(20, images.size)
        images.forEach { image ->
            val bitmap = NotificationArt.bitmap(context, image.drawableId)
            assertNotNull(image.id, bitmap)
            requireNotNull(bitmap)
            assertEquals(image.id, 560, bitmap.width)
            assertEquals(image.id, 280, bitmap.height)
        }
    }
}
