package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Rubik Master 3D", appName)
    }

    @Test
    fun `home screen displays 5 core features and navigates to color input`() {
        composeTestRule.setContent {
            RubikMasterApp()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_solve_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_scan_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_learn_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_practice_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_timer_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_solve_card").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Nhập màu Rubik 3x3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("random_fill_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("validate_cube_button").performClick()
        composeTestRule.waitForIdle()
    }
}
