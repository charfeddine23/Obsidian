package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.remote.CloudModelMapper
import com.example.data.remote.CloudSyncStatus
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class CloudOnlyOfflineEmptyTest {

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
            KnowledgeGraphManager.resetForTesting(ctx)
            runBlocking(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).clearAllTables()
            }
        }
    }).around(composeRule)

    private fun enterHomeFromHeatmap() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun cloudModelMapper_preservesAndBoundsRegionNameOnStrikeEvent() {
        val longRegion = "R".repeat(250)
        val event = StrikeEvent(
            id = 77L,
            individualId = 12L,
            individualName = "Target Alpha",
            year = 2026,
            date = "2026-12-10",
            time = "21:15:00",
            count = 1,
            strikeType = "Direct Strike",
            performanceValue = 82.0,
            notes = "",
            timestamp = 1_765_400_000_000L,
            lat = 36.75,
            lng = 3.05,
            placeName = "Downtown Sector",
            regionName = longRegion,
            isFirstStrike = false
        )

        val map = CloudModelMapper.strikeEventToMap(event, includeCreatedAt = false)
        assertTrue(map.containsKey("regionName"))
        assertEquals(120, (map["regionName"] as String).length)

        val restored = CloudModelMapper.mapToStrikeEvent(map)
        assertNotNull(restored)
        assertEquals("R".repeat(120), restored!!.regionName)
        assertEquals("Downtown Sector", restored.placeName)
    }

    @Test
    fun offlineMode_blanksRoomAndAllSubsystemsAndBlocksMutations() {
        enterHomeFromHeatmap()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = ViewModelProvider(composeRule.activity)[IndividualViewModel::class.java]

        // Populate local DB and subsystems while online in test runtime
        runBlocking<Unit>(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(ctx)
            val id = db.individualDao().insert(
                Individual(
                    fullName = "Cloud Sample",
                    type = "M",
                    length = 10.0,
                    width = 2.0,
                    size = 20.0,
                    sScore = 3.0,
                    fScore = 4.0,
                    cScore = 5.0,
                    boost = 48.0,
                    strikeCount = 2
                )
            )
            db.strikeEventDao().insertEvent(
                StrikeEvent(
                    individualId = id,
                    individualName = "Cloud Sample",
                    year = 2026,
                    date = "2026-12-10",
                    time = "12:00:00",
                    count = 1,
                    strikeType = "First Strike",
                    performanceValue = 48.0,
                    notes = "",
                    timestamp = System.currentTimeMillis(),
                    isFirstStrike = true
                )
            )
        }
        ProfileManager.setUserName(ctx, "Tester Cloud")
        FlameManager.addPoints(ctx, 120.0, "TEST", "Seed points")
        RoadmapManager.addXp(ctx, 2500L)

        val seededCount = runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(ctx).individualDao().getCount()
        }
        assertTrue("Expected seeded Room individuals > 0", seededCount > 0)

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.allIndividuals.value.isNotEmpty()
        }
        assertTrue(viewModel.isNetworkOnline.value)
        assertTrue(FlameManager.flameScore.value > 0.0 || RoadmapManager.totalXp.value > 0L)

        // Transition offline -> every store must wipe to empty/zero
        composeRule.runOnUiThread {
            viewModel.setNetworkOnlineForTesting(false)
        }
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !viewModel.isNetworkOnline.value &&
                viewModel.allIndividuals.value.isEmpty() &&
                viewModel.allStrikeEvents.value.isEmpty() &&
                RoadmapManager.totalXp.value == 0L &&
                ProfileManager.unlockedTitleIds.value.isEmpty()
        }

        val dbIndividualsCount = runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(ctx).individualDao().getCount()
        }
        val dbEventsCount = runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(ctx).strikeEventDao().getCount()
        }
        assertEquals(0, dbIndividualsCount)
        assertEquals(0, dbEventsCount)
        assertEquals(0.0, FlameManager.flameScore.value, 0.0001)
        assertEquals("", ProfileManager.userName.value)
        assertTrue(ProfileManager.unlockedAvatarIds.value.isEmpty())
        assertTrue(ProfileManager.unlockedTitleIds.value.isEmpty())
        assertEquals(0L, RoadmapManager.totalXp.value)
        assertTrue(RoadmapManager.claimedStations.value.isEmpty())
        assertEquals(0L, XpCalculationEngine.creditedTelemetryXp.value)
        assertTrue(KnowledgeGraphManager.state.value.links.isEmpty())
        assertTrue(viewModel.cloudSyncStatus.value is CloudSyncStatus.Error)
        assertFalse(viewModel.isCloudMutationAllowed(emitBlockedMessage = false))

        // Verify Home shows offline empty banner & shimmer skeleton
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_offline_empty_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_shimmer_skeleton").assertIsDisplayed()

        // Tapping a secondary screen (Comparison) shows full-screen route-matched shimmer skeleton
        composeRule.onNodeWithTag("home_comparison_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offline_shimmer_screen_comparison").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_shimmer_back_btn").performClick()
        composeRule.waitForIdle()

        val activeLocale = java.util.Locale.forLanguageTag(viewModel.currentLanguage.value)
        val localizedConfig = android.content.res.Configuration(ctx.resources.configuration).apply {
            setLocale(activeLocale)
        }
        val localizedCtx = ctx.createConfigurationContext(localizedConfig)

        // Navigate to Records -> empty_records_card displays offline title & shimmer list below
        composeRule.onNodeWithTag("home_records_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_lazy_list").performScrollToNode(hasTestTag("empty_records_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_records_card").assertIsDisplayed()
        composeRule.onNodeWithText(localizedCtx.getString(R.string.offline_cloud_mode_title)).assertIsDisplayed()
        composeRule.onNodeWithTag("records_lazy_list").performScrollToNode(hasTestTag("records_shimmer_skeleton"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("records_shimmer_skeleton").assertIsDisplayed()

        // Navigate back Home -> Profile -> placeholder, telemetry shimmer & disabled sync/restore buttons
        composeRule.onNodeWithTag("records_lazy_list").performScrollToNode(hasTestTag("records_back_to_home_btn"))
        composeRule.onNodeWithTag("records_back_to_home_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_avatar_header_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(localizedCtx.getString(R.string.offline_profile_placeholder)).assertIsDisplayed()
        composeRule.onNodeWithTag("profile_shimmer_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_lazy_list").performScrollToNode(hasTestTag("profile_cloud_sync_card"))
        composeRule.onNodeWithTag("profile_lazy_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_sync_now_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_restore_cloud_btn").assertIsNotEnabled()
        composeRule.onNodeWithText(localizedCtx.getString(R.string.offline_cloud_mode_title)).assertIsDisplayed()

        // Recovering online clears offline error and flips isNetworkOnline back on
        composeRule.runOnUiThread {
            viewModel.setNetworkOnlineForTesting(true)
        }
        composeRule.waitUntil(timeoutMillis = 5000) {
            viewModel.isNetworkOnline.value
        }
        assertTrue(viewModel.isCloudMutationAllowed(emitBlockedMessage = false))
    }

    @Test
    fun offlineMutationAttempt_emitsCloudOnlyErrorEvent() {
        enterHomeFromHeatmap()
        val viewModel = ViewModelProvider(composeRule.activity)[IndividualViewModel::class.java]
        composeRule.runOnUiThread {
            viewModel.setNetworkOnlineForTesting(false)
        }
        composeRule.waitUntil(timeoutMillis = 5000) { !viewModel.isNetworkOnline.value }

        val emittedEvent = runBlocking {
            val deferred = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(4_000L) {
                    viewModel.uiEvents.first()
                }
            }
            composeRule.runOnUiThread {
                viewModel.saveCurrentForm {}
            }
            deferred.await()
        }
        assertTrue(emittedEvent is UiEvent.ShowMessage)
    }
}
