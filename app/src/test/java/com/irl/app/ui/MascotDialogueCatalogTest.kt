package com.irl.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MascotDialogueCatalogTest {
    @Test fun greetingsFollowLocalTimeAndAvoidRecentIds() {
        assertEquals("return_morning_a", MascotDialogueCatalog.greetingId(8, emptySet()))
        assertEquals("return_morning_b", MascotDialogueCatalog.greetingId(8, setOf("return_morning_a")))
        assertNull(MascotDialogueCatalog.greetingId(8, setOf("return_morning_a", "return_morning_b")))
        assertEquals("return_afternoon_a", MascotDialogueCatalog.tapLineId(12, emptySet()))
        assertEquals("return_evening_a", MascotDialogueCatalog.greetingId(18, emptySet()))
    }

    @Test fun greetingsStayQuietAtNightOrWhenMuted() {
        assertNull(MascotDialogueCatalog.greetingId(23, emptySet()))
        assertNull(MascotDialogueCatalog.greetingId(2, emptySet()))
        assertNull(MascotDialogueCatalog.greetingId(9, emptySet(), muted = true))
        assertNull(MascotDialogueCatalog.greetingId(24, emptySet()))
    }
}
