package com.irl.app.ui

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.irl.app.data.IrlSpace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class IrlNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun reelsShortcutOpensItsPanelAndBackRestoresSettings() {
        compose.setContent { IrlApp(launched.copy(settingsNavigationRequest = 1)) {} }
        compose.onNodeWithText("Reels counter").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Phone Gate").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        tab("Home").assertIsSelected()
    }

    @Test
    fun settingsShowsLiveGuardStatusWithoutExtraNavigation() {
        val state = mutableStateOf(launched.copy(
            todayReels = 14, todayReelsBonus = 5,
            permissions = UiPermissions(accessibilityGranted = true),
        ))
        compose.setContent { IrlApp(state.value) {} }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNode(hasText("Screen time") and hasText("4h goal")).assertIsDisplayed()
        compose.onNode(hasText("Reels") and hasText("14 / 25")).assertIsDisplayed()
        compose.onNode(hasText("Phone Gate") and hasText("On")).assertIsDisplayed()
        compose.runOnIdle {
            state.value = state.value.copy(settings = state.value.settings.copy(
                reelsDailyLimit = 0, phoneGateEnabled = false,
            ))
        }
        compose.onNode(hasText("Reels") and hasText("14 today")).assertIsDisplayed()
        compose.onNode(hasText("Phone Gate") and hasText("Off")).assertIsDisplayed()
        compose.runOnIdle {
            state.value = state.value.copy(settings = state.value.settings.copy(reelsAppPackages = emptySet()))
        }
        compose.onNode(hasText("Reels") and hasText("No apps selected")).assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(permissions = UiPermissions()) }
        compose.onNode(hasText("Reels") and hasText("Setup needed")).performClick()
        compose.onNodeWithText("Reels counter").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Screen time").assertIsDisplayed()
    }

    @Test
    fun onboardingExplainsPermissionAndSupportsContinuingWithDenials() {
        val state = mutableStateOf(launched.copy(settings = UiSettings()))
        val actions = mutableListOf<IrlAction>()
        compose.setContent {
            IrlApp(state.value) { action ->
                actions += action
                if (action == IrlAction.FinishOnboarding) state.value = launched
            }
        }
        compose.onNodeWithText("Name or nickname").performTextInput("Sam")
        repeat(8) { settingsControl("Next").performClick() }
        settingsControl("Usage access").assertIsDisplayed()
        settingsControl("Review usage access").performClick()
        compose.runOnIdle { assertEquals(emptyList<IrlAction>(), actions) }
        settingsControl("Allow usage access").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Continue with current access"))
        compose.onNodeWithText("Continue with current access").performClick()
        compose.onNodeWithText("Enable usage access").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(IrlAction.OpenUsageAccess, IrlAction.SetMascotName("Sam"), IrlAction.FinishOnboarding), actions)
        }
    }

    @Test
    fun mascotShowsOnlyFreshEventsOnTheVisibleRoute() {
        val state = mutableStateOf(launched.copy(settings = launched.settings.copy(mascotVoiceMuted = true)))
        compose.setContent { IrlApp(state.value) {} }
        compose.runOnIdle {
            val now = System.currentTimeMillis()
            state.value = state.value.copy(latestMascotEvent = UiMascotEvent("task_still_active", now - 20_000, now - 1))
        }
        val caption = compose.onNodeWithText("That task is still waiting.", substring = true)
        caption.assertDoesNotExist()
        tab("Tasks").performClick()
        compose.runOnIdle {
            val now = System.currentTimeMillis()
            state.value = state.value.copy(latestMascotEvent = UiMascotEvent("task_still_active", now, now + 10_000))
        }
        caption.assertIsDisplayed()
        tab("Ranked").performClick()
        caption.assertDoesNotExist()
    }

    @Test
    fun tutorialCanBeSkippedWithoutChangingPreferencesAndCannotBeReplayed() {
        val state = mutableStateOf(launched.copy(settings = UiSettings(reducedMotion = true)))
        val actions = mutableListOf<IrlAction>()
        compose.setContent {
            IrlApp(state.value) { action ->
                actions += action
                if (action == IrlAction.FinishOnboarding) state.value = launched
            }
        }
        compose.onNodeWithText("Skip tutorial").performClick()
        val caption = compose.onNodeWithText("Straight to the good stuff.")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val heading = compose.onNodeWithText("Today").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("The Home caption must leave the Today heading visible", caption.bottom <= heading.top)
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Replay tutorial").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(IrlAction.FinishOnboarding), actions) }
    }

    @Test
    fun settingsAboutContainsDeveloperContactWithoutClipboardOrErrorPreview() {
        compose.setContent { IrlApp(launched) {} }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Developer & Contact").assertDoesNotExist()
        settingsControl("About IRL").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Built by notdropkun"))
        compose.onNodeWithText("Built by notdropkun").assertIsDisplayed()
        settingsControl("Contact developer").assertIsDisplayed()
        settingsControl("GitHub repository").assertIsDisplayed()
        settingsControl("Report a bug or idea").assertIsDisplayed()
        compose.onNodeWithText("Copy email").assertDoesNotExist()
        compose.onNodeWithText("Copy GitHub link").assertDoesNotExist()
        compose.onNodeWithText("Copy device info").assertDoesNotExist()
        compose.onNodeWithText("Preview error page").assertDoesNotExist()
    }

    @Test
    fun tasksCanBeCreatedAndCompletedFromTasksTab() {
        val state = mutableStateOf(launched)
        val actions = mutableListOf<IrlAction>()
        compose.setContent {
            IrlApp(state.value) { action ->
                actions += action
                when (action) {
                    is IrlAction.CreateTask -> {
                        val task = UiTask("walk", action.title, action.durationMinutes, null, UiTaskStatus.Active)
                        state.value = state.value.copy(tasks = listOf(task))
                    }
                    is IrlAction.PauseTask -> state.value = state.value.copy(
                        tasks = state.value.tasks.map { it.copy(status = UiTaskStatus.Paused, pausedRemainingMillis = 240_000L) },
                    )
                    is IrlAction.ResumeTask -> state.value = state.value.copy(
                        tasks = state.value.tasks.map { it.copy(status = UiTaskStatus.Active, pausedRemainingMillis = null) },
                    )
                    is IrlAction.CompleteTask -> state.value = state.value.copy(
                        tasks = state.value.tasks.map { it.copy(status = UiTaskStatus.Completed) },
                    )
                    else -> Unit
                }
            }
        }
        tab("Tasks").performClick()
        compose.onNodeWithContentDescription("New task").performClick()
        compose.onNodeWithTag("task-title").performTextInput("Take a walk")
        compose.onNodeWithText("5 min").performClick()
        compose.onNodeWithText("Start task").performScrollTo().performClick()
        compose.onNodeWithText("Take a walk").assertIsDisplayed()
        compose.onNodeWithText("Timer’s on.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Pause").performScrollTo().performClick()
        compose.onNodeWithText("Paused · 4 min remaining").assertIsDisplayed()
        compose.onNodeWithText("Resume").performScrollTo().performClick()
        compose.onNodeWithText("Mark done").performClick()
        settingsControl("Task complete").assertIsDisplayed()
        compose.onNodeWithText("Done. That went surprisingly well", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Timer’s on.", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Completed"))
        compose.onNodeWithText("Completed").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(IrlAction.CreateTask("Take a walk", 5), IrlAction.PauseTask("walk"),
                IrlAction.ResumeTask("walk"), IrlAction.CompleteTask("walk")), actions)
        }
    }

    @Test
    fun expiredDeadlineHidesPauseBeforeTheRepositoryUpdates() {
        val task = UiTask("elapsed", "Minute check", 1, System.currentTimeMillis() - 1_000L, UiTaskStatus.Active)
        compose.setContent { IrlApp(launched.copy(tasks = listOf(task))) {} }

        tab("Tasks").performClick()
        settingsControl("Time's up").assertIsDisplayed()
        compose.onNodeWithText("Pause").assertDoesNotExist()
        settingsControl("Mark done").assertIsDisplayed()
        settingsControl("Extend").assertIsDisplayed()
    }

    @Test
    fun rankedRevealsNewRewardsOnceWhenTheyArriveOffscreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(RANKED_CELEBRATION_PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        val rewards = UiRewards(rank = UiRankProgress(points = 3, pointsToNext = 2), achievements = listOf("Earlier achievement"))
        val state = mutableStateOf(launched.copy(rewards = rewards))
        compose.setContent { IrlApp(state.value) {} }

        tab("Ranked").performClick()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(.6f, 0f..1f)))
        compose.onNodeWithText("Achievement unlocked").assertDoesNotExist()
        tab("Home").performClick()
        compose.runOnIdle {
            val ranked = UiRankProgress(points = 5, tierName = "Silver", emblem = "II", nextTierName = "Gold", pointsToNext = 7)
            state.value = state.value.copy(rewards = rewards.copy(rank = ranked, achievements = rewards.achievements + "Steady Pace"))
        }
        compose.onNodeWithText("Rank advanced").assertDoesNotExist()
        tab("Ranked").performClick()
        compose.onNodeWithText("Rank advanced").assertIsDisplayed()
        compose.onNodeWithText("Achievement unlocked").assertIsDisplayed()
        compose.onNodeWithText("Past achievements").assertDoesNotExist()
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Ranks and unlocks").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Earlier unlocks"))
        compose.onNodeWithText("Earlier achievement").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        tab("Home").performClick()
        tab("Ranked").performClick()
        compose.onNodeWithText("Rank advanced").assertDoesNotExist()
        compose.onNodeWithText("Achievement unlocked").assertDoesNotExist()
    }

    @Test
    fun rewardsAndSettingsRemainReachableInBothThemesWithLargeText() {
        val state = mutableStateOf(launched)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                IrlApp(state.value) { action ->
                    if (action is IrlAction.SetAppearance) {
                        state.value = state.value.copy(settings = state.value.settings.copy(appearance = action.appearance))
                    }
                }
            }
        }
        tab("Ranked").performClick()
        settingsControl("Bronze").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Screen time").assertIsDisplayed()
        val light = backdropLuminance()
        settingsControl("Appearance").performClick()
        settingsControl("Dark").performClick()
        backAtTop()
        settingsControl("Screen time").assertIsDisplayed()
        val dark = backdropLuminance()
        assertTrue("Dark appearance should darken the backdrop (light=$light, dark=$dark)", light - dark > .5f)
    }

    @Test
    fun settingsRouteAwarenessAndImagesToIndependentPreferences() {
        val state = launched.copy(settings = launched.settings.copy(
            followUpEnabled = true, notificationImagesEnabled = false,
        ))
        val actions = mutableListOf<IrlAction>()
        compose.setContent {
            IrlApp(state, onAction = { actions += it }, creatorSettings = { Text("Test settings extension") })
        }

        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Screen time").performClick()
        settingsControl("Awareness").performClick()
        settingsControl("Overall awareness").performClick()
        settingsControl("Individual app awareness").performClick()
        backAtTop()
        settingsControl("Notifications").performClick()
        settingsControl("Notification Images").performClick()
        settingsControl("Task follow-up delay").performClick()
        compose.onNodeWithText("20m").performClick()
        compose.onNodeWithText("Save").performScrollTo().performClick()
        if (com.irl.app.BuildConfig.CREATOR_EDITION) {
            backAtTop()
            settingsControl("Testing").performClick()
            settingsControl("Test settings extension").assertIsDisplayed()
        }

        compose.runOnIdle {
            assertEquals(
                listOf(
                    IrlAction.Toggle(UiToggle.OverallAwareness, false),
                    IrlAction.Toggle(UiToggle.AppAwareness, false),
                    IrlAction.Toggle(UiToggle.NotificationImages, true),
                    IrlAction.SetInterval(UiInterval.FollowUp, 20),
                ),
                actions,
            )
        }
    }

    @Test
    fun imagePacksShowOfflinePreviewsAndExtendedRewardStatus() {
        compose.setContent { IrlApp(launched) {} }
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Notifications").performClick()
        settingsControl("Image Packs").performClick()
        settingsControl("Professional Image Pack").performClick()
        compose.onNodeWithText("Next image").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").performScrollTo().performClick()
        settingsControl("Extended Meme Pack", "Unlock in Rewards").assertIsDisplayed()
        backAtTop()
        settingsControl("Notification Images").assertIsDisplayed()
    }

    @Test
    fun softGlassIsAvailableWithoutSpendingXp() {
        val actions = mutableListOf<IrlAction>()
        compose.setContent { IrlApp(launched) { actions += it } }
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Appearance").performClick()
        settingsControl("Glass finishes and icons", "Midnight Glass").performClick()
        compose.onNodeWithContentDescription("Soft Glass preview").assertExists()
        compose.onNodeWithContentDescription("Alternate app icon preview").assertExists()
        compose.onNodeWithContentDescription("Dusk app icon preview").assertExists()
        settingsControl("Soft Glass").performClick()
        compose.runOnIdle {
            assertEquals(listOf(IrlAction.Toggle(UiToggle.GlassTheme, true)), actions)
        }
    }

    @Test
    fun animatedTabsRestoreTaskScrollPosition() {
        val state = launched.copy(
            settings = launched.settings.copy(reducedMotion = false),
            tasks = List(18) { UiTask("finished-$it", "Finished task $it", 5, null, UiTaskStatus.Completed) },
        )
        compose.setContent { IrlApp(state) {} }

        tab("Tasks").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToIndex(14)
        val expectedScroll = taskScroll()
        assertTrue(expectedScroll > 0f)

        tab("Ranked").performClick()
        tab("Home").performClick()
        tab("Tasks").performClick()

        assertEquals(expectedScroll, taskScroll(), 0.01f)
    }

    @Test
    fun homeOptionsShowTheClosedDayAndRotateAnOfflineIdea() {
        val today = java.time.LocalDate.ofEpochDay(0)
        val state = mutableStateOf(
            launched.copy(
                today = today,
                days = listOf(
                    UiUsageDay(
                        date = today.minusDays(1), totalMillis = 7_200_000L, eligibleMillis = 5_400_000L,
                        complete = true, zoneId = java.time.ZoneId.systemDefault().id,
                    ),
                ),
                settings = launched.settings.copy(dailyRecapEnabled = false, momentsEnabled = false),
            ),
        )
        compose.setContent {
            IrlApp(state.value) { action ->
                if (action is IrlAction.Toggle) {
                    val old = state.value.settings
                    state.value = state.value.copy(settings = when (action.setting) {
                        UiToggle.DailyRecap -> old.copy(dailyRecapEnabled = action.enabled)
                        UiToggle.Moments -> old.copy(momentsEnabled = action.enabled)
                        else -> old
                    })
                }
            }
        }
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Home preferences").performClick()
        settingsControl("Daily recap").performClick()
        settingsControl("IRL Moments").performClick()
        backAtTop()
        backAtTop()
        settingsControl("2h of screen time").assertIsDisplayed()
        settingsControl("Read one page of a book you already have nearby.").assertIsDisplayed()
        settingsControl("Another idea").performClick()
        settingsControl("Take a short walk and look for something you haven’t noticed before.").assertIsDisplayed()
    }

    @Test
    fun homeChartTouchSelectsDailyStatAndRecapDismissalPersists() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences(RECAP_DISMISSAL_PREFS, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        try {
            val today = java.time.LocalDate.of(2026, 12, 10)
            val yesterday = today.minusDays(1)
            val state = launched.copy(
                today = today,
                settings = launched.settings.copy(dailyRecapEnabled = true),
                permissions = UiPermissions(usageGranted = true, notificationsGranted = true),
                days = listOf(
                    UiUsageDay(today, 5_400_000L, 5_400_000L, complete = false, zoneId = java.time.ZoneId.systemDefault().id),
                    UiUsageDay(yesterday, 3_600_000L, 3_600_000L, complete = true, zoneId = java.time.ZoneId.systemDefault().id),
                ),
            )
            compose.setContent { IrlApp(state) {} }
            compose.onNodeWithContentDescription("1h 30m").assertIsDisplayed()
            val fullDay = yesterday.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL))
            val shortDay = yesterday.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"))
            compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Daily recap"))
            compose.onNodeWithContentDescription("$fullDay, 1h").performClick()
            compose.onNodeWithText("$shortDay · 1h").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Weekly progress will appear after a complete week."))
            compose.onNodeWithContentDescription("Dismiss recap").performClick()
            compose.onNodeWithText("Daily recap").assertDoesNotExist()
            compose.onNodeWithText("Screen time today").assertExists()
            compose.runOnIdle {
                assertTrue(yesterday.toString() in prefs.getStringSet(RECAP_DISMISSAL_KEY, emptySet()).orEmpty())
            }
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun dockHasFourTabsIncludingSpacesAndSettingsFaqExpands() {
        compose.setContent { IrlApp(launched) {} }
        tab("Home").assertIsDisplayed()
        tab("Tasks").assertIsDisplayed()
        tab("Spaces").assertIsDisplayed()
        tab("Ranked").assertIsDisplayed()
        compose.onNode(hasText("Settings") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertDoesNotExist()
        tab("Spaces").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Today's Rhythm"))
        compose.onNodeWithText("Today's Rhythm").assertIsDisplayed()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Active Space"))
        compose.onNodeWithText("Active Space").assertIsDisplayed()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Physical Anchors"))
        compose.onNodeWithText("Physical Anchors").assertIsDisplayed()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Scan QR"))
        compose.onNodeWithText("Scan QR").assertIsDisplayed()
        compose.onNodeWithText("Create anchor").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Ranks and unlocks").performClick()
        settingsControl("What counts as screen time?").performClick()
        compose.onNodeWithText("Only foreground time in apps you can actually see.", substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test fun rankShareUsesMinimalSquareDefaultAndStoryOption() {
        compose.setContent { IrlApp(launched, {}) }
        tab("Ranked").performClick()
        compose.onNodeWithContentDescription("Share rank").performClick()
        compose.onNodeWithContentDescription("1080 by 1080 preview of your Bronze rank card").assertIsDisplayed()
        compose.onNodeWithText("Qualification points").assertDoesNotExist()
        compose.onNodeWithText("Story (9:16)").performClick()
        compose.onNodeWithContentDescription("1080 by 1920 preview of your Bronze rank card").assertIsDisplayed()
    }

    @Test fun onboardingShowsSixTintedInterestsAfterNameStep() {
        val onboardingState = launched.copy(settings = launched.settings.copy(onboarded = false))
        compose.setContent { IrlApp(onboardingState, {}) }
        compose.onNodeWithText("What should I call you?").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Make time for life.").assertIsDisplayed()
        listOf("Music", "Hobbies", "Family & friends", "Learning", "Outdoors", "Anything else").forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test fun dockLensDragsContinuouslyToSwitchTabs() {
        val animatedState = launched.copy(settings = launched.settings.copy(reducedMotion = false))
        compose.setContent { IrlApp(animatedState, {}) }
        compose.onNodeWithText("Screen time today").assertIsDisplayed()
        tab("Home").performTouchInput {
            down(center)
            repeat(6) {
                advanceEventTime(25L)
                moveBy(Offset(visibleSize.width / 5f, 0f))
            }
            advanceEventTime(25L)
            up()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Nothing in progress").assertIsDisplayed()
        tab("Tasks").assertIsSelected()
    }

    @Test fun startupOverlayExitsWhenReadyArrivesAfterInitialComposition() {
        val state = mutableStateOf(IrlUiState(ready = false, settings = UiSettings(onboarded = true, reducedMotion = false)))
        compose.setContent { IrlApp(state.value, {}) }
        compose.runOnIdle { state.value = launched.copy(settings = launched.settings.copy(reducedMotion = false)) }
        compose.waitUntil(timeoutMillis = 3_500L) {
            runCatching {
                compose.onNodeWithText("Screen time today").assertIsDisplayed()
                true
            }.getOrDefault(false) &&
                runCatching {
                    compose.onNodeWithText("More life. Less scrolling.").assertDoesNotExist()
                    true
                }.getOrDefault(false)
        }
    }

    @Test fun homeSpaceBadgeOpensSpacesAndDeepFocusHidesMoments() {
        val state = launched.copy(
            settings = launched.settings.copy(
                momentsEnabled = true,
                activeSpace = IrlSpace.DEEP_FOCUS,
            ),
        )
        compose.setContent { IrlApp(state) {} }
        compose.onNodeWithText("IRL Moments").assertDoesNotExist()
        compose.onNodeWithContentDescription("Active space Deep Focus. Open Spaces tab").performClick()
        tab("Spaces").assertIsSelected()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Active Space"))
        compose.onNodeWithText("Active Space").assertIsDisplayed()
    }

    @Test fun monitoringSettingsExposeCollapsibleBehaviorRadarAndBedtimeHours() {
        val actions = mutableListOf<IrlAction>()
        compose.setContent { IrlApp(launched) { actions += it } }
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Screen time").performClick()
        settingsControl("Awareness").assertIsDisplayed()
        settingsControl("Behavior radar").assertIsDisplayed()
        settingsControl("Comparisons and exclusions").assertIsDisplayed()
        compose.onNodeWithText("App hopping").assertDoesNotExist()
        compose.onNodeWithText("Overall awareness").assertDoesNotExist()
        settingsControl("Behavior radar").performClick()
        settingsControl("App hopping").performClick()
        settingsControl("Empty pickups").performClick()
        settingsControl("Scroll bouts").performClick()
        settingsControl("Bedtime hours").performClick()
        compose.onNodeWithText("Save hours").performClick()
        assertTrue(IrlAction.Toggle(UiToggle.RadarHopping, false) in actions)
        assertTrue(IrlAction.Toggle(UiToggle.RadarEmptyPickup, false) in actions)
        assertTrue(IrlAction.Toggle(UiToggle.RadarScrollBout, false) in actions)
        assertTrue(actions.any {
            it is IrlAction.SetBedtimeWindow && it.startMinutes == 23 * 60 + 30 && it.endMinutes == 6 * 60 + 30
        })
    }

    @Test fun onboardingSpacesStepShowcasesSpacesAnchorsAndHardwareDisclosure() {
        val state = launched.copy(settings = UiSettings(reducedMotion = true))
        compose.setContent { IrlApp(state) {} }
        repeat(5) { settingsControl("Next").performClick() }
        compose.onNodeWithText("Switch context with Spaces").assertIsDisplayed()
        compose.onNodeWithText("IRL Anchor card · NFC or QR").assertIsDisplayed()
        compose.onAllNodesWithText("Open Spaces").assertCountEquals(0)
        repeat(3) { settingsControl("Next").performClick() }
        settingsControl("Optional Android settings").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Camera and NFC (optional)"))
        compose.onNodeWithText("Camera and NFC (optional)").assertIsDisplayed()
    }

    @Test fun rewardsOpensIrlWrappedWithPrivacyToggleOffByDefault() {
        val day = java.time.LocalDate.of(2026, 12, 20)
        val state = launched.copy(
            today = day.plusDays(1),
            days = listOf(UiUsageDay(day, 90 * 60_000L, 90 * 60_000L, complete = true, zoneId = "UTC")),
            rewards = UiRewards(
                recaps = listOf(
                    UiWeeklyRecap(day.minusDays(6), valid = true, reclaimedMillis = 45 * 60_000L, improvementPercent = 12.0),
                ),
            ),
        )
        compose.setContent { IrlApp(state) {} }
        tab("Ranked").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("IRL Wrapped"))
        compose.onNodeWithText("IRL Wrapped").performClick()
        compose.onNodeWithContentDescription("1080 by 1080 IRL Wrapped card preview").assertIsDisplayed()
        compose.onNodeWithText("1h 30m daily average", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Include exact screen time").performClick()
        compose.onNodeWithText("1h 30m daily average", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Story (9:16)").performClick()
        compose.onNodeWithContentDescription("1080 by 1920 IRL Wrapped card preview").assertIsDisplayed()
    }

    @Test fun appearanceSettingsPreviewAllRioStylesAndRespectLocks() {
        val actions = mutableListOf<IrlAction>()
        val state = launched.copy(
            settings = launched.settings.copy(
                unlockedRioMilestones = setOf("classic", "sage_visor"),
                selectedRioCosmetic = "classic",
            ),
        )
        compose.setContent { IrlApp(state) { actions += it } }
        compose.onNodeWithContentDescription("Settings").performClick()
        settingsControl("Appearance").performClick()
        settingsControl("Rio style").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Legend Halo (Locked)"))
        compose.onNodeWithText("Legend Halo (Locked)").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Locked preview · Reach Silver rank or 5 rank points"))
        compose.onNodeWithText("Locked preview · Reach Silver rank or 5 rank points").assertIsDisplayed()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Apply Legend Halo"))
        compose.onNodeWithText("Apply Legend Halo").performClick()
        assertTrue(actions.isEmpty())

        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Sage Visor"))
        compose.onNodeWithText("Sage Visor").performClick()
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText("Apply Sage Visor"))
        compose.onNodeWithText("Apply Sage Visor").performClick()
        assertTrue(IrlAction.SelectRioCosmetic("sage_visor") in actions)
    }

    private fun backAtTop() {
        compose.onNodeWithTag("irl-screen").performScrollToIndex(0)
        compose.onNodeWithContentDescription("Back").performClick()
    }

    private fun tab(name: String): SemanticsNodeInteraction =
        compose.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    private fun taskScroll(): Float =
        compose.onNodeWithTag("irl-screen").fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun settingsControl(name: String, supportingText: String? = null): SemanticsNodeInteraction {
        compose.onNodeWithTag("irl-screen").performScrollToNode(hasText(name))
        return if (supportingText == null) compose.onNodeWithText(name)
        else compose.onNode(hasText(name) and hasText(supportingText, substring = true))
    }

    private fun backdropLuminance(): Float {
        val screen = compose.onNodeWithTag("irl-screen").captureToImage().toPixelMap()
        return screen[1, screen.height / 2].luminance()
    }

    private val launched = IrlUiState(ready = true, settings = UiSettings(onboarded = true, reducedMotion = true, appearance = "Light"))
}
