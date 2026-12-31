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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class StrikerEditLocationsTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = createAppStateResetRuleChain(composeRule)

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
