package com.irl.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorMemePackTest {
    @Test
    fun archivePathsAcceptNestedImagesAndRejectEscapesAndPlatformPrefixes() {
        assertTrue(CreatorMemePack.isSafeZipPath("reaction/side-eye.webp"))
        assertTrue(CreatorMemePack.isSafeZipPath("photo.jpg"))
        listOf("../outside.jpg", "a/../../b.jpg", "/root.jpg", "C:/root.jpg", "a\\b.jpg",
            "a//b.jpg", "a/./b.jpg", "a/\u0000.jpg", "a".repeat(241), "").forEach {
            assertFalse(it, CreatorMemePack.isSafeZipPath(it))
        }
    }
}
