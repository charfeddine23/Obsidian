package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.deviations.DeviationsManager
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.local.AppDatabase
import com.example.data.profile.ProfileManager
import com.example.data.remote.CloudSyncStatus
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.screens.HomeCloudSyncVisualState
import com.example.ui.screens.resolveHomeCloudSyncVisualState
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
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class HomeScreenRedesignTest {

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
    fun cloudSyncBadgeResolver_mapsSyncedSyncingAndOfflineStatesAccurately() {
        assertEquals(
            HomeCloudSyncVisualState.SYNCED,
            resolveHomeCloudSyncVisualState(CloudSyncStatus.Synced(syncedAtMillis = 1_000L), isNetworkOnline = true)
        )
        assertEquals(
            HomeCloudSyncVisualState.OFFLINE,
            resolveHomeCloudSyncVisualState(CloudSyncStatus.Synced(syncedAtMillis = 1_000L), isNetworkOnline = false)
        )
        assertEquals(
            HomeCloudSyncVisualState.SYNCING,
            resolveHomeCloudSyncVisualState(CloudSyncStatus.Syncing("Uploading…"), isNetworkOnline = true)
        )
        assertEquals(
            HomeCloudSyncVisualState.OFFLINE,
            resolveHomeCloudSyncVisualState(CloudSyncStatus.Idle, isNetworkOnline = true)
        )
        assertEquals(
            HomeCloudSyncVisualState.OFFLINE,
            resolveHomeCloudSyncVisualState(CloudSyncStatus.Error("Network error"), isNetworkOnline = true)
        )
    }

    @Test
    fun homeRedesign_displaysCenteredProfileHeaderIconOnlyCloudBadgeAndExactCardHierarchy() {
        enterHomeFromHeatmap()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 1. Top bar intact & standalone ROADMAP LEVEL card completely removed
        val topBarBounds = composeRule.onNodeWithTag("top_bar_outer_container").assertIsDisplayed().getBoundsInRoot()
        assertEquals(0, composeRule.onAllNodesWithTag("home_roadmap_level_card").fetchSemanticsNodes().size)

        // 2. Centered Profile Header: large circular avatar -> centered name + icon-only cloud badge -> subtitle -> level progress bar
        val avatarBounds = composeRule.onNodeWithTag("home_profile_avatar").assertIsDisplayed().getBoundsInRoot()
        val nameBounds = composeRule.onNodeWithTag("home_profile_name").assertIsDisplayed().getBoundsInRoot()
        val cloudBadgeNode = composeRule.onNodeWithTag("home_cloud_sync_badge", useUnmergedTree = true).assertIsDisplayed()
        val cloudBadgeBounds = cloudBadgeNode.getBoundsInRoot()
        val subtitleBounds = composeRule.onNodeWithTag("home_profile_subtitle").assertIsDisplayed().getBoundsInRoot()
        val levelBarBounds = composeRule.onNodeWithTag("home_level_progress_bar").assertIsDisplayed().getBoundsInRoot()

        assertTrue("Profile avatar must sit cleanly below TopBar", avatarBounds.top >= topBarBounds.bottom)
        assertTrue(
            "Profile avatar must be prominent (~104-112dp), was width=${avatarBounds.right - avatarBounds.left}",
            (avatarBounds.right - avatarBounds.left) in 100.dp..116.dp
        )
        assertTrue("Name must sit below avatar", nameBounds.top >= avatarBounds.bottom)
        val badgeBesideName = cloudBadgeBounds.left >= nameBounds.right - 2.dp ||
            cloudBadgeBounds.right <= nameBounds.left + 2.dp
        assertTrue(
            "Cloud badge must sit immediately beside name (name=$nameBounds, badge=$cloudBadgeBounds)",
            badgeBesideName
        )
        assertTrue("Subtitle must sit below name", subtitleBounds.top >= nameBounds.bottom)
        assertTrue("Level progress bar must sit below subtitle", levelBarBounds.top >= subtitleBounds.bottom)
        assertEquals(0, composeRule.onAllNodesWithText("Active User", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("مستخدم نشط", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("home_profile_subtitle")
            .assertTextContains(ProfileManager.equippedTitle.value.getLocalizedTitle("ar"), substring = true)

        val expectedRank = DeviationsManager.getDarkRank(FlameManager.flameScore.value, "ar").title
        val rankBounds = composeRule.onNodeWithTag("home_profile_rank").assertIsDisplayed().getBoundsInRoot()
        composeRule.onNodeWithTag("home_profile_rank")
            .assertTextContains(expectedRank, substring = true)
        assertTrue(
            "Rank badge must sit horizontally beside title (title=$subtitleBounds, rank=$rankBounds)",
            rankBounds.top < subtitleBounds.bottom && rankBounds.bottom > subtitleBounds.top
        )
        assertTrue("Level progress bar must sit below rank badge", levelBarBounds.top >= rankBounds.bottom)

        // Verify cloud badge has NO text label (strictly icon-only)
        val cloudBadgeSemantics = cloudBadgeNode.fetchSemanticsNode()
        assertTrue(
            "Cloud badge must be icon-only with no text label",
            !cloudBadgeSemantics.config.contains(SemanticsProperties.Text)
        )

        // Avatar center X matches Home header center X
        val headerBounds = composeRule.onNodeWithTag("home_profile_header").getBoundsInRoot()
        val headerCenterX = (headerBounds.left + headerBounds.right).value / 2f
        val avatarCenterX = (avatarBounds.left + avatarBounds.right).value / 2f
        assertTrue(
            "Avatar must be horizontally centered ($avatarCenterX vs $headerCenterX)",
            abs(avatarCenterX - headerCenterX) <= 2f
        )

        // Level Progress Bar labels
        composeRule.onNodeWithTag("home_roadmap_level_badge", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains("LVL 0 •", substring = true)
        composeRule.onNodeWithTag("home_level_total_xp", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains("XP Total", substring = true)

        // 3. Verify 5-row compact card order fits cleanly on screen with zero overlap against BottomBar
        val flameBounds = composeRule.onNodeWithTag("header_flame_btn").assertIsDisplayed().getBoundsInRoot()
        val dnaBounds = composeRule.onNodeWithTag("dna_header_icon").assertIsDisplayed().getBoundsInRoot()
        val compBounds = composeRule.onNodeWithTag("home_comparison_btn").assertIsDisplayed().getBoundsInRoot()
        val heatmapBounds = composeRule.onNodeWithTag("home_heatmap_card").assertIsDisplayed().getBoundsInRoot()
        val recordsBounds = composeRule.onNodeWithTag("home_records_btn").assertIsDisplayed().getBoundsInRoot()
        val addStrikeBounds = composeRule.onNodeWithTag("home_add_strike_btn").assertIsDisplayed().getBoundsInRoot()
        val kgBounds = composeRule.onNodeWithTag("home_knowledge_graph_btn").assertIsDisplayed().getBoundsInRoot()
        val bottomBarBounds = composeRule.onNodeWithTag("bottom_bar_outer_container").assertIsDisplayed().getBoundsInRoot()

        assertTrue(flameBounds.top >= levelBarBounds.bottom)
        assertTrue(dnaBounds.top >= levelBarBounds.bottom)
        assertTrue(compBounds.top >= flameBounds.bottom)
        assertTrue(heatmapBounds.top >= compBounds.bottom)
        assertTrue(recordsBounds.top >= compBounds.bottom)
        assertTrue(addStrikeBounds.top >= heatmapBounds.bottom)
        assertTrue(addStrikeBounds.top >= recordsBounds.bottom)
        assertTrue("Knowledge Graph card must sit directly beneath Add Strike", kgBounds.top >= addStrikeBounds.bottom)
        assertTrue(
            "Knowledge Graph card bottom (${kgBounds.bottom}) must stay clear above BottomBar (${bottomBarBounds.top})",
            kgBounds.bottom <= bottomBarBounds.top
        )
        assertEquals(0, composeRule.onAllNodesWithText("Hold 2s for start date", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Behavioral Telemetry", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Open Strike Console", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("nodes", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Head-to-Head Metrics", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText(" vs ", substring = true).fetchSemanticsNodes().size)

        // 4. Tapping centered avatar navigates to ProfileScreen
        composeRule.onNodeWithTag("home_profile_avatar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_lazy_list").assertIsDisplayed()
    }

    @Test
    fun homeRedesign_displaysGoogleAccountPhotoInProfileAvatarWhenLinkedAndEnabled() {
        val ctx = composeRule.activity
        ProfileManager.updateGooglePhotoUrl(ctx, "https://lh3.googleusercontent.com/a/home-photo=s96-c")
        ProfileManager.setUseGoogleAccountPhoto(ctx, true)

        enterHomeFromHeatmap()
        composeRule.onNodeWithTag("home_profile_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_profile_google_photo", useUnmergedTree = true).assertIsDisplayed()

        // Disabling Google photo hides the Google photo node and falls back to equipped game avatar
        ProfileManager.setUseGoogleAccountPhoto(ctx, false)
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("home_profile_google_photo", useUnmergedTree = true)
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun profileScreen_removesEditorialHeaderAndInventoryButton_andSavesAccountInfoViaSourceG() {
        enterHomeFromHeatmap()
        composeRule.onNodeWithTag("home_profile_avatar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_lazy_list").assertIsDisplayed()

        // Removed header, back button, and Open Full Inventory button must not be present
        assertEquals(0, composeRule.onAllNodesWithTag("editorial_back_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Profile & Arsenal", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("STRIKER PROFILE & ARSENAL", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Open Full Inventory", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_open_inventory_btn").fetchSemanticsNodes().size)

        // New Edit Account Info button opens AccountInfoScreen backed by Knowledge Graph Source G
        composeRule.onNodeWithTag("profile_edit_account_info_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_info_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("bottom_bar_outer_container").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("account_info_name_input").performScrollTo().performTextReplacement("Striker Alpha")
        composeRule.onNodeWithTag("account_info_notes_input").performScrollTo().performTextReplacement("Source G Hub Updated")
        composeRule.onNodeWithTag("account_info_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_lazy_list").assertIsDisplayed()
        assertEquals("Striker Alpha", KnowledgeGraphManager.state.value.sourceG.name)
        assertEquals("Source G Hub Updated", KnowledgeGraphManager.state.value.sourceG.notes)
        assertEquals("Striker Alpha", ProfileManager.userName.value)
    }
}
