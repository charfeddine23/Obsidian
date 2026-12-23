package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.IndividualRepository
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.WorkflowSessionManager
import com.example.ui.screens.GrandGConsoleScreen
import com.example.ui.theme.StrikePulseTheme
import com.example.ui.viewmodel.IndividualViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GrandMasterHubTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var viewModel: IndividualViewModel

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        WorkflowSessionManager.resetForTesting(app)
        WorkflowSessionManager.activateSession(
            context = app,
            workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
            workflowName = GrandGConstants.MASTER_WORKFLOW_NAME,
            isGrandG = true
        )
        val db = AppDatabase.getDatabase(app)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        viewModel = IndividualViewModel(app, repo)
    }

    @After
    fun tearDown() {
        WorkflowSessionManager.resetForTesting(app)
    }

    @Test
    fun grandMasterHub_showsTitleCreateButtonAndMasterWorkflowAndOpensOnClick() {
        var enteredId: String? = null
        var enteredName: String? = null

        composeTestRule.setContent {
            StrikePulseTheme(darkTheme = true) {
                GrandGConsoleScreen(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onEnterWorkflow = { id, name ->
                        enteredId = id
                        enteredName = name
                    },
                    isLauncherMode = true,
                    onSignOut = {},
                    isDarkTheme = true
                )
            }
        }

        composeTestRule.onNodeWithTag("grand_master_top_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grand_master_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grand_master_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Grand Master").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grand_g_back_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grand_master_sign_out_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grand_g_refresh_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grand_master_settings_btn").assertIsDisplayed()

        // Workflows tab is now the default / primary home page with redesigned editorial layout
        composeTestRule.onNodeWithTag("grand_master_workflows_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workflows_search_toggle_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workflows_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workflows_filter_active").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workflows_filter_frozen").assertIsDisplayed()

        // Search toggles input smoothly
        composeTestRule.onNodeWithTag("workflows_search_toggle_btn").performClick()
        composeTestRule.onNodeWithTag("workflows_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workflows_search_toggle_btn").performClick()

        // Recent Workflows View All action is accessible via scrolling
        composeTestRule.onNodeWithTag("workflows_lazy_list")
            .performScrollToNode(hasTestTag("workflows_view_all_btn"))
        composeTestRule.onNodeWithTag("workflows_view_all_btn").assertIsDisplayed()

        // Scroll back to featured carousel and open Grand G Master
        composeTestRule.onNodeWithTag("workflows_lazy_list")
            .performScrollToNode(hasTestTag("grand_g_workflow_card_${GrandGConstants.MASTER_WORKFLOW_ID}"))
        composeTestRule.onNodeWithTag("grand_g_workflow_card_${GrandGConstants.MASTER_WORKFLOW_ID}")
            .assertIsDisplayed()
            .performClick()

        assertEquals(GrandGConstants.MASTER_WORKFLOW_ID, enteredId)
        assertEquals(GrandGConstants.MASTER_WORKFLOW_NAME, enteredName)

        // Switch to Console tab via bottom dock to access admin tools & Create New Workflow
        composeTestRule.onNodeWithTag("grand_master_tab_console").performClick()
        composeTestRule.onNodeWithTag("grand_master_console_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grand_g_create_workflow_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create New Workflow").assertIsDisplayed()

        // Create New Workflow opens the creation dialog
        composeTestRule.onNodeWithTag("grand_g_create_workflow_btn").performClick()
        composeTestRule.onNodeWithTag("grand_g_create_dialog").assertIsDisplayed()
    }
}
