package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.components.ObsidianPortalIntroOverlay
import com.example.ui.theme.StrikePulseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ObsidianPortalIntroTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun portalIntro_displaysAndCompletesOnTapSkip() {
        var finished = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            StrikePulseTheme(darkTheme = true) {
                ObsidianPortalIntroOverlay(
                    isDarkTheme = true,
                    isHapticEnabled = false,
                    onFinished = { finished = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("obsidian_portal_intro_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("obsidian_portal_intro_overlay").performClick()
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()

        assertTrue(finished)
    }

    @Test
    fun portalIntro_autoCompletesSmoothlyInLightTheme() {
        var finished = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            StrikePulseTheme(darkTheme = false) {
                ObsidianPortalIntroOverlay(
                    isDarkTheme = false,
                    isHapticEnabled = false,
                    onFinished = { finished = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("obsidian_portal_intro_overlay").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(2200L)
        composeTestRule.waitForIdle()

        assertTrue(finished)
    }
}
