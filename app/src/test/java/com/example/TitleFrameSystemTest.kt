package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.model.StrikeEvent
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
        assertEquals(63, allFrames.size)

        // All frame Arabic and English names must match their corresponding Title names and remain unique & non-blank
        val arNames = allFrames.map { it.frameNameAr }
        val enNames = allFrames.map { it.frameNameEn }
        assertEquals(allFrames.size, arNames.toSet().size)
        assertEquals(allFrames.size, enNames.toSet().size)
        assertTrue(allFrames.all { it.frameNameAr.isNotBlank() && it.frameNameEn.isNotBlank() && it.frameNameFr.isNotBlank() })

        val allRealTitles = ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
        allRealTitles.forEach { title ->
            val spec = TitleFrameCatalog.frameForTitle(title)
            assertEquals("Arabic frame name must match title #${title.id}", title.titleAr, spec.frameNameAr)
            assertEquals("English frame name must match title #${title.id}", title.titleEn, spec.frameNameEn)
            assertEquals("French frame name must match title #${title.id}", title.getLocalizedTitle("fr"), spec.frameNameFr)
        }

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

        // All 6 newly added mythic frames (#106..#111) have MYTHIC_SPECIAL tier and bespoke styles
        assertEquals(FrameOrnamentStyle.ZONE_OVERLORD, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD).style)
        assertEquals(FrameOrnamentStyle.MIDNIGHT_PHANTOM, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM).style)
        assertEquals(FrameOrnamentStyle.PHOENIX_REBORN, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN).style)
        assertEquals(FrameOrnamentStyle.GLACIAL_SOVEREIGN, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN).style)
        assertEquals(FrameOrnamentStyle.VARIETY_STRIKER, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER).style)
        assertEquals(FrameOrnamentStyle.FIRST_STRIKE_APEX, TitleFrameCatalog.frameForTitleId(ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX).style)
        (ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD..ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX).forEach { id ->
            assertEquals(FrameLuxuryTier.MYTHIC_SPECIAL, TitleFrameCatalog.frameForTitleId(id).tier)
        }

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

        // 5. Navigating to Profile preserves clean profile without Equipped Title, Shadow Grip, or Tabs
        composeRule.onNodeWithTag("home_profile_avatar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_lazy_list").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_edit_account_info_btn").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("profile_equipped_title_text").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_active_frame_label").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_tab_avatars").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_tab_titles").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("profile_tab_arsenal").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Shadow Grip", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("قبضة الظل", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun specialSameDayStrikeProgression_unlocks3_4_5StrikerFramesAndRendersDynamicStrikerNameAboveTitle() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        enterHomeFromHeatmap()

        // 3 strikes from "Youssef" today -> unlocks Triple Strike Royal Frame (101) with dynamic name above title
        FlameManager.onStrikeRegistered(
            context = ctx,
            strikeDate = today,
            boost = 2.0,
            personName = "Youssef",
            latestDateBeforeInsert = null,
            strikesToday = listOf(
                StrikeEvent(individualId = 7L, individualName = "Youssef", date = today, count = 3, performanceValue = 2.0)
            ),
            strikeCount = 3
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        assertEquals(ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER, ProfileManager.equippedTitle.value.id)
        composeRule.onNodeWithTag("home_hero_frame_tier_4", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_frame_spec_101", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_equipped_striker_crest")
            .assertIsDisplayed()
            .assertTextContains("Youssef", substring = true)

        // 4 strikes from "Youssef" today -> upgrades to Quadruple Surge winged frame (104)
        FlameManager.onStrikeRegistered(
            context = ctx,
            strikeDate = today,
            boost = 2.0,
            personName = "Youssef",
            latestDateBeforeInsert = today,
            strikesToday = listOf(
                StrikeEvent(individualId = 7L, individualName = "Youssef", date = today, count = 3, performanceValue = 2.0),
                StrikeEvent(individualId = 7L, individualName = "Youssef", date = today, count = 1, performanceValue = 2.0)
            ),
            strikeCount = 1
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER, ProfileManager.equippedTitle.value.id)
        composeRule.onNodeWithTag("home_hero_frame_demonic_wings_104", useUnmergedTree = true).assertIsDisplayed()

        // 5 strikes from "Youssef" today -> upgrades to Penta Cataclysm pinnacle winged frame (105)
        FlameManager.onStrikeRegistered(
            context = ctx,
            strikeDate = today,
            boost = 2.0,
            personName = "Youssef",
            latestDateBeforeInsert = today,
            strikesToday = listOf(
                StrikeEvent(individualId = 7L, individualName = "Youssef", date = today, count = 3, performanceValue = 2.0),
                StrikeEvent(individualId = 7L, individualName = "Youssef", date = today, count = 2, performanceValue = 2.0)
            ),
            strikeCount = 1
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER, ProfileManager.equippedTitle.value.id)
        composeRule.onNodeWithTag("home_hero_frame_demonic_wings_105", useUnmergedTree = true).assertIsDisplayed()

        // Verify Home also keeps displaying dynamic striker name above equipped frame
        composeRule.onNodeWithTag("home_equipped_striker_crest")
            .assertIsDisplayed()
            .assertTextContains("Youssef", substring = true)
    }

    @Test
    fun deflameAndGirl5PressesIn24h_unlockChokedCobraAndMaidensTormentorFrames() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        enterHomeFromHeatmap()

        // Ensure plenty of flame score so 5 presses of each execute cleanly
        FlameManager.setScore(ctx, 500.0)

        // 4 Deflame presses do NOT yet unlock Choked Cobra
        repeat(4) { FlameManager.deflame(ctx) }
        assertFalse(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA))

        // 5th Deflame press within 24h unlocks & equips Choked Cobra (102)
        FlameManager.deflame(ctx)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA))
        assertEquals(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA, ProfileManager.equippedTitle.value.id)
        composeRule.onNodeWithTag("home_hero_frame_choked_cobra_102", useUnmergedTree = true).assertIsDisplayed()

        // 4 Girl presses do NOT yet unlock Maidens' Tormentor
        repeat(4) { FlameManager.girl(ctx) }
        assertFalse(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR))

        // 5th Girl press within 24h unlocks & upgrades to Maidens' Tormentor (103)
        FlameManager.girl(ctx)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR))
        assertEquals(ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR, ProfileManager.equippedTitle.value.id)
        composeRule.onNodeWithTag("home_hero_frame_maidens_tormentor_103", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun lockedTitle_hold10sClaimsPastAchievementAndEquipsFrame() {
        enterHomeFromHeatmap()

        // Locked Choked Cobra (102) is initially locked
        assertFalse(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA))

        composeRule.onNodeWithTag("nav_tab_inventory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_cat_frames").performClick()
        composeRule.waitForIdle()

        val targetCardTag = "inv_frame_card_${ProfileMasterInventory.TITLE_ID_CHOKED_COBRA}"
        composeRule.onNodeWithTag("inv_subpage_frames").performScrollToNode(hasTestTag(targetCardTag))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(targetCardTag).assertIsDisplayed()

        // Hold 1s on locked frame card to open the detail tooltip
        composeRule.onNodeWithTag(targetCardTag).performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(1_200L)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(targetCardTag).performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        val claimBtnTag = "inv_tooltip_hold_claim_btn_${ProfileMasterInventory.TITLE_ID_CHOKED_COBRA}"
        composeRule.onNodeWithTag(claimBtnTag, useUnmergedTree = true).assertIsDisplayed()

        // Short hold (~3 seconds) shows progress UI and does NOT claim early
        composeRule.onNodeWithTag(claimBtnTag, useUnmergedTree = true).performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(3_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(
            "inv_tooltip_hold_claim_progress_${ProfileMasterInventory.TITLE_ID_CHOKED_COBRA}",
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(claimBtnTag, useUnmergedTree = true).performTouchInput {
            up()
        }
        composeRule.waitForIdle()
        assertFalse(
            "Releasing before 10 seconds must keep locked frame locked",
            ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA)
        )

        // Full 10-second continuous hold claims & unlocks the locked frame and auto-equips it
        composeRule.onNodeWithTag(claimBtnTag, useUnmergedTree = true).performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(10_200L)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        assertTrue(
            "Holding locked frame for 10 seconds must unlock it retroactively",
            ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA)
        )
        assertEquals(ProfileMasterInventory.TITLE_ID_CHOKED_COBRA, ProfileManager.equippedTitle.value.id)
    }

    @Test
    fun newMythicFrames_unlockViaRealTriggersAndRenderBespokeHomeFrames() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        enterHomeFromHeatmap()

        // 1. Midnight Phantom (#107): 3 strikes logged in 00:00..03:59
        ProfileManager.recordMidnightWindowStrike(ctx, count = 2, hourOfDay = 2)
        assertFalse(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM))
        ProfileManager.recordMidnightWindowStrike(ctx, count = 1, hourOfDay = 1)
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM))
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_midnight_phantom_107", useUnmergedTree = true).assertIsDisplayed()

        // 2. Multi-Target Sovereign (#110): 5 distinct individuals in 1 calendar day
        val fiveDistinctStrikes = (1..5).map { idx ->
            StrikeEvent(
                individualId = idx.toLong(),
                individualName = "Target $idx",
                date = today,
                count = 1,
                performanceValue = 1.5
            )
        }
        FlameManager.onStrikeRegistered(
            context = ctx,
            strikeDate = today,
            boost = 1.5,
            personName = "Target 5",
            latestDateBeforeInsert = null,
            strikesToday = fiveDistinctStrikes,
            strikeCount = 1
        )
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER))
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_variety_striker_110", useUnmergedTree = true).assertIsDisplayed()

        // 3. Phoenix Reborn (#108): Extreme Overload (6+ strikes) followed by a recovery action
        val sixStrikes = (1..6).map { idx ->
            StrikeEvent(individualId = idx.toLong(), individualName = "Target $idx", date = today, count = 1, performanceValue = 1.5)
        }
        val overloadRes = FlameManager.onStrikeRegistered(
            context = ctx,
            strikeDate = today,
            boost = 1.5,
            personName = "Target 6",
            latestDateBeforeInsert = today,
            strikesToday = sixStrikes,
            strikeCount = 1
        )
        assertEquals("EXTREME_OVERLOAD", overloadRes.ruleApplied)
        assertFalse(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN))

        FlameManager.setScore(ctx, 300.0)
        FlameManager.deflame(ctx)
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN))
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_phoenix_reborn_108", useUnmergedTree = true).assertIsDisplayed()

        // 4. Glacial Sovereign (#109): 10 combined Shield / Cryo-Infusion / Deflame actions
        // 1 deflame + 1 auto-shield (from 5-strike combo above) = 2 so far -> trigger 8 more
        FlameManager.grantManualShield(ctx, count = 4)
        repeat(4) { assertTrue(FlameManager.activateManualShield(ctx)) }
        repeat(4) { FlameManager.deflame(ctx) }
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN))
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_glacial_sovereign_109", useUnmergedTree = true).assertIsDisplayed()

        // 5. Zone Overlord (#106) & First Strike Apex (#111): bespoke Home frame rendering + snapshot persistence
        ProfileManager.unlockChallengeTitle(ctx, ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD)
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_zone_overlord_106", useUnmergedTree = true).assertIsDisplayed()

        ProfileManager.unlockChallengeTitle(ctx, ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX)
        ProfileManager.activateFrame(ctx, ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_frame_first_strike_apex_111", useUnmergedTree = true).assertIsDisplayed()

        val snapshot = ProfileManager.exportSnapshot(ctx)
        assertTrue(snapshot.optInt("glacialControlActionsCount", 0) >= 10)
        assertTrue(snapshot.optInt("midnightStrikeCount", 0) >= 3)
    }

    @Test
    fun zoneOverlordAndFirstStrikeApex_unlockFromEditLocationsAndPinnedFirstStrikes() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = com.example.data.repository.IndividualRepository(db.individualDao(), db.strikeEventDao())

        runBlocking(Dispatchers.IO) {
            val savedIds = (1..5).map { idx ->
                repo.save(
                    com.example.data.model.Individual(
                        fullName = "Mapped Person $idx",
                        type = "M",
                        length = 12.0,
                        width = 10.0,
                        size = 120.0,
                        sScore = 1.0,
                        fScore = 1.0,
                        cScore = 1.0,
                        boost = 2.0,
                        strikeCount = 1,
                        firstStrikeLat = 36.75 + idx * 0.01,
                        firstStrikeLng = 3.05 + idx * 0.01,
                        firstStrikePlaceName = "Zone Pin $idx"
                    )
                )
            }
            val events = savedIds.mapIndexed { idx, indId ->
                val eid = repo.incrementStrike(
                    id = indId,
                    delta = 1,
                    isFirstStrike = true,
                    lat = 36.75 + idx * 0.01,
                    lng = 3.05 + idx * 0.01,
                    placeName = "Spot $idx"
                )
                eid
            }
            // Link 5 locations into a single region "Grand District"
            repo.linkStrikeEventsToRegion(events, "Grand District")
        }

        // ViewModel startup/telemetry scan evaluates map regions and First Strike pins
        com.example.ui.viewmodel.IndividualViewModel(composeRule.activity.application, repo)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD) &&
                ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX)
        }
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD))
        assertTrue(ProfileManager.unlockedTitleIds.value.contains(ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX))
    }

    @Test
    fun accountInfo_selectAndActivateAnyTitle_decoupledFromFrames_displaysOnHome() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ProfileManager.unlockTitle(ctx, 25)
        ProfileManager.unlockChallengeTitle(ctx, ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR)
        enterHomeFromHeatmap()

        // Navigate to Profile -> Account Info via pencil button
        composeRule.onNodeWithTag("home_profile_avatar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_edit_account_info_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_info_screen").assertIsDisplayed()

        // Tap the Choose & Activate Title button to open the dedicated full-screen Titles Manager page
        composeRule.onNodeWithTag("account_info_lazy_list")
            .performScrollToNode(hasTestTag("account_info_open_titles_btn"))
        composeRule.onNodeWithTag("account_info_open_titles_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("titles_manager_screen").assertIsDisplayed()

        // Disable frame to test activating a title without any frame
        composeRule.onNodeWithTag("titles_manager_disable_frame_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, ProfileManager.equippedFrameTitle.value.id)
        composeRule.onNodeWithTag("titles_manager_no_frame_badge").assertIsDisplayed()

        // Activate unlocked Title #1 (even though #103 is stronger) without activating any frame
        composeRule.onNodeWithTag("titles_manager_lazy_list")
            .performScrollToNode(hasTestTag("titles_manager_card_1"))
        composeRule.onNodeWithTag("titles_manager_activate_title_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, ProfileManager.equippedTitle.value.id)
        assertEquals(0, ProfileManager.equippedFrameTitle.value.id)

        // Now activate Maidens' Tormentor (#103) from the dedicated Titles page while keeping Frame disabled
        composeRule.onNodeWithTag("titles_manager_lazy_list")
            .performScrollToNode(hasTestTag("titles_manager_card_${ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR}"))
        composeRule.onNodeWithTag("titles_manager_activate_title_${ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR}")
            .performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR, ProfileManager.equippedTitle.value.id)
        assertEquals(0, ProfileManager.equippedFrameTitle.value.id)

        // Navigate back to Account Info -> Profile -> Home and verify Home displays only the title without Active User and with no frame
        composeRule.onNodeWithTag("titles_manager_lazy_list")
            .performScrollToNode(hasTestTag("titles_manager_back_btn"))
        composeRule.onNodeWithTag("titles_manager_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_info_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("account_info_lazy_list")
            .performScrollToNode(hasTestTag("account_info_back_btn"))
        composeRule.onNodeWithTag("account_info_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_profile_subtitle")
            .assertIsDisplayed()
            .assertTextContains("معذب الفتيات", substring = true)
        assertEquals(0, composeRule.onAllNodesWithText("Active User", substring = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("home_hero_frame_tier_0", useUnmergedTree = true).assertIsDisplayed()
    }
}
