package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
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
class RecordsScreenRedesignTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) = resetAllState()
        override fun finished(description: Description) = resetAllState()

        private fun resetAllState() {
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
        }
    }).around(composeRule)

    private fun openRecordsScreen() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_records_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun recordsRedesign_consolidatesFiltersIntoUnifiedSheetAndKeepsToolbarAndBottomClearanceClean() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        val unpinnedMId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "Zohir CHOUFI",
                    type = "M",
                    dType = "Straight",
                    length = 21.0,
                    width = 10.5,
                    size = 220.5,
                    sScore = 91.0,
                    fScore = 88.0,
                    cScore = 89.0,
                    boost = 240.0,
                    strikeCount = 6
                )
            )
        }
        val pinnedGId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "Fateh BAOUTA",
                    type = "G",
                    dType = "Curved Up",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 84.0,
                    fScore = 80.0,
                    cScore = 82.0,
                    boost = 180.0,
                    strikeCount = 2,
                    firstStrikeLat = 36.75,
                    firstStrikeLng = 3.05
                )
            )
        }

        openRecordsScreen()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$unpinnedMId").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("record_card_$pinnedGId").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Subheader & TopBar & BottomBar intact, two separate filter chip rows completely removed from main body
        val topBarBounds = composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed().getBoundsInRoot()
        val backBounds = composeRule.onNodeWithTag("records_back_to_home_btn").assertIsDisplayed().getBoundsInRoot()
        composeRule.onNodeWithTag("records_dashboard_btn").assertIsDisplayed()
        assertTrue("Subheader must sit cleanly below TopBar", backBounds.top >= topBarBounds.bottom)

        listOf("ALL", "M", "G", "TS", "FG").forEach { cat ->
            assertEquals(
                "Legacy filter chip $cat must not be rendered inline on main body",
                0,
                composeRule.onAllNodesWithTag("filter_chip_$cat").fetchSemanticsNodes().size
            )
        }
        listOf("ALL", "ACTIVE", "DORMANT", "UNPINNED").forEach { status ->
            assertEquals(
                "Legacy status chip $status must not be rendered inline on main body",
                0,
                composeRule.onAllNodesWithTag("status_filter_$status").fetchSemanticsNodes().size
            )
        }

        // 2. Single unified toolbar row: Search -> Sort + Filters + List|Grid without crowding or overlap
        val searchBounds = composeRule.onNodeWithTag("search_input").assertIsDisplayed().getBoundsInRoot()
        val sortBounds = composeRule.onNodeWithTag("records_sort_pill").assertIsDisplayed().getBoundsInRoot()
        val filtersBounds = composeRule.onNodeWithTag("records_filters_btn").assertIsDisplayed().getBoundsInRoot()
        val listBounds = composeRule.onNodeWithTag("records_view_list_btn").assertIsDisplayed().getBoundsInRoot()
        val gridBounds = composeRule.onNodeWithTag("records_view_grid_btn").assertIsDisplayed().getBoundsInRoot()

        assertTrue(sortBounds.top >= searchBounds.bottom)
        assertTrue(filtersBounds.top >= searchBounds.bottom)
        assertTrue((sortBounds.bottom - sortBounds.top).value >= 47.5f)
        assertTrue((filtersBounds.bottom - filtersBounds.top).value >= 47.5f)
        val isLtrRow = sortBounds.right <= filtersBounds.left + 1.dp &&
            filtersBounds.right <= listBounds.left + 1.dp &&
            listBounds.right <= gridBounds.left + 1.dp
        val isRtlRow = gridBounds.right <= listBounds.left + 1.dp &&
            listBounds.right <= filtersBounds.left + 1.dp &&
            filtersBounds.right <= sortBounds.left + 1.dp
        assertTrue(
            "Sort ($sortBounds), Filters ($filtersBounds), and List|Grid ($listBounds / $gridBounds) must sit cleanly on one row without overlapping",
            isLtrRow || isRtlRow
        )

        // 3. FAB and scrolled bottom record clear the floating BottomBar
        val fabBounds = composeRule.onNodeWithTag("add_record_fab").assertIsDisplayed().getBoundsInRoot()
        val bottomBarBounds = composeRule.onNodeWithTag("bottom_bar_outer_container").assertIsDisplayed().getBoundsInRoot()
        assertTrue("FAB must clear BottomBar", fabBounds.bottom <= bottomBarBounds.top)

        composeRule.onNodeWithTag("records_lazy_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val secondCardBounds = composeRule.onNodeWithTag("record_card_$pinnedGId").assertIsDisplayed().getBoundsInRoot()
        assertTrue("Bottom record card must stay above BottomBar", secondCardBounds.bottom <= bottomBarBounds.top)

        // 4. Open Unified Filters ModalBottomSheet, apply Category=M & Status=UNPINNED (No Map), verify count badge & list filtering
        composeRule.onNodeWithTag("records_lazy_list").performScrollToNode(hasTestTag("records_filters_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_filters_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("records_filters_sheet").assertIsDisplayed()
        listOf("ALL", "M", "G", "TS", "FG").forEach { cat ->
            composeRule.onNodeWithTag("filter_chip_$cat").assertIsDisplayed()
        }
        listOf("ALL", "ACTIVE", "DORMANT", "UNPINNED").forEach { status ->
            composeRule.onNodeWithTag("status_filter_$status").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("filter_chip_M").performClick()
        composeRule.onNodeWithTag("status_filter_UNPINNED").performClick()
        composeRule.onNodeWithTag("records_filters_apply_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("records_filters_btn").assertTextContains("• 2", substring = true)
        composeRule.onNodeWithTag("record_card_$unpinnedMId").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("record_card_$pinnedGId").fetchSemanticsNodes().size)

        // 5. Reopen sheet and tap Reset -> restores both records and clears active badge count
        composeRule.onNodeWithTag("records_filters_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_filters_reset_btn").performClick()
        composeRule.onNodeWithTag("records_filters_apply_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("record_card_$unpinnedMId").assertIsDisplayed()
        composeRule.onNodeWithTag("record_card_$pinnedGId").assertIsDisplayed()
    }

    @Test
    fun recordsSort_supportsStatusSortingAndPersistsSelectionAcrossRestart() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        val now = System.currentTimeMillis()
        val yearMs = (365.25 * 24 * 60 * 60 * 1000).toLong()

        val dateFormatter = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val retiredDate = dateFormatter.format(java.util.Date(now - 4L * yearMs))
        val standByDate = dateFormatter.format(java.util.Date(now - (2.5 * yearMs).toLong()))
        val activeDate = dateFormatter.format(java.util.Date(now - (10L * 24 * 60 * 60 * 1000)))

        val retiredTopScoreId = runBlocking(Dispatchers.IO) {
            val id = repo.save(
                Individual(
                    fullName = "Alpha Retired",
                    type = "M",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 90.0,
                    fScore = 90.0,
                    cScore = 90.0,
                    boost = 500.0,
                    strikeCount = 10, // Score = 5000 (highest score, but RETIRED)
                    updatedAt = now - 4 * yearMs
                )
            )
            db.strikeEventDao().insertEvent(
                com.example.data.model.StrikeEvent(
                    individualId = id,
                    individualName = "Alpha Retired",
                    date = retiredDate,
                    count = 10,
                    performanceValue = 500.0
                )
            )
            id
        }
        val standById = runBlocking(Dispatchers.IO) {
            val id = repo.save(
                Individual(
                    fullName = "Beta StandBy",
                    type = "G",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 70.0,
                    fScore = 70.0,
                    cScore = 70.0,
                    boost = 200.0,
                    strikeCount = 5, // Score = 1000 (STAND_BY)
                    updatedAt = now - (2.5 * yearMs).toLong()
                )
            )
            db.strikeEventDao().insertEvent(
                com.example.data.model.StrikeEvent(
                    individualId = id,
                    individualName = "Beta StandBy",
                    date = standByDate,
                    count = 5,
                    performanceValue = 200.0
                )
            )
            id
        }
        val activeLowScoreId = runBlocking(Dispatchers.IO) {
            val id = repo.save(
                Individual(
                    fullName = "Gamma Active",
                    type = "TS",
                    length = 18.0,
                    width = 9.0,
                    size = 162.0,
                    sScore = 50.0,
                    fScore = 50.0,
                    cScore = 50.0,
                    boost = 50.0,
                    strikeCount = 1, // Score = 50 (lowest score, but ACTIVE)
                    updatedAt = now - (10L * 24 * 60 * 60 * 1000)
                )
            )
            db.strikeEventDao().insertEvent(
                com.example.data.model.StrikeEvent(
                    individualId = id,
                    individualName = "Gamma Active",
                    date = activeDate,
                    count = 1,
                    performanceValue = 50.0
                )
            )
            id
        }

        openRecordsScreen()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$retiredTopScoreId").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("record_card_$standById").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("record_card_$activeLowScoreId").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Sort dropdown and choose Status sort
        composeRule.onNodeWithTag("records_sort_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_option_STATUS_ASC").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val activeBounds = composeRule.onNodeWithTag("record_card_$activeLowScoreId").assertIsDisplayed().getBoundsInRoot()
        val standByBounds = composeRule.onNodeWithTag("record_card_$standById").assertIsDisplayed().getBoundsInRoot()
        val retiredBounds = composeRule.onNodeWithTag("record_card_$retiredTopScoreId").assertIsDisplayed().getBoundsInRoot()

        assertTrue(
            "Status sort must order Active ($activeBounds) before Stand By ($standByBounds) and Retired ($retiredBounds)",
            activeBounds.top < standByBounds.top && standByBounds.top < retiredBounds.top
        )

        // Verify preference is persisted and restored on a fresh IndividualViewModel instance
        val prefs = com.example.data.local.SecurityPreferences(ctx)
        assertEquals("STATUS_ASC", prefs.recordsSortOrderName)

        val freshViewModel = com.example.ui.viewmodel.IndividualViewModel(
            ctx.applicationContext as android.app.Application,
            repo,
            null
        )
        assertEquals(com.example.ui.viewmodel.SortOrder.STATUS_ASC, freshViewModel.sortOrder.value)

        // Navigate back to Home and return to Records -> Status sort remains active
        composeRule.onNodeWithTag("records_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        openRecordsScreen()
        composeRule.onNodeWithTag("records_sort_pill").assertTextContains("الحالة", substring = true)
    }
}
