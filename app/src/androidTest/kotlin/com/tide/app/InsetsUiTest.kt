package com.tide.app

import android.view.View
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that key text labels on every main screen stay clear of the
 * status bar, navigation bar, and display cutout bounds.
 */
@RunWith(AndroidJUnit4::class)
class InsetsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterMain() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Week").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }
    }

    private fun assertSafeBoundsForText(label: String) {
        val rootView: View = composeRule.activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(rootView)
        val systemBars = insets?.getInsets(
            WindowInsetsCompat.Type.statusBars() or
                WindowInsetsCompat.Type.navigationBars() or
                WindowInsetsCompat.Type.displayCutout()
        )
        val topSafe = systemBars?.top ?: 0
        val bottomSafe = rootView.height - (systemBars?.bottom ?: 0)
        val leftSafe = systemBars?.left ?: 0
        val rightSafe = rootView.width - (systemBars?.right ?: 0)

        val nodes = composeRule.onAllNodesWithText(label, substring = true).fetchSemanticsNodes()
        nodes.forEach { node ->
            val bounds = node.boundsInRoot
            assertThat(bounds.top).isAtLeast(topSafe.toFloat())
            assertThat(bounds.bottom).isAtMost(bottomSafe.toFloat())
            assertThat(bounds.left).isAtLeast(leftSafe.toFloat())
            assertThat(bounds.right).isAtMost(rightSafe.toFloat())
        }
    }

    @Test
    fun allMainScreens_clearSystemBarsAndCutouts() {
        enterMain()
        assertSafeBoundsForText("Week")
        composeRule.onNodeWithText("Tasks").performClick()
        assertSafeBoundsForText("Inbox")
        composeRule.onNodeWithText("Calendar").performClick()
        assertSafeBoundsForText("Month")
        composeRule.onNodeWithText("Notes").performClick()
        assertSafeBoundsForText("Notes")
    }
}
