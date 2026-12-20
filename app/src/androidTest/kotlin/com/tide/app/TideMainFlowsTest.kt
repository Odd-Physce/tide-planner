package com.tide.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TideMainFlowsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterMainScreen() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Week").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }
    }

    @Test
    fun bottomStack_showsCaptureFieldOnWeekTasksCalendarAndNotNotes() {
        enterMainScreen()
        composeRule.onNodeWithContentDescription("Quick capture field").assertIsDisplayed()
        composeRule.onNodeWithText("Tasks").performClick()
        composeRule.onNodeWithContentDescription("Quick capture field").assertIsDisplayed()
        composeRule.onNodeWithText("Calendar").performClick()
        composeRule.onNodeWithContentDescription("Quick capture field").assertIsDisplayed()
        composeRule.onNodeWithText("Notes").performClick()
        composeRule.onAllNodesWithText("Type to add, e.g. call mom tomorrow 5pm").assertCountEquals(0)
    }

    @Test
    fun quickCapture_livePreviewAndClarificationCard() {
        enterMainScreen()
        composeRule.onNodeWithContentDescription("Quick capture field")
            .performTextInput("Call Alex at 4")
        composeRule.onNodeWithContentDescription("Send quick capture").performClick()
        composeRule.onNodeWithText("4 AM").assertIsDisplayed()
        composeRule.onNodeWithText("4 PM").assertIsDisplayed()
        composeRule.onNodeWithText("4 PM").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun quickCapture_multiItemReviewList() {
        enterMainScreen()
        composeRule.onNodeWithContentDescription("Quick capture field")
            .performTextInput("buy milk, call mom tomorrow")
        composeRule.onNodeWithContentDescription("Send quick capture").performClick()
        composeRule.onNodeWithText("Add 2 items?").assertIsDisplayed()
        composeRule.onNodeWithText("buy milk").assertIsDisplayed()
        composeRule.onNodeWithText("call mom").assertIsDisplayed()
    }

    @Test
    fun week_showsSingleInlineAddRowOnlyUnderExpandedDay() {
        enterMainScreen()
        composeRule.onAllNodesWithText("Add reminder").assertCountEquals(1)
    }

    @Test
    fun week_inlineAddReminderSavesAndPersists() {
        enterMainScreen()
        composeRule.onNodeWithText("Add reminder").performClick()
        composeRule.onNodeWithContentDescription("Add reminder input")
            .performTextInput("Buy tea")
        composeRule.onNodeWithContentDescription("Add reminder input")
            .performImeAction()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Buy tea").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Buy tea").assertIsDisplayed()
    }

    @Test
    fun weekPicker_opensWhenTappingTopBarTitle() {
        enterMainScreen()
        composeRule.onNodeWithContentDescription("Open week picker").performClick()
        composeRule.onNodeWithText("Jump to week").assertIsDisplayed()
    }
}
