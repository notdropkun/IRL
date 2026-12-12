package com.irl.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MascotDialogueCatalogTest {
    @Test fun greetingsFollowLocalTimeAndAvoidRecentIds() {
        assertEquals("return_morning_a", MascotDialogueCatalog.greetingId(8, emptySet()))
        assertEquals("return_morning_b", MascotDialogueCatalog.greetingId(8, setOf("return_morning_a")))
        assertNull(MascotDialogueCatalog.greetingId(8, setOf("return_morning_a", "return_morning_b")))
        assertEquals("return_afternoon_a", MascotDialogueCatalog.greetingId(12, emptySet()))
        assertEquals("return_evening_a", MascotDialogueCatalog.greetingId(18, emptySet()))
    }

    @Test fun quietHoursHaveTheirOwnCaptions() {
        assertEquals("return_night_a", MascotDialogueCatalog.greetingId(23, emptySet()))
        assertEquals("return_night_b", MascotDialogueCatalog.greetingId(2, setOf("return_night_a")))
        assertNull(MascotDialogueCatalog.greetingId(24, emptySet()))
    }
}
