package com.northfield.pielab

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class PieLabUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun benchLoadsStyleSwitchAndNavigatesAllFourDecks() {
        composeRule.onNodeWithTag("txt_ball_weight").assertIsDisplayed()
        composeRule.onNodeWithTag("pan_geometry_canvas").assertIsDisplayed()

        composeRule.onNodeWithTag("chip_style_detroit").performClick()
        composeRule.onNodeWithTag("txt_total_batch_weight").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_flour_curve").performClick()
        composeRule.onNodeWithTag("yeast_curve_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_flour_blend_result").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_bake_lab").performClick()
        composeRule.onNodeWithTag("btn_run_ai_diagnostic").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_pantry_sync").performClick()
        composeRule.onNodeWithTag("btn_add_custom_flour").assertIsDisplayed()
    }

    @Test
    fun debugProPreviewUnlocksAiDiagnosticFlow() {
        composeRule.onNodeWithTag("nav_pantry_sync").performClick()
        composeRule.onNodeWithTag("switch_settings_pro_preview").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_pro_badge").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("PRO").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_bake_lab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_run_ai_diagnostic").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("box_ai_diagnosis").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_apply_ai_adjustments").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btn_pro_badge").performClick()
        composeRule.onNodeWithTag("paywall_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_paywall_pro_active").assertIsDisplayed()
    }
}
