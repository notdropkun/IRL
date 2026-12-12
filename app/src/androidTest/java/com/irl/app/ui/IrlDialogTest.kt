package com.irl.app.ui

import android.view.Window
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.window.DialogWindowProvider
import com.irl.app.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IrlDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun changingMotionKeepsTheDialogAndItsDraft() {
        var motion by mutableStateOf(true)
        var open by mutableStateOf(true)
        var dismissals = 0
        var window: Window? = null
        val dismiss = { dismissals++; open = false }

        compose.setContent {
            IrlTheme(UiSettings()) {
                CompositionLocalProvider(LocalIrlMotion provides motion) {
                    if (open) {
                        IrlDialog("Edit task", null, dismiss) {
                            val current = (LocalView.current.parent as DialogWindowProvider).window
                            SideEffect { window = current }
                            var title by remember { mutableStateOf("") }
                            OutlinedTextField(title, { title = it }, Modifier.testTag("dialog-title"))
                            DialogActions("Save", dismiss, onAccept = dismiss)
                        }
                    }
                }
            }
        }

        compose.onNodeWithTag("dialog-title").performTextInput("Read a chapter")
        compose.runOnIdle {
            assertEquals(R.style.IrlDialogMotion, window?.attributes?.windowAnimations)
            motion = false
        }
        compose.onNodeWithText("Read a chapter").assertIsDisplayed()
        compose.runOnIdle { assertEquals(R.style.IrlDialogReducedMotion, window?.attributes?.windowAnimations) }
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Edit task").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, dismissals) }
    }
}
