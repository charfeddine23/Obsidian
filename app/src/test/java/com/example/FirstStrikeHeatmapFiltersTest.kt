package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.map.MapStyleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class FirstStrikeHeatmapFiltersTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = createAppStateResetRuleChain(composeRule)

    private fun openHeatmapFromHome() = openHeatmapFromHome(composeRule)

    @Test
    fun tappingStrikeOnMap_showsSpecificSelectedStrikeDetailCard() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "طاهر قسنطينة",
                    type = "TS",
                    length = 23.0,
                    width = 10.5,
                    size = 241.5,
                    sScore = 88.0,
                    fScore = 84.0,
                    cScore = 86.0,
                    boost = 258.0,
                    strikeCount = 3
                )
            )
        }
        runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "طاهر قسنطينة",
                    year = 2026,
                    date = "2026-10-14",
                    time = "19:30",
                    count = 3,
                    strikeType = "Routine",
                    performanceValue = 258.0,
                    notes = "Evening tactical checkpoint",
                    lat = 36.3720,
                    lng = 6.6120,
                    placeName = "Sidi M'Cid",
                    isFirstStrike = false,
                    timestamp = 1_792_006_200_000L
                )
            )
        }

        openHeatmapFromHome()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        val markerNode = composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_0_$personId")
        val markerBounds = markerNode.getBoundsInRoot()
        val markerCenterX = (markerBounds.left + markerBounds.right) / 2f
        val markerCenterY = (markerBounds.top + markerBounds.bottom) / 2f

        markerNode.performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("heatmap_hotspot_sheet").assertIsDisplayed()
        val circleNode = composeRule.onNodeWithTag("hotspot_person_item_$personId").assertIsDisplayed()
        val circleBounds = circleNode.getBoundsInRoot()
        val circleWidthDp = circleBounds.right - circleBounds.left
        val circleHeightDp = circleBounds.bottom - circleBounds.top
        assertTrue("Circular popup should be compact (<= 170.dp), got $circleWidthDp", circleWidthDp.value <= 170f)
        assertTrue("Circular popup height should be compact (<= 170.dp), got $circleHeightDp", circleHeightDp.value <= 170f)
        assertTrue(
            "Circular popup ($circleBounds) must emerge from and cover tapped hotspot center ($markerCenterX, $markerCenterY)",
            markerCenterX in circleBounds.left..circleBounds.right &&
                markerCenterY in circleBounds.top..circleBounds.bottom
        )

        composeRule.onNode(
            hasTestTag("hotspot_person_item_$personId") and hasAnyDescendant(hasText("طاهر قسنطينة", substring = true)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNode(
            hasTestTag("hotspot_person_item_$personId") and hasAnyDescendant(hasText("3", substring = false)),
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Circular popup must NOT display date, place, or notes
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasTestTag("hotspot_person_item_$personId") and (
                    hasAnyDescendant(hasText("2026-10-14", substring = true)) or
                        hasAnyDescendant(hasText("Sidi M'Cid", substring = true)) or
                        hasAnyDescendant(hasText("Evening tactical checkpoint", substring = true))
                    ),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        // Tap the circular striker popup directly to open the striker's profile
        composeRule.onNodeWithTag("hotspot_person_item_$personId").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("person_first_strike_location_panel_$personId").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_first_strike_location_panel_$personId")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun heatSpriteIconSizeAndPulseExpressions_useZoomOnlyAsTopLevelInterpolateInput() {
        val exprJson = MapStyleHelper.buildHeatSpriteIconSizeExpression(1.0f, 1.04f).toString()
        assertTrue(
            "Expected top-level interpolate expression with zoom input, got: $exprJson",
            exprJson.startsWith("[\"interpolate\", [\"linear\"], [\"zoom\"],")
        )
        val zoomOccurrences = "\\[\"zoom\"\\]".toRegex().findAll(exprJson).count()
        assertEquals("zoom() must only appear once as top-level interpolate input", 1, zoomOccurrences)

        val ringExprJson = MapStyleHelper.buildLivePulseRingRadiusExpression(1.6f).toString()
        assertTrue(
            "Expected top-level interpolate expression with zoom input, got: $ringExprJson",
            ringExprJson.startsWith("[\"interpolate\", [\"linear\"], [\"zoom\"],")
        )
        assertEquals(1, "\\[\"zoom\"\\]".toRegex().findAll(ringExprJson).count())

        val ringOpacityExprJson = MapStyleHelper.buildLivePulseRingOpacityExpression(0.75f).toString()
        assertTrue(
            "Expected top-level interpolate expression with zoom input, got: $ringOpacityExprJson",
            ringOpacityExprJson.startsWith("[\"interpolate\", [\"linear\"], [\"zoom\"],")
        )
        assertEquals(1, "\\[\"zoom\"\\]".toRegex().findAll(ringOpacityExprJson).count())

        val heatmapOpacityExprJson = MapStyleHelper.buildRoutineHeatmapOpacityExpression(
            com.example.ui.map.HeatmapDisplayMode.HYBRID,
            0.5f
        ).toString()
        assertTrue(
            "Expected top-level interpolate expression with zoom input, got: $heatmapOpacityExprJson",
            heatmapOpacityExprJson.startsWith("[\"interpolate\", [\"linear\"], [\"zoom\"],")
        )
        assertEquals(1, "\\[\"zoom\"\\]".toRegex().findAll(heatmapOpacityExprJson).count())
    }

    @Test
    fun heatmapAnimation_isCompletelyDisabledAcrossAllZoomLevels() {
        assertFalse(MapStyleHelper.shouldAnimateHotspotsAtZoom(4.2))
        assertFalse(MapStyleHelper.shouldAnimateHotspotsAtZoom(8.0))
        assertFalse(MapStyleHelper.shouldAnimateHotspotsAtZoom(12.0))
        assertFalse(MapStyleHelper.shouldAnimateHotspotsAtZoom(16.0))
        assertFalse(MapStyleHelper.shouldAnimateHotspotsAtZoom(20.0))
        assertEquals(0.0f, MapStyleHelper.computeSmoothAnimationPhase(0L), 0.0001f)
        assertEquals(0.0f, MapStyleHelper.computeSmoothAnimationPhase(15_000L), 0.0001f)
        assertEquals(0.0f, MapStyleHelper.computeSmoothAnimationPhase(67_500L), 0.0001f)

        val person = Individual(
            id = 55L,
            fullName = "سامي الهادئ",
            type = "TS",
            length = 22.0,
            width = 10.0,
            size = 220.0,
            sScore = 80.0,
            fScore = 80.0,
            cScore = 80.0,
            boost = 240.0,
            strikeCount = 4
        )
        val clusteredRoutineEvents = listOf(
            StrikeEvent(
                id = 1L,
                individualId = 55L,
                individualName = "سامي الهادئ",
                year = 2026,
                date = "2026-11-20",
                time = "10:00",
                count = 1,
                strikeType = "Routine",
                performanceValue = 240.0,
                lat = 36.7538,
                lng = 3.0588,
                placeName = "Hub Alpha",
                isFirstStrike = false
            ),
            StrikeEvent(
                id = 2L,
                individualId = 55L,
                individualName = "سامي الهادئ",
                year = 2026,
                date = "2026-11-21",
                time = "11:00",
                count = 2,
                strikeType = "Routine",
                performanceValue = 240.0,
                lat = 36.7545,
                lng = 3.0592,
                placeName = "Hub Alpha",
                isFirstStrike = false
            ),
            StrikeEvent(
                id = 3L,
                individualId = 55L,
                individualName = "سامي الهادئ",
                year = 2026,
                date = "2026-11-22",
                time = "12:00",
                count = 1,
                strikeType = "Routine",
                performanceValue = 240.0,
                lat = 35.6971,
                lng = -0.6308,
                placeName = "Hub Beta",
                isFirstStrike = false
            )
        )

        val rawRoutineJson = JSONObject(
            MapStyleHelper.buildRoutineStrikeGeoJson(listOf(person), clusteredRoutineEvents)
        )
        val clusterJson = JSONObject(
            MapStyleHelper.buildRoutineHotspotClusterGeoJson(listOf(person), clusteredRoutineEvents)
        )

        // All 3 points exist in source heatmap data, while cluster pulse centroids merge nearby points cleanly to 2 calm hubs
        assertEquals(3, rawRoutineJson.getJSONArray("features").length())
        assertEquals(2, clusterJson.getJSONArray("features").length())
    }

    @Test
    fun openingHeatmapFromHomeButton_displaysHotspotsImmediatelyWithoutZoomGesture() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val personId = runBlocking(Dispatchers.IO) {
            repo.save(
                Individual(
                    fullName = "نسيم الميدان",
                    type = "TS",
                    length = 23.0,
                    width = 10.0,
                    size = 230.0,
                    sScore = 82.0,
                    fScore = 80.0,
                    cScore = 84.0,
                    boost = 246.0,
                    strikeCount = 5,
                    firstStrikeLat = 36.7538,
                    firstStrikeLng = 3.0588,
                    firstStrikePlaceName = "Algiers Center"
                )
            )
        }
        runBlocking(Dispatchers.IO) {
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = personId,
                    individualName = "نسيم الميدان",
                    year = 2026,
                    date = "2026-11-28",
                    time = "18:00",
                    count = 2,
                    strikeType = "Routine",
                    performanceValue = 246.0,
                    notes = "Routine zone",
                    lat = 36.7550,
                    lng = 3.0600,
                    placeName = "Algiers East",
                    isFirstStrike = false,
                    timestamp = 1_795_888_800_000L
                )
            )
        }

        val allInds = runBlocking(Dispatchers.IO) { db.individualDao().getAllIndividualsList() }
        val allEvents = runBlocking(Dispatchers.IO) { db.strikeEventDao().getAllStrikeEventsList() }
        assertTrue(MapStyleHelper.hasRenderableHotspots(allInds, allEvents))
        // Safe null-guard checks on immediate render helpers
        MapStyleHelper.forceMapRepaint(null, null)
        MapStyleHelper.refreshCameraProjectionAfterStyleReady(null, null)

        // Open Heatmap directly from Home card with zero zoom gestures
        openHeatmapFromHome()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$personId")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_0_$personId").assertIsDisplayed()
    }

    @Test
    fun customLiquidGlassModeFromApp_appliesCleanlyToBottomRightHeatmapControlsAndPanel() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("settings_open_appearance_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_open_appearance_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("custom_glass_enabled_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("custom_glass_enabled_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open Liquid Glass Lab and adjust sliders to confirm map uses exact Lab optics
        composeRule.onNodeWithTag("open_liquid_glass_lab_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("lab_slider_corner_radius").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("lab_slider_corner_radius")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(28f) }
        composeRule.onNodeWithTag("lab_slider_dispersion")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.22f) }
        composeRule.waitForIdle()
        val savedLab = SecurityPreferences(ctx).liquidGlassConfig
        assertEquals(28f, savedLab.cornerRadiusDp, 0.5f)
        assertEquals(0.22f, savedLab.dispersion, 0.02f)

        composeRule.onNodeWithTag("lab_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_close_btn").performClick()
        composeRule.waitForIdle()

        openHeatmapFromHome()
        composeRule.waitForIdle()

        val swipeBtn = composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").assertIsDisplayed()
        val knowLocBtn = composeRule.onNodeWithTag("heatmap_know_location_btn").assertIsDisplayed()
        val layersBtn = composeRule.onNodeWithTag("heatmap_layers_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("heatmap_search_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("heatmap_filter_all").assertIsDisplayed()

        val swipeBefore = swipeBtn.getBoundsInRoot()
        val knowBefore = knowLocBtn.getBoundsInRoot()
        val layersBefore = layersBtn.getBoundsInRoot()
        assertTrue(layersBefore.bottom <= swipeBefore.top)
        assertTrue(knowBefore.bottom <= layersBefore.top)

        layersBtn.performClick()
        composeRule.waitForIdle()
        val layersPanel = composeRule.onNodeWithTag("heatmap_layers_panel").assertIsDisplayed()
        val knowAfter = knowLocBtn.getBoundsInRoot()
        val layersAfter = layersBtn.getBoundsInRoot()
        val panelBounds = layersPanel.getBoundsInRoot()
        val filterStripBounds = composeRule.onNodeWithTag("heatmap_filter_strip").getBoundsInRoot()

        // Buttons must stay 100% stationary (never flee/shift) and never overlap panel or swipe pill
        assertEquals(knowBefore.top.value, knowAfter.top.value, 0.5f)
        assertEquals(knowBefore.left.value, knowAfter.left.value, 0.5f)
        assertEquals(layersBefore.top.value, layersAfter.top.value, 0.5f)
        assertEquals(layersBefore.left.value, layersAfter.left.value, 0.5f)
        assertTrue(
            "Layers panel ($panelBounds) must expand upward above Know My Location ($knowAfter)",
            panelBounds.bottom <= knowAfter.top
        )
        assertTrue(
            "Layers panel ($panelBounds) must not collide with top filter strip ($filterStripBounds)",
            panelBounds.top >= filterStripBounds.bottom
        )
    }

    @Test
    fun heatmapFilters_displayEveryCategory_M_G_TS_FG_FirstAndRoutine_withoutOverlap() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val idM: Long
        val idG: Long
        val idTs: Long
        val idFg: Long
        runBlocking(Dispatchers.IO) {
            idM = repo.save(
                Individual(
                    fullName = "سليم M",
                    type = "M",
                    length = 20.0,
                    width = 10.0,
                    size = 200.0,
                    sScore = 70.0,
                    fScore = 70.0,
                    cScore = 70.0,
                    boost = 210.0,
                    strikeCount = 2,
                    firstStrikeLat = 36.7538,
                    firstStrikeLng = 3.0588,
                    firstStrikePlaceName = "Algiers"
                )
            )
            // Lowercase + padded type verifies case/whitespace normalization in filter matching
            idG = repo.save(
                Individual(
                    fullName = "فريد G",
                    type = " g ",
                    length = 21.0,
                    width = 10.0,
                    size = 210.0,
                    sScore = 72.0,
                    fScore = 72.0,
                    cScore = 72.0,
                    boost = 216.0,
                    strikeCount = 3
                )
            )
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = idG,
                    individualName = "فريد G",
                    year = 2026,
                    date = "2026-10-10",
                    time = "14:00",
                    count = 2,
                    strikeType = "Routine",
                    performanceValue = 216.0,
                    lat = 35.6971,
                    lng = -0.6308,
                    placeName = "Oran",
                    isFirstStrike = false,
                    timestamp = 1_791_640_800_000L
                )
            )
            idTs = repo.save(
                Individual(
                    fullName = "كريم TS",
                    type = "TS",
                    length = 22.0,
                    width = 10.0,
                    size = 220.0,
                    sScore = 75.0,
                    fScore = 75.0,
                    cScore = 75.0,
                    boost = 225.0,
                    strikeCount = 1,
                    firstStrikeLat = 36.3650,
                    firstStrikeLng = 6.6147,
                    firstStrikePlaceName = "Constantine"
                )
            )
            idFg = repo.save(
                Individual(
                    fullName = "نبيل FG",
                    type = "FG",
                    length = 23.0,
                    width = 10.0,
                    size = 230.0,
                    sScore = 78.0,
                    fScore = 78.0,
                    cScore = 78.0,
                    boost = 234.0,
                    strikeCount = 2
                )
            )
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = idFg,
                    individualName = "نبيل FG",
                    year = 2026,
                    date = "2026-10-12",
                    time = "18:00",
                    count = 1,
                    strikeType = "First Strike",
                    performanceValue = 234.0,
                    lat = 36.9000,
                    lng = 7.7667,
                    placeName = "Annaba",
                    isFirstStrike = true,
                    timestamp = 1_791_828_000_000L
                )
            )
        }

        openHeatmapFromHome()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodes(
                hasTestTag("heatmap_hotspot_marker_hotspot_0_$idM") or
                    hasTestTag("heatmap_hotspot_marker_hotspot_1_$idM") or
                    hasTestTag("heatmap_hotspot_marker_hotspot_2_$idM") or
                    hasTestTag("heatmap_hotspot_marker_hotspot_3_$idM"),
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }

        // Verify each category chip filters cleanly and renders its marker on the map
        val typeToId = listOf(
            "M" to idM,
            "G" to idG,
            "TS" to idTs,
            "FG" to idFg
        )
        typeToId.forEach { (typeCode, expectedId) ->
            composeRule.onNodeWithTag("heatmap_filter_strip")
                .performScrollToNode(hasTestTag("heatmap_filter_type_$typeCode"))
            composeRule.onNodeWithTag("heatmap_filter_type_$typeCode").performClick()
            composeRule.waitUntil(timeoutMillis = 4_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$expectedId")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("heatmap_hotspot_marker_hotspot_0_$expectedId").assertIsDisplayed()
            // Other categories must be filtered out while this category is active
            typeToId.filter { it.first != typeCode }.forEach { (_, otherId) ->
                assertEquals(
                    0,
                    composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$otherId")
                        .fetchSemanticsNodes().size
                )
            }
        }

        // Reset to All -> every category renders simultaneously
        composeRule.onNodeWithTag("heatmap_filter_strip")
            .performScrollToNode(hasTestTag("heatmap_filter_all"))
        composeRule.onNodeWithTag("heatmap_filter_all").performClick()
        composeRule.waitForIdle()
        typeToId.forEach { (_, id) ->
            assertTrue(
                composeRule.onAllNodes(
                    hasTestTag("heatmap_hotspot_marker_hotspot_0_$id") or
                        hasTestTag("heatmap_hotspot_marker_hotspot_1_$id") or
                        hasTestTag("heatmap_hotspot_marker_hotspot_2_$id") or
                        hasTestTag("heatmap_hotspot_marker_hotspot_3_$id"),
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
            )
        }

        // Routine filter displays routine event (G) and hides first-only markers
        composeRule.onNodeWithTag("heatmap_filter_strip")
            .performScrollToNode(hasTestTag("heatmap_filter_routine"))
        composeRule.onNodeWithTag("heatmap_filter_routine").performClick()
        composeRule.waitForIdle()
        assertEquals(
            1,
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$idG").fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$idTs").fetchSemanticsNodes().size
        )

        // First filter displays first-strike markers (M, TS, FG) and hides routine-only (G)
        composeRule.onNodeWithTag("heatmap_filter_strip")
            .performScrollToNode(hasTestTag("heatmap_filter_first"))
        composeRule.onNodeWithTag("heatmap_filter_first").performClick()
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("heatmap_hotspot_marker_hotspot_0_$idG").fetchSemanticsNodes().size
        )
        assertTrue(
            composeRule.onAllNodes(
                hasTestTag("heatmap_hotspot_marker_hotspot_0_$idFg") or
                    hasTestTag("heatmap_hotspot_marker_hotspot_1_$idFg") or
                    hasTestTag("heatmap_hotspot_marker_hotspot_2_$idFg"),
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun mapStyleHelper_fallbackStyleJsonAndFullZoomExpressionsRenderFirstAndRoutineStrikes() {
        val darkStyle = JSONObject(MapStyleHelper.buildFallbackMapStyleJson(com.example.ui.map.MapVisualTheme.OBSIDIAN_DARK))
        assertEquals(8, darkStyle.getInt("version"))
        assertEquals("background", darkStyle.getJSONArray("layers").getJSONObject(0).getString("id"))
        assertEquals("#0F172A", darkStyle.getJSONArray("layers").getJSONObject(0).getJSONObject("paint").getString("background-color"))

        val lightStyle = JSONObject(MapStyleHelper.buildFallbackMapStyleJson(com.example.ui.map.MapVisualTheme.CLASSIC_LIGHT))
        assertEquals("#F8F9FA", lightStyle.getJSONArray("layers").getJSONObject(0).getJSONObject("paint").getString("background-color"))

        val iconSizeJson = MapStyleHelper.buildHeatSpriteIconSizeExpression(1.0f, 1.0f).toString()
        assertTrue("Full-zoom sprite expression must include zoom 0 anchor", iconSizeJson.contains(", 0,") || iconSizeJson.contains(", 0.0,"))
        assertTrue("Full-zoom sprite expression must include zoom 22 anchor", iconSizeJson.contains("22"))

        val person = Individual(
            id = 501L,
            fullName = "أيمن المختلط",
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
            firstStrikePlaceName = "Algiers"
        )
        val routineEvent = StrikeEvent(
            id = 88L,
            individualId = 501L,
            individualName = "أيمن المختلط",
            year = 2026,
            date = "2026-12-01",
            time = "18:00",
            count = 2,
            strikeType = "Routine",
            performanceValue = 240.0,
            lat = 36.7600,
            lng = 3.0650,
            placeName = "Bab Ezzouar",
            isFirstStrike = false
        )
        val firstJson = JSONObject(MapStyleHelper.buildFirstStrikeGeoJson(listOf(person), listOf(routineEvent)))
        val routineJson = JSONObject(MapStyleHelper.buildRoutineStrikeGeoJson(listOf(person), listOf(routineEvent)))
        assertEquals(1, firstJson.getJSONArray("features").length())
        assertEquals(1, routineJson.getJSONArray("features").length())
    }
}
