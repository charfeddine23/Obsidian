package com.example

import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class NavigationAndRoadmapTabsTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            runBlocking(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).clearAllTables()
            }
        }

        override fun finished(description: Description) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            runBlocking(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).clearAllTables()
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

    @Test
    fun mainNavigationSwitchesCleanlyWithoutOverlappingScreensOrStuckBanners() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("records_dashboard_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("sort_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("luxury_sort_dialog").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("records_dashboard_btn").assertIsDisplayed()

        // Tap the Dashboard button -> opens opaque Dashboard panel
        composeRule.onNodeWithTag("records_dashboard_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_dashboard_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("close_dashboard_dialog_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("records_dashboard_dialog").fetchSemanticsNodes().size)

        // Navigate Dashboard -> Inventory
        composeRule.onNodeWithTag("nav_tab_inventory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inventory_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("records_dashboard_btn").fetchSemanticsNodes().size)

        // Open Inventory sub-page and verify hub disappears cleanly
        composeRule.onNodeWithTag("inv_cat_avatars").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_subpage_avatars").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("inventory_hub").fetchSemanticsNodes().size)

        // Navigate Inventory -> Home -> Comparison (below Roadmap Level; Smart Search & header card are removed cleanly)
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_comparison_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("selector_person_a").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("smart_search_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Smart Analytical Comparison", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("مقارنة تحليلية ذكية", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Head-to-head metrics analysis", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("inventory_screen").fetchSemanticsNodes().size)

        // Navigate Comparison -> Home -> Records (Dashboard button returns)
        composeRule.onNodeWithTag("compare_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_dashboard_btn").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("smart_search_banner").fetchSemanticsNodes().size)
    }

    @Test
    fun roadmapTabsRenamedAndEliteMissionsShowsSoonPage() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("nav_tab_roadmap").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("roadmap_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("roadmap_tab_stations").assertIsDisplayed()
        composeRule.onNodeWithTag("roadmap_tab_elite_missions").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("roadmap_tab_tasks").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("roadmap_header_progress_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("obsidian_roadmap_hub_switcher").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("roadmap_tab_stations").assertTextEquals("المسار")
        composeRule.onNodeWithTag("roadmap_tab_elite_missions").assertTextEquals("مهام النخبة")

        // Verify English resource strings match requested labels
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Roadmap", ctx.getString(R.string.roadmap_tab_stations))
        assertEquals("Tasks", ctx.getString(R.string.nav_tasks))
        assertEquals("Roadmap", ctx.getString(R.string.roadmap_title))
        assertEquals("Elite Missions", ctx.getString(R.string.roadmap_tab_elite_missions))
        assertEquals("Soon", ctx.getString(R.string.elite_missions_soon))

        // Tap Elite Missions tab -> opens Elite Missions page showing قريباً / Soon
        composeRule.onNodeWithTag("roadmap_tab_elite_missions").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("elite_missions_page").assertIsDisplayed()
        composeRule.onNodeWithTag("elite_missions_soon_badge").assertIsDisplayed()
        composeRule.onNodeWithText("قريباً").assertIsDisplayed()
    }

    @Test
    fun dataEntryDialogHistoricalStrikesScrollsAndAcceptsEntryCleanly() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_record_fab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("data_entry_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("historical_strikes_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_historical_year").performScrollTo().performTextReplacement("2024")
        composeRule.onNodeWithTag("input_historical_count").performScrollTo().performTextReplacement("12")
        composeRule.onNodeWithTag("add_historical_entry_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("سنة 2024", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("12 ضربة", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun deviationsScreen_hidesHeaderTitleAndBackArrow_andPlacesTrackBadgeBelowDna() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("dna_header_icon").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("deviations_screen").assertIsDisplayed()

        // In-screen back arrow & subtitle must be removed
        assertEquals(0, composeRule.onAllNodesWithTag("deviations_back_btn").fetchSemanticsNodes().size)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val subtitleText = ctx.getString(R.string.deviations_subtitle)
        assertEquals(0, composeRule.onAllNodesWithText(subtitleText, substring = false).fetchSemanticsNodes().size)

        // Track identification badge container must be removed; warning bar & info button sit below DNA canvas
        val dnaBounds = composeRule.onNodeWithTag("deviations_dna_canvas").assertIsDisplayed().getBoundsInRoot()
        assertEquals(0, composeRule.onAllNodesWithTag("deviations_track_badge").fetchSemanticsNodes().size)

        // Sanctified / Warning status bar and Info button sit strictly below the 3D DNA canvas
        val warningBounds = composeRule.onNodeWithTag("deviations_warning_bar").assertIsDisplayed().getBoundsInRoot()
        val infoBounds = composeRule.onNodeWithTag("deviations_info_btn").assertIsDisplayed().getBoundsInRoot()
        assertTrue(
            "Expected warning bar (${warningBounds.top}) to sit below DNA canvas (${dnaBounds.bottom})",
            warningBounds.top >= dnaBounds.bottom
        )
        assertTrue(
            "Expected info button (${infoBounds.top}) to sit below DNA canvas (${dnaBounds.bottom})",
            infoBounds.top >= dnaBounds.bottom
        )
    }

    @Test
    fun eternalGoalsHeader_hidesOnUpwardSwipe_andReappearsOnDownwardPullAtFirstTask() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("nav_tab_tasks").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tasks_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("period_chip_eternal").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("eternal_goals_header").assertIsDisplayed()

        // Swipe up to browse Eternal tasks -> Eternal Goals header collapses smoothly
        composeRule.onNodeWithTag("tasks_lazy_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("eternal_goals_header").fetchSemanticsNodes().size)

        // Return to the top (first task) and swipe down -> Eternal Goals header reappears smoothly
        composeRule.onNodeWithTag("tasks_lazy_list").performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasks_lazy_list").performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eternal_goals_header").assertIsDisplayed()
    }

    @Test
    fun screenshotBlockingToggle_inSettings_updatesFlagSecureAndPersists() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        SecurityPreferences(ctx).isScreenshotBlockingEnabled = true

        enterMainAppFromHeatmap()
        assertTrue(
            "Expected FLAG_SECURE enabled by default",
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        )

        // Open Settings side drawer: accordions are replaced with tap-to-enter setting items
        composeRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("settings_accordion_map").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("settings_accordion_security").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("settings_accordion_preferences").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("settings_accordion_system").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("settings_nav_security").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screenshot_blocking_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertFalse(SecurityPreferences(ctx).isScreenshotBlockingEnabled)
        assertEquals(
            0,
            composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
        )

        // Re-enable Non-Screenshot toggle -> FLAG_SECURE restored
        composeRule.onNodeWithTag("screenshot_blocking_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(SecurityPreferences(ctx).isScreenshotBlockingEnabled)
        assertTrue(
            "Expected FLAG_SECURE re-enabled when switch is turned back on",
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        )

        // Back button returns from Security sub-page to main Settings menu
        composeRule.onNodeWithTag("settings_subpage_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_nav_security").assertIsDisplayed()
    }

    @Test
    fun bottomNavBar_showsIconsOnlyAndKeepsFixedTabBoundsAcrossSwitches() {
        enterMainAppFromHeatmap()
        val navTags = listOf(
            "nav_tab_home",
            "nav_tab_inventory",
            "nav_tab_tasks",
            "nav_tab_roadmap"
        )
        val initialBounds = navTags.associateWith { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot()
        }

        // Old Records, Strike, and Comparison tabs are moved out of BottomBar into Home
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tab_dashboard").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tab_strike").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("nav_tab_compare").fetchSemanticsNodes().size)

        // Bottom bar tab label for Strike Recording ("تسجيل ضربة") is not rendered anywhere in the bar
        assertEquals(0, composeRule.onAllNodesWithText("تسجيل ضربة", substring = false).fetchSemanticsNodes().size)

        // Switch across all 4 tabs and confirm every bottom bar tab stays in its exact fixed X slot
        listOf("nav_tab_inventory", "nav_tab_tasks", "nav_tab_roadmap", "nav_tab_home").forEach { targetTab ->
            composeRule.onNodeWithTag(targetTab).performClick()
            composeRule.waitForIdle()
            navTags.forEach { tag ->
                val updated = composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot()
                val base = initialBounds.getValue(tag)
                assertEquals("Left X shifted for $tag after clicking $targetTab", base.left.value, updated.left.value, 0.5f)
                assertEquals("Right X shifted for $tag after clicking $targetTab", base.right.value, updated.right.value, 0.5f)
            }
        }
    }

    @Test
    fun homeScreen_displaysRoadmapLevelHeatmapRecordsAndAddStrike_andNavigatesToEachCorrectly() {
        enterMainAppFromHeatmap()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Standalone ROADMAP LEVEL card must be removed
        assertEquals(0, composeRule.onAllNodesWithTag("home_roadmap_level_card").fetchSemanticsNodes().size)

        val topBarBounds = composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed().getBoundsInRoot()
        val profileHeaderBounds = composeRule.onNodeWithTag("home_profile_header").assertIsDisplayed().getBoundsInRoot()
        val levelBarBounds = composeRule.onNodeWithTag("home_level_progress_bar").assertIsDisplayed().getBoundsInRoot()
        val flameBounds = composeRule.onNodeWithTag("header_flame_btn").assertIsDisplayed().getBoundsInRoot()
        val dnaBounds = composeRule.onNodeWithTag("dna_header_icon").assertIsDisplayed().getBoundsInRoot()
        val comparisonBounds = composeRule.onNodeWithTag("home_comparison_btn").assertIsDisplayed().getBoundsInRoot()

        // Top section vertical order: TopBar -> Profile Header & Level Bar -> (Flame & DNA side-by-side) -> Comparison
        assertTrue(profileHeaderBounds.top >= topBarBounds.bottom)
        assertTrue(flameBounds.top >= levelBarBounds.bottom)
        assertTrue(dnaBounds.top >= levelBarBounds.bottom)
        assertTrue(
            "Flame and DNA must sit side-by-side horizontally",
            flameBounds.right <= dnaBounds.left || dnaBounds.right <= flameBounds.left
        )
        assertTrue(comparisonBounds.top >= flameBounds.bottom)
        assertTrue(comparisonBounds.top >= dnaBounds.bottom)

        // Scroll to bottom card first so Add Strike & Knowledge Graph are measured in the same viewport
        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_knowledge_graph_btn"))
        composeRule.onNodeWithTag("home_lazy_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val addStrikeBounds = composeRule.onNodeWithTag("home_add_strike_btn").assertIsDisplayed().getBoundsInRoot()
        val kgBounds = composeRule.onNodeWithTag("home_knowledge_graph_btn").assertIsDisplayed().getBoundsInRoot()
        val bottomBarBounds = composeRule.onNodeWithTag("bottom_bar_outer_container").assertIsDisplayed().getBoundsInRoot()
        assertTrue(kgBounds.top >= addStrikeBounds.bottom)
        assertTrue(
            "Bottom Knowledge Graph card (${kgBounds.bottom}) must stay cleanly above BottomBar (${bottomBarBounds.top})",
            kgBounds.bottom <= bottomBarBounds.top
        )

        val comparisonLowerBounds = composeRule.onNodeWithTag("home_comparison_btn").performScrollTo().getBoundsInRoot()
        val heatmapBounds = composeRule.onNodeWithTag("home_heatmap_card").performScrollTo().getBoundsInRoot()
        val recordsBounds = composeRule.onNodeWithTag("home_records_btn").performScrollTo().getBoundsInRoot()
        assertTrue(heatmapBounds.top >= comparisonLowerBounds.bottom)
        assertTrue(recordsBounds.top >= comparisonLowerBounds.bottom)
        assertTrue(
            "Heatmap and Records must sit side-by-side horizontally",
            heatmapBounds.right <= recordsBounds.left || recordsBounds.right <= heatmapBounds.left
        )

        // 0. Tap Comparison button -> opens ComparisonScreen, then Back returns to Home
        composeRule.onNodeWithTag("home_comparison_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("selector_person_a").assertIsDisplayed()
        composeRule.onNodeWithTag("selector_person_b").assertIsDisplayed()
        composeRule.onNodeWithTag("compare_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 1. Tap Heatmap tile -> opens First-Strike Heatmap, then swipe up back to Home
        composeRule.onNodeWithTag("home_heatmap_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_heatmap_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 2. Tap Records button -> opens old Records (DashboardScreen), then Back returns to Home
        composeRule.onNodeWithTag("home_records_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("add_record_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("records_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 3. Tap Add Strike button -> opens moved StrikeScreen, then Back returns to Home
        composeRule.onNodeWithTag("home_add_strike_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("strike_button").assertIsDisplayed()
        composeRule.onNodeWithTag("strike_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 4. Tap Header Level Progress Bar -> opens RoadmapScreen
        composeRule.onNodeWithTag("home_level_progress_bar").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roadmap_screen").assertIsDisplayed()
    }
}
