package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityStartupRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchMainActivity_rendersDashboard_andNavigatesAllRoutesWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FM21 Touch Save Editor").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_state_open_save_button").performScrollTo().assertIsDisplayed()

        // Navigate via bottom navigation to Open Save -> Players -> Clubs -> Dashboard
        composeRule.onNodeWithTag("bottom_nav_open_save").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("saf_open_fmv_button").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_nav_players").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_state_open_save_button").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_nav_clubs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_state_open_save_button").assertIsDisplayed()

        // Navigate via drawer to secondary destinations + Settings
        val drawerRoutes = listOf("staff", "competitions", "nations", "transfers", "finance", "settings", "dashboard")
        for (route in drawerRoutes) {
            composeRule.onNodeWithTag("nav_drawer_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("drawer_item_$route").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithText("FM21 Touch Save Editor").assertIsDisplayed()
    }

    @Test
    fun closeAndReopenMainActivity_recoversCleanly() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FM21 Touch Save Editor").assertIsDisplayed()

        // Simulate closing and relaunching a fresh MainActivity instance against the same Application state
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.pause().stop().destroy()

        val relaunched = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = relaunched.get()
        assert(!activity.isFinishing)
        relaunched.pause().stop().destroy()
    }
}
