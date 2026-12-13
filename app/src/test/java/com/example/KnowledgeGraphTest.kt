package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.SourceGProfile
import com.example.data.local.AppDatabase
import com.example.data.model.Individual
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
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
    fun manager_enforcesStrikerNonG_to_GReceiverConstraint_andPersistsSourceG() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val strikerM = testPerson(1L, "Striker One", "M")
        val strikerTS = testPerson(2L, "Striker Two", "TS")
        val receiverG = testPerson(3L, "Receiver G1", "G")
        val receiverG2 = testPerson(4L, "Receiver G2", "G")

        // Valid: non-G -> G
        val validLink = KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM, receiverG, label = "Combo", strikeWeight = 3)
        assertNotNull(validLink)

        // Invalid: G -> G, M -> M, G -> M, self-link
        assertNull(KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, receiverG2))
        assertNull(KnowledgeGraphManager.addOrUpdateLink(ctx, strikerM, strikerTS))
        assertNull(KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, strikerM))
        assertNull(KnowledgeGraphManager.addOrUpdateLink(ctx, receiverG, receiverG))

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

        val snapshot = KnowledgeGraphManager.exportSnapshot(ctx)
        KnowledgeGraphManager.resetForTesting(ctx)
        KnowledgeGraphManager.restoreSnapshot(ctx, snapshot, replaceExisting = true)

        val restored = KnowledgeGraphManager.state.value
        assertEquals("Origin G", restored.sourceG.name)
        assertEquals("Central hub target", restored.sourceG.notes)
        assertEquals(1, restored.links.size)
        assertEquals(1L, restored.links.first().strikerId)
        assertEquals(3L, restored.links.first().receiverId)
        assertEquals(3, restored.links.first().strikeWeight)
    }

    @Test
    fun homeNavigation_opensKnowledgeGraph_editsSourceG_andLinksStrikerToG() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(ctx)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())

        val (strikerId, gId) = runBlocking(Dispatchers.IO) {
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
            sId to rId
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

        // Verify Knowledge Graph UI is visible with Source G & Category G filter (NOT Girl)
        composeRule.onNodeWithTag("knowledge_graph_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_node_source_g").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_filter_g").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_filter_g").assertTextContains("G (1)")
        assertTrue(composeRule.onAllNodesWithText("Girl", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Open Source G editor and save info
        composeRule.onNodeWithTag("kg_open_source_g_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_source_g_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_source_g_name_input").performTextReplacement("Central Hub G")
        composeRule.onNodeWithTag("kg_source_g_notes_input").performTextReplacement("Struck by all members")
        composeRule.onNodeWithTag("kg_source_g_save_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("Central Hub G", KnowledgeGraphManager.state.value.sourceG.name)
        assertEquals("Struck by all members", KnowledgeGraphManager.state.value.sourceG.notes)

        // Open Link Striker -> G dialog and create link
        composeRule.onNodeWithTag("kg_open_link_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kg_link_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kg_pick_striker_$strikerId").performClick()
        composeRule.onNodeWithTag("kg_pick_receiver_$gId").performClick()
        composeRule.onNodeWithTag("kg_link_confirm_btn").performClick()
        composeRule.waitForIdle()

        val links = KnowledgeGraphManager.state.value.links
        assertEquals(1, links.size)
        assertEquals(strikerId, links.first().strikerId)
        assertEquals(gId, links.first().receiverId)

        // Close Knowledge Graph back to Home
        composeRule.onNodeWithTag("kg_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }
}
