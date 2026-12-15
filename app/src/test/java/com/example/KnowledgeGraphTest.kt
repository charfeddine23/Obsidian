package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.SourceGProfile
import com.example.data.graph.SwapStrikeLink
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.screens.computeCanonicalCurvedMidpoint
import com.example.ui.screens.computeGraphPairEdgeLanes
import com.example.ui.screens.doubleStrikeEdgeKey
import com.example.ui.screens.personLinkEdgeKey
import com.example.ui.screens.swapStrikeEdgeKey
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class KnowledgeGraphTest {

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

    private fun testPerson(id: Long, name: String, type: String): Individual = Individual(
        id = id,
        fullName = name,
        type = type,
        length = 10.0,
        width = 5.0,
        size = 50.0,
        sScore = 10.0,
        fScore = 10.0,
        cScore = 10.0,
        boost = 30.5,
        strikeCount = 2
    )

    @Test
    fun manager_enforcesStrikerToG_andSameCategoryLinks_andPersistsSourceG() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val strikerM = testPerson(1L, "Striker One", "M")
        val strikerTS = testPerson(2L, "Striker Two", "TS")
        val receiverG = testPerson(3L, "Receiver G1", "G")
        val receiverG2 = testPerson(4L, "Receiver G2", "G")
        val strikerM2 = testPerson(5L, "Striker Three", "M")

        // Valid: non-G -> G
        val validLink = KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM, receiverG, label = "Combo", strikeWeight = 3)
        assertNotNull(validLink)

        // Valid: Same category links (G <-> G and M <-> M)
        val sameGLink = KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, receiverG2, label = "Same G", strikeWeight = 2)
        assertNotNull(sameGLink)
        val sameMLink = KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM, strikerM2, label = "Same M", strikeWeight = 4)
        assertNotNull(sameMLink)
        // Updating symmetric same-category link in reverse order updates rather than duplicating
        val sameMLinkUpdated = KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM2, strikerM, label = "Same M Updated", strikeWeight = 5)
        assertNotNull(sameMLinkUpdated)
        assertEquals(sameMLink!!.id, sameMLinkUpdated!!.id)
        assertEquals(1L, sameMLinkUpdated.strikerId)
        assertEquals(5L, sameMLinkUpdated.receiverId)

        // Cross-category & reversed links succeed across ALL categories; self-link is rejected
        val crossLink = KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM, strikerTS, label = "M to TS", strikeWeight = 2)
        assertNotNull(crossLink)
        val reversedGLink = KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, strikerM, label = "G to M", strikeWeight = 1)
        assertNotNull(reversedGLink)
        assertNull(KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, receiverG))

        // Double Strike constraints: two distinct non-G strikers can pair targeting G or Source G
        val dsWithTarget = KnowledgeGraphManager.addOrUpdateDoubleStrike(
            ctx,
            strikerA = strikerTS,
            strikerB = strikerM,
            targetG = receiverG,
            label = "Coordinated",
            strikeCount = 2
        )
        assertNotNull(dsWithTarget)
        assertEquals(1L, dsWithTarget!!.strikerAId)
        assertEquals(2L, dsWithTarget.strikerBId)
        assertEquals(3L, dsWithTarget.targetGId)

        // Double Strike constraints: any category for 2x Strikers, G-only for targetG; reject self-pair & non-G target
        assertNotNull(KnowledgeGraphManager.addOrUpdateDoubleStrike(ctx, strikerM, receiverG2, targetG = receiverG))
        KnowledgeGraphManager.state.value.doubleStrikes
            .firstOrNull { it.strikerAId == 1L && it.strikerBId == 4L }
            ?.let { KnowledgeGraphManager.removeDoubleStrike(ctx, it.id) }
        assertNull(KnowledgeGraphManager.addOrUpdateDoubleStrike(ctx, strikerM, strikerM))
        assertNull(KnowledgeGraphManager.addOrUpdateDoubleStrike(ctx, strikerM, strikerTS, targetG = strikerM))

        // Save Source G profile and test JSON snapshot round-trip
        val savedSource = KnowledgeGraphManager.updateSourceG(
            ctx,
            SourceGProfile(
                name = "Origin G",
                phoneNumber = "0550112233",
                length = 20.0,
                width = 10.0,
                sScore = 40.0,
                fScore = 30.0,
                cScore = 20.0,
                notes = "Central hub target"
            )
        )
        assertEquals(200.0, savedSource.size, 0.01)
        assertEquals(92.0, savedSource.boost, 0.01)

        // Swap constraints: any two distinct individuals can exchange mutual strikes
        val swapLink = KnowledgeGraphManager.addOrUpdateSwapStrike(
            ctx,
            personA = receiverG,
            personB = strikerM,
            label = "Mutual Exchange",
            strikeCount = 2
        )
        assertNotNull(swapLink)
        assertEquals(1L, swapLink!!.personAId)
        assertEquals(3L, swapLink.personBId)
        // Updating symmetric swap in reverse order updates same record without duplicating
        val swapUpdated = KnowledgeGraphManager.addOrUpdateSwapStrike(
            ctx,
            personA = strikerM,
            personB = receiverG,
            label = "Mutual Updated",
            strikeCount = 4
        )
        assertEquals(swapLink.id, swapUpdated!!.id)
        assertNull(KnowledgeGraphManager.addOrUpdateSwapStrike(ctx, strikerM, strikerM))

        val snapshot = KnowledgeGraphManager.exportSnapshot(ctx)
        KnowledgeGraphManager.resetForTesting(ctx)
        KnowledgeGraphManager.restoreSnapshot(ctx, snapshot, replaceExisting = true)

        val restored = KnowledgeGraphManager.state.value
        assertEquals("Origin G", restored.sourceG.name)
        assertEquals("Central hub target", restored.sourceG.notes)
        assertEquals(5, restored.links.size)
        assertTrue(restored.links.any { it.strikerId == 1L && it.receiverId == 3L && it.strikeWeight == 3 })
        assertTrue(restored.links.any { it.strikerId == 3L && it.receiverId == 4L && it.strikeWeight == 2 })
        assertTrue(restored.links.any { it.strikerId == 1L && it.receiverId == 5L && it.strikeWeight == 5 })
        assertTrue(restored.links.any { it.strikerId == 1L && it.receiverId == 2L && it.strikeWeight == 2 })
        assertTrue(restored.links.any { it.strikerId == 3L && it.receiverId == 1L && it.strikeWeight == 1 })
        assertEquals(1, restored.doubleStrikes.size)
        assertEquals(1L, restored.doubleStrikes.first().strikerAId)
        assertEquals(2L, restored.doubleStrikes.first().strikerBId)
        assertEquals(3L, restored.doubleStrikes.first().targetGId)
        assertEquals(2, restored.doubleStrikes.first().strikeCount)
        assertEquals(1, restored.swapStrikes.size)
        assertEquals(1L, restored.swapStrikes.first().personAId)
        assertEquals(3L, restored.swapStrikes.first().personBId)
        assertEquals(4, restored.swapStrikes.first().strikeCount)
    }

    @Test
    fun homeNavigation_opensFullScreenKnowledgeGraph_editsSourceG_linksSameCategory_andDoubleStrike() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val (strikerId, striker2Id, striker3Id, gId) = runBlocking(Dispatchers.IO) {
            val sId = repo.save(
                Individual(
                    fullName = "Karim Striker",
                    type = "TS",
                    length = 12.0,
                    width = 6.0,
                    size = 72.0,
                    sScore = 20.0,
                    fScore = 25.0,
                    cScore = 15.0,
                    boost = 60.72,
                    strikeCount = 3
                )
            )
            val s2Id = repo.save(
                Individual(
                    fullName = "Rami Striker",
                    type = "M",
                    length = 10.0,
                    width = 5.0,
                    size = 50.0,
                    sScore = 18.0,
                    fScore = 20.0,
                    cScore = 12.0,
                    boost = 50.5,
                    strikeCount = 2
                )
            )
            val s3Id = repo.save(
                Individual(
                    fullName = "Sami Peer",
                    type = "M",
                    length = 9.0,
                    width = 5.0,
                    size = 45.0,
                    sScore = 16.0,
                    fScore = 19.0,
                    cScore = 11.0,
                    boost = 46.45,
                    strikeCount = 2
                )
            )
            val rId = repo.save(
                Individual(
                    fullName = "Nadia Target",
                    type = "G",
                    length = 11.0,
                    width = 5.0,
                    size = 55.0,
                    sScore = 15.0,
                    fScore = 15.0,
                    cScore = 15.0,
                    boost = 45.55,
                    strikeCount = 1
                )
            )
            listOf(sId, s2Id, s3Id, rId)
        }

        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        // Scroll Home LazyColumn and open Knowledge Graph
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_knowledge_graph_btn"))
        composeRule.onNodeWithTag("home_knowledge_graph_btn").performClick()
        composeRule.waitForIdle()

        // Verify full-screen Knowledge Graph container with Link, x2 & Swap buttons + Source G node
        composeRule.onNodeWithTag("knowledge_graph_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_graph_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_node_source_g").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_open_double_strike_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_open_swap_dialog_btn").assertIsDisplayed()

        // Verify removed surrounding chrome does NOT exist
        assertTrue(composeRule.onAllNodesWithTag("kg_search_input").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_filter_all").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_filter_g").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_filter_double").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_quick_nodes_row").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_reset_view_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_open_source_g_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("kg_close_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Girl", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Tap Source G node directly to edit its profile
        composeRule.onNodeWithTag("kg_node_source_g").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_source_g_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_source_g_name_input").performTextReplacement("Central Hub G")
        composeRule.onNodeWithTag("kg_source_g_notes_input").performTextReplacement("Struck by all members")
        composeRule.onNodeWithTag("kg_source_g_save_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("Central Hub G", KnowledgeGraphManager.state.value.sourceG.name)
        assertEquals("Struck by all members", KnowledgeGraphManager.state.value.sourceG.notes)

        // Open 4-button Link dialog: Striker starts empty, Create Link is disabled initially
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_link_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_slot_striker").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_slot_receiver").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_link_confirm_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_link_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("kg_open_existing_links_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_slot_x2").assertDoesNotExist()

        // Pick Striker via popup + search bar
        composeRule.onNodeWithTag("kg_slot_striker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_cat_ALL").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_cat_M").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_cat_TS").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_cat_G").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_search_input").performTextReplacement("Karim")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_item_$strikerId").performClick()
        composeRule.waitForIdle()

        // Pick Receiver via popup + search bar
        composeRule.onNodeWithTag("kg_slot_receiver").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_search_input").performTextReplacement("Nadia")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_item_$gId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kg_link_confirm_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(1, KnowledgeGraphManager.state.value.links.size)
        assertTrue(
            KnowledgeGraphManager.state.value.links.any {
                it.strikerId == strikerId && it.receiverId == gId
            }
        )

        // Link any two individuals ignoring categories (TS -> M) via the 4-button Link dialog
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_link_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("kg_slot_striker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_cat_TS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_item_$strikerId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kg_slot_receiver").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_cat_M").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_item_$striker2Id").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kg_link_confirm_btn").performClick()
        composeRule.waitForIdle()

        val linksAfterCross = KnowledgeGraphManager.state.value.links
        assertEquals(2, linksAfterCross.size)
        assertTrue(
            linksAfterCross.any {
                it.strikerId == strikerId && it.receiverId == striker2Id
            }
        )

        // Open Links button inside Link dialog to view existing links and cancel one
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_open_existing_links_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_existing_links_dialog").assertIsDisplayed()
        val linkToCancel = KnowledgeGraphManager.state.value.links.first {
            it.strikerId == strikerId && it.receiverId == striker2Id
        }
        composeRule.onNodeWithTag("kg_remove_link_${linkToCancel.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(1, KnowledgeGraphManager.state.value.links.size)
        composeRule.onNodeWithTag("kg_existing_links_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_link_dialog_close_btn").performClick()
        composeRule.waitForIdle()

        // Open dedicated 4-button x2 dialog from bottom bar:
        // 2x Strikers starts empty (confirm disabled), allows any category; Receiver shows G only
        composeRule.onNodeWithTag("kg_open_double_strike_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_double_strike_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_ds_slot_pair").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_ds_slot_target").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_ds_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("kg_ds_open_existing_btn").assertIsDisplayed()

        // Receiver popup only shows G category + Source G
        composeRule.onNodeWithTag("kg_ds_slot_target").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_item_$gId").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_item_$strikerId").assertDoesNotExist()
        composeRule.onNodeWithTag("kg_picker_item_$gId").performClick()
        composeRule.waitForIdle()

        // 2x Strikers allows choosing any category (e.g., TS + M)
        composeRule.onNodeWithTag("kg_ds_slot_pair").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_pair_counter").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_item_$strikerId").performClick()
        composeRule.onNodeWithTag("kg_picker_item_$striker2Id").performClick()
        composeRule.onNodeWithTag("kg_picker_confirm_pair_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kg_ds_confirm_btn").performClick()
        composeRule.waitForIdle()

        val doubleStrikes = KnowledgeGraphManager.state.value.doubleStrikes
        assertEquals(1, doubleStrikes.size)
        assertEquals(minOf(strikerId, striker2Id), doubleStrikes.first().strikerAId)
        assertEquals(maxOf(strikerId, striker2Id), doubleStrikes.first().strikerBId)
        assertEquals(gId, doubleStrikes.first().targetGId)

        // Open Double Strike Links dialog and verify active double strike is listed
        composeRule.onNodeWithTag("kg_open_double_strike_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_ds_open_existing_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_existing_ds_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_remove_ds_${doubleStrikes.first().id}").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_existing_ds_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_ds_dialog_close_btn").performClick()
        composeRule.waitForIdle()

        // Open Swap dialog from bottom bar and pair two individuals with mutual strikes
        composeRule.onNodeWithTag("kg_open_swap_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_swap_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_swap_slot_pair").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_picker_item_$strikerId").performClick()
        composeRule.onNodeWithTag("kg_picker_item_$gId").performClick()
        composeRule.onNodeWithTag("kg_picker_confirm_pair_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_swap_confirm_btn").performClick()
        composeRule.waitForIdle()

        val swapStrikes = KnowledgeGraphManager.state.value.swapStrikes
        assertEquals(1, swapStrikes.size)
        assertEquals(minOf(strikerId, gId), swapStrikes.first().personAId)
        assertEquals(maxOf(strikerId, gId), swapStrikes.first().personBId)

        // Open Swap Links dialog and verify active swap is listed
        composeRule.onNodeWithTag("kg_open_swap_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_swap_open_existing_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_existing_swap_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_remove_swap_${swapStrikes.first().id}").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_existing_swap_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_swap_dialog_close_btn").performClick()
        composeRule.waitForIdle()

        // Pinch zoom out toward 10% on full-screen canvas and verify controls & 1:1 node dragging remain accurate
        composeRule.onNodeWithTag("knowledge_graph_screen").performTouchInput {
            pinch(
                start0 = Offset(centerX - 180f, centerY),
                end0 = Offset(centerX - 18f, centerY),
                start1 = Offset(centerX + 180f, centerY),
                end1 = Offset(centerX + 18f, centerY)
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_open_double_strike_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_open_swap_dialog_btn").assertIsDisplayed()

        // Drag a zoomed-out node and verify its visual center tracks the finger 1:1 in screen pixels
        val startBounds = composeRule.onNodeWithTag("kg_node_$strikerId").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("kg_node_$strikerId").performTouchInput {
            down(center)
            moveBy(Offset(140f, 80f))
            up()
        }
        composeRule.waitForIdle()
        val endBounds = composeRule.onNodeWithTag("kg_node_$strikerId").fetchSemanticsNode().boundsInRoot
        val movedX = endBounds.center.x - startBounds.center.x
        val movedY = endBounds.center.y - startBounds.center.y
        assertTrue(
            "Expected zoomed drag X ~112..145px, was $movedX",
            movedX in 105f..145f
        )
        assertTrue(
            "Expected zoomed drag Y ~55..85px, was $movedY",
            movedY in 55f..85f
        )

        // Navigate back via system Back button
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun edgeRouting_separatesMultipleLinksBetweenSamePair_acrossReversedLinksDoubleStrikesAndSwap() {
        val linkForward = GraphPersonLink(id = "l_fwd", strikerId = 1L, receiverId = 2L)
        val linkReverse = GraphPersonLink(id = "l_rev", strikerId = 2L, receiverId = 1L)
        val ds1 = DoubleStrikeLink(id = "ds_1", strikerAId = 1L, strikerBId = 2L, targetGId = 3L)
        val ds2 = DoubleStrikeLink(id = "ds_2", strikerAId = 1L, strikerBId = 2L, targetGId = 4L)
        val swap = SwapStrikeLink(id = "sw_1", personAId = 1L, personBId = 2L)

        val lanes = computeGraphPairEdgeLanes(
            links = listOf(linkForward, linkReverse),
            doubleStrikes = listOf(ds1, ds2),
            swapStrikes = listOf(swap)
        )

        val laneValues = listOf(
            lanes.getValue(personLinkEdgeKey(linkForward.id)),
            lanes.getValue(personLinkEdgeKey(linkReverse.id)),
            lanes.getValue(doubleStrikeEdgeKey(ds1.id)),
            lanes.getValue(doubleStrikeEdgeKey(ds2.id)),
            lanes.getValue(swapStrikeEdgeKey(swap.id))
        ).sorted()

        assertEquals(listOf(-160f, -80f, 0f, 80f, 160f), laneValues)

        val pos1 = Offset(100f, 200f)
        val pos2 = Offset(400f, 320f)
        // Reversed link passes (pos2, pos1, 2L, 1L) — canonical geometry must prevent sign cancellation
        val midpoints = listOf(
            computeCanonicalCurvedMidpoint(pos1, pos2, 1L, 2L, lanes.getValue(personLinkEdgeKey(linkForward.id))),
            computeCanonicalCurvedMidpoint(pos2, pos1, 2L, 1L, lanes.getValue(personLinkEdgeKey(linkReverse.id))),
            computeCanonicalCurvedMidpoint(pos1, pos2, 1L, 2L, lanes.getValue(doubleStrikeEdgeKey(ds1.id))),
            computeCanonicalCurvedMidpoint(pos1, pos2, 1L, 2L, lanes.getValue(doubleStrikeEdgeKey(ds2.id))),
            computeCanonicalCurvedMidpoint(pos1, pos2, 1L, 2L, lanes.getValue(swapStrikeEdgeKey(swap.id)))
        )

        for (i in midpoints.indices) {
            for (j in i + 1 until midpoints.size) {
                val dist = hypot(midpoints[i].x - midpoints[j].x, midpoints[i].y - midpoints[j].y)
                assertTrue("Expected edge midpoints $i and $j separated >= 39f, got $dist", dist >= 39f)
            }
        }
    }

    @Test
    fun multiLinkSamePair_displaysSeparatedDoubleStrikeAndSwapBadgesOnGraph() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val (id1, id2, idG) = runBlocking(Dispatchers.IO) {
            val a = repo.save(testPerson(0L, "Alpha M", "M"))
            val b = repo.save(testPerson(0L, "Beta TS", "TS"))
            val g = repo.save(testPerson(0L, "Gamma G", "G"))
            listOf(a, b, g)
        }

        val p1 = testPerson(id1, "Alpha M", "M")
        val p2 = testPerson(id2, "Beta TS", "TS")
        val pG = testPerson(idG, "Gamma G", "G")

        assertNotNull(KnowledgeGraphManager.addOrUpdateLink(ctx, p1, p2, label = "Fwd", strikeWeight = 1))
        assertNotNull(KnowledgeGraphManager.addOrUpdateLink(ctx, p2, p1, label = "Rev", strikeWeight = 1))
        assertNotNull(KnowledgeGraphManager.addOrUpdateDoubleStrike(ctx, p1, p2, targetG = pG, label = "Combo"))
        assertNotNull(KnowledgeGraphManager.addOrUpdateSwapStrike(ctx, p1, p2, label = "Swap"))

        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_knowledge_graph_btn"))
        composeRule.onNodeWithTag("home_knowledge_graph_btn").performClick()
        composeRule.waitForIdle()

        val minId = minOf(id1, id2)
        val maxId = maxOf(id1, id2)
        val dsBadge = composeRule.onNodeWithTag("kg_ds_badge_${minId}_${maxId}")
        val swapBadge = composeRule.onNodeWithTag("kg_swap_badge_${minId}_${maxId}")

        dsBadge.assertIsDisplayed()
        swapBadge.assertIsDisplayed()

        val dsCenter = dsBadge.fetchSemanticsNode().boundsInRoot.center
        val swapCenter = swapBadge.fetchSemanticsNode().boundsInRoot.center
        val badgeDistance = hypot(dsCenter.x - swapCenter.x, dsCenter.y - swapCenter.y)
        assertTrue(
            "Expected x2 and Swap badges on same pair to not overlap (dist >= 40px), got $badgeDistance",
            badgeDistance >= 40f
        )
    }
}
