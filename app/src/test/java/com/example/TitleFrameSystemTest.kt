package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.profile.FrameLuxuryTier
import com.example.data.profile.FrameOrnamentStyle
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleFrameCatalog
import com.example.data.profile.TitleRarity
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class TitleFrameSystemTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) = resetAll()
        override fun finished(description: Description) = resetAll()

        private fun resetAll() {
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

    private fun enterHomeFromHeatmap() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun titleFrameCatalog_assignsUniqueProgressiveFrameForEveryTitle() {
        val allFrames = TitleFrameCatalog.allDefinedFrames()
        assertEquals(52, allFrames.size)

        // All frame Arabic and English names must be unique and non-blank
        val arNames = allFrames.map { it.frameNameAr }
        val enNames = allFrames.map { it.frameNameEn }
        assertEquals(allFrames.size, arNames.toSet().size)
        assertEquals(allFrames.size, enNames.toSet().size)
        assertTrue(allFrames.all { it.frameNameAr.isNotBlank() && it.frameNameEn.isNotBlank() && it.frameNameFr.isNotBlank() })

        // Verify strict luxury tier progression from Common (#1) -> Milestone Peak (#100)
        assertEquals(FrameLuxuryTier.NONE, TitleFrameCatalog.frameForTitleId(0).tier)
        assertEquals(FrameLuxuryTier.ORDINARY, TitleFrameCatalog.frameForTitleId(1).tier)
        assertEquals(FrameLuxuryTier.REFINED, TitleFrameCatalog.frameForTitleId(15).tier)
        assertEquals(FrameLuxuryTier.PRISM, TitleFrameCatalog.frameForTitleId(25).tier)
        assertEquals(FrameLuxuryTier.IMPERIAL, TitleFrameCatalog.frameForTitleId(45).tier)

        // Apex titles #50 & #100 unlock animated demonic wings
        val frame50 = TitleFrameCatalog.frameForTitleId(50)
        val frame100 = TitleFrameCatalog.frameForTitleId(100)
        assertEquals(FrameLuxuryTier.DEMONIC_WINGS, frame50.tier)
        assertEquals(FrameOrnamentStyle.ABYSSAL_DEMON_WINGS, frame50.style)
        assertTrue(frame50.hasAnimatedDemonicWings)

        assertEquals(FrameLuxuryTier.DEMONIC_WINGS, frame100.tier)
        assertEquals(FrameOrnamentStyle.HELLFIRE_DEMON_WINGS, frame100.style)
        assertTrue(frame100.hasAnimatedDemonicWings)

        // Lower rarity frames must NOT have demonic wings
        ProfileMasterInventory.MASTER_TITLES
            .filter { it.rarity != TitleRarity.ULTIMATE }
            .forEach { lower ->
                assertFalse("Lower title ${lower.id} must not have demonic wings", TitleFrameCatalog.frameForTitle(lower).hasAnimatedDemonicWings)
            }
    }

    @Test
    fun homeAndProfile_autoActivateStrongestTitleFrameThroughDemonicWings_preservingLayoutBounds() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        enterHomeFromHeatmap()

        // 1. Starter Title #1 renders Ordinary Tier 1 frame
        composeRule.onNodeWithTag("home_profile_avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_frame_tier_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_frame_spec_1", useUnmergedTree = true).assertIsDisplayed()

        // 2. Unlocking Rare Title #25 automatically upgrades the frame to Prism Tier 3
        ProfileManager.unlockTitle(ctx, 25)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_tier_3", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_frame_spec_25", useUnmergedTree = true).assertIsDisplayed()

        // 3. Unlocking Ultimate Title #50 automatically activates Animated Demonic Wings
        ProfileManager.unlockTitle(ctx, 50)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_demonic_wings_50", useUnmergedTree = true).assertIsDisplayed()

        // 4. Unlocking Milestone Peak Title #100 upgrades to Hellfire Sovereign Demon Wings
        ProfileManager.checkMilestonePeakUnlock(ctx, 20_000.0, 20_000.0)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_demonic_wings_100", useUnmergedTree = true).assertIsDisplayed()

        // Home avatar layout bounds must stay strictly preserved
        val topBarBounds = composeRule.onNodeWithTag("top_bar_outer_container").getBoundsInRoot()
        val avatarBounds = composeRule.onNodeWithTag("home_profile_avatar").getBoundsInRoot()
        assertTrue(avatarBounds.top >= topBarBounds.bottom)
        assertTrue((avatarBounds.right - avatarBounds.left) in 100.dp..116.dp)

        // 5. Navigating to Profile displays the active frame label and preview badge
        composeRule.onNodeWithTag("home_profile_avatar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_active_frame_label", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains("أجنحة سيد الجمر", substring = true)
    }
}
