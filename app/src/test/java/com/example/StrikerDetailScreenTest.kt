package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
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
class StrikerDetailScreenTest {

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

    @Test
    fun clickingStrikerCard_opensDedicatedDetailPage_displaysAllDataAndNavigatesBackCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            val id = repo.save(
                Individual(
                    fullName = "أيوب الزياتي",
                    phoneNumber = "0555987654",
                    type = "TS",
                    length = 24.0,
                    width = 11.5,
                    size = 276.0,
                    sScore = 85.0,
                    fScore = 88.0,
                    cScore = 90.0,
                    boost = 265.76,
                    strikeCount = 1,
                    firstStrikeLat = 36.7538,
                    firstStrikeLng = 3.0588,
                    firstStrikePlaceName = "Algiers Center"
                )
            )
            repo.recordHistoricalStrikes(id, listOf(2024 to 4), lang = "ar")
            id
        }
        runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "أيوب الزياتي",
                    year = 2026,
                    date = "2026-10-15",
                    time = "18:45",
                    count = 1,
                    strikeType = "Routine",
                    performanceValue = 265.76,
                    notes = "Tactical field note",
                    lat = 36.7610,
                    lng = 3.0510,
                    placeName = "El Biar Park",
                    isFirstStrike = false,
                    timestamp = 1_792_090_000_000L
                )
            )
        }

        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }

        // Click directly on the striker card to enter dedicated detail page
        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("striker_detail_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("search_input").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("bottom_bar_outer_container").fetchSemanticsNodes().size)

        // Hero telemetry: Records back button & Tactical rating/Updated removed; status pill sits beside owner name
        composeRule.onNodeWithTag("striker_detail_hero_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("striker_detail_back_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Records", substring = false).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Tactical rating", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Updated ", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("striker_detail_score_summary").assertIsDisplayed()
        val heroNameBounds = composeRule.onNodeWithText("أيوب الزياتي", substring = false).assertIsDisplayed().getBoundsInRoot()
        val heroStatusBounds = composeRule.onNodeWithTag("striker_detail_hero_status_pill").assertIsDisplayed().getBoundsInRoot()
        assertTrue(
            "Status pill ($heroStatusBounds) must sit on the same band beside owner name ($heroNameBounds)",
            kotlin.math.abs(heroStatusBounds.top.value - heroNameBounds.top.value) <= 24f
        )
        composeRule.onNodeWithText("0555987654", substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("detail_section_tab_all").fetchSemanticsNodes().size)

        val specsTabBounds = composeRule.onNodeWithTag("detail_section_tab_specs").assertIsDisplayed().getBoundsInRoot()
        val strikesTabBounds = composeRule.onNodeWithTag("detail_section_tab_strikes").assertIsDisplayed().getBoundsInRoot()
        val locationsTabBounds = composeRule.onNodeWithTag("detail_section_tab_locations").assertIsDisplayed().getBoundsInRoot()
        assertTrue(
            "Locations tab must sit on the same horizontal row as Specs & Strikes",
            kotlin.math.abs(specsTabBounds.top.value - locationsTabBounds.top.value) <= 6f &&
                kotlin.math.abs(strikesTabBounds.top.value - locationsTabBounds.top.value) <= 6f
        )

        // Default opens Specs & Ratings
        composeRule.onNodeWithTag("person_specs_panel_$personId").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btn_open_strikes_log_$personId").fetchSemanticsNodes().size)

        // Strikes tab shows executive historical yearly ledger & confirmation before +/- adjust
        composeRule.onNodeWithTag("detail_section_tab_strikes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("person_yearly_strikes_panel_$personId").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hist_year_ledger_row_${personId}_2024").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("inline_inc_hist_year_${personId}_2024").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hist_adjust_confirm_dialog").assertIsDisplayed()
        // Must NOT mutate DB before confirmation
        assertEquals(4, runBlocking(Dispatchers.IO) { repo.getHistoricalStrikesByYear(personId).toMap()[2024] })
        composeRule.onNodeWithTag("btn_confirm_hist_adjust").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val hist = runBlocking(Dispatchers.IO) { repo.getHistoricalStrikesByYear(personId).toMap() }
            hist[2024] == 5
        }
        // Pressing - opens confirmation dialog and Cancel keeps count untouched
        composeRule.onNodeWithTag("inline_dec_hist_year_${personId}_2024").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hist_adjust_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_cancel_hist_adjust").performClick()
        composeRule.waitForIdle()
        assertEquals(5, runBlocking(Dispatchers.IO) { repo.getHistoricalStrikesByYear(personId).toMap()[2024] })

        // Strikes Log & Events appears as a button and does NOT contain Add Strikes
        assertEquals(0, composeRule.onAllNodesWithTag("btn_add_multi_strike_$personId").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("person_specs_panel_$personId").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("btn_open_strikes_log_$personId").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("strikes_log_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Dedicated Strikes Log & Events page displays logs, has NO Add Strikes button, and opens location editor
        composeRule.onNodeWithTag("strikes_log_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btn_add_multi_strike_$personId").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Add Strikes", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("إضافة سترايكات", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Tactical field note", substring = true).assertIsDisplayed()

        // Verify Strikes Log location editor opens on exact coordinates with expanded map frame
        val mappedEvent = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().getEventsForIndividualList(personId).first { it.placeName == "El Biar Park" }
        }
        composeRule.onNodeWithTag("btn_edit_person_strike_loc_${mappedEvent.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_picker_dialog").assertIsDisplayed()
        val pickerMapBounds = composeRule.onNodeWithTag("picker_map_frame").assertIsDisplayed().getBoundsInRoot()
        assertTrue(
            "Strike location editor map frame (${pickerMapBounds.bottom - pickerMapBounds.top}) should be expanded (>= 250.dp)",
            (pickerMapBounds.bottom - pickerMapBounds.top).value >= 250f
        )
        composeRule.onNode(
            hasTestTag("picker_resolved_place_name") and hasText("El Biar Park", substring = true),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithText("36.7610, 3.0510", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("picker_close_btn").performClick()
        composeRule.waitForIdle()

        // Back from Strikes Log returns cleanly to StrikerDetailScreen on Strikes tab
        composeRule.onNodeWithTag("strikes_log_back_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_yearly_strikes_panel_$personId").performScrollTo().assertIsDisplayed()

        // Locations tab shows touch-locked map with ONLY Prev/Next switcher buttons below (Registered Strike Points list removed)
        composeRule.onNodeWithTag("detail_section_tab_locations").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("person_first_strike_location_panel_$personId").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("badge_geospatial_view_only_$personId").assertIsDisplayed()
        val fixedMapBounds = composeRule.onNodeWithTag("geospatial_readonly_map_$personId").performScrollTo().assertIsDisplayed().getBoundsInRoot()
        assertEquals(0, composeRule.onAllNodesWithTag("geospatial_locations_scroll_list").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("readonly_location_item_${mappedEvent.id}").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("btn_edit_person_location_$personId").fetchSemanticsNodes().size)

        // Prev/Next switcher buttons must sit below the map and satisfy >= 48.dp touch targets
        val prevBtnBounds = composeRule.onNodeWithTag("geospatial_prev_point_btn").assertIsDisplayed().getBoundsInRoot()
        val nextBtnBounds = composeRule.onNodeWithTag("geospatial_next_point_btn").assertIsDisplayed().getBoundsInRoot()
        assertTrue(
            "Prev/Next switcher buttons must sit below the map",
            prevBtnBounds.top >= fixedMapBounds.bottom && nextBtnBounds.top >= fixedMapBounds.bottom
        )
        assertTrue(
            "Prev/Next switcher buttons must be >= 48.dp",
            (prevBtnBounds.right - prevBtnBounds.left).value >= 47.5f &&
                (prevBtnBounds.bottom - prevBtnBounds.top).value >= 47.5f &&
                (nextBtnBounds.right - nextBtnBounds.left).value >= 47.5f &&
                (nextBtnBounds.bottom - nextBtnBounds.top).value >= 47.5f
        )

        // Initial focused point is the mapped strike event ("El Biar Park") with luxury flash beacon attached
        composeRule.onNode(
            hasTestTag("person_first_strike_location_panel_$personId") and
                hasAnyDescendant(hasText("El Biar Park", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("readonly_map_focus_flash_ev_${mappedEvent.id}", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("readonly_map_focus_flash_ind_$personId", useUnmergedTree = true).fetchSemanticsNodes().size)

        // Tapping another dot directly on the map must NOT change the focused location (buttons below are the only way)
        composeRule.onNodeWithTag("readonly_map_dot_ind_$personId", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("readonly_map_focus_flash_ev_${mappedEvent.id}", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("readonly_map_focus_flash_ind_$personId", useUnmergedTree = true).fetchSemanticsNodes().size)

        // Clicking Next switches to "Algiers Center" and triggers the luxury flash beacon on the newly selected point
        composeRule.onNodeWithTag("geospatial_next_point_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasTestTag("person_first_strike_location_panel_$personId") and
                hasAnyDescendant(hasText("Algiers Center", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("readonly_map_focus_flash_ind_$personId", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("readonly_map_focus_flash_ev_${mappedEvent.id}", useUnmergedTree = true).fetchSemanticsNodes().size)

        // Clicking Prev cycles back to "El Biar Park" and moves the focus flash beacon back
        composeRule.onNodeWithTag("geospatial_prev_point_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasTestTag("person_first_strike_location_panel_$personId") and
                hasAnyDescendant(hasText("El Biar Park", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("readonly_map_focus_flash_ev_${mappedEvent.id}", useUnmergedTree = true).assertIsDisplayed()

        // Verify focused point starts centered inside map and vertical drag up/down zooms while keeping focused point centered
        fun readZoomFactor(): Double {
            val node = composeRule.onNodeWithTag("geospatial_zoom_badge_$personId", useUnmergedTree = true)
                .assertIsDisplayed()
                .fetchSemanticsNode()
            val allNodes = listOf(node) + node.children
            val textJoined = allNodes.flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                .joinToString(" ") { it.text }
            val match = Regex("(\\d+\\.\\d+)x").find(textJoined)
            return match?.groupValues?.get(1)?.toDouble() ?: -1.0
        }

        fun assertDotCentered(dotTag: String) {
            val mapRect = composeRule.onNodeWithTag("geospatial_readonly_map_$personId").getBoundsInRoot()
            val dotRect = composeRule.onNodeWithTag(dotTag, useUnmergedTree = true).getBoundsInRoot()
            val mapCx = (mapRect.left.value + mapRect.right.value) / 2f
            val mapCy = (mapRect.top.value + mapRect.bottom.value) / 2f
            val dotCx = (dotRect.left.value + dotRect.right.value) / 2f
            val dotCy = (dotRect.top.value + dotRect.bottom.value) / 2f
            assertTrue(
                "Selected dot ($dotCx, $dotCy) must stay centered in map ($mapCx, $mapCy)",
                kotlin.math.abs(dotCx - mapCx) <= 4f && kotlin.math.abs(dotCy - mapCy) <= 4f
            )
        }

        val initialZoom = readZoomFactor()
        assertEquals(14.8, initialZoom, 0.05)
        assertDotCentered("readonly_map_dot_ev_${mappedEvent.id}")

        // Swipe UP on the map -> zoom IN while keeping selected point dead-center
        composeRule.onNodeWithTag("geospatial_zoom_gesture_surface").performTouchInput {
            swipeUp(startY = centerY + height * 0.25f, endY = centerY - height * 0.25f)
        }
        composeRule.waitForIdle()
        val zoomedIn = readZoomFactor()
        assertTrue("Swiping up must zoom in ($zoomedIn > $initialZoom)", zoomedIn > initialZoom + 0.3)
        assertDotCentered("readonly_map_dot_ev_${mappedEvent.id}")

        // Swipe DOWN on the map -> zoom OUT while keeping selected point dead-center
        composeRule.onNodeWithTag("geospatial_zoom_gesture_surface").performTouchInput {
            swipeDown(startY = centerY - height * 0.25f, endY = centerY + height * 0.25f)
        }
        composeRule.waitForIdle()
        val zoomedOut = readZoomFactor()
        assertTrue("Swiping down must zoom out ($zoomedOut < $zoomedIn)", zoomedOut < zoomedIn - 0.3)
        assertDotCentered("readonly_map_dot_ev_${mappedEvent.id}")

        // Switch to Algiers Center via Next button -> new focused dot must immediately be centered too
        composeRule.onNodeWithTag("geospatial_next_point_btn").performClick()
        composeRule.waitForIdle()
        assertDotCentered("readonly_map_dot_ind_$personId")

        assertEquals(0, composeRule.onAllNodesWithTag("first_strike_picker_dialog").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("person_specs_panel_$personId").fetchSemanticsNodes().size)

        // Switching back to Specs works cleanly
        composeRule.onNodeWithTag("detail_section_tab_specs").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("person_specs_panel_$personId").performScrollTo().assertIsDisplayed()

        // System back cleanly returns to Records list
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_card_$personId").assertIsDisplayed()
    }

    @Test
    fun strikerDetailPage_canEditInfoAndDeleteIndividualStrikeEvent() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "منير القسنطيني",
                    type = "M",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 70.0,
                    fScore = 72.0,
                    cScore = 74.0,
                    boost = 218.0,
                    strikeCount = 2
                )
            )
        }
        val eventId = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "منير القسنطيني",
                    year = 2026,
                    date = "2026-11-20",
                    time = "21:00",
                    count = 2,
                    strikeType = "Manual",
                    performanceValue = 218.0,
                    timestamp = 1_795_200_000_000L
                )
            )
        }

        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Edit specs/info via section Edit button
        composeRule.onNodeWithTag("striker_detail_edit_specs_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("data_entry_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("input_fullname").performScrollTo().performTextReplacement("منير المحدث")
        composeRule.onNodeWithTag("save_record_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("data_entry_overlay").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithText("منير المحدث").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to Strikes tab, open dedicated Strikes Log page, and delete strike event
        composeRule.onNodeWithTag("detail_section_tab_strikes").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_strikes_log_$personId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("strikes_log_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_delete_strike_event_$eventId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val updated = runBlocking(Dispatchers.IO) { db.individualDao().getIndividualById(personId) }
            updated?.strikeCount == 0
        }
        val remainingEvents = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsForIndividualList(personId) }
        assertTrue("Deleted strike event must be removed", remainingEvents.none { it.id == eventId })
    }

    @Test
    fun recordsDirectory_sortAndListGridToggleWorkAndDetailHeroButtonsMeetTouchTargets() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val firstId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "Zack Alpha",
                    type = "M",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 60.0,
                    fScore = 60.0,
                    cScore = 60.0,
                    boost = 150.0,
                    strikeCount = 1
                )
            )
        }
        val secondId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "Amine Bravo",
                    type = "G",
                    length = 22.0,
                    width = 11.0,
                    size = 242.0,
                    sScore = 90.0,
                    fScore = 90.0,
                    cScore = 90.0,
                    boost = 300.0,
                    strikeCount = 3
                )
            )
        }

        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$firstId").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("record_card_$secondId").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify sort pill and list/grid view toggle meet >= 48.dp touch target and function cleanly
        val sortBounds = composeRule.onNodeWithTag("records_sort_pill").assertIsDisplayed().getBoundsInRoot()
        val listBounds = composeRule.onNodeWithTag("records_view_list_btn").assertIsDisplayed().getBoundsInRoot()
        val gridBounds = composeRule.onNodeWithTag("records_view_grid_btn").assertIsDisplayed().getBoundsInRoot()
        assertTrue((sortBounds.bottom - sortBounds.top).value >= 47.5f)
        assertTrue((listBounds.right - listBounds.left).value >= 47.5f && (listBounds.bottom - listBounds.top).value >= 47.5f)
        assertTrue((gridBounds.right - gridBounds.left).value >= 47.5f && (gridBounds.bottom - gridBounds.top).value >= 47.5f)

        composeRule.onNodeWithTag("records_sort_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_option_SCORE_DESC").performClick()
        composeRule.waitForIdle()

        // Toggle Grid -> List and ensure record cards and overflow action remain displayed
        composeRule.onNodeWithTag("records_view_grid_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("record_card_$firstId").assertIsDisplayed()
        composeRule.onNodeWithTag("record_card_$secondId").assertIsDisplayed()
        composeRule.onNodeWithTag("records_view_list_btn").performClick()
        composeRule.waitForIdle()

        // Open Striker Detail via trailing ... button and verify editorial CTA & icon buttons >= 48.dp
        composeRule.onNodeWithTag("record_expand_btn_$secondId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        val strikeBtn = composeRule.onNodeWithTag("striker_detail_strike_btn").assertIsDisplayed().getBoundsInRoot()
        val editBtn = composeRule.onNodeWithTag("record_edit_btn_$secondId").assertIsDisplayed().getBoundsInRoot()
        val compareBtn = composeRule.onNodeWithTag("striker_detail_compare_btn").assertIsDisplayed().getBoundsInRoot()
        val deleteBtn = composeRule.onNodeWithTag("striker_detail_delete_btn").assertIsDisplayed().getBoundsInRoot()
        assertTrue((strikeBtn.bottom - strikeBtn.top).value >= 47.5f)
        assertTrue((editBtn.right - editBtn.left).value >= 47.5f && (editBtn.bottom - editBtn.top).value >= 47.5f)
        assertTrue((compareBtn.right - compareBtn.left).value >= 47.5f && (compareBtn.bottom - compareBtn.top).value >= 47.5f)
        assertTrue((deleteBtn.right - deleteBtn.left).value >= 47.5f && (deleteBtn.bottom - deleteBtn.top).value >= 47.5f)
        val ltrOrder = editBtn.left >= strikeBtn.right && compareBtn.left >= editBtn.right && deleteBtn.left >= compareBtn.right
        val rtlOrder = strikeBtn.left >= editBtn.right && editBtn.left >= compareBtn.right && compareBtn.left >= deleteBtn.right
        assertTrue(
            "Hero buttons must follow Strike -> Edit -> Compare -> Delete order (LTR=$ltrOrder, RTL=$rtlOrder)",
            ltrOrder || rtlOrder
        )
    }

    @Test
    fun locationsTab_editLocationsButtonOpensDedicatedPageToAddAndEditStrikeLocations() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "كريم الموقع",
                    type = "G",
                    length = 21.0,
                    width = 10.5,
                    size = 220.5,
                    sScore = 80.0,
                    fScore = 82.0,
                    cScore = 84.0,
                    boost = 240.0,
                    strikeCount = 2,
                    firstStrikeLat = 36.7538,
                    firstStrikeLng = 3.0588,
                    firstStrikePlaceName = "Algiers Center"
                )
            )
        }

        val pinnedEvent = StrikeEvent(
            individualId = personId,
            individualName = "كريم الموقع",
            year = 2026,
            date = "2026-10-12",
            time = "14:20",
            count = 1,
            strikeType = "Manual",
            performanceValue = 240.0,
            timestamp = 1_791_800_000_000L,
            lat = 36.7712,
            lng = 3.0355,
            placeName = "Hydra Ridge"
        )
        val unpinnedEvent = StrikeEvent(
            individualId = personId,
            individualName = "كريم الموقع",
            year = 2026,
            date = "2026-11-01",
            time = "18:45",
            count = 1,
            strikeType = "Manual",
            performanceValue = 240.0,
            timestamp = 1_793_550_000_000L,
            lat = null,
            lng = null,
            placeName = ""
        )
        val (pinnedEventId, unpinnedEventId) = runBlocking(Dispatchers.IO) {
            val pId = db.strikeEventDao().insertEvent(pinnedEvent)
            val uId = db.strikeEventDao().insertEvent(unpinnedEvent)
            pId to uId
        }

        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Locations tab and confirm "Edit locations" button sits directly below the map
        composeRule.onNodeWithTag("detail_section_tab_locations").performScrollTo().performClick()
        composeRule.waitForIdle()

        val mapBounds = composeRule.onNodeWithTag("geospatial_readonly_map_$personId")
            .performScrollTo()
            .assertIsDisplayed()
            .getBoundsInRoot()
        val editLocationsBtn = composeRule.onNodeWithTag("btn_edit_locations_page_$personId")
            .performScrollTo()
            .assertIsDisplayed()
        val editLocationsBounds = editLocationsBtn.getBoundsInRoot()
        assertTrue(
            "Edit locations button must sit below the read-only map",
            editLocationsBounds.top.value >= mapBounds.bottom.value - 2f
        )
        assertTrue(
            "Edit locations button must satisfy 48.dp touch height",
            (editLocationsBounds.bottom - editLocationsBounds.top).value >= 47.5f
        )
        composeRule.onNodeWithText("Edit locations").assertIsDisplayed()

        // Navigate to dedicated Edit locations screen
        editLocationsBtn.performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("edit_locations_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Both strikes for this individual are visible
        composeRule.onNodeWithTag("edit_locations_strike_row_$unpinnedEventId").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_locations_strike_row_$pinnedEventId").assertIsDisplayed()

        // Filter to Missing -> hides pinned strike, keeps unpinned strike
        composeRule.onNodeWithTag("edit_locations_filter_missing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_locations_strike_row_$unpinnedEventId").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("edit_locations_strike_row_$pinnedEventId").fetchSemanticsNodes().size)

        // Add location to the unpinned strike via the picker dialog
        composeRule.onNodeWithTag("btn_edit_strike_location_$unpinnedEventId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("first_strike_picker_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("picker_confirm_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val refreshed = runBlocking(Dispatchers.IO) {
                db.strikeEventDao().getEventsForIndividualList(personId).firstOrNull { it.id == unpinnedEventId }
            }
            refreshed?.hasLocation == true
        }

        // After all strikes are pinned, filter auto-resets to All and both strikes appear as pinned
        composeRule.onNodeWithTag("edit_locations_strike_row_$unpinnedEventId").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_locations_strike_row_$pinnedEventId").assertIsDisplayed()

        // Back button returns cleanly to Striker Dossier on Locations tab
        composeRule.onNodeWithTag("edit_locations_back_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("person_first_strike_location_panel_$personId").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun editLocationsScreen_linksMultipleLocationsIntoOneRegion_andManagesRegions() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        var personId = 0L
        var eventAId = 0L
        var eventBId = 0L
        var eventCId = 0L

        runBlocking(Dispatchers.IO) {
            val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
            val person = Individual(
                fullName = "Region Striker",
                type = "M",
                length = 17.5,
                width = 4.6,
                size = 100.0,
                sScore = 40.0,
                fScore = 50.0,
                cScore = 60.0,
                boost = 4.0,
                strikeCount = 3,
                firstStrikeLat = 36.7538,
                firstStrikeLng = 3.0588,
                firstStrikePlaceName = "Algiers Center"
            )
            personId = repo.save(person)
            eventAId = db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "Region Striker",
                    date = "2026-12-10",
                    time = "10:00:00",
                    count = 1,
                    strikeType = "Automatic",
                    lat = 36.7538,
                    lng = 3.0588,
                    placeName = "Place A",
                    isFirstStrike = true
                )
            )
            eventBId = db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "Region Striker",
                    date = "2026-12-11",
                    time = "11:00:00",
                    count = 1,
                    strikeType = "Automatic",
                    lat = 35.6971,
                    lng = -0.6308,
                    placeName = "Place B",
                    isFirstStrike = false
                )
            )
            eventCId = db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "Region Striker",
                    date = "2026-12-12",
                    time = "12:00:00",
                    count = 1,
                    strikeType = "Automatic",
                    lat = 36.3650,
                    lng = 6.6147,
                    placeName = "Place C",
                    isFirstStrike = false
                )
            )
        }

        // Open Striker Dossier -> Locations -> Edit locations
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("detail_section_tab_locations").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_edit_locations_page_$personId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("edit_locations_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Enter multi-location Region selection mode
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("btn_link_locations_to_region"))
        composeRule.onNodeWithTag("btn_link_locations_to_region").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_locations_selection_bar").assertIsDisplayed()

        // Select Place A and Place B (leave Place C unselected)
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("edit_locations_select_row_$eventAId"))
        composeRule.onNodeWithTag("edit_locations_select_row_$eventAId").performClick()
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("edit_locations_select_row_$eventBId"))
        composeRule.onNodeWithTag("edit_locations_select_row_$eventBId").performClick()
        composeRule.waitForIdle()

        // Confirm selection to open Region Link Dialog
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("btn_confirm_selected_for_region"))
        composeRule.onNodeWithTag("btn_confirm_selected_for_region").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("region_link_dialog").fetchSemanticsNodes().isNotEmpty()
        }

        // Name the shared region & save
        composeRule.onNodeWithTag("region_name_input").performTextReplacement("Northern Sector")
        composeRule.onNodeWithTag("btn_save_region_link").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val events = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsForIndividualList(personId) }
            events.firstOrNull { it.id == eventAId }?.regionName == "Northern Sector" &&
                events.firstOrNull { it.id == eventBId }?.regionName == "Northern Sector"
        }

        // Verify Place C stayed unlinked and groupHotspots merges A + B into a single Region hotspot
        val allEvents = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsForIndividualList(personId) }
        val allInd = runBlocking(Dispatchers.IO) { listOfNotNull(db.individualDao().getIndividualById(personId)) }
        assertEquals("", allEvents.first { it.id == eventCId }.regionName)

        val hotspots = com.example.ui.map.MapStyleHelper.groupHotspots(allInd, allEvents)
        val mergedRegionHotspot = hotspots.firstOrNull { it.regionName == "Northern Sector" }
        assertTrue("Northern Sector hotspot must exist", mergedRegionHotspot != null)
        assertEquals(2, mergedRegionHotspot!!.points.size)
        assertEquals("Northern Sector", mergedRegionHotspot.placeName)

        // Filter by clicking region chip -> hides Place C, shows Place A and Place B
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("edit_locations_region_chip_Northern Sector"))
        composeRule.onNodeWithTag("edit_locations_region_chip_Northern Sector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("edit_locations_strike_row_$eventAId"))
        composeRule.onNodeWithTag("edit_locations_row_region_badge_$eventAId").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("edit_locations_strike_row_$eventCId").fetchSemanticsNodes().size)

        // Unlink single location (eventA) -> only eventB stays in Northern Sector
        composeRule.onNodeWithTag("btn_unlink_strike_region_$eventAId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) {
                db.strikeEventDao().getEventById(eventAId)?.regionName == ""
            }
        }
        assertEquals("Northern Sector", runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventById(eventBId)?.regionName })

        // Dissolve remaining region via region card unlink button
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("btn_dissolve_region_Northern Sector"))
        composeRule.onNodeWithTag("btn_dissolve_region_Northern Sector").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) {
                db.strikeEventDao().getEventById(eventBId)?.regionName == ""
            }
        }
    }

    @Test
    fun editLocations_batchLinksMultipleUnpinnedStrikesAndAssignsSameLocation() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        var personId = 0L
        val unpinnedIds = mutableListOf<Long>()

        runBlocking(Dispatchers.IO) {
            personId = db.individualDao().insert(
                Individual(
                    fullName = "Amira Batch",
                    type = "A",
                    length = 22.0,
                    width = 16.0,
                    size = 3.52,
                    sScore = 0.0,
                    fScore = 0.0,
                    cScore = 0.0,
                    boost = 2.0,
                    strikeCount = 5
                )
            )
            repeat(5) { idx ->
                val eid = db.strikeEventDao().insertEvent(
                    StrikeEvent(
                        individualId = personId,
                        individualName = "Amira Batch",
                        date = "2026-04-${10 + idx}",
                        time = "1${idx}:00",
                        year = 2026,
                        count = 1,
                        performanceValue = 2.0,
                        strikeType = "Routine",
                        timestamp = System.currentTimeMillis() - idx * 60_000L,
                        isFirstStrike = idx == 0,
                        lat = null,
                        lng = null,
                        placeName = ""
                    )
                )
                unpinnedIds.add(eid)
            }
        }

        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_card_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_card_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("striker_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("detail_section_tab_locations").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_edit_locations_page_$personId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("edit_locations_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Open batch selection mode for strikes without locations
        composeRule.onNodeWithTag("edit_locations_list").performScrollToNode(hasTestTag("btn_batch_assign_locations"))
        composeRule.onNodeWithTag("btn_batch_assign_locations").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_locations_batch_selection_bar").assertIsDisplayed()

        // One-tap select all 5 missing-location strikes
        composeRule.onNodeWithTag("btn_batch_select_missing").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_batch_open_location_picker")
            .assertIsDisplayed()
            .assertTextContains("5", substring = true)

        // Open shared location picker and confirm one location for all 5 strikes
        composeRule.onNodeWithTag("btn_batch_open_location_picker").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("picker_confirm_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("picker_confirm_btn").performClick()

        // Verify all 5 strikes in Room DB now share the exact same pinned location
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val updated = runBlocking(Dispatchers.IO) {
                db.strikeEventDao().getEventsByIds(unpinnedIds)
            }
            updated.size == 5 && updated.all { it.hasLocation }
        }
        val persisted = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsByIds(unpinnedIds) }
        val expectedLat = persisted.first().lat
        val expectedLng = persisted.first().lng
        val expectedPlace = persisted.first().placeName
        assertTrue(persisted.all { it.lat == expectedLat && it.lng == expectedLng && it.placeName == expectedPlace })

        // Verify owner Individual's first-strike location was also synced cleanly
        val updatedPerson = runBlocking(Dispatchers.IO) { db.individualDao().getIndividualById(personId) }
        assertEquals(expectedLat, updatedPerson?.firstStrikeLat)
        assertEquals(expectedLng, updatedPerson?.firstStrikeLng)
    }
}
