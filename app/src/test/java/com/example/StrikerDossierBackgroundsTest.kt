package com.example

import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.SwapStrikeLink
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.evaluateStrikerDossierBackgrounds
import com.example.ui.components.evaluateStrikerDossierProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrikerDossierBackgroundsTest {

    private fun baseIndividual(
        id: Long = 1L,
        size: Double = 100.0,
        strikeCount: Int = 10,
        sTags: String = "",
        cTags: String = "",
        fTags: String = ""
    ) = Individual(
        id = id,
        fullName = "Striker $id",
        type = "M",
        length = 10.0,
        width = size / 10.0,
        size = size,
        sScore = 1.0,
        fScore = 1.0,
        cScore = 1.0,
        boost = 4.0,
        strikeCount = strikeCount,
        sTags = sTags,
        cTags = cTags,
        fTags = fTags
    )

    @Test
    fun noConditionsMet_returnsEmpty() {
        val result = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(size = 200.0, strikeCount = 60, fTags = "DGS,LGR"),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", timestamp = 1_000L, date = "2026-12-01", time = "10:00:00"),
                StrikeEvent(id = 2, individualId = 1, individualName = "S1", timestamp = 90_000_000L, date = "2026-12-02", time = "11:00:00")
            ),
            doubleStrikes = emptyList()
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun tripleStriker_unlockedBySingleCount3OrNormalizedSameMomentBurst() {
        val direct = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", count = 3, timestamp = 1_000_000L, strikeType = "Quick +3")
            ),
            doubleStrikes = emptyList()
        )
        assertTrue(StrikerDossierBackground.TRIPLE_STRIKER in direct)
        assertTrue(StrikerDossierBackground.LAZY_TRIPLE_STRIKER in direct)

        val normalized = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", count = 1, timestamp = 1_000_000L, date = "2026-12-01", time = "12:00:00"),
                StrikeEvent(id = 2, individualId = 1, individualName = "S1", count = 1, timestamp = 1_000_001L, date = "2026-12-01", time = "12:00:00"),
                StrikeEvent(id = 3, individualId = 1, individualName = "S1", count = 1, timestamp = 1_000_002L, date = "2026-12-01", time = "12:00:00")
            ),
            doubleStrikes = emptyList()
        )
        assertTrue(StrikerDossierBackground.TRIPLE_STRIKER in normalized)

        val historical = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", count = 5, timestamp = 1_000_000L, strikeType = "Historical Entry")
            ),
            doubleStrikes = emptyList()
        )
        assertFalse(StrikerDossierBackground.TRIPLE_STRIKER in historical)
        assertFalse(StrikerDossierBackground.LAZY_TRIPLE_STRIKER in historical)
    }

    @Test
    fun lazyTripleStriker_unlockedBy3StrikesWithin24HoursOnly() {
        val base = 1_765_000_000_000L
        val within24h = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", timestamp = base, date = "2026-12-01", time = "01:00:00"),
                StrikeEvent(id = 2, individualId = 1, individualName = "S1", timestamp = base + 3_600_000L, date = "2026-12-01", time = "02:00:00"),
                StrikeEvent(id = 3, individualId = 1, individualName = "S1", timestamp = base + 86_000_000L, date = "2026-12-02", time = "00:53:20")
            ),
            doubleStrikes = emptyList()
        )
        assertTrue(StrikerDossierBackground.LAZY_TRIPLE_STRIKER in within24h)
        assertFalse(StrikerDossierBackground.TRIPLE_STRIKER in within24h)

        val outside24h = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1, individualName = "S1", timestamp = base, date = "2026-12-01", time = "01:00:00"),
                StrikeEvent(id = 2, individualId = 1, individualName = "S1", timestamp = base + 40_000_000L, date = "2026-12-01", time = "12:00:00"),
                StrikeEvent(id = 3, individualId = 1, individualName = "S1", timestamp = base + 87_000_000L, date = "2026-12-02", time = "01:10:00")
            ),
            doubleStrikes = emptyList()
        )
        assertFalse(StrikerDossierBackground.LAZY_TRIPLE_STRIKER in outside24h)
    }

    @Test
    fun sizeThresholds_cobraAndAnaconda() {
        val exact200 = evaluateStrikerDossierBackgrounds(baseIndividual(size = 200.0), emptyList(), emptyList())
        assertFalse(StrikerDossierBackground.COBRA in exact200)
        assertFalse(StrikerDossierBackground.ANACONDA in exact200)

        val cobra = evaluateStrikerDossierBackgrounds(baseIndividual(size = 200.1), emptyList(), emptyList())
        assertTrue(StrikerDossierBackground.COBRA in cobra)
        assertFalse(StrikerDossierBackground.ANACONDA in cobra)

        val anaconda = evaluateStrikerDossierBackgrounds(baseIndividual(size = 250.1), emptyList(), emptyList())
        assertTrue(StrikerDossierBackground.ANACONDA in anaconda)
        assertTrue(StrikerDossierBackground.COBRA in anaconda)
        assertEquals(StrikerDossierBackground.ANACONDA, anaconda.first())
    }

    @Test
    fun knowledgeGraph_swapPartnerAndNetworkHubDeduplicatePeers() {
        val person = baseIndividual(id = 7L)

        // Two distinct peers across three links (peer 9 appears in both double and swap) -> Hub stays locked
        val twoPeers = evaluateStrikerDossierProgress(
            individual = person,
            strikeEvents = emptyList(),
            doubleStrikes = listOf(DoubleStrikeLink(id = "ds1", strikerAId = 7L, strikerBId = 9L)),
            swapStrikes = listOf(SwapStrikeLink(id = "sw1", personAId = 9L, personBId = 7L)),
            graphLinks = listOf(GraphPersonLink(id = "gl1", strikerId = 7L, receiverId = 12L))
        )
        val swapItem = twoPeers.first { it.background == StrikerDossierBackground.SWAP_PARTNER }
        val hubTwo = twoPeers.first { it.background == StrikerDossierBackground.NETWORK_HUB }
        assertTrue(swapItem.unlocked)
        assertFalse(hubTwo.unlocked)
        assertEquals(2, hubTwo.current)
        assertEquals(3, hubTwo.target)

        // Add third distinct peer -> Hub unlocks
        val threePeers = evaluateStrikerDossierBackgrounds(
            individual = person,
            strikeEvents = emptyList(),
            doubleStrikes = listOf(DoubleStrikeLink(id = "ds1", strikerAId = 7L, strikerBId = 9L)),
            swapStrikes = listOf(SwapStrikeLink(id = "sw1", personAId = 9L, personBId = 7L)),
            graphLinks = listOf(
                GraphPersonLink(id = "gl1", strikerId = 7L, receiverId = 12L),
                GraphPersonLink(id = "gl2", strikerId = 15L, receiverId = 7L)
            )
        )
        assertEquals(
            listOf(
                StrikerDossierBackground.NETWORK_HUB,
                StrikerDossierBackground.SWAP_PARTNER,
                StrikerDossierBackground.COLLABORATOR
            ),
            threePeers
        )
    }

    @Test
    fun completeLegend_requiresAllScoreCategories_andSortsAllTenByPrestige() {
        val allS = Individual.S_SCORE_BUTTONS.joinToString(",")
        val allC = Individual.C_SCORE_BUTTONS.joinToString(",")
        val allF = Individual.F_SCORE_BUTTONS.joinToString(",")
        val missingOneS = Individual.S_SCORE_BUTTONS.dropLast(1).joinToString(",")

        val almostLegend = evaluateStrikerDossierProgress(
            individual = baseIndividual(id = 7L, sTags = missingOneS, cTags = allC, fTags = allF),
            strikeEvents = emptyList(),
            doubleStrikes = emptyList()
        )
        val almostItem = almostLegend.first { it.background == StrikerDossierBackground.COMPLETE_LEGEND }
        assertFalse(almostItem.unlocked)
        assertEquals(
            Individual.S_SCORE_BUTTONS.size + Individual.C_SCORE_BUTTONS.size + Individual.F_SCORE_BUTTONS.size - 1,
            almostItem.current
        )

        val base = 1_765_000_000_000L
        val allUnlocked = evaluateStrikerDossierBackgrounds(
            individual = baseIndividual(
                id = 7L,
                size = 260.0,
                strikeCount = 61,
                sTags = allS,
                cTags = allC,
                fTags = allF
            ),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 7L, individualName = "S7", count = 3, timestamp = base, strikeType = "Quick +3")
            ),
            doubleStrikes = listOf(DoubleStrikeLink(id = "ds1", strikerAId = 7L, strikerBId = 9L)),
            swapStrikes = listOf(SwapStrikeLink(id = "sw1", personAId = 7L, personBId = 10L)),
            graphLinks = listOf(GraphPersonLink(id = "gl1", strikerId = 7L, receiverId = 11L))
        )
        assertEquals(
            listOf(
                StrikerDossierBackground.COMPLETE_LEGEND,
                StrikerDossierBackground.PREGNANT_MAKER,
                StrikerDossierBackground.ANACONDA,
                StrikerDossierBackground.HUSBAND,
                StrikerDossierBackground.COBRA,
                StrikerDossierBackground.NETWORK_HUB,
                StrikerDossierBackground.SWAP_PARTNER,
                StrikerDossierBackground.COLLABORATOR,
                StrikerDossierBackground.TRIPLE_STRIKER,
                StrikerDossierBackground.LAZY_TRIPLE_STRIKER
            ),
            allUnlocked
        )
    }

    @Test
    fun evaluateStrikerDossierProgress_returnsAllTenWithClampedFractions() {
        val progress = evaluateStrikerDossierProgress(
            individual = baseIndividual(size = 100.0, strikeCount = 30, fTags = "DGS,LGR,SBS"),
            strikeEvents = listOf(
                StrikeEvent(id = 1, individualId = 1L, individualName = "S1", timestamp = 1_000_000L, date = "2026-12-01", time = "10:00:00"),
                StrikeEvent(id = 2, individualId = 1L, individualName = "S1", timestamp = 5_000_000L, date = "2026-12-01", time = "11:06:40")
            ),
            doubleStrikes = emptyList()
        )
        assertEquals(10, progress.size)
        assertTrue(progress.all { it.progressFraction in 0f..1f })

        val lazyItem = progress.first { it.background == StrikerDossierBackground.LAZY_TRIPLE_STRIKER }
        assertEquals(2, lazyItem.current)
        assertEquals(3, lazyItem.target)
        assertEquals("2 / 3", lazyItem.counterLabel())

        val fItem = progress.first { it.background == StrikerDossierBackground.PREGNANT_MAKER }
        assertEquals(3, fItem.current)
        assertEquals(Individual.F_SCORE_BUTTONS.size, fItem.target)
    }

    @Test
    fun resolveActive_honorsUnlockedManualSelection_andFallsBackWhenLocked() {
        val unlocked = listOf(
            StrikerDossierBackground.ANACONDA,
            StrikerDossierBackground.COBRA,
            StrikerDossierBackground.COLLABORATOR
        )
        assertEquals(
            StrikerDossierBackground.COBRA,
            com.example.data.profile.StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = unlocked,
                manualSelection = StrikerDossierBackground.COBRA
            )
        )
        assertEquals(
            StrikerDossierBackground.ANACONDA,
            com.example.data.profile.StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = unlocked,
                manualSelection = StrikerDossierBackground.COMPLETE_LEGEND
            )
        )
        assertEquals(
            null,
            com.example.data.profile.StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = emptyList(),
                manualSelection = StrikerDossierBackground.COBRA
            )
        )
    }
}
