package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.remote.CloudModelMapper
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class GoogleAuthAndCloudSyncTest {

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

    @Test
    fun cloudModelMapper_roundTripsIndividualAndRejectsInvalidCoords() {
        val original = Individual(
            id = 42L,
            fullName = "Alex Mercer",
            type = "M",
            length = 12.5,
            width = 3.2,
            size = 40.0,
            sScore = 4.0,
            fScore = 5.0,
            cScore = 3.0,
            boost = 75.0,
            strikeCount = 9,
            phoneNumber = "+213555123456",
            updatedAt = 1_765_000_000_000L,
            firstStrikeLat = 36.7538,
            firstStrikeLng = 3.0588,
            firstStrikePlaceName = "Algiers",
            sTags = "S1,S2",
            cTags = "C1",
            fTags = "F1,F3"
        )

        val cloudMap = CloudModelMapper.individualToMap(original, includeCreatedAt = true)
        assertFalse(cloudMap.containsKey("id"))
        assertFalse(cloudMap.containsKey("documentId"))
        assertEquals(42L, cloudMap["localId"])
        assertTrue(cloudMap["createdAt"] is FieldValue)
        assertTrue(cloudMap["updatedAt"] is FieldValue)

        val restored = CloudModelMapper.mapToIndividual(cloudMap)
        assertNotNull(restored)
        assertEquals(original.id, restored!!.id)
        assertEquals(original.fullName, restored.fullName)
        assertEquals(original.strikeCount, restored.strikeCount)
        assertEquals(original.firstStrikeLat!!, restored.firstStrikeLat!!, 0.0001)
        assertEquals(original.firstStrikeLng!!, restored.firstStrikeLng!!, 0.0001)
        assertEquals(original.firstStrikePlaceName, restored.firstStrikePlaceName)

        // Out-of-bounds coordinates should be deleted on update and stripped on create
        val badCoords = original.copy(firstStrikeLat = 120.0, firstStrikeLng = Double.NaN, firstStrikePlaceName = "Nowhere")
        val badCreateMap = CloudModelMapper.individualToMap(badCoords, includeCreatedAt = true)
        assertFalse(badCreateMap.containsKey("firstStrikeLat"))
        assertFalse(badCreateMap.containsKey("firstStrikeLng"))
        val badMap = CloudModelMapper.individualToMap(badCoords, includeCreatedAt = false)
        assertEquals(FieldValue.delete(), badMap["firstStrikeLat"])
        assertEquals(FieldValue.delete(), badMap["firstStrikeLng"])
        assertEquals("", badMap["firstStrikePlaceName"])
        val restoredBad = CloudModelMapper.mapToIndividual(badMap)!!
        assertNull(restoredBad.firstStrikeLat)
        assertNull(restoredBad.firstStrikeLng)
    }

    @Test
    fun cloudModelMapper_roundTripsStrikeEventUsingFirstStrikeKey() {
        val event = StrikeEvent(
            id = 101L,
            individualId = 42L,
            individualName = "Alex Mercer",
            year = 2026,
            date = "2026-12-07",
            time = "18:30:00",
            count = 1,
            strikeType = "First Strike",
            performanceValue = 75.0,
            notes = "Initial record",
            timestamp = 1_765_100_000_000L,
            lat = 35.6971,
            lng = -0.6308,
            placeName = "Oran",
            isFirstStrike = true
        )

        val map = CloudModelMapper.strikeEventToMap(event, includeCreatedAt = true)
        assertTrue(map.containsKey("firstStrike"))
        assertFalse(map.containsKey("isFirstStrike"))
        assertEquals(true, map["firstStrike"])

        val restored = CloudModelMapper.mapToStrikeEvent(map)
        assertNotNull(restored)
        assertEquals(event.id, restored!!.id)
        assertEquals(event.individualId, restored.individualId)
        assertTrue(restored.isFirstStrike)
        assertEquals("Oran", restored.placeName)
    }

    @Test
    fun cloudModelMapper_convertsNestedJsonToNativeFirestoreStructuresAndCapsArrays() {
        val nested = JSONObject().apply {
            put("score", 420.5)
            put("active", true)
            put("meta", JSONObject().apply {
                put("tier", "S")
            })
            val bigArray = JSONArray()
            for (i in 0 until 1350) {
                bigArray.put(JSONObject().apply { put("idx", i) })
            }
            put("logs", bigArray)
        }

        val nativeMap = CloudModelMapper.jsonObjectToFirestoreMap(nested)
        assertTrue(nativeMap["meta"] is Map<*, *>)
        assertTrue(nativeMap["logs"] is List<*>)
        val logsList = nativeMap["logs"] as List<*>
        assertEquals(1200, logsList.size)
        // Keeps the latest 1200 items (indices 150..1349)
        assertEquals(150, (logsList.first() as Map<*, *>)["idx"])

        val backToJson = CloudModelMapper.firestoreMapToJsonObject(nativeMap)
        assertEquals(420.5, backToJson.getDouble("score"), 0.0001)
        assertEquals("S", backToJson.getJSONObject("meta").getString("tier"))
        assertEquals(1200, backToJson.getJSONArray("logs").length())
    }

    @Test
    fun cloudModelMapper_keepsNewestEntriesForDescendingTimestampArrays() {
        val newestFirst = JSONObject().apply {
            val arr = JSONArray()
            for (i in 1350 downTo 1) {
                arr.put(JSONObject().apply {
                    put("id", i.toLong())
                    put("timestamp", 1_765_000_000_000L + i * 1_000L)
                })
            }
            put("logs", arr)
        }

        val nativeMap = CloudModelMapper.jsonObjectToFirestoreMap(newestFirst)
        val logsList = nativeMap["logs"] as List<*>
        assertEquals(1200, logsList.size)
        // Must retain the newest entries (1350 down to 151), never drop the newest head
        assertEquals(1350L, (logsList.first() as Map<*, *>)["id"])
        assertEquals(151L, (logsList.last() as Map<*, *>)["id"])
    }

    @Test
    fun xpCalculationEngine_preservesBaselineResetKeysAcrossSnapshotRestore() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("key_baseline_reset_at_millis", 1_765_555_000_000L)
            .putStringSet("key_baseline_excluded_person_ids", setOf("7", "12"))
            .commit()

        val exported = com.example.data.roadmap.XpCalculationEngine.exportSnapshot(ctx)
        assertEquals(1_765_555_000_000L, exported.getLong("baselineResetAtMillis"))
        assertEquals(2, exported.getJSONArray("baselineExcludedPersonIds").length())

        // Restoring an older cloud snapshot without baseline keys during merge must NOT wipe local baseline keys
        val legacyCloud = JSONObject().apply {
            put("creditedTelemetryXp", 500L)
            put("lastSyncedStartDate", "2026-01-01")
        }
        com.example.data.roadmap.XpCalculationEngine.restoreSnapshot(ctx, legacyCloud, replaceExisting = false)
        assertEquals(1_765_555_000_000L, prefs.getLong("key_baseline_reset_at_millis", 0L))
        assertEquals(setOf("7", "12"), prefs.getStringSet("key_baseline_excluded_person_ids", emptySet()))

        // Full replace with exported snapshot restores both baseline keys intact
        prefs.edit().clear().commit()
        com.example.data.roadmap.XpCalculationEngine.restoreSnapshot(ctx, exported, replaceExisting = true)
        assertEquals(1_765_555_000_000L, prefs.getLong("key_baseline_reset_at_millis", 0L))
        assertEquals(setOf("12", "7"), prefs.getStringSet("key_baseline_excluded_person_ids", emptySet()))
    }

    @Test
    fun flameManager_roundTrips24hActionTimestampsAcrossSnapshotRestore() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val now = System.currentTimeMillis()
        val recentTs = now - 60_000L
        val prefs = ctx.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("key_deflame_24h_timestamps_json", JSONArray().put(recentTs).toString())
            .putString("key_girl_24h_timestamps_json", JSONArray().put(recentTs + 1_000L).toString())
            .commit()

        val exported = com.example.data.flame.FlameManager.exportSnapshot(ctx)
        assertEquals(1, exported.getJSONArray("deflame24hTimestamps").length())
        assertEquals(1, exported.getJSONArray("girl24hTimestamps").length())

        prefs.edit().clear().commit()
        com.example.data.flame.FlameManager.restoreSnapshot(ctx, exported, replaceExisting = true)
        val restoredDeflame = JSONArray(prefs.getString("key_deflame_24h_timestamps_json", "[]"))
        val restoredGirl = JSONArray(prefs.getString("key_girl_24h_timestamps_json", "[]"))
        assertEquals(recentTs, restoredDeflame.getLong(0))
        assertEquals(recentTs + 1_000L, restoredGirl.getLong(0))
    }

    @Test
    fun settingsDrawer_cloudSyncSubPageAndSignOutDialogWork() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_nav_cloud_sync").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_auto_cloud_sync_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_cloud_upload_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_cloud_restore_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_sign_out_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sign_out_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_sign_out_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("sign_out_confirm_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun profileScreen_cloudCardAndSignOutDialogWork() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("profile_avatar_header_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_lazy_list").performScrollToNode(hasTestTag("profile_cloud_sync_card"))
        composeRule.onNodeWithTag("profile_lazy_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_cloud_sync_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_sync_now_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_sign_out_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_sign_out_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_cancel_sign_out_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("profile_sign_out_confirm_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun googleAuthManager_detectsConfigAbortsAndFormatsDiagnosticMessages() {
        assertTrue(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort("[28444] Developer console is not set up correctly."))
        assertTrue(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort("16: Caller not configured"))
        assertTrue(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort("10: Developer error"))
        assertFalse(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort("Activity is cancelled by the user."))
        assertFalse(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort("A network error occurred."))
        assertFalse(com.example.data.remote.GoogleAuthManager.isConfigurationOrPlayServicesAbort(null))
        assertTrue(com.example.data.remote.GoogleAuthManager.isNetworkError("A network error occurred."))
        assertFalse(com.example.data.remote.GoogleAuthManager.isNetworkError("10: Developer error"))

        val detail = com.example.data.remote.GoogleAuthManager.extractCredentialErrorDetail(
            null,
            "   ",
            "Activity is cancelled by the user."
        )
        assertEquals("Activity is cancelled by the user.", detail)

        val arMsg = com.example.data.remote.GoogleAuthManager.cancelledBannerMessage("ar", detail)
        assertTrue(arMsg.contains("SHA-1"))
        assertTrue(arMsg.contains("Activity is cancelled by the user."))
    }

    @Test
    fun signOut_completesWithinBoundedTimeAndResetsState() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        var beforeHookCalled = false
        runBlocking {
            com.example.data.remote.GoogleAuthManager.signOut(ctx) {
                beforeHookCalled = true
            }
        }
        assertTrue(beforeHookCalled)

        composeRule.waitForIdle()
        // Main launch starts directly on the Home screen
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }
}
