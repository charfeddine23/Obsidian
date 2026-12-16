package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.XpCalculationEngine
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.ui.components.AppUpdateCardDialog
import com.example.ui.components.FullscreenFingerprintUnlockScreen
import com.example.ui.components.SETTINGS_DRAWER_BLUR_RATIO
import com.example.ui.components.resolveSettingsDrawerGlassConfig
import com.example.ui.screens.inventory.readableInventoryAccent
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LiquidGlassConfigDefaults
import com.example.ui.theme.StrikePulseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
class LiquidGlassAuditVerificationTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) {
            resetAllState(enableLightCustomGlass = true)
        }

        override fun finished(description: Description) {
            resetAllState(enableLightCustomGlass = false)
        }

        private fun resetAllState(enableLightCustomGlass: Boolean) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            ctx.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE).edit().clear().commit()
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
            if (enableLightCustomGlass) {
                SecurityPreferences(ctx).apply {
                    themeMode = AppThemeMode.LIGHT
                    liquidGlassConfig = LiquidGlassConfig(
                        customGlassEnabled = true,
                        cornerRadiusDp = 22f,
                        blurIntensityDp = 18f,
                        refraction = 0.50f,
                        specularRim = 0.65f,
                        tintScrim = 0.24f,
                        accentGlow = 0.50f,
                        dispersion = 0.12f
                    )
                }
            }
        }
    }).around(composeRule)

    private fun enterMainAppFromHeatmap() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
    }

    private fun assertMinTouchTarget48dp(tag: String, checkWidth: Boolean = true) {
        val bounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot()
        val heightDp = (bounds.bottom - bounds.top).value
        val widthDp = (bounds.right - bounds.left).value
        assertTrue(
            "Expected $tag height >= 48dp for accessibility, was ${heightDp}dp",
            heightDp >= 47.8f
        )
        if (checkWidth) {
            assertTrue(
                "Expected $tag width >= 48dp for accessibility, was ${widthDp}dp",
                widthDp >= 47.8f
            )
        }
    }

    @Test
    fun unitChecks_glassContractsAndLightModeAccentReadability() {
        assertEquals(0.90f, SETTINGS_DRAWER_BLUR_RATIO, 0.001f)
        val resolvedDrawer = resolveSettingsDrawerGlassConfig(
            LiquidGlassConfig(customGlassEnabled = true, blurIntensityDp = 8f, tintScrim = 0.15f)
        )
        assertEquals(
            LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE.endInclusive * 0.90f,
            resolvedDrawer.blurIntensityDp,
            0.01f
        )
        assertTrue(resolvedDrawer.tintScrim >= 0.48f)

        val clamped = LiquidGlassConfig(
            customGlassEnabled = true,
            cornerRadiusDp = 999f,
            blurIntensityDp = -5f,
            refraction = 2f,
            dispersion = 1f
        ).clamped()
        assertEquals(LiquidGlassConfigDefaults.CORNER_RADIUS_RANGE.endInclusive, clamped.cornerRadiusDp, 0.001f)
        assertEquals(LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE.start, clamped.blurIntensityDp, 0.001f)
        assertEquals(LiquidGlassConfigDefaults.REFRACTION_RANGE.endInclusive, clamped.refraction, 0.001f)
        assertEquals(LiquidGlassConfigDefaults.DISPERSION_RANGE.endInclusive, clamped.dispersion, 0.001f)

        val silver = Color(0xFFE2E8F0)
        val gold = Color(0xFFFFD700)
        assertEquals(silver, readableInventoryAccent(silver, isDarkTheme = true))
        assertEquals(gold, readableInventoryAccent(gold, isDarkTheme = true))

        val daySilver = readableInventoryAccent(silver, isDarkTheme = false)
        val dayGold = readableInventoryAccent(gold, isDarkTheme = false)
        val silverLum = 0.2126f * daySilver.red + 0.7152f * daySilver.green + 0.0722f * daySilver.blue
        val goldLum = 0.2126f * dayGold.red + 0.7152f * dayGold.green + 0.0722f * dayGold.blue
        assertTrue("Expected readable Day silver luminance < 0.50, was $silverLum", silverLum < 0.50f)
        assertTrue("Expected readable Day gold luminance < 0.50, was $goldLum", goldLum < 0.50f)

        assertEquals(700, TaskPools.TOTAL_STATIONS_COUNT)
        assertEquals(20, ProfileMasterInventory.MASTER_AVATARS.size)
        assertEquals(51, ProfileMasterInventory.MASTER_TITLES.size + 1)
    }

    @Test
    fun lightModeCustomGlass_auditedScreensDialogsAndTouchTargetsRenderCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            val id = repo.save(
                Individual(
                    fullName = "سامي الزجاجي",
                    phoneNumber = "0550112233",
                    type = "TS",
                    length = 23.0,
                    width = 11.0,
                    size = 253.0,
                    sScore = 82.0,
                    fScore = 84.0,
                    cScore = 86.0,
                    boost = 240.0,
                    strikeCount = 3,
                    firstStrikeLat = 36.7538,
                    firstStrikeLng = 3.0588,
                    firstStrikePlaceName = "Algiers Center"
                )
            )
            repo.recordHistoricalStrikes(id, listOf(2024 to 3), lang = "ar")
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = id,
                    individualName = "سامي الزجاجي",
                    year = 2026,
                    date = "2026-09-12",
                    time = "17:30",
                    count = 1,
                    strikeType = "Routine",
                    performanceValue = 240.0,
                    notes = "Audit check event",
                    lat = 36.7610,
                    lng = 3.0510,
                    placeName = "Hydra Park",
                    isFirstStrike = false,
                    timestamp = 1_789_230_000_000L
                )
            )
            id
        }

        // 0. Light Custom Glass Heatmap -> verify darkened Map Style & Layers button before entering app
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_layers_btn").fetchSemanticsNodes().isNotEmpty()) {
            assertMinTouchTarget48dp("heatmap_layers_btn")
        }

        // 1. Light Custom Glass Home -> Tasks Hub (darkened 48dp tabs & period chips) -> Ledger (darkened 48dp stats & chips) -> XP Logs
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasks_screen").assertIsDisplayed()
        assertMinTouchTarget48dp("tasks_hub_tab_tasks", checkWidth = false)
        assertMinTouchTarget48dp("tasks_hub_tab_ledger", checkWidth = false)
        assertMinTouchTarget48dp("tasks_hub_tab_xp_logs", checkWidth = false)
        assertMinTouchTarget48dp("period_chip_eternal", checkWidth = false)

        composeRule.onNodeWithTag("tasks_hub_tab_ledger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasks_ledger_screen").assertIsDisplayed()
        assertMinTouchTarget48dp("ledger_stat_completed", checkWidth = false)
        assertMinTouchTarget48dp("ledger_stat_uncompleted", checkWidth = false)
        assertMinTouchTarget48dp("ledger_period_daily", checkWidth = false)
        assertMinTouchTarget48dp("ledger_period_all", checkWidth = false)

        composeRule.onNodeWithTag("tasks_hub_tab_xp_logs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("xp_logs_screen").assertIsDisplayed()

        // 2. Inventory -> Titles Subpage (Silver/Gold readable accents + 48dp filter chips) -> Shields
        composeRule.onNodeWithTag("nav_tab_inventory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_hub").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_cat_titles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_subpage_titles").assertIsDisplayed()
        assertMinTouchTarget48dp("inv_titles_filter_ALL", checkWidth = false)
        composeRule.onNodeWithTag("inv_subpage_back_btn").performClick()
        composeRule.waitForIdle()

        // 3. Records -> DataEntryDialog (48dp close & historical year controls)
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("add_record_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("data_entry_overlay").assertIsDisplayed()
        assertMinTouchTarget48dp("close_data_entry_dialog_btn")
        assertMinTouchTarget48dp("btn_import_from_contacts", checkWidth = false)

        composeRule.onNodeWithTag("input_historical_year").performScrollTo().performTextReplacement("2023")
        composeRule.onNodeWithTag("input_historical_count").performScrollTo().performTextReplacement("4")
        composeRule.onNodeWithTag("add_historical_entry_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dec_historical_year_2023").performScrollTo()
        assertMinTouchTarget48dp("dec_historical_year_2023")
        assertMinTouchTarget48dp("remove_historical_year_2023")

        composeRule.onNodeWithTag("close_data_entry_dialog_btn").performClick()
        composeRule.waitForIdle()

        // 4. StrikerDetailScreen (Specs, Strikes + StrikesLogScreen, Locations + Fit All 48dp)
        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        assertMinTouchTarget48dp("striker_detail_strike_btn", checkWidth = false)
        assertMinTouchTarget48dp("record_edit_btn_$personId")
        assertMinTouchTarget48dp("striker_detail_compare_btn")

        composeRule.onNodeWithTag("detail_section_tab_strikes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_strikes_log_$personId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("strikes_log_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("strikes_log_back_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("detail_section_tab_locations").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("geospatial_fit_all_btn").performScrollTo()
        assertMinTouchTarget48dp("geospatial_fit_all_btn", checkWidth = false)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class StandaloneCustomGlassThemeComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleRelease = GitHubReleaseInfo(
        tagName = "v3.1.0",
        versionName = "3.1.0",
        releaseName = "Strike v3.1.0",
        releaseNotes = "Liquid Glass Audit",
        htmlUrl = AppUpdateManager.GITHUB_RELEASES_URL,
        apkDownloadUrl = "https://github.com/charfeddine23/Obsidian/releases/download/v3.1.0/Strike.apk",
        apkFileName = "Strike-3.1.0.apk",
        apkSizeBytes = 12L * 1024L * 1024L
    )

    @Test
    fun fingerprintLockScreen_rendersCleanlyInLightCustomGlass() {
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            StrikePulseTheme(
                darkTheme = false,
                liquidGlassConfig = LiquidGlassConfig(customGlassEnabled = true)
            ) {
                FullscreenFingerprintUnlockScreen(onUnlockSuccess = {})
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("fingerprint_unlock_screen").assertIsDisplayed()
        val fpBtnBounds = composeRule.onNodeWithTag("fingerprint_unlock_btn").assertIsDisplayed().getBoundsInRoot()
        assertTrue((fpBtnBounds.bottom - fpBtnBounds.top).value >= 48f)
    }

    @Test
    fun updateDialog_rendersCleanlyInDarkCustomGlass() {
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            StrikePulseTheme(
                darkTheme = true,
                liquidGlassConfig = LiquidGlassConfig(customGlassEnabled = true)
            ) {
                AppUpdateCardDialog(
                    state = AppUpdateState.UpdateAvailable(sampleRelease),
                    currentLang = "ar",
                    onUpdateClick = {},
                    onInstallClick = {},
                    onRetryClick = {},
                    onCancelDownload = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("optional_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("modal_download_update_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("modal_maybe_later_btn").assertIsDisplayed()
    }
}
