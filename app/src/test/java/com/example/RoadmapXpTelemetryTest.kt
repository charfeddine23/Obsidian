package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameLogEntry
import com.example.data.flame.FlameManager
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.TaskStatus
import com.example.data.roadmap.XpCalculationEngine
import com.example.data.roadmap.XpSourceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapXpTelemetryTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        resetRoadmapEngineTestState(app)
    }

    @Test
    fun testXpCalculationEngineActionRulesAndSizeBonus() {
        assertEquals(0L, RoadmapManager.totalXp.value)
        assertEquals(0L, XpCalculationEngine.creditedTelemetryXp.value)

        // 1. Deflame Action: +20 XP per tap
        FlameManager.setScore(app, 500.0)
        FlameManager.deflame(app, 3.0)
        assertEquals(20L, RoadmapManager.totalXp.value)
        assertEquals(20L, XpCalculationEngine.creditedTelemetryXp.value)

        // 2. Girl Action: +50 XP per tap
        FlameManager.girl(app, 3.0)
        assertEquals(70L, RoadmapManager.totalXp.value)
        assertEquals(70L, XpCalculationEngine.creditedTelemetryXp.value)

        // 3. Strike Recorded: +100 XP per single strike (and scaled for batch strikes) on live today
        val liveToday = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = liveToday,
            boost = 90.0,
            personName = "Target A",
            latestDateBeforeInsert = null,
            strikesToday = emptyList(),
            strikeCount = 1
        )
        assertEquals(170L, RoadmapManager.totalXp.value)

        FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = liveToday,
            boost = 90.0,
            personName = "Target B",
            latestDateBeforeInsert = null,
            strikesToday = emptyList(),
            strikeCount = 3
        )
        assertEquals(470L, RoadmapManager.totalXp.value)

        // 4. New Person Added (Size <= 200 -> +500 XP strictly, NO bonus at exact 200.0)
        assertEquals(500L, XpCalculationEngine.calculatePersonAdditionXp(200.0))
        XpCalculationEngine.onNewPersonAdded(app, 200.0)
        assertEquals(970L, RoadmapManager.totalXp.value)

        // 5. New Person Added (Size > 200 -> +500 base + 1,000 bonus = +1,500 XP total)
        assertEquals(1500L, XpCalculationEngine.calculatePersonAdditionXp(200.1))
        XpCalculationEngine.onNewPersonAdded(app, 300.0)
        assertEquals(2470L, RoadmapManager.totalXp.value)
        assertEquals(2470L, XpCalculationEngine.creditedTelemetryXp.value)
    }

    @Test
    fun testXpCalculationEngineRetroactiveStartDateScanAndIdempotency() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val trackingStartDate = sdf.format(startCal.time) // 2026-11-10
        val beforeStartMillis = startCal.timeInMillis - 86_400_000L // 2026-11-09
        val onStartMillis = startCal.timeInMillis + 3_600_000L // 2026-11-10 01:00
        val afterStartMillis = startCal.timeInMillis + 2 * 86_400_000L // 2026-11-12

        val flameLogs = listOf(
            FlameLogEntry(id = 1, timestamp = beforeStartMillis, title = "Old Deflame", change = -3.0, resultingScore = 97.0, reason = "DEFLAME"),
            FlameLogEntry(id = 2, timestamp = onStartMillis, title = "Valid Deflame 1", change = -3.0, resultingScore = 94.0, reason = "DEFLAME"),
            FlameLogEntry(id = 3, timestamp = afterStartMillis, title = "Valid Deflame 2", change = -3.0, resultingScore = 91.0, reason = "DEFLAME"),
            FlameLogEntry(id = 4, timestamp = beforeStartMillis, title = "Old Girl", change = -3.0, resultingScore = 88.0, reason = "GIRL"),
            FlameLogEntry(id = 5, timestamp = afterStartMillis, title = "Valid Girl", change = -3.0, resultingScore = 85.0, reason = "GIRL"),
            FlameLogEntry(id = 6, timestamp = afterStartMillis, title = "Inactivity", change = 50.0, resultingScore = 135.0, reason = "INACTIVITY")
        )

        val strikeEvents = listOf(
            StrikeEvent(id = 10, individualId = 1, individualName = "A", year = 2026, date = "2026-11-08", time = "12:00:00", count = 5, strikeType = "Strike", performanceValue = 80.0),
            StrikeEvent(id = 11, individualId = 1, individualName = "A", year = 2026, date = "2026-11-10", time = "12:00:00", count = 1, strikeType = "Strike", performanceValue = 80.0),
            StrikeEvent(id = 12, individualId = 2, individualName = "B", year = 2026, date = "2026-11-14", time = "15:00:00", count = 2, strikeType = "Strike", performanceValue = 90.0)
        )

        val individuals = listOf(
            Individual(id = 1, fullName = "Old Person", type = "M", length = 25.0, width = 12.0, size = 300.0, sScore = 80.0, fScore = 80.0, cScore = 80.0, boost = 85.0, updatedAt = beforeStartMillis),
            Individual(id = 2, fullName = "Standard New Person", type = "M", length = 20.0, width = 10.0, size = 200.0, sScore = 80.0, fScore = 80.0, cScore = 80.0, boost = 85.0, updatedAt = onStartMillis),
            Individual(id = 3, fullName = "Bonus Size Person", type = "FG", length = 25.0, width = 10.0, size = 250.0, sScore = 80.0, fScore = 80.0, cScore = 80.0, boost = 85.0, updatedAt = afterStartMillis)
        )

        // Expected from >= 2026-11-10:
        // 2 Deflames (40) + 1 Girl (50) + 3 Strikes (300) + 2 Persons base (1000) + 1 Large Size Bonus >200 (1000) = 2,390 XP
        val breakdown1 = XpCalculationEngine.syncRetroactiveTelemetry(
            context = app,
            trackingStartDate = trackingStartDate,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            recalculateExact = false
        )
        assertEquals(2, breakdown1.deflameCount)
        assertEquals(1, breakdown1.girlCount)
        assertEquals(3, breakdown1.strikeCount)
        assertEquals(2, breakdown1.personCount)
        assertEquals(1, breakdown1.largePersonBonusCount)
        assertEquals(2390L, breakdown1.totalTelemetryXp)
        assertEquals(2390L, breakdown1.deltaCreditedXp)
        assertEquals(2390L, RoadmapManager.totalXp.value)
        val unlockedLevel = XpCalculationEngine.calculateLevelForXp(RoadmapManager.totalXp.value)
        assertEquals(1, unlockedLevel)
        assertTrue(RoadmapManager.totalXp.value >= XpCalculationEngine.getCumulativeXpForLevel(unlockedLevel))
        assertTrue(RoadmapManager.totalXp.value < XpCalculationEngine.getCumulativeXpForLevel(unlockedLevel + 1))

        // Idempotency check: repeating sync must award +0 delta and never double-count
        val breakdown2 = XpCalculationEngine.syncRetroactiveTelemetry(
            context = app,
            trackingStartDate = trackingStartDate,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            recalculateExact = false
        )
        assertEquals(0L, breakdown2.deltaCreditedXp)
        assertEquals(2390L, RoadmapManager.totalXp.value)

        // Moving start date forward to 2026-11-12 with recalculateExact = true reconciles cleanly:
        // Only: 1 Deflame (20) + 1 Girl (50) + 2 Strikes (200) + 1 Large Person (1500) = 1,770 XP
        val earlierAdjusted = XpCalculationEngine.syncRetroactiveTelemetry(
            context = app,
            trackingStartDate = "2026-11-12",
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            recalculateExact = true
        )
        assertEquals(1770L, earlierAdjusted.totalTelemetryXp)
        assertEquals(-620L, earlierAdjusted.deltaCreditedXp)
        assertEquals(1770L, RoadmapManager.totalXp.value)
    }

    @Test
    fun testShieldStationRewardsDepositToInventoryWithoutAutoActivating() {
        val s7Cumulative = TaskPools.getCumulativeXpForStation(7)
        RoadmapManager.addXp(app, s7Cumulative)

        // Reaching Station 7 XP must NOT auto-claim any station or activate any shield
        assertTrue(RoadmapManager.claimedStations.value.isEmpty())
        assertFalse(FlameManager.isStreakShieldActive.value)
        assertEquals(0, FlameManager.available1DayShields.value)
        assertEquals(0, FlameManager.available48hShields.value)
        assertEquals(0, FlameManager.availableManualShields.value)

        // Claim Station 1 (24h shield), Station 4 (48h shield), Station 7 (72h shield)
        assertNotNull(RoadmapManager.claimStationReward(app, 1))
        assertEquals(1, FlameManager.available1DayShields.value)
        assertEquals(1, RoadmapManager.shields24h.value)
        assertFalse(FlameManager.isStreakShieldActive.value)

        assertNotNull(RoadmapManager.claimStationReward(app, 4))
        assertEquals(1, FlameManager.available48hShields.value)
        assertEquals(1, RoadmapManager.shields48h.value)
        assertFalse(FlameManager.isStreakShieldActive.value)

        assertNotNull(RoadmapManager.claimStationReward(app, 7))
        assertEquals(1, FlameManager.availableManualShields.value)
        assertEquals(1, RoadmapManager.shields72h.value)
        assertFalse(FlameManager.isStreakShieldActive.value)
    }

    @Test
    fun testAllTimeTelemetryWithoutStartDateAndOngoingEndDateNotFrozen() {
        val now = System.currentTimeMillis()
        val flameLogs = listOf(
            FlameLogEntry(id = 1, timestamp = now - 5000L, title = "Deflame", change = -3.0, resultingScore = 10.0, reason = "DEFLAME"),
            FlameLogEntry(id = 2, timestamp = now - 4000L, title = "Girl", change = -3.0, resultingScore = 7.0, reason = "GIRL")
        )
        val strikeEvents = listOf(
            StrikeEvent(id = 1, individualId = 10L, individualName = "P1", year = 2022, date = "2022-06-15", time = "12:00:00", count = 5, strikeType = "Historical Entry", performanceValue = 80.0),
            StrikeEvent(id = 2, individualId = 10L, individualName = "P1", year = 2026, date = "2026-11-20", time = "12:00:00", count = 2, strikeType = "Strike", performanceValue = 80.0)
        )
        val individuals = listOf(
            Individual(id = 10L, fullName = "P1", type = "M", length = 25.0, width = 10.0, size = 250.0, sScore = 80.0, fScore = 80.0, cScore = 80.0, boost = 85.0, strikeCount = 9, updatedAt = now - 6000L)
        )

        // All-time sync without trackingStartDate counts:
        // 1 Deflame (20) + 1 Girl (50) + (5+2 events + 2 legacy excess = 9 strikes -> 900) + 1 large person (1500) = 2,470 XP
        val b1 = XpCalculationEngine.syncAllTimeTelemetry(
            context = app,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals
        )
        assertEquals(9, b1.strikeCount)
        assertEquals(1, b1.deflameCount)
        assertEquals(1, b1.girlCount)
        assertEquals(1, b1.personCount)
        assertEquals(1, b1.largePersonBonusCount)
        assertEquals(2470L, b1.totalTelemetryXp)
        assertEquals(2470L, RoadmapManager.totalXp.value)
        assertEquals(1, XpCalculationEngine.calculateLevelForXp(RoadmapManager.totalXp.value))

        // Idempotent repeat does not double-count
        val b2 = XpCalculationEngine.syncAllTimeTelemetry(
            context = app,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals
        )
        assertEquals(0L, b2.deltaCreditedXp)
        assertEquals(2470L, RoadmapManager.totalXp.value)

        // Recalculating Flame start date with endDateStr = null keeps ongoing end date null (never frozen)
        FlameManager.recalculateFromStartDate(
            context = app,
            startDateStr = "2026-11-01",
            strikeEvents = strikeEvents,
            lang = "ar",
            endDateStr = null
        )
        assertEquals(null, FlameManager.getStreakEndDate(app))
    }

    @Test
    fun syncRetroactiveTelemetry_logsPersonNameAndSpecificReason() {
        val strikeEvents = listOf(
            StrikeEvent(
                id = 1,
                individualId = 42L,
                individualName = "Media Bourbih",
                year = 2024,
                date = "2024-05-10",
                time = "10:00:00",
                count = 11,
                strikeType = "Historical Entry",
                performanceValue = 150.0
            )
        )
        val individuals = listOf(
            Individual(
                id = 42L,
                fullName = "Media Bourbih",
                type = "M",
                length = 25.0,
                width = 10.0,
                size = 250.0,
                sScore = 2.0,
                fScore = 2.0,
                cScore = 3.0,
                boost = 9.5,
                strikeCount = 11
            )
        )

        val breakdown = XpCalculationEngine.syncRetroactiveTelemetry(
            context = app,
            trackingStartDate = "1998-01-01",
            trackingEndDate = "2026-11-30",
            flameLogs = emptyList(),
            strikeEvents = strikeEvents,
            individuals = individuals,
            includeAllHistoricalStrikes = true,
            includeAllIndividuals = true,
            triggerPersonName = "Media Bourbih",
            triggerReasonAr = "إضافة 11 ضربة تاريخية مع الفرد الجديد",
            triggerReasonEn = "Added 11 historical strikes with new person"
        )
        assertTrue(breakdown.deltaCreditedXp > 0L)

        val latestSyncEntry = RoadmapManager.xpHistory.value.firstOrNull {
            it.category == XpSourceCategory.RETROACTIVE
        }
        assertNotNull(latestSyncEntry)
        assertTrue(latestSyncEntry!!.concernedParty.contains("Media Bourbih"))
        assertTrue(latestSyncEntry.concernedPartyEn.contains("Media Bourbih"))
        assertTrue(latestSyncEntry.detail.contains("Media Bourbih"))
        assertTrue(latestSyncEntry.detail.contains("إضافة 11 ضربة تاريخية مع الفرد الجديد"))
        assertTrue(latestSyncEntry.detailEn.contains("Added 11 historical strikes with new person"))
    }

    @Test
    fun evaluateMilestoneFeats_promotesAll15EternalApexFeatsOnGenuineMeritAndIgnoresSimulation() {
        val apexTitles = listOf(
            "First Luminous Stability: 1,500 Flame Pts",
            "Luminous Threshold: 2,000 Pure Flame Pts",
            "Bio Calibration: 60% Testosterone",
            "Radiant Ascent: 3,500 Flame Pts",
            "High Bio Calibration: 75% Testosterone",
            "Midway Steadfastness: 5,000 Flame Pts",
            "Biological Sovereignty: 90% Testosterone",
            "Elite Radiance: 7,500 Flame Pts",
            "100% Pure Calibration: Hercules Tier",
            "Gabriel Luminous Summit: 10,000 Flame Pts",
            "Supreme Ascent: 12,500 Flame Pts",
            "High Light Guardian: 15,000 Flame Pts",
            "Horizon of Perfection: 17,500 Flame Pts",
            "Lord of Penitent Embers: 20,000 Flame Pts",
            "Eternal Resurgence Pinnacle: Station 500"
        )

        // Ensure all 15 start PENDING
        apexTitles.forEach { title ->
            val task = RoadmapManager.yearlyTasks.value.firstOrNull { it.titleEn == title }
            assertNotNull("Expected Eternal feat $title", task)
            assertEquals(TaskStatus.PENDING, task!!.status)
        }

        // Simulation preview must NEVER unlock any apex feat
        FlameManager.beginSimulation(app)
        FlameManager.previewSimulatedScore(app, 25_000.0)
        RoadmapManager.evaluateMilestoneFeats(app)
        apexTitles.forEach { title ->
            val task = RoadmapManager.yearlyTasks.value.first { it.titleEn == title }
            assertEquals("Simulation should not unlock $title", TaskStatus.PENDING, task.status)
        }
        FlameManager.endSimulation(app)

        // Genuine 12,000 Flame score unlocks 1,500..10,000 + 60% Bio (12000 / 20000 = 0.60), keeps >= 12,500 & >= 75% PENDING
        FlameManager.setScore(app, 12_000.0, reason = "TEST_GENUINE")
        val unlockedAt12k = setOf(
            "First Luminous Stability: 1,500 Flame Pts",
            "Luminous Threshold: 2,000 Pure Flame Pts",
            "Bio Calibration: 60% Testosterone",
            "Radiant Ascent: 3,500 Flame Pts",
            "Midway Steadfastness: 5,000 Flame Pts",
            "Elite Radiance: 7,500 Flame Pts",
            "Gabriel Luminous Summit: 10,000 Flame Pts"
        )
        apexTitles.forEach { title ->
            val task = RoadmapManager.yearlyTasks.value.first { it.titleEn == title }
            val expected = if (title in unlockedAt12k) TaskStatus.READY_TO_CLAIM else TaskStatus.PENDING
            assertEquals("Status mismatch at 12k for $title", expected, task.status)
        }

        // Push genuinely to 20,000 Flame -> all 14 Flame & Bio Calibration feats become READY_TO_CLAIM and claimable
        FlameManager.addPoints(app, 8_000.0, reason = "TEST_PUSH", details = "to 20k")
        apexTitles.dropLast(1).forEach { title ->
            val task = RoadmapManager.yearlyTasks.value.first { it.titleEn == title }
            assertEquals("Expected READY_TO_CLAIM for $title", TaskStatus.READY_TO_CLAIM, task.status)
            assertTrue("Expected claimable $title", RoadmapManager.claimTaskReward(app, task.id))
            assertTrue(title in RoadmapManager.completedTaskIds.value.mapNotNull { TaskPools.findById(it)?.titleEn })
        }

        // Station 500 + Eternal Rebirth feat stays PENDING until both Station 500 and Eternal Rebirth are active
        val station500TaskBefore = RoadmapManager.yearlyTasks.value.first {
            it.titleEn == "Eternal Resurgence Pinnacle: Station 500"
        }
        assertEquals(TaskStatus.PENDING, station500TaskBefore.status)

        val neededXp = (TaskPools.getCumulativeXpForStation(500) - RoadmapManager.totalXp.value).coerceAtLeast(0L)
        if (neededXp > 0L) {
            RoadmapManager.addXp(app, neededXp)
        }
        assertEquals(
            TaskStatus.PENDING,
            RoadmapManager.yearlyTasks.value.first { it.titleEn == "Eternal Resurgence Pinnacle: Station 500" }.status
        )

        ProfileManager.grantPotion(app, com.example.data.profile.PotionType.ETERNAL_REBIRTH_ELIXIR, qty = 1, notifyRoadmapTask = false)
        assertTrue(ProfileManager.useEternalRebirth(app))
        val station500TaskAfter = RoadmapManager.yearlyTasks.value.first {
            it.titleEn == "Eternal Resurgence Pinnacle: Station 500"
        }
        assertEquals(TaskStatus.READY_TO_CLAIM, station500TaskAfter.status)
        assertTrue(RoadmapManager.claimTaskReward(app, station500TaskAfter.id))
    }

    @Test
    fun syncAllTimeTelemetry_updatesEternalPersonStrikeAndNonEstimateDeflameGirlTasksWithoutModifyingDailyWeeklyMonthly() {
        val individuals = (1..48).map { i ->
            Individual(
                id = i.toLong(),
                fullName = "Person $i",
                type = "M",
                length = 12.0,
                width = 10.0,
                size = 120.0,
                sScore = 2.0,
                fScore = 2.0,
                cScore = 3.0,
                boost = 8.0,
                strikeCount = if (i == 1) 500 else 0
            )
        }
        val strikeEvents = listOf(
            StrikeEvent(
                id = 1L,
                individualId = 1L,
                individualName = "Person 1",
                year = 2024,
                date = "2024-06-15",
                time = "12:00:00",
                count = 500,
                strikeType = "Historical Entry",
                performanceValue = 120.0
            )
        )
        val now = System.currentTimeMillis()
        val flameLogs = listOf(
            FlameLogEntry(
                id = 101L,
                timestamp = now - 5_000L,
                title = "Deflame",
                change = -200.0,
                resultingScore = 0.0,
                reason = "DEFLAME",
                details = "Real Deflame",
                isRetroactiveEstimate = false,
                actionCount = 50
            ),
            FlameLogEntry(
                id = 102L,
                timestamp = now - 4_000L,
                title = "Girl",
                change = -200.0,
                resultingScore = 0.0,
                reason = "GIRL",
                details = "Real Girl",
                isRetroactiveEstimate = false,
                actionCount = 50
            ),
            FlameLogEntry(
                id = 103L,
                timestamp = now - 3_000L,
                title = "Monthly Estimate",
                change = -800.0,
                resultingScore = 0.0,
                reason = "DEFLAME",
                details = "Monthly Estimate",
                isRetroactiveEstimate = true,
                actionCount = 200
            )
        )

        val breakdown = XpCalculationEngine.syncAllTimeTelemetry(
            context = app,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals
        )
        assertEquals(48, breakdown.personCount)
        assertEquals(500, breakdown.strikeCount)

        val eternalTasks = RoadmapManager.yearlyTasks.value

        // All 55 Eternal STRIKE tasks (10..500) must be READY_TO_CLAIM and claimable
        val strikeEternal = eternalTasks.filter { it.actionTag == "STRIKE" }
        assertEquals(55, strikeEternal.size)
        assertTrue(strikeEternal.all { it.currentCount == it.targetCount && it.status == TaskStatus.READY_TO_CLAIM })
        assertTrue(RoadmapManager.claimTaskReward(app, strikeEternal.first().id))

        // Eternal PERSON tasks <= 48 must be READY_TO_CLAIM, and > 48 must reflect partial progress (48 / targetCount)
        val personEternal = eternalTasks.filter { it.actionTag == "PERSON" }
        assertEquals(25, personEternal.size)
        personEternal.forEach { task ->
            if (task.targetCount <= 48) {
                assertEquals(task.targetCount, task.currentCount)
                assertEquals(TaskStatus.READY_TO_CLAIM, task.status)
            } else {
                assertEquals(48, task.currentCount)
                assertEquals(TaskStatus.PENDING, task.status)
            }
        }

        // Non-estimate DEFLAME (50) and GIRL (50) sync into Eternal tasks; estimate (200) is strictly ignored
        val deflameEternal = eternalTasks.filter { it.actionTag == "DEFLAME" }
        assertEquals(50, deflameEternal.first { it.targetCount == 50 }.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, deflameEternal.first { it.targetCount == 50 }.status)
        val higherDeflame = deflameEternal.first { it.targetCount > 50 }
        assertEquals(50, higherDeflame.currentCount)
        assertEquals(TaskStatus.PENDING, higherDeflame.status)

        val girlEternal = eternalTasks.filter { it.actionTag == "GIRL" }
        assertEquals(50, girlEternal.first { it.targetCount == 50 }.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, girlEternal.first { it.targetCount == 50 }.status)
        val higherGirl = girlEternal.first { it.targetCount > 50 }
        assertEquals(50, higherGirl.currentCount)
        assertEquals(TaskStatus.PENDING, higherGirl.status)

        // BALANCE equals real DEFLAME (50) + real GIRL (50) = 100 (never 300)
        val balanceEternal = eternalTasks.filter { it.actionTag == "BALANCE" }
        balanceEternal.forEach { task ->
            val expectedCount = minOf(100, task.targetCount)
            assertEquals(expectedCount, task.currentCount)
            val expectedStatus = if (100 >= task.targetCount) TaskStatus.READY_TO_CLAIM else TaskStatus.PENDING
            assertEquals(expectedStatus, task.status)
        }

        // Daily, Weekly, and Monthly rotational tasks MUST remain untouched (0 / PENDING)
        (RoadmapManager.dailyTasks.value +
            RoadmapManager.weeklyTasks.value +
            RoadmapManager.monthlyTasks.value).forEach { task ->
            assertEquals("Rotational task ${task.id} should stay at 0", 0, task.currentCount)
            assertEquals("Rotational task ${task.id} should stay PENDING", TaskStatus.PENDING, task.status)
        }
    }

    @Test
    fun syncRetroactiveTelemetry_andBaselineResetBehaviorForEternalTasks() {
        val strikeEvents = listOf(
            StrikeEvent(
                id = 1L,
                individualId = 7L,
                individualName = "Tariq Test",
                year = 2024,
                date = "2024-03-10",
                time = "09:00:00",
                count = 15,
                strikeType = "Historical Entry",
                performanceValue = 100.0
            )
        )
        val individuals = listOf(
            Individual(
                id = 7L,
                fullName = "Tariq Test",
                type = "M",
                length = 12.0,
                width = 10.0,
                size = 120.0,
                sScore = 2.0,
                fScore = 2.0,
                cScore = 3.0,
                boost = 7.0,
                strikeCount = 15
            )
        )
        val flameLogs = listOf(
            FlameLogEntry(
                id = 201L,
                timestamp = 1715000000000L, // May 2024
                title = "Estimate",
                change = -100.0,
                resultingScore = 0.0,
                reason = "GIRL",
                details = "Estimate",
                isRetroactiveEstimate = true,
                actionCount = 120
            )
        )

        XpCalculationEngine.syncRetroactiveTelemetry(
            context = app,
            trackingStartDate = "1998-01-01",
            trackingEndDate = "2026-11-30",
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            includeAllHistoricalStrikes = true,
            includeAllIndividuals = true
        )

        val strikeTasksAfterRetro = RoadmapManager.yearlyTasks.value.filter { it.actionTag == "STRIKE" }
        val target10Task = strikeTasksAfterRetro.first { it.targetCount == 10 }
        assertEquals(10, target10Task.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, target10Task.status)
        val higherStrikeTask = strikeTasksAfterRetro.first { it.targetCount > 15 }
        assertEquals(15, higherStrikeTask.currentCount)

        // Retroactive estimate GIRL log must not advance Eternal GIRL or BALANCE tasks
        assertTrue(RoadmapManager.yearlyTasks.value.filter { it.actionTag == "GIRL" }.all { it.currentCount == 0 })
        assertTrue(RoadmapManager.yearlyTasks.value.filter { it.actionTag == "BALANCE" }.all { it.currentCount == 0 })

        // After full game reset (baseline reset active), syncAllTimeTelemetry excludes pre-reset records,
        // while advanceEternalActionBy advances post-reset historical strikes cleanly without affecting Daily/Weekly/Monthly.
        XpCalculationEngine.resetAllToZero(app)
        RoadmapManager.resetAllLevelsToZero(app)
        assertTrue(XpCalculationEngine.isBaselineResetActive(app))

        XpCalculationEngine.syncAllTimeTelemetry(
            context = app,
            flameLogs = emptyList(),
            strikeEvents = strikeEvents,
            individuals = individuals
        )
        assertTrue(RoadmapManager.yearlyTasks.value.filter { it.actionTag == "STRIKE" }.all { it.currentCount == 0 })

        RoadmapManager.advanceEternalActionBy(app, "STRIKE", 15)
        val afterPostResetAdvance = RoadmapManager.yearlyTasks.value.filter { it.actionTag == "STRIKE" }
        assertEquals(TaskStatus.READY_TO_CLAIM, afterPostResetAdvance.first { it.targetCount == 10 }.status)
        assertEquals(15, afterPostResetAdvance.first { it.targetCount > 15 }.currentCount)

        (RoadmapManager.dailyTasks.value +
            RoadmapManager.weeklyTasks.value +
            RoadmapManager.monthlyTasks.value).forEach { task ->
            assertEquals(0, task.currentCount)
            assertEquals(TaskStatus.PENDING, task.status)
        }
    }
}
