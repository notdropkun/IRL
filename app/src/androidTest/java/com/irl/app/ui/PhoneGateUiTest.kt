package com.irl.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.irl.app.platform.PhoneGateTopic
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneGateUiTest {
    @get:Rule
    val compose = createComposeRule()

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
    fun quickReasonStartsItsTopicTimer() {
        var startedTopic: PhoneGateTopic? = null
        var startedReason: String? = null
        showGate { topic, reason ->
            startedTopic = topic
            startedReason = reason
        }

        compose.onNodeWithText("Why did you open your phone?").assertIsDisplayed()
        compose.onNodeWithText("Pick a reason to continue").assertIsNotEnabled()

        compose.onNodeWithText("Calling").performScrollTo().performClick()
        compose.onNodeWithText("Start 5 min timer").performScrollTo().assertIsEnabled().performClick()

        compose.runOnIdle {
            assertEquals(PhoneGateTopic.CALLING, startedTopic)
            assertEquals("Calling", startedReason)
        }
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

        compose.onNodeWithText("What do you need it for?").performScrollTo()
            .performTextInput("  Check the bus timetable  ")
        compose.onNodeWithText("Start 5 min timer").performScrollTo().assertIsEnabled().performClick()

        compose.runOnIdle {
            assertEquals(PhoneGateTopic.CUSTOM, startedTopic)
            assertEquals("Check the bus timetable", startedReason)
        }
    }
}
