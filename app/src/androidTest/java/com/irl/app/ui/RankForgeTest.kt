package com.irl.app.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Covers the approved Gravity Forge timeline, reduced motion and the pending reveal prompt. */
class RankForgeTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs get() = context.getSharedPreferences(RANKED_CELEBRATION_PREFS, Context.MODE_PRIVATE)

    @After
    fun clearPrefs() {
        prefs.edit().clear().commit()
    }

    @Test
    fun forgeFollowsTheApprovedTimelineAndSettlesIntoInspection() {
        var seen = 0
        var later = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            IrlTheme(UiSettings(onboarded = true, reducedMotion = false, hapticsEnabled = false)) {
                CompositionLocalProvider(LocalForgeSettings provides ForgeSettings(false, false)) {
                    RankForge(RankReveal("Silver", "Gold"), onSeen = { seen++ }, onLater = { later++ })
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Skip to the result").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertDoesNotExist()

        // 1.10–3.15 s: the old emblem softens and falls.
        compose.mainClock.advanceTimeBy(1_600)
        compose.onNodeWithText("The old one lets go").assertIsDisplayed()

        // 3.15–6.35 s: the metal returns into the destination geometry and holds before plating.
        compose.mainClock.advanceTimeBy(3_000)
        compose.onNodeWithText("Your rank moved. Nothing here changes your points.").assertIsDisplayed()

        // 7.75–8.60 s: light sweep, then the settled inspection pose with no hard cut.
        compose.mainClock.advanceTimeBy(4_200)
        compose.onNodeWithText("Drag to turn it. Pinch to look closer. Double tap to settle.").assertIsDisplayed()
        compose.onNodeWithText("Skip to the result").assertDoesNotExist()
        compose.onNodeWithContentDescription(
            "Rank emblem, ${RankArt.shape("Gold").parts.size} piece silhouette",
        ).assertIsDisplayed()

        compose.onNodeWithText("Continue").performClick()
        compose.runOnIdle {
            assertEquals(1, seen)
            assertEquals(0, later)
        }
    }

    @Test
    fun reducedMotionStartsAtTheSettledInspection() {
        var seen = 0
        compose.setContent {
            IrlTheme(UiSettings(onboarded = true, reducedMotion = true, hapticsEnabled = false)) {
                CompositionLocalProvider(LocalForgeSettings provides ForgeSettings(true, false)) {
                    RankForge(RankReveal("Bronze", "Silver"), onSeen = { seen++ }, onLater = {})
                }
            }
        }
        compose.onNodeWithText("Drag to turn it. Pinch to look closer. Double tap to settle.").assertIsDisplayed()
        compose.onNodeWithText("Continue").performClick()
        compose.runOnIdle { assertEquals(1, seen) }
    }

    @Test
    fun rankChangePromptsTheRevealAndClearsItOnlyWhenSeen() {
        prefs.edit().putString(FORGE_SEEN_KEY, "Bronze").commit()
        val state = mutableStateOf(
            IrlUiState(
                ready = true,
                settings = UiSettings(onboarded = true, reducedMotion = true, hapticsEnabled = false),
                rewards = UiRewards(
                    rank = UiRankProgress(
                        points = 5, tierName = "Silver", nextTierName = "Gold", pointsToNext = 7,
                    ),
                ),
            ),
        )
        compose.setContent { IrlApp(state.value) {} }
        tab("Ranked").performClick()
        compose.onNodeWithText("New rank").assertIsDisplayed()
        compose.runOnIdle { assertEquals("Silver", prefs.getString(FORGE_PENDING_KEY, null)) }
        compose.onNodeWithText("See the reveal").performClick()
        compose.onNodeWithText("Continue").performClick()
        compose.runOnIdle {
            assertEquals("Silver", prefs.getString(FORGE_SEEN_KEY, null))
            assertNull(prefs.getString(FORGE_PENDING_KEY, null))
        }
    }

    @Test
    fun laterKeepsTheRevealPending() {
        prefs.edit().putString(FORGE_SEEN_KEY, "Bronze").commit()
        val state = mutableStateOf(
            IrlUiState(
                ready = true,
                settings = UiSettings(onboarded = true, reducedMotion = true, hapticsEnabled = false),
                rewards = UiRewards(
                    rank = UiRankProgress(
                        points = 5, tierName = "Silver", nextTierName = "Gold", pointsToNext = 7,
                    ),
                ),
            ),
        )
        compose.setContent { IrlApp(state.value) {} }
        tab("Ranked").performClick()
        compose.onNodeWithText("Later").performClick()
        compose.onNodeWithText("See the reveal").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals("Silver", prefs.getString(FORGE_PENDING_KEY, null))
            assertEquals("Bronze", prefs.getString(FORGE_SEEN_KEY, null))
        }
    }

    private fun tab(name: String) =
        compose.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
}
