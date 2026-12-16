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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import com.irl.app.data.RankRules
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Covers the approved Gravity Forge timeline, 8 silhouettes, 7 transitions, reduced motion and pending reveal. */
class RankForgeTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs get() = context.getSharedPreferences(RANKED_CELEBRATION_PREFS, Context.MODE_PRIVATE)

    @After
    fun clearPrefs() {
        prefs.edit().clear().commit()
    }

    @Test
    fun forgeShadersCompileOnApi33Plus() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.graphics.RuntimeShader(METALLIC_PAINT_FACE_SHADER)
            android.graphics.RuntimeShader(METALLIC_LIQUID_FORGE_SHADER)
        }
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
        compose.onNodeWithText("Silver").assertDoesNotExist()
        compose.onNodeWithText("Gold").assertDoesNotExist()

        // 1.10–3.15 s: melt stage keeps zero intermediate titles or explanatory captions.
        compose.mainClock.advanceTimeBy(1_600)
        compose.onNodeWithText("The old one lets go").assertDoesNotExist()
        compose.onNodeWithText("Your rank moved. Nothing here changes your points.").assertDoesNotExist()
        compose.onNodeWithText("Gold").assertDoesNotExist()

        // 3.15–6.35 s: reconstruction + 1.50 s source-metal hold never reveals destination rank name prematurely.
        compose.mainClock.advanceTimeBy(3_500)
        compose.onNodeWithText("Gold").assertDoesNotExist()
        compose.onNodeWithText("Your rank moved. Nothing here changes your points.").assertDoesNotExist()

        // 7.75–8.60 s: sweep + BlurText final reveal displays ONLY destination rank name and settles cleanly.
        compose.mainClock.advanceTimeBy(3_800)
        compose.onNodeWithText("Gold").assertIsDisplayed()
        compose.onNodeWithText("Drag to turn all around. Pinch or twist to inspect. Double tap to settle.").assertDoesNotExist()
        compose.onNodeWithText("Skip to the result").assertDoesNotExist()
        compose.onNodeWithContentDescription(
            "Rank emblem, ${RankArt.shape("Gold").parts.size} piece 3D silhouette",
        ).assertIsDisplayed()

        // Manual 3D drag inspection works smoothly on the settled model.
        compose.onNodeWithContentDescription(
            "Rank emblem, ${RankArt.shape("Gold").parts.size} piece 3D silhouette",
        ).performTouchInput { swipeLeft() }
        compose.mainClock.advanceTimeBy(200)

        compose.onNodeWithText("Continue").performClick()
        compose.mainClock.advanceTimeBy(400)
        compose.runOnIdle {
            assertEquals(1, seen)
            assertEquals(0, later)
        }
    }

    @Test
    fun allEightSilhouettesAndSevenAdjacentTransitionsRenderCleanly() {
        val tiers = RankRules.tiers.map { it.name }
        assertEquals(8, tiers.size)
        assertEquals(8, tiers.map { RankArt.shape(it).parts }.distinct().size)
        val active = mutableStateOf(RankReveal(tiers[0], tiers[1]))
        compose.setContent {
            IrlTheme(UiSettings(onboarded = true, reducedMotion = true, hapticsEnabled = false)) {
                CompositionLocalProvider(LocalForgeSettings provides ForgeSettings(true, false)) {
                    RankForge(active.value, onSeen = {}, onLater = {})
                }
            }
        }
        for (i in 0 until tiers.lastIndex) {
            compose.runOnIdle { active.value = RankReveal(tiers[i], tiers[i + 1]) }
            val expectedParts = RankArt.shape(tiers[i + 1]).parts.size
            compose.onNodeWithText(tiers[i + 1]).assertIsDisplayed()
            compose.onNodeWithContentDescription("Rank emblem, $expectedParts piece 3D silhouette")
                .assertIsDisplayed()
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
        compose.onNodeWithText("Silver").assertIsDisplayed()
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
        assertTrue(FORGE_HOLD_END - FORGE_RETURN_END >= 1.5f)
    }

    private fun tab(name: String) =
        compose.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
}
