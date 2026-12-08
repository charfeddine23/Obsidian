package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.profile.PotionType
import com.example.data.profile.ProfileManager
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.getFlameStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class FlameControlsAndHeaderTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) {
            resetAllState()
        }

        override fun finished(description: Description) {
            resetAllState()
        }

        private fun resetAllState() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            ctx.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            FlameManager.resetForTesting(ctx)
            ProfileManager.resetForTesting(ctx)
            XpCalculationEngine.resetForTesting(ctx)
            RoadmapManager.resetForTesting(ctx)
            runBlocking(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).clearAllTables()
            }
        }
    }).around(composeRule)

    private fun openFlameScreen() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("header_flame_btn").performTouchInput { click() }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("flame_hero_card").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollToManualControls() {
        composeRule.onNodeWithTag("flame_lazy_column")
            .performScrollToNode(hasTestTag("btn_deflame"))
        composeRule.waitForIdle()
    }

    @Test
    fun flameScreen_hidesBackArrow_shieldTimer_andSupernovaPillAboveFlame() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 750.0, reason = "SIMULATION")
        FlameManager.grant1DayShield(ctx, 1)
        FlameManager.activate1DayShield(ctx)

        openFlameScreen()

        composeRule.onNodeWithTag("flame_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("flame_hero_canvas").assertIsDisplayed()

        // Back arrow, Shield remaining timer badge, and SUPERNOVA / OVERLOAD (> 600) pill are removed
        assertEquals(0, composeRule.onAllNodesWithTag("flame_back_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("flame_shield_status_badge").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("SUPERNOVA / OVERLOAD (> 600)", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("مستعر أعظم / حمل فائق", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun deflameButton_displaysRealEffectivePointsWithPulseElixirAndDeductsCorrectly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 100.0, reason = "SIMULATION")

        openFlameScreen()
        scrollToManualControls()

        // Without Pulse Elixir -> shows -3
        composeRule.onNodeWithTag("deflame_points_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("deflame_points_badge", useUnmergedTree = true).assertTextContains("-3", substring = true)

        // Activate Pulse Elixir (+5 bonus for 3 uses -> total -8)
        ProfileManager.grantPotion(ctx, PotionType.PULSE_ELIXIR, 1, notifyRoadmapTask = false)
        ProfileManager.usePulseElixir(ctx)
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        composeRule.onNodeWithTag("deflame_points_badge", useUnmergedTree = true).assertTextContains("-8", substring = true)

        // Tapping Deflame prompts confirmation; cancelling keeps score intact
        composeRule.onNodeWithTag("btn_deflame").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deflame_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("deflame_cancel_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(100.0, FlameManager.flameScore.value, 0.001)
        assertEquals(3, ProfileManager.pulseElixirUsesLeft.value)

        // 3 confirmed boosted taps: 100 -> 92 -> 84 -> 76
        composeRule.onNodeWithTag("btn_deflame").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deflame_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(92.0, FlameManager.flameScore.value, 0.001)

        composeRule.onNodeWithTag("btn_deflame").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deflame_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(84.0, FlameManager.flameScore.value, 0.001)

        composeRule.onNodeWithTag("btn_deflame").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deflame_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(76.0, FlameManager.flameScore.value, 0.001)

        // Once 3 uses expire, badge reverts to -3
        assertEquals(0, ProfileManager.pulseElixirUsesLeft.value)
        composeRule.onNodeWithTag("deflame_points_badge", useUnmergedTree = true).assertTextContains("-3", substring = true)
    }

    @Test
    fun girlAdjustment_updatesDisplayedPointsWithoutImmediateDeduction_andNextTapDeductsNewValue() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 100.0, reason = "SIMULATION")

        openFlameScreen()
        scrollToManualControls()

        // Default is -3
        composeRule.onNodeWithTag("girl_points_badge", useUnmergedTree = true).assertTextContains("-3", substring = true)

        // Updating Girl deduction amount (as invoked by Apply Deduction in DeflameAdjustmentDialog)
        FlameManager.setGirlDeductionPoints(ctx, 10.0)
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Must NOT deduct immediately; score stays 100.0 while Girl deduction becomes 10.0
        assertEquals(100.0, FlameManager.flameScore.value, 0.001)
        assertEquals(10.0, FlameManager.girlDeductionPoints.value, 0.001)
        composeRule.onNodeWithTag("girl_points_badge", useUnmergedTree = true).assertTextContains("-10", substring = true)

        // Tapping Girl prompts confirmation; cancelling keeps score intact
        composeRule.onNodeWithTag("btn_girl").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("girl_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("girl_cancel_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(100.0, FlameManager.flameScore.value, 0.001)

        // Confirmed taps deduct the newly configured 10 points (100 -> 90 -> 80)
        composeRule.onNodeWithTag("btn_girl").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("girl_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(90.0, FlameManager.flameScore.value, 0.001)

        composeRule.onNodeWithTag("btn_girl").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("girl_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(80.0, FlameManager.flameScore.value, 0.001)

        // Verify persistence across re-initialization
        FlameManager.resetForTesting(ctx)
        assertEquals(10.0, FlameManager.girlDeductionPoints.value, 0.001)
    }

    @Test
    fun girlButtonLongPress_doesNotOpenGirlCooldownSettings_whileTuneButtonDoes() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 100.0, reason = "SIMULATION")

        openFlameScreen()
        scrollToManualControls()

        // Long-pressing btn_girl must NOT open Girl Cooldown adjustment dialog
        composeRule.onNodeWithTag("btn_girl").performTouchInput { longClick() }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("adjustment_apply_btn").fetchSemanticsNodes().size)
        if (composeRule.onAllNodesWithTag("girl_cancel_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("girl_cancel_btn").performClick()
            composeRule.waitForIdle()
        }

        // Dock Tune Girl button still opens Girl Cooldown adjustment dialog
        composeRule.onNodeWithTag("flame_lazy_column").performScrollToNode(hasTestTag("flame_dock_girl_tune_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_dock_girl_tune_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adjustment_apply_btn").assertIsDisplayed()
    }

    @Test
    fun simulatorMode_previewsScoreWhileOpen_andRestoresOriginalScoreOnClose() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 250.0, reason = "TEST_BASELINE")
        val initialPeak = FlameManager.peakScore.value
        val initialGained = FlameManager.totalPointsGained.value

        openFlameScreen()

        // Open Simulator sheet
        composeRule.onNodeWithTag("flame_dock_simulator_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("sheet_simulator_restore_notice").assertIsDisplayed()

        // Preview a high simulated score (25,000)
        composeRule.onNodeWithTag("sheet_flame_score_input").performTextInput("25000")
        composeRule.onNodeWithTag("sheet_apply_score_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(25_000.0, FlameManager.flameScore.value, 0.001)
        assertEquals(initialPeak, FlameManager.peakScore.value, 0.001)
        assertEquals(initialGained, FlameManager.totalPointsGained.value, 0.001)

        // Close simulator -> exact pre-simulation score (250.0) is restored
        composeRule.onNodeWithTag("sheet_close_simulator_btn").performClick()
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(FlameManager.isSimulating.value)
        assertEquals(250.0, FlameManager.flameScore.value, 0.001)
        assertEquals(initialPeak, FlameManager.peakScore.value, 0.001)
        assertEquals(initialGained, FlameManager.totalPointsGained.value, 0.001)
    }

    @Test
    fun flameSeekBar_scalesFrom0IceTo30000ObsidianPlasma_andFillsAndEmptiesWithScore() {
        assertEquals(FlameVisualStage.FROZEN_STATIC, getFlameStage(0.0))
        assertEquals(FlameVisualStage.ICE_CRACKING, getFlameStage(45.0))
        assertEquals(FlameVisualStage.COLOR_GRADIENT, getFlameStage(1_500.0))
        assertEquals(FlameVisualStage.FULLY_IGNITED, getFlameStage(7_500.0))
        assertEquals(FlameVisualStage.SUPERNOVA_OVERLOAD, getFlameStage(18_000.0))
        assertEquals(FlameVisualStage.OBSIDIAN_PLASMA, getFlameStage(24_001.0))
        assertEquals(FlameVisualStage.OBSIDIAN_PLASMA, getFlameStage(30_000.0))

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 0.0, reason = "SIMULATION")

        openFlameScreen()

        composeRule.onNodeWithTag("flame_level_seekbar").assertIsDisplayed()
        composeRule.onNodeWithTag("flame_seekbar_progress_text").assertTextContains("0 / 30,000 (0%)", substring = true)

        // Rise to 50% (15,000) -> SeekBar fills halfway
        FlameManager.setScore(ctx, 15_000.0, reason = "SIMULATION")
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("flame_seekbar_progress_text").assertTextContains("15,000 / 30,000 (50%)", substring = true)

        // Rise to Obsidian Black Plasma Max Power (30,000)
        FlameManager.setScore(ctx, 30_000.0, reason = "SIMULATION")
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("flame_seekbar_progress_text").assertTextContains("30,000 / 30,000 (100%)", substring = true)
        composeRule.onNodeWithTag("flame_seekbar_stage_badge", useUnmergedTree = true).assertIsDisplayed()

        // Lower back down to 0 -> SeekBar empties
        FlameManager.setScore(ctx, 0.0, reason = "SIMULATION")
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("flame_seekbar_progress_text").assertTextContains("0 / 30,000 (0%)", substring = true)
    }

    @Test
    fun flameSubPages_openFromNavigationButtons_andReturnCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.setScore(ctx, 120.0, reason = "CONTACT_CALL")

        openFlameScreen()

        // Inline Rules list and Audit Log section are no longer expanded inline on FlameScreen
        assertEquals(0, composeRule.onAllNodesWithTag("flame_audit_log_section").fetchSemanticsNodes().size)
        val ruleInactivityTitleAr = "الخمول اليومي"
        assertEquals(0, composeRule.onAllNodesWithText(ruleInactivityTitleAr, substring = true).fetchSemanticsNodes().size)

        // 1. Scroll to Rules nav button and tap -> opens dedicated FlameRulesScreen
        composeRule.onNodeWithTag("flame_lazy_column").performScrollToNode(hasTestTag("flame_rules_nav_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_rules_nav_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("flame_rules_screen").assertIsDisplayed()
        composeRule.onNodeWithText(ruleInactivityTitleAr, substring = true).assertIsDisplayed()

        // Back button returns cleanly to FlameScreen
        composeRule.onNodeWithTag("flame_rules_back_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_hero_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("flame_rules_screen").fetchSemanticsNodes().size)

        // 2. Scroll to Activity Log nav button and tap -> opens dedicated FlameActivityLogScreen
        composeRule.onNodeWithTag("flame_lazy_column").performScrollToNode(hasTestTag("flame_activity_log_nav_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_activity_log_nav_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("flame_activity_log_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("flame_audit_log_section").assertIsDisplayed()
        composeRule.onNodeWithTag("flame_log_filter_all").assertIsDisplayed()
        composeRule.onNodeWithTag("flame_clear_logs_btn").assertIsDisplayed()

        // Back button returns cleanly to FlameScreen
        composeRule.onNodeWithTag("flame_activity_log_back_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flame_hero_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("flame_activity_log_screen").fetchSemanticsNodes().size)
    }
}
