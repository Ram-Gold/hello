package com.example.hello.ui.contacts.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.hello.ui.components.PullToActionState
import com.example.hello.ui.theme.HelloTheme
import org.junit.Rule
import org.junit.Test

class PullToActionArchiveHeaderUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysUprightArchiveIconArrowAndTransitionsLabelOnTrigger() {
        val state = PullToActionState(thresholdPx = 200f, maxPullPx = 400f).apply {
            applyDelta(120f)
        }

        composeRule.setContent {
            HelloTheme {
                PullToActionArchiveHeader(state = state)
            }
        }

        composeRule.onNodeWithTag("pull_archive_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("pull_archive_arrow").assertIsDisplayed()
        composeRule.onNodeWithText("Pull for archive").assertIsDisplayed()

        composeRule.runOnIdle {
            state.applyDelta(100f)
        }

        composeRule.onNodeWithText("Release for archive").assertIsDisplayed()
    }
}
