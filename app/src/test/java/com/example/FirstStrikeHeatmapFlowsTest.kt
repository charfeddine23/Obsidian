package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.map.MapStyleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class FirstStrikeHeatmapFlowsTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = createAppStateResetRuleChain(composeRule)

    private fun openHeatmapFromHome() = openHeatmapFromHome(composeRule)

    private fun dismissLaunchMapIfShown() = dismissLaunchMapIfShown(composeRule)

    @Test
    fun curtainDragUpFromHeatmapAndPullDownFromTopBar_tracksFingerAndTransitionsSmoothly() {
        composeRule.waitForIdle()
        openHeatmapFromHome()
        composeRule.onNodeWithTag("first_strike_heatmap_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_outer_container").fetchSemanticsNodes().size)

        // 1. Slow partial drag up (hold finger down) -> reveals underlying app pages in sync with finger
        val bottomDock = composeRule.onNodeWithTag("heatmap_lower_hud_dock")
        bottomDock.performTouchInput {
            down(center)
            moveBy(Offset(0f, -110f), delayMillis = 450L)
        }
        composeRule.waitForIdle()
        assertTrue(
            "Both heatmap and revealed TopBar must coexist mid-drag",
            composeRule.onAllNodesWithTag("first_strike_heatmap_screen").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("top_bar_outer_container").fetchSemanticsNodes().isNotEmpty()
        )

        // Gentle release below threshold snaps back cleanly to full-screen heatmap
        bottomDock.performTouchInput { up() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_heatmap_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_outer_container").fetchSemanticsNodes().size)

        // 2. Full upward swipe reveals main pages + Top Bar pull handle
        composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 260f)
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("first_strike_heatmap_screen").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_pull_heatmap_handle").fetchSemanticsNodes().size)

        // 3. Partial pull down on Top Bar shows heatmap sliding down smoothly mid-gesture
        val topBar = composeRule.onNodeWithTag("top_bar_outer_container")
        topBar.performTouchInput {
            down(center)
            moveBy(Offset(0f, 110f), delayMillis = 450L)
        }
        composeRule.waitForIdle()
        assertTrue(
            "Pulling down TopBar must progressively bring Heatmap curtain back into view mid-drag",
            composeRule.onAllNodesWithTag("first_strike_heatmap_screen").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("top_bar_outer_container").fetchSemanticsNodes().isNotEmpty()
        )
        topBar.performTouchInput { up() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed()

        // 4. Full downward swipe from Top Bar re-opens the full-screen Heatmap
        topBar.performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 340f)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_heatmap_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_outer_container").fetchSemanticsNodes().size)
    }

    @Test
    fun returningFromMainPagesToHeatmap_preservesAllHotspotsAndInteractiveMarkers() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val person1Id = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "سفيان القسنطيني",
                    type = "TS",
                    length = 23.0,
                    width = 10.0,
                    size = 230.0,
                    sScore = 84.0,
                    fScore = 79.0,
                    cScore = 86.0,
                    boost = 249.0,
                    strikeCount = 6,
                    firstStrikeLat = 36.3650,
                    firstStrikeLng = 6.6147,
                    firstStrikePlaceName = "Constantine"
                )
            )
        }
        val person2Id = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "ياسين الوهراني",
                    type = "FG",
                    length = 20.0,
                    width = 9.0,
                    size = 180.0,
                    sScore = 72.0,
                    fScore = 70.0,
                    cScore = 74.0,
                    boost = 216.0,
                    strikeCount = 2,
                    firstStrikeLat = 35.6971,
                    firstStrikeLng = -0.6308,
                    firstStrikePlaceName = "Oran Bay"
                )
            )
        }

        // Open heatmap from Home and wait for both hotspots to be active
        openHeatmapFromHome()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$person1Id").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_1_$person2Id").fetchSemanticsNodes().isNotEmpty()
        }

        // Enter main pages via Swipe Up
        composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 260f)
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("first_strike_heatmap_screen").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed()

        // Navigate across tabs inside main pages
        composeRule.onNodeWithTag("nav_tab_inventory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()

        // Return to Heatmap by pulling down Top Bar -> hotspots MUST remain intact & clickable
        composeRule.onNodeWithTag("top_bar_outer_container").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 340f)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_heatmap_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_0_$person1Id").assertIsDisplayed()
        composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_1_$person2Id").assertIsDisplayed()

        // Tapping preserved hotspot still opens inspection sheet cleanly
        composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_1_$person2Id").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("heatmap_hotspot_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("hotspot_person_item_$person2Id").assertIsDisplayed()
    }

    @Test
    fun roomMigration6To7_addsStrikeEventLocationAndCategoryColumns() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_6_7_test.db"
        ctx.deleteDatabase(dbName)

        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `individuals` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `fullName` TEXT NOT NULL,
                            `type` TEXT NOT NULL,
                            `length` REAL NOT NULL,
                            `width` REAL NOT NULL,
                            `size` REAL NOT NULL,
                            `sScore` REAL NOT NULL,
                            `fScore` REAL NOT NULL,
                            `cScore` REAL NOT NULL,
                            `boost` REAL NOT NULL,
                            `strikeCount` INTEGER NOT NULL,
                            `phoneNumber` TEXT NOT NULL,
                            `firstStrikeLat` REAL,
                            `firstStrikeLng` REAL,
                            `firstStrikePlaceName` TEXT NOT NULL DEFAULT '',
                            `updatedAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `strike_events` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `individualId` INTEGER NOT NULL,
                            `individualName` TEXT NOT NULL,
                            `year` INTEGER NOT NULL,
                            `date` TEXT NOT NULL,
                            `time` TEXT NOT NULL,
                            `count` INTEGER NOT NULL,
                            `strikeType` TEXT NOT NULL,
                            `performanceValue` REAL NOT NULL,
                            `notes` TEXT NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            FOREIGN KEY(`individualId`) REFERENCES `individuals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_strike_events_individualId` ON `strike_events` (`individualId`)")
                    db.execSQL(
                        """
                        INSERT INTO `individuals`
                        (`id`, `fullName`, `type`, `length`, `width`, `size`, `sScore`, `fScore`, `cScore`, `boost`, `strikeCount`, `phoneNumber`, `firstStrikeLat`, `firstStrikeLng`, `firstStrikePlaceName`, `updatedAt`)
                        VALUES (20, 'Migration V6 User', 'M', 21.0, 10.0, 210.0, 72.0, 72.0, 72.0, 216.0, 1, '', 36.75, 3.05, 'Algiers', 1000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `strike_events`
                        (`id`, `individualId`, `individualName`, `year`, `date`, `time`, `count`, `strikeType`, `performanceValue`, `notes`, `timestamp`)
                        VALUES (5, 20, 'Migration V6 User', 2026, '2026-11-25', '12:00:00', 1, 'Routine', 216.0, '', 2000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val rawHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        rawHelper.writableDatabase.close()
        rawHelper.close()

        val roomDb = Room.databaseBuilder(ctx, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10)
            .allowMainThreadQueries()
            .build()
        try {
            runBlocking {
                val repo = IndividualRepository(roomDb.individualDao(), roomDb.strikeEventDao())
                val beforeUpdate = roomDb.strikeEventDao().getEventById(5L)
                assertNotNull(beforeUpdate)
                assertFalse(beforeUpdate!!.hasLocation)
                assertFalse(beforeUpdate.isFirstStrike)

                repo.updateStrikeEventLocationAndCategory(
                    eventId = 5L,
                    lat = 35.6971,
                    lng = -0.6308,
                    placeName = "Oran Harbor",
                    isFirstStrike = false
                )
                val updated = roomDb.strikeEventDao().getEventById(5L)
                assertNotNull(updated)
                assertTrue(updated!!.hasLocation)
                assertEquals(35.6971, updated.lat!!, 0.0001)
                assertEquals(-0.6308, updated.lng!!, 0.0001)
                assertEquals("Oran Harbor", updated.placeName)
                assertFalse(updated.isFirstStrike)
            }
        } finally {
            roomDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun mapStyleHelper_separatesFirstStrikeAndSnapMapRoutineHeatGeoJson() {
        val person = Individual(
            id = 42L,
            fullName = "فريد",
            type = "TS",
            length = 22.0,
            width = 10.0,
            size = 220.0,
            sScore = 80.0,
            fScore = 80.0,
            cScore = 80.0,
            boost = 240.0,
            strikeCount = 3,
            firstStrikeLat = 36.7538,
            firstStrikeLng = 3.0588,
            firstStrikePlaceName = "Algiers Center"
        )
        val routineEvent = com.example.data.model.StrikeEvent(
            id = 201L,
            individualId = 42L,
            individualName = "فريد",
            year = 2026,
            date = "2026-11-25",
            time = "14:00:00",
            count = 2,
            strikeType = "Routine",
            performanceValue = 240.0,
            lat = 35.6971,
            lng = -0.6308,
            placeName = "Oran Corniche",
            isFirstStrike = false
        )

        val firstJson = JSONObject(MapStyleHelper.buildFirstStrikeGeoJson(listOf(person), listOf(routineEvent)))
        val routineJson = JSONObject(MapStyleHelper.buildRoutineStrikeGeoJson(listOf(person), listOf(routineEvent)))
        assertEquals(1, firstJson.getJSONArray("features").length())
        assertEquals(1, routineJson.getJSONArray("features").length())
        assertEquals(
            true,
            firstJson.getJSONArray("features").getJSONObject(0).getJSONObject("properties").getBoolean("isFirstStrike")
        )
        assertEquals(
            false,
            routineJson.getJSONArray("features").getJSONObject(0).getJSONObject("properties").getBoolean("isFirstStrike")
        )

        val hotspots = MapStyleHelper.groupHotspots(listOf(person), listOf(routineEvent))
        assertEquals(2, hotspots.size)
        val routineHotspot = hotspots.first { it.hasRoutineStrikes }
        assertEquals("Oran Corniche", routineHotspot.placeName)
        assertEquals(1, routineHotspot.routineStrikeCount)
        assertEquals(2, routineHotspot.points.sumOf { it.strikeCount })
        assertEquals(0, routineHotspot.firstStrikeCount)
    }

    @Test
    fun dashboardPersonProfile_canAddMultiStrikesAsRoutineOrFirstStrikeWithLocation() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "نسيم الباهي",
                    type = "M",
                    length = 21.0,
                    width = 10.0,
                    size = 210.0,
                    sScore = 75.0,
                    fScore = 76.0,
                    cScore = 74.0,
                    boost = 225.0,
                    strikeCount = 0
                )
            )
        }

        val unpinnedEventId = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "نسيم الباهي",
                    year = 2026,
                    date = "2026-11-28",
                    time = "19:30",
                    count = 3,
                    strikeType = "Routine",
                    performanceValue = 225.0,
                    timestamp = 1_795_890_000_000L
                )
            )
            db.individualDao().update(
                db.individualDao().getIndividualById(personId)!!.copy(strikeCount = 3)
            )
            db.strikeEventDao().getEventsForIndividualList(personId).first().id
        }

        // Launch opens on Map; swipe up into secondary pages and verify top bar icons are not wrapped in a pill container
        dismissLaunchMapIfShown()
        composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("top_bar_telemetry_pill_container").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("dna_header_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("header_flame_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()

        // Open person profile -> Strikes tab -> Strikes Log & Events page (Add Strikes button removed)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_expand_btn_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_expand_btn_$personId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_section_tab_strikes").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("btn_add_multi_strike_$personId").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("btn_open_strikes_log_$personId").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("strikes_log_screen").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, composeRule.onAllNodesWithTag("btn_add_multi_strike_$personId").fetchSemanticsNodes().size)

        // Pin location as Routine Strike directly from StrikesLogScreen
        composeRule.onNodeWithTag("btn_edit_person_strike_loc_$unpinnedEventId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("first_strike_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_category_routine_strike").performClick()
        composeRule.onNodeWithTag("picker_confirm_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val ind = runBlocking(Dispatchers.IO) { db.individualDao().getIndividualById(personId) }
            val currentEvents = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsForIndividualList(personId) }
            ind?.strikeCount == 3 && currentEvents.any { !it.isFirstStrike && it.hasLocation }
        }

        val events = runBlocking(Dispatchers.IO) { db.strikeEventDao().getEventsForIndividualList(personId) }
        val routineMappedEvents = events.filter { !it.isFirstStrike && it.hasLocation }
        assertEquals(3, routineMappedEvents.sumOf { it.count })

        // Return to Heatmap -> open strikes list and verify Routine Strike appears live
        composeRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("settings_open_heatmap_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_open_heatmap_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("heatmap_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("heatmap_all_strikes_panel").assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("heatmap_all_strikes_panel") and hasAnyDescendant(hasText("نسيم الباهي", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    fun mapStyleHelper_createsHighDefinitionRadialSpectralSprites() {
        val bands = (0..4).map { band -> MapStyleHelper.createHeatBandBitmap(band) }
        bands.forEachIndexed { band, bmp ->
            assertEquals(MapStyleHelper.HEAT_SPRITE_SIZE_PX, bmp.width)
            assertEquals(MapStyleHelper.HEAT_SPRITE_SIZE_PX, bmp.height)
            assertEquals(768, bmp.width)
            assertEquals(android.util.DisplayMetrics.DENSITY_XXXHIGH, bmp.density)

            val cornerAlpha = (bmp.getPixel(0, 0) ushr 24) and 0xFF
            assertEquals("Band $band corner must stay strictly transparent", 0, cornerAlpha)

            val centerPixel = bmp.getPixel(bmp.width / 2, bmp.height / 2)
            val centerAlpha = (centerPixel ushr 24) and 0xFF
            assertTrue("Band $band center alpha ($centerAlpha) must be visibly dense", centerAlpha in 80..220)

            val edgePixel = bmp.getPixel((bmp.width * 0.90).toInt(), bmp.height / 2)
            val edgeAlpha = (edgePixel ushr 24) and 0xFF
            assertTrue("Band $band must fall off smoothly toward edge ($edgeAlpha < $centerAlpha)", edgeAlpha < centerAlpha)
        }

        val redCenter = bands[4].getPixel(MapStyleHelper.HEAT_SPRITE_SIZE_PX / 2, MapStyleHelper.HEAT_SPRITE_SIZE_PX / 2)
        val redR = (redCenter ushr 16) and 0xFF
        val redB = redCenter and 0xFF
        assertTrue("Band 4 core should be Coral-Red dominant (R=$redR > B=$redB)", redR > redB + 120)
    }

    @Test
    fun oldHistoricalStrikeLocation_updatesPersonProfileAndShowsInDashboardCard() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "زياد التاريخي",
                    type = "TS",
                    length = 22.0,
                    width = 10.0,
                    size = 220.0,
                    sScore = 80.0,
                    fScore = 78.0,
                    cScore = 82.0,
                    boost = 240.0,
                    strikeCount = 1
                )
            )
        }
        val oldEventId = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "زياد التاريخي",
                    year = 2024,
                    date = "2024-05-10",
                    time = "11:15",
                    count = 1,
                    strikeType = "Historical",
                    performanceValue = 240.0,
                    notes = "Old untagged strike",
                    timestamp = 1_715_339_700_000L
                )
            )
        }

        // Pin old historical event location and promote to First Strike
        runBlocking(Dispatchers.IO) {
            repo.updateStrikeEventLocationAndCategory(
                eventId = oldEventId,
                lat = 36.7538,
                lng = 3.0588,
                placeName = "Hydra Old Strike",
                isFirstStrike = true
            )
        }

        val updatedPerson = runBlocking(Dispatchers.IO) { db.individualDao().getIndividualById(personId) }
        assertNotNull(updatedPerson)
        assertTrue("First strike location must be recorded on Individual", updatedPerson!!.hasFirstStrikeLocation)
        assertEquals("Hydra Old Strike", updatedPerson.firstStrikePlaceName)

        // Also update the same event later (regression check: previously !ind.hasFirstStrikeLocation blocked updates)
        runBlocking(Dispatchers.IO) {
            repo.updateStrikeEventLocationAndCategory(
                eventId = oldEventId,
                lat = 36.7610,
                lng = 3.0510,
                placeName = "El Biar Summit",
                isFirstStrike = true
            )
        }
        val reUpdatedPerson = runBlocking(Dispatchers.IO) { db.individualDao().getIndividualById(personId) }
        assertEquals("El Biar Summit", reUpdatedPerson?.firstStrikePlaceName)

        // Verify inside striker profile card in DashboardScreen
        dismissLaunchMapIfShown()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_expand_btn_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_expand_btn_$personId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("detail_section_tab_locations").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("person_first_strike_location_panel_$personId").performScrollTo()
        composeRule.onNode(
            hasTestTag("person_first_strike_location_panel_$personId") and
                hasAnyDescendant(hasText("El Biar Summit", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("detail_section_tab_strikes").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_strikes_log_$personId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("strikes_log_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_strike_event_row_$oldEventId").performScrollTo()
        composeRule.onNode(
            hasTestTag("person_strike_event_row_$oldEventId") and
                hasAnyDescendant(hasText("El Biar Summit", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    fun locationPicker_isCompactAndDisplaysAllRegisteredStrikesForPerson() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "نزار متعدد المواقع",
                    type = "FG",
                    length = 21.0,
                    width = 10.0,
                    size = 210.0,
                    sScore = 76.0,
                    fScore = 76.0,
                    cScore = 76.0,
                    boost = 228.0,
                    strikeCount = 3,
                    firstStrikeLat = 36.7480,
                    firstStrikeLng = 3.0400,
                    firstStrikePlaceName = "Algiers Hydra"
                )
            )
        }
        val ev1Id = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "نزار متعدد المواقع",
                    year = 2026,
                    date = "2026-10-05",
                    time = "15:00",
                    count = 1,
                    strikeType = "Routine",
                    performanceValue = 228.0,
                    lat = 35.6971,
                    lng = -0.6308,
                    placeName = "Oran Corniche",
                    isFirstStrike = false,
                    timestamp = 1_791_212_400_000L
                )
            )
        }
        val ev2Id = runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "نزار متعدد المواقع",
                    year = 2026,
                    date = "2026-11-12",
                    time = "20:10",
                    count = 1,
                    strikeType = "Routine",
                    performanceValue = 228.0,
                    lat = 36.3650,
                    lng = 6.6147,
                    placeName = "Constantine Bridge",
                    isFirstStrike = false,
                    timestamp = 1_794_514_200_000L
                )
            )
        }

        dismissLaunchMapIfShown()
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("record_expand_btn_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_expand_btn_$personId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("record_edit_btn_$personId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_pick_first_strike_location").performScrollTo().performClick()
        composeRule.waitForIdle()

        val dialogBounds = composeRule.onNodeWithTag("first_strike_picker_dialog").assertIsDisplayed().getBoundsInRoot()
        val mapBounds = composeRule.onNodeWithTag("picker_map_frame").assertIsDisplayed().getBoundsInRoot()
        val mapHeightDp = mapBounds.bottom - mapBounds.top
        assertTrue("Picker map height ($mapHeightDp) must be compact (<= 260.dp)", mapHeightDp.value <= 260f)
        assertTrue(
            "Compact picker map ($mapBounds) must stay strictly inside dialog ($dialogBounds)",
            mapBounds.top >= dialogBounds.top && mapBounds.bottom <= dialogBounds.bottom
        )

        // Verify all registered strikes for this person appear LIVE as plain red dots on the map (with NO place-name labels inside map frame)
        composeRule.onNodeWithTag("picker_fit_all_pins_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_live_dot_ind_$personId", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("picker_live_dot_ev_$ev1Id", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("picker_live_dot_ev_$ev2Id", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasTestTag("picker_map_frame") and hasAnyDescendant(hasText("Oran Corniche", substring = true)),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasTestTag("picker_map_frame") and hasAnyDescendant(hasText("Constantine Bridge", substring = true)),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        composeRule.onNodeWithTag("picker_person_locations_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_saved_loc_chip_ind_$personId").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_saved_loc_chip_ev_$ev1Id").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_saved_loc_chip_ev_$ev2Id").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_existing_pin_ev_$ev1Id").assertIsDisplayed()

        // Tapping a live red dot directly on the map jumps selected preview location cleanly
        composeRule.onNodeWithTag("picker_existing_pin_ev_$ev2Id").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasTestTag("first_strike_picker_dialog") and hasAnyDescendant(hasText("Constantine Bridge", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }
}
