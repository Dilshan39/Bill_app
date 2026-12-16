package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalmLedgerNavigationAndLocalModeTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  private fun waitForTag(tag: String) {
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithTag(tag).assertExists()
          true
        }
        .getOrDefault(false)
    }
  }

  @Test
  fun welcomeScreen_entersLocalMode_rendersDashboardSections_andSwitchesThemes() {
    waitForTag("welcome_continue_local_button")

    composeTestRule
      .onNodeWithTag("welcome_continue_local_button")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("welcome_google_signin_button")
      .performScrollTo()
      .assertIsDisplayed()

    // Google Sign-In shows honest not-configured dialog instead of fake login
    composeTestRule.onNodeWithTag("welcome_google_signin_button").performClick()
    waitForTag("google_pending_dismiss_button")
    composeTestRule.onNodeWithTag("google_pending_dismiss_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Continue without Account enters Local Mode and opens Home Dashboard
    composeTestRule
      .onNodeWithTag("welcome_continue_local_button")
      .performScrollTo()
      .performClick()
    waitForTag("home_screen")
    waitForTag("hero_financial_summary_card")
    composeTestRule.onNodeWithTag("hero_financial_summary_card").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("home_net_balance_value", useUnmergedTree = true)
      .assertTextEquals("Rs. 0")

    composeTestRule.onNodeWithTag("home_screen").performScrollToIndex(2)
    waitForTag("overall_progress_card")
    composeTestRule.onNodeWithTag("overall_progress_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overall_progress_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("daily_saving_target_text").assertTextEquals("Save ~Rs. 0 / day")

    composeTestRule.onNodeWithTag("home_screen").performScrollToIndex(3)
    waitForTag("empty_upcoming_bills_card")
    composeTestRule.onNodeWithTag("empty_upcoming_bills_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("home_screen").performScrollToIndex(4)
    waitForTag("empty_upcoming_debts_card")
    composeTestRule.onNodeWithTag("empty_upcoming_debts_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("home_screen").performScrollToIndex(5)
    waitForTag("empty_recent_payments_card")
    composeTestRule.onNodeWithTag("empty_recent_payments_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("home_screen").performScrollToIndex(6)
    waitForTag("monthly_financial_overview_section")
    composeTestRule.onNodeWithTag("monthly_financial_overview_section").assertIsDisplayed()

    // Navigate across all 5 main destinations
    composeTestRule.onNodeWithTag("nav_tab_bills").performClick()
    waitForTag("bills_screen")
    composeTestRule.onNodeWithTag("bills_screen").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_debts").performClick()
    waitForTag("debts_screen")
    composeTestRule.onNodeWithTag("debts_screen").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_insights").performClick()
    waitForTag("insights_screen")
    composeTestRule.onNodeWithTag("insights_screen").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    waitForTag("settings_screen")
    composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()

    // Verify all theme selector options exist and can be toggled cleanly
    composeTestRule.onNodeWithTag("settings_screen").performScrollToIndex(1)
    waitForTag("theme_option_ocean_mist")
    composeTestRule.onNodeWithTag("theme_option_ocean_mist").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_option_slate_midnight").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_option_mint_ivory").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Mint Ivory").assertIsDisplayed()

    // Switch account mode returns to Welcome screen
    composeTestRule
      .onNodeWithTag("settings_screen")
      .performScrollToIndex(2)
    waitForTag("settings_switch_account_mode_button")
    composeTestRule
      .onNodeWithTag("settings_switch_account_mode_button")
      .performScrollTo()
      .performClick()
    waitForTag("welcome_continue_local_button")
    composeTestRule
      .onNodeWithTag("welcome_continue_local_button")
      .performScrollTo()
      .assertIsDisplayed()
  }
}
