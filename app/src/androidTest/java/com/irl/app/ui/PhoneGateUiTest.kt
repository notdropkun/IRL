package com.irl.app.ui

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.irl.app.platform.PhoneGateTopic
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneGateUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun matchPhoneGateWindow() {
        // The default test activity can pan the form behind the IME instead of resizing.
        compose.runOnUiThread {
            compose.activity.enableEdgeToEdge()
            compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
    }

    private fun showGate(onStart: (PhoneGateTopic, String) -> Unit) {
        compose.setContent {
            IrlTheme(UiSettings(appearance = "Dark")) {
                IrlBackdrop {
                    PhoneGateScreen(onStart)
                }
            }
        }
    }

    @Test
    fun callingStartsImmediately() = checkPreset(PhoneGateTopic.CALLING)

    @Test fun messagesStartsImmediately() = checkPreset(PhoneGateTopic.MESSAGES)
    @Test fun urgentStartsImmediately() = checkPreset(PhoneGateTopic.URGENT)
    @Test fun entertainmentStartsImmediately() = checkPreset(PhoneGateTopic.ENTERTAINMENT)

    private fun checkPreset(preset: PhoneGateTopic) {
        val starts = mutableListOf<Pair<PhoneGateTopic, String>>()
        showGate { topic, reason -> starts += topic to reason }
        compose.onNodeWithText(preset.label).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(preset to preset.label), starts) }
        compose.onNodeWithText("Pick a reason to continue").assertDoesNotExist()
    }

    @Test
    fun keyboardDoneSubmitsOnlyNonblankCustomText() {
        val starts = mutableListOf<String>()
        showGate { _, reason -> starts += reason }
        compose.onNodeWithText("Something else").performScrollTo().performClick()
        val field = compose.onNodeWithText("What do you need it for?")
        field.performTextInput("   ")
        field.performImeAction()
        compose.runOnIdle { assertEquals(emptyList<String>(), starts) }
        field.performTextInput("Train time  ")
        field.performImeAction()
        compose.runOnIdle { assertEquals(listOf("Train time"), starts) }
    }

    @Test
    fun customDraftSurvivesRecreationAndCannotStartTwice() {
        val starts = mutableListOf<String>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            IrlTheme(UiSettings(appearance = "Dark", reducedMotion = true)) {
                PhoneGateScreen(onStart = { _, reason -> starts += reason })
            }
        }
        compose.onNodeWithText("Something else").performScrollTo().performClick()
        val field = compose.onNodeWithText("What do you need it for?")
        field.assertIsFocused().performTextInput("x".repeat(125))
        restoration.emulateSavedInstanceStateRestore()
        field.assertTextContains("x".repeat(120))
        compose.onNodeWithText("Start 5 min timer").performScrollTo().performClick()
        field.performImeAction()
        compose.runOnIdle { assertEquals(listOf("x".repeat(120)), starts) }
    }

    @Test
    fun customReasonRequiresTextBeforeStarting() {
        var startedTopic: PhoneGateTopic? = null
        var startedReason: String? = null
        showGate { topic, reason ->
            startedTopic = topic
            startedReason = reason
        }

        compose.onNodeWithText("Something else").performScrollTo().performClick()
        compose.onNodeWithText("Start 5 min timer").performScrollTo().assertIsNotEnabled()

        val field = compose.onNodeWithText("What do you need it for?")
        field.assertIsFocused().performTextInput("  Check the bus timetable  ")
        field.assertTextContains("  Check the bus timetable  ")
        compose.onNodeWithText("Start 5 min timer").assertIsDisplayed().assertIsEnabled().performClick()

        compose.runOnIdle {
            assertEquals(PhoneGateTopic.CUSTOM, startedTopic)
            assertEquals("Check the bus timetable", startedReason)
        }
    }
}
