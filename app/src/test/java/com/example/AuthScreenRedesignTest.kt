package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.screens.ObsidianAuthScreen
import com.example.ui.theme.StrikePulseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class AuthScreenRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authFlow_navigatesAcrossWelcomeLoginRegisterResetAndGuestPages() {
        var selectedLang by mutableStateOf("en")
        var darkTheme by mutableStateOf(true)
        var toggleCount = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            StrikePulseTheme(darkTheme = darkTheme) {
                ObsidianAuthScreen(
                    currentLang = selectedLang,
                    isDarkTheme = darkTheme,
                    allowAutoSignIn = false,
                    onSelectLanguage = { selectedLang = it },
                    onToggleTheme = {
                        toggleCount++
                        darkTheme = !darkTheme
                    },
                    onAuthenticated = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(400)

        // Welcome screen visible
        composeRule.onNodeWithTag("obsidian_auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_welcome_page").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()

        // Theme toggle fires
        composeRule.onNodeWithTag("auth_theme_toggle_button").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        assertEquals(1, toggleCount)
        assertEquals(false, darkTheme)

        // Language dropdown selection works
        composeRule.onNodeWithTag("auth_lang_pill").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithTag("auth_lang_ar").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        assertEquals("ar", selectedLang)

        // Welcome -> Login
        composeRule.onNodeWithTag("auth_welcome_login_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithTag("auth_login_page").assertIsDisplayed()

        // Login submit shows Google-only info banner
        composeRule.onNodeWithTag("auth_login_email_input").performScrollTo().performTextInput("user@example.com")
        composeRule.onNodeWithTag("auth_login_password_input").performScrollTo().performTextInput("secret123")
        composeRule.onNodeWithTag("auth_login_submit_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()

        // Open Reset Password bottom sheet and submit
        composeRule.onNodeWithTag("auth_forgot_password_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.onNodeWithTag("reset_password_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("reset_send_link_button").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.onNodeWithTag("reset_password_notice", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("reset_cancel_button").performClick()
        composeRule.mainClock.advanceTimeBy(600)

        // Login -> Register
        composeRule.onNodeWithTag("auth_login_to_register_link").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithTag("auth_register_page").assertIsDisplayed()

        // Register validation & Google-only info banner
        composeRule.onNodeWithTag("auth_register_first_name_input").performScrollTo().performTextInput("Ali")
        composeRule.onNodeWithTag("auth_register_email_input").performScrollTo().performTextInput("ali@example.com")
        composeRule.onNodeWithTag("auth_register_password_input").performScrollTo().performTextInput("123456")
        composeRule.onNodeWithTag("auth_register_confirm_password_input").performScrollTo().performTextInput("123456")
        composeRule.onNodeWithTag("auth_register_submit_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()

        // Register -> Back to Welcome
        composeRule.onNodeWithTag("auth_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithTag("auth_welcome_page").assertIsDisplayed()

        // Welcome -> Guest Mode
        composeRule.onNodeWithTag("auth_welcome_guest_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithTag("auth_guest_page").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_guest_username_input").performScrollTo().performTextInput("GuestPilot")
        composeRule.onNodeWithTag("auth_guest_confirm_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()

        // Back from Guest -> Welcome
        composeRule.onNodeWithTag("auth_guest_back_link").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithTag("auth_welcome_page").assertIsDisplayed()
        assertTrue(toggleCount == 1)
    }
}
