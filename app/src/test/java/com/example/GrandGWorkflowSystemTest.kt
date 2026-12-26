package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.WorkflowSessionManager
import com.example.ui.screens.WorkflowQrGateScreen
import com.example.ui.theme.StrikePulseTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GrandGWorkflowSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkflowSessionManager.resetForTesting(context)
    }

    @After
    fun tearDown() {
        WorkflowSessionManager.resetForTesting(context)
    }

    @Test
    fun grandGEmailCheck_allowsOnlyExactConfiguredAccount() {
        assertTrue(GrandGConstants.isGrandGEmail("charfeddine23aa@gmail.com"))
        assertTrue(GrandGConstants.isGrandGEmail("  CHARFEDDINE23AA@GMAIL.COM  "))
        assertFalse(GrandGConstants.isGrandGEmail("charfeddine23ac@gmail.com"))
        assertFalse(GrandGConstants.isGrandGEmail("other@gmail.com"))
        assertFalse(GrandGConstants.isGrandGEmail(null))
        assertFalse(GrandGConstants.isGrandGEmail(""))
    }

    @Test
    fun accessCodeGeneration_matchesFormatAndExcludesAmbiguousChars() {
        val codes = (1..30).map { GrandGConstants.generateAccessCode() }.toSet()
        assertEquals(30, codes.size)
        val regex = Regex("^[A-HJ-NP-Z2-9]{4}(-[A-HJ-NP-Z2-9]{4}){4}$")
        codes.forEach { code ->
            assertTrue("Unexpected code format: $code", regex.matches(code))
            assertFalse(code.contains('0'))
            assertFalse(code.contains('O'))
            assertFalse(code.contains('1'))
            assertFalse(code.contains('I'))
        }
    }

    @Test
    fun accessCodeNormalizationAndHashing_areDeterministic() {
        val expected = "HDJD-ZOEJ-DKHF-DKKF-DLSJ"
        assertEquals(expected, GrandGConstants.normalizeAccessCode("hdjd zoej dkhf dkkf dlsj"))
        assertEquals(expected, GrandGConstants.normalizeAccessCode("obsidian://wf/hdjd-zoej-dkhf-dkkf-dlsj"))
        assertEquals(expected, GrandGConstants.normalizeAccessCode("WF:HDJDZOEJDKHFDKKFDLSJ"))
        assertTrue(GrandGConstants.isValidCodeFormat(expected))
        assertFalse(GrandGConstants.isValidCodeFormat("HDJD-ZOEJ"))

        val h1 = GrandGConstants.hashAccessCode(expected)
        val h2 = GrandGConstants.hashAccessCode("hdjdzoejdkhfdkkfdlsj")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, GrandGConstants.hashAccessCode("AAAA-BBBB-CCCC-DDDD-EEEE"))
    }

    @Test
    fun workflowSessionManager_managesIsolationAndLockout() {
        WorkflowSessionManager.setPendingInviteCode(context, "HDJD-ZOEJ-DKHF-DKKF-DLSJ")
        assertEquals("HDJD-ZOEJ-DKHF-DKKF-DLSJ", WorkflowSessionManager.state.value.pendingInviteCode)

        WorkflowSessionManager.activateSession(
            context = context,
            workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
            workflowName = GrandGConstants.MASTER_WORKFLOW_NAME,
            isGrandG = true
        )
        assertTrue(WorkflowSessionManager.state.value.isMasterWorkflow)
        assertEquals("", WorkflowSessionManager.state.value.pendingInviteCode)

        WorkflowSessionManager.clearSessionOnSignOut(context)
        assertEquals("", WorkflowSessionManager.state.value.activeWorkflowId)
        assertFalse(WorkflowSessionManager.state.value.isVerifiedForSession)

        repeat(GrandGConstants.MAX_FAILED_GATE_ATTEMPTS - 1) {
            val st = WorkflowSessionManager.recordFailedGateAttempt(context)
            assertFalse(st.isGateLockedOut)
        }
        val lockedState = WorkflowSessionManager.recordFailedGateAttempt(context)
        assertTrue(lockedState.isGateLockedOut)

        // Entering a new code or signing out must NOT bypass an active lockout
        WorkflowSessionManager.setPendingInviteCode(context, "AAAA-BBBB-CCCC-DDDD-EEEE")
        assertTrue(WorkflowSessionManager.state.value.isGateLockedOut)
        WorkflowSessionManager.clearSessionOnSignOut(context)
        assertTrue(WorkflowSessionManager.state.value.isGateLockedOut)
    }

    @Test
    fun workflowSessionManager_detectsStaleChildWorkflowForAdmin() {
        // Simulate a verified pre-lockdown Admin session stuck on a child workflow ID
        WorkflowSessionManager.activateSession(
            context = context,
            workflowId = "wf_legacy_child_1234",
            workflowName = "Child Workspace",
            isGrandG = true
        )
        val staleState = WorkflowSessionManager.state.value
        assertTrue(staleState.isAdminBlockedOnNonMasterWorkflow(GrandGConstants.SUPER_ADMIN_EMAIL))
        assertTrue(staleState.needsAdminMasterRecovery(GrandGConstants.SUPER_ADMIN_EMAIL))
        assertFalse(staleState.isAdminBlockedOnNonMasterWorkflow("member@gmail.com"))
        assertFalse(staleState.needsAdminMasterRecovery("member@gmail.com"))

        // Once recovered to grand_g_master, Admin session is healthy
        WorkflowSessionManager.activateSession(
            context = context,
            workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
            workflowName = GrandGConstants.MASTER_WORKFLOW_NAME,
            isGrandG = true
        )
        val recoveredState = WorkflowSessionManager.state.value
        assertFalse(recoveredState.isAdminBlockedOnNonMasterWorkflow(GrandGConstants.SUPER_ADMIN_EMAIL))
        assertFalse(recoveredState.needsAdminMasterRecovery(GrandGConstants.SUPER_ADMIN_EMAIL))
    }

    @Test
    fun qrGateScreen_manualCodeAndAdminFlowWork() {
        var acceptedCode: String? = null
        var dismissedNotAdmin = false

        composeTestRule.setContent {
            StrikePulseTheme(darkTheme = true) {
                WorkflowQrGateScreen(
                    currentLang = "ar",
                    isDarkTheme = true,
                    notAdminDialogMessage = null,
                    onDismissNotAdminDialog = { dismissedNotAdmin = true },
                    onCodeAccepted = { acceptedCode = it },
                    onAdminAuthenticated = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("workflow_qr_gate_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_gate_code_input")
            .performScrollTo()
            .performTextInput("HDJDZOEJDKHFDKKFDLSJ")
        composeTestRule.onNodeWithTag("qr_gate_continue_btn")
            .performScrollTo()
            .performClick()

        assertEquals("HDJD-ZOEJ-DKHF-DKKF-DLSJ", acceptedCode)
        composeTestRule.onNodeWithTag("admin_login_gate_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("admin_login_dialog").assertIsDisplayed()
        assertFalse(dismissedNotAdmin)
    }

    @Test
    fun qrGateScreen_showsNotAdminDialogForUnauthorizedAccount() {
        var dismissed = false
        composeTestRule.setContent {
            StrikePulseTheme(darkTheme = true) {
                WorkflowQrGateScreen(
                    currentLang = "ar",
                    isDarkTheme = true,
                    notAdminDialogMessage = "أنت لست Admin",
                    onDismissNotAdminDialog = { dismissed = true },
                    onCodeAccepted = {},
                    onAdminAuthenticated = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("not_admin_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("not_admin_dismiss_btn").performClick()
        assertTrue(dismissed)
    }
}
