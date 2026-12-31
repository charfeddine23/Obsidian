package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.StationState
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.TaskStatus
import com.example.data.roadmap.XpCalculationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapLifecycleAndResetTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        resetRoadmapEngineTestState(app)
    }

    @Test
    fun testEternalTasksHaveNoTimeLimitAndNeverExpireAcrossYears() {
        val multiStepEternal = RoadmapManager.yearlyTasks.value.first { it.actionTag == "STRIKE" && it.targetCount >= 2 }
        assertEquals(com.example.data.roadmap.TaskPeriod.EVERLASTING, multiStepEternal.period)
        assertEquals(0L, multiStepEternal.unlockAtMillis)
        assertEquals(0L, multiStepEternal.progressStartedAtMillis)

        val t0 = System.currentTimeMillis()
        RoadmapManager.onActionOccurred(app, "STRIKE", nowMillis = t0)
        val afterFirst = RoadmapManager.yearlyTasks.value.first { it.id == multiStepEternal.id }
        assertEquals(1, afterFirst.currentCount)
        assertEquals(TaskStatus.PENDING, afterFirst.status)
        assertEquals("Eternal tasks must not attach any deadline timestamp", 0L, afterFirst.progressStartedAtMillis)

        // Simulate 5 years passing and D/W/M rollovers -> Eternal progress NEVER expires or resets
        val fiveYearsLater = t0 + (5L * 365L * 24L * 60L * 60L * 1000L)
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = fiveYearsLater)
        RoadmapManager.resetForTesting(app)

        val reloadedAfterYears = RoadmapManager.yearlyTasks.value.first { it.id == multiStepEternal.id }
        assertEquals("Eternal progress must remain intact after years", 1, reloadedAfterYears.currentCount)
        assertEquals(TaskStatus.PENDING, reloadedAfterYears.status)
        assertEquals(0L, reloadedAfterYears.unlockAtMillis)
        assertEquals(0L, reloadedAfterYears.progressStartedAtMillis)

        // Completing remaining steps 5 years later completes it normally
        repeat(multiStepEternal.targetCount - 1) { step ->
            RoadmapManager.onActionOccurred(app, "STRIKE", nowMillis = fiveYearsLater + (step + 1) * 1_000L)
        }
        val readyEternal = RoadmapManager.yearlyTasks.value.first { it.id == multiStepEternal.id }
        assertEquals(multiStepEternal.targetCount, readyEternal.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, readyEternal.status)
    }

    @Test
    fun testEternalTasksHoldUntilClaimAndTransferToLedger() {
        val initialEternal = RoadmapManager.yearlyTasks.value
        assertEquals(250, initialEternal.size)
        assertTrue(initialEternal.all { it.status == TaskStatus.PENDING })

        // Pick a multi-step STRIKE task for partial persistence and a small POTION Eternal task (targetCount = 3)
        val multiStepStrike = initialEternal.first { it.actionTag == "STRIKE" && it.targetCount > 1 }
        val targetEternal = initialEternal.filter { it.actionTag == "POTION" }.minBy { it.targetCount }

        val xpStart = RoadmapManager.totalXp.value
        RoadmapManager.onActionOccurred(app, "STRIKE")
        repeat(targetEternal.targetCount) {
            RoadmapManager.onActionOccurred(app, "POTION")
        }

        // Completed Eternal task stays in yearlyTasks as READY_TO_CLAIM until user clicks Collect ("جمع")
        val heldTask = RoadmapManager.yearlyTasks.value.first { it.id == targetEternal.id }
        assertEquals(TaskStatus.READY_TO_CLAIM, heldTask.status)
        assertEquals(250, RoadmapManager.yearlyTasks.value.size)
        assertEquals(xpStart, RoadmapManager.totalXp.value)

        // Now user taps Collect ("جمع") -> XP awarded AND task transfers out of yearlyTasks into Ledger
        assertTrue(RoadmapManager.claimTaskReward(app, targetEternal.id))
        assertEquals(xpStart + targetEternal.xpBounty, RoadmapManager.totalXp.value)

        // Re-initialize from SharedPreferences JSON
        RoadmapManager.resetForTesting(app)

        val reloadedEternal = RoadmapManager.yearlyTasks.value
        assertEquals(249, reloadedEternal.size)
        assertFalse("Claimed Eternal task must leave active list upon Collect", reloadedEternal.any { it.id == targetEternal.id })

        // Partial progress on pending multi-step Eternal task persisted
        val reloadedStrike = reloadedEternal.first { it.id == multiStepStrike.id }
        assertEquals(1, reloadedStrike.currentCount)
        assertEquals(TaskStatus.PENDING, reloadedStrike.status)

        // Ledger snapshot contains ALL 1,000 tasks including completed Eternal task w/ timestamp and partial task progress
        val ledger = RoadmapManager.getTasksLedgerSnapshot()
        assertEquals(1000, ledger.size)
        val ledgerClaimed = ledger.first { it.task.id == targetEternal.id }
        assertEquals(TaskStatus.COMPLETED, ledgerClaimed.task.status)
        assertNotNull("Ledger entry must store completion timestamp", ledgerClaimed.completedAtMillis)
        assertEquals(ledgerClaimed.task.targetCount, ledgerClaimed.task.currentCount)

        val ledgerPartial = ledger.first { it.task.id == multiStepStrike.id }
        assertEquals(1, ledgerPartial.task.currentCount)
        assertEquals(TaskStatus.PENDING, ledgerPartial.task.status)
    }

    @Test
    fun testCycleGrantSchedulesDailyMidnightWeeklySundayMonthlyFirst() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 11, 15, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val sampleWednesday = cal.timeInMillis

        // Daily reset: Thursday Nov 12 at 00:00:00.000
        val dailyReset = java.util.Calendar.getInstance().apply {
            timeInMillis = TaskPools.nextDailyResetMillis(sampleWednesday)
        }
        assertEquals(12, dailyReset.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(0, dailyReset.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(0, dailyReset.get(java.util.Calendar.MINUTE))

        // Weekly reset: Upcoming Sunday Nov 15 at 00:00:00.000
        val weeklyReset = java.util.Calendar.getInstance().apply {
            timeInMillis = TaskPools.nextSundayResetMillis(sampleWednesday)
        }
        assertEquals(java.util.Calendar.SUNDAY, weeklyReset.get(java.util.Calendar.DAY_OF_WEEK))
        assertEquals(15, weeklyReset.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(0, weeklyReset.get(java.util.Calendar.HOUR_OF_DAY))

        // Week seed stays Sunday-anchored across week
        val sunWeek = TaskPools.currentWeekString(sampleWednesday)
        assertEquals("SUN_2026-11-08", sunWeek)

        // Monthly reset: December 1st at 00:00:00.000
        val monthlyReset = java.util.Calendar.getInstance().apply {
            timeInMillis = TaskPools.nextMonthlyResetMillis(sampleWednesday)
        }
        assertEquals(1, monthlyReset.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(java.util.Calendar.DECEMBER, monthlyReset.get(java.util.Calendar.MONTH))
        assertEquals(0, monthlyReset.get(java.util.Calendar.HOUR_OF_DAY))
    }

    @Test
    fun testHardResetAllTaskCompletionStates() {
        val dailyTask = RoadmapManager.dailyTasks.value.first()
        val weeklyTask = RoadmapManager.weeklyTasks.value.first()

        // Mark tasks completed / skipped using Inventory skip keys
        RoadmapManager.addKey(app, dailyTask.requiredSkipKey, 2)
        RoadmapManager.addKey(app, weeklyTask.requiredSkipKey, 2)
        assertTrue(RoadmapManager.useSkipKeyForTask(app, dailyTask.id))
        assertTrue(RoadmapManager.useSkipKeyForTask(app, weeklyTask.id))
        assertFalse(RoadmapManager.completedTaskIds.value.isEmpty())

        // Execute 5s Profile long-press hard reset
        RoadmapManager.hardResetAllTaskCompletionStates(app)

        assertTrue(RoadmapManager.completedTaskIds.value.isEmpty())
        assertTrue(RoadmapManager.dailyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.weeklyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.monthlyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.yearlyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
    }

    @Test
    fun testDailyTasksEliminateImpossibleQuotasAndScaleLogically() {
        val daily = TaskPools.ALL_DAILY_TASKS
        assertEquals(250, daily.size)

        // All daily titles must be unique
        assertEquals(250, daily.map { it.title }.distinct().size)

        // No daily task asks to activate/spam multiple shields in 24h
        val shieldTasks = daily.filter { it.actionTag == "SHIELD" }
        assertTrue(shieldTasks.isNotEmpty())
        assertTrue(shieldTasks.all { it.targetCount == 1 })

        // No daily task asks to spam multiple skip-keys in 24h
        val keyTasks = daily.filter { it.actionTag == "KEY" }
        assertTrue(keyTasks.isNotEmpty())
        assertTrue(keyTasks.all { it.targetCount == 1 })

        // Daily strike tasks never exceed 3 strikes (avoiding 6+ EXTREME_OVERLOAD contradiction)
        val strikeTasks = daily.filter { it.actionTag == "STRIKE" }
        assertTrue(strikeTasks.isNotEmpty())
        assertTrue(strikeTasks.all { it.targetCount in 1..3 })
    }

    @Test
    fun testProgressiveDifficultyAndXpOrderingAcrossAllPools() {
        val pools = listOf(
            TaskPools.ALL_DAILY_TASKS,
            TaskPools.ALL_WEEKLY_TASKS,
            TaskPools.ALL_MONTHLY_TASKS,
            TaskPools.ALL_EVERLASTING_TASKS
        )
        for (pool in pools) {
            for (i in 1 until pool.size) {
                assertTrue(
                    "Difficulty tier must be non-decreasing at index $i",
                    pool[i].difficultyTier >= pool[i - 1].difficultyTier
                )
                assertTrue(
                    "XP bounty must be non-decreasing at index $i",
                    pool[i].xpBounty >= pool[i - 1].xpBounty
                )
            }
        }

        // Rotated slices must also appear in ascending progressive order
        val rotatedDaily = TaskPools.getRotatedDailyTasks(emptySet(), "2026-11-13")
        val rotatedWeekly = TaskPools.getRotatedWeeklyTasks(emptySet(), "2026_W46")
        val rotatedMonthly = TaskPools.getRotatedMonthlyTasks(emptySet(), "2026_M11")

        listOf(rotatedDaily, rotatedWeekly, rotatedMonthly).forEach { slice ->
            for (i in 1 until slice.size) {
                assertTrue(slice[i].difficultyTier >= slice[i - 1].difficultyTier)
                if (slice[i].difficultyTier == slice[i - 1].difficultyTier) {
                    assertTrue(slice[i].xpBounty >= slice[i - 1].xpBounty)
                }
            }
        }
    }

    @Test
    fun testActionTagExactIncrementPreventsFalseMatches() {
        RoadmapManager.onActionOccurred(app, "STRIKE")
        val allActive = RoadmapManager.dailyTasks.value +
            RoadmapManager.weeklyTasks.value +
            RoadmapManager.monthlyTasks.value

        allActive.forEach { task ->
            if (task.actionTag == "STRIKE") {
                assertTrue(
                    "STRIKE task ${task.id} should have incremented",
                    task.currentCount >= 1 || task.isCompleted
                )
            } else {
                assertEquals(
                    "Non-STRIKE task ${task.id} (${task.actionTag}) must NOT falsely increment on STRIKE",
                    0,
                    task.currentCount
                )
            }
        }
    }

    @Test
    fun testTotalGameResetLiterallyReturnsEverythingToZero() {
        // 1. Accumulate progress across Roadmap, Flame, and Profile
        RoadmapManager.addXp(app, 5000)
        assertNotNull(RoadmapManager.claimStationReward(app, 1))
        val dailyTask = RoadmapManager.dailyTasks.value.first()
        assertTrue(RoadmapManager.completeTask(app, dailyTask.id))

        FlameManager.setScore(app, 12500.0)
        FlameManager.grant1DayShield(app, 3)
        FlameManager.grant48hShield(app, 2)
        FlameManager.grantManualShield(app, days = 3)
        FlameManager.activate1DayShield(app)

        ProfileManager.grantSkipKeys(app, SkipKeyType.WOODEN, 5)
        ProfileManager.grantSkipKeys(app, SkipKeyType.BRONZE, 4)
        ProfileManager.grantSkipKeys(app, SkipKeyType.SILVER, 3)
        ProfileManager.grantPotion(app, com.example.data.profile.PotionType.PULSE_ELIXIR, 2)
        ProfileManager.grantPotion(app, com.example.data.profile.PotionType.SHADOW_GRIP_SERUM, 1)
        ProfileManager.usePulseElixir(app)
        ProfileManager.unlockAvatar(app, "av_gabriel_wings")
        ProfileManager.equipAvatar(app, "av_gabriel_wings")
        ProfileManager.unlockTitle(app, 21)
        ProfileManager.equipTitle(app, 21)

        // Sanity check that state is non-zero before reset
        assertTrue(RoadmapManager.totalXp.value > 0L)
        assertTrue(RoadmapManager.calculateUnlockedStationId(RoadmapManager.totalXp.value) > 0)
        assertFalse(RoadmapManager.claimedStations.value.isEmpty())
        assertFalse(RoadmapManager.completedTaskIds.value.isEmpty())
        assertTrue(FlameManager.flameScore.value > 0.0)
        assertTrue(FlameManager.isStreakShieldActive.value)

        // 2. Trigger Total Game Reset to Zero
        RoadmapManager.resetAllLevelsToZero(app)
        FlameManager.resetAllLevelsToZero(app)
        ProfileManager.resetAllProgressToZero(app)

        // 3. Assert literally EVERYTHING returned to zero / initial base
        assertEquals(0L, RoadmapManager.totalXp.value)
        assertEquals(0, RoadmapManager.calculateUnlockedStationId(RoadmapManager.totalXp.value))
        assertTrue(RoadmapManager.claimedStations.value.isEmpty())
        assertTrue(RoadmapManager.completedTaskIds.value.isEmpty())
        assertTrue(RoadmapManager.dailyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.weeklyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.monthlyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertTrue(RoadmapManager.yearlyTasks.value.all { it.status == TaskStatus.PENDING && it.currentCount == 0 })
        assertEquals(0, RoadmapManager.shields24h.value)
        assertEquals(0, RoadmapManager.shields48h.value)
        assertEquals(0, RoadmapManager.shields72h.value)

        assertEquals(0.0, FlameManager.flameScore.value, 0.001)
        assertEquals(0.0, FlameManager.peakScore.value, 0.001)
        assertEquals(0.0, FlameManager.totalPointsGained.value, 0.001)
        assertEquals(0.0, FlameManager.totalPointsExtinguished.value, 0.001)
        assertTrue(FlameManager.flameLogs.value.isEmpty())
        assertFalse(FlameManager.isStreakShieldActive.value)
        assertEquals(0, FlameManager.available1DayShields.value)
        assertEquals(0, FlameManager.available48hShields.value)
        assertEquals(0, FlameManager.availableManualShields.value)
        assertEquals(0, FlameManager.sevenDayAutoShieldCount.value)

        assertEquals(0, ProfileManager.woodenKeysCount.value)
        assertEquals(0, ProfileManager.bronzeKeysCount.value)
        assertEquals(0, ProfileManager.silverKeysCount.value)
        assertEquals(0, ProfileManager.pulseElixirCount.value)
        assertEquals(0, ProfileManager.shadowSerumCount.value)
        assertEquals(0, ProfileManager.gabrielDropletCount.value)
        assertEquals(0, ProfileManager.cryoInfusionCount.value)
        assertEquals(0, ProfileManager.eternalRebirthCount.value)
        assertEquals(0, ProfileManager.pulseElixirUsesLeft.value)
        assertFalse(ProfileManager.hasCryoBuffArmed.value)
        assertFalse(ProfileManager.hasRebirthImmunity.value)

        // Reset All Levels to Zero clears & locks unlocked Titles and Avatars back to initial state
        assertEquals(setOf("av_core_node"), ProfileManager.unlockedAvatarIds.value)
        assertEquals(setOf(1), ProfileManager.unlockedTitleIds.value)
        assertEquals("av_core_node", ProfileManager.equippedAvatar.value.id)
        assertEquals(1, ProfileManager.equippedTitle.value.id)
    }

    @Test
    fun testWavySnakeTrajectoryZeroCenterCollisionsAndContinuity() {
        for (stationId in 1..700) {
            val nodeX = com.example.ui.components.wavyNodeNormalizedX(stationId.toFloat())
            // Nodes must always sit clearly on Left (<= 0.30) or Right (>= 0.70) so side glass cards never collide
            assertTrue(
                "Station $stationId nodeX=$nodeX too close to center",
                kotlin.math.abs(nodeX - 0.5f) >= 0.20f
            )
            assertTrue("Station $stationId nodeX=$nodeX out of safe bounds", nodeX in 0.14f..0.86f)

            if (stationId < 700) {
                val bottomOfRow = com.example.ui.components.wavyNodeNormalizedX(stationId + 0.5f)
                val topOfNextRow = com.example.ui.components.wavyNodeNormalizedX((stationId + 1) - 0.5f)
                assertEquals(bottomOfRow, topOfNextRow, 0.0001f)
            }
        }
    }

    @Test
    fun testGlacialDepthScalingAndSnapshotRestoreUpTo700() {
        // Level 1 starts submerged in glacial ice; 260 is Rocky, 440 is Forest, 700 is deeply submerged in volcanic magma
        assertEquals(1.0f, com.example.ui.components.roadmapBiomeStateForStation(1f).iceSubmersion, 0.0001f)
        assertEquals(0.0f, com.example.ui.components.roadmapBiomeStateForStation(350f).iceSubmersion, 0.0001f)
        assertTrue(com.example.ui.components.roadmapBiomeStateForStation(260f).rockIntensity > 0.95f)
        assertTrue(com.example.ui.components.roadmapBiomeStateForStation(440f).forestIntensity > 0.95f)
        assertEquals(1.0f, com.example.ui.components.roadmapBiomeStateForStation(700f).lavaSubmersion, 0.0001f)

        // Unlock all 700 stations using cumulative XP at station 700
        val maxCumulative = TaskPools.getCumulativeXpForStation(700)
        assertEquals(700, RoadmapManager.calculateUnlockedStationId(maxCumulative))
        val maxProg = RoadmapManager.getStageProgress(maxCumulative)
        assertEquals(700, maxProg.unlockedStationId)
        assertEquals(700, maxProg.nextStationId)
        assertEquals(1f, maxProg.progressFraction, 0.0001f)

        // Backup & Restore preserves claimed stations in frozen band 501..700
        RoadmapManager.addXp(app, maxCumulative)
        assertNotNull(RoadmapManager.claimStationReward(app, 550))
        assertNotNull(RoadmapManager.claimStationReward(app, 700))
        val snapshot = RoadmapManager.exportSnapshot(app)
        RoadmapManager.resetAllLevelsToZero(app)
        assertTrue(RoadmapManager.claimedStations.value.isEmpty())

        RoadmapManager.restoreSnapshot(app, snapshot, replaceExisting = true)
        assertTrue(RoadmapManager.claimedStations.value.contains(550))
        assertTrue(RoadmapManager.claimedStations.value.contains(700))
        assertEquals(700, RoadmapManager.calculateUnlockedStationId(RoadmapManager.totalXp.value))
    }

    @Test
    fun testRoadmapXpThresholdDoesNotAffectOrAddToTasksXp() {
        // 1. Fresh game must strictly start at 0 Tasks XP and Station 0 (Station 1 requires 50 XP from Tasks)
        assertEquals(0L, RoadmapManager.totalXp.value)
        assertEquals(0, RoadmapManager.calculateUnlockedStationId(RoadmapManager.totalXp.value))
        assertEquals(StationState.LOCKED, RoadmapManager.getStationState(1))
        assertEquals(null, RoadmapManager.claimStationReward(app, 1))

        // 2. Task catalog must contain ZERO circular "ROADMAP" tasks
        assertTrue(
            "TaskPools must not contain circular ROADMAP tasks",
            TaskPools.ALL_1000_TASKS.none { it.actionTag == "ROADMAP" }
        )

        // 3. Tasks XP is strictly the sole source of XP progression (Station 1 requires 1,345 XP, each stage resets from 0)
        var expectedTasksXp = 0L
        val targetUnlockXp = TaskPools.getCumulativeXpForStation(10)
        val annualCandidates = RoadmapManager.yearlyTasks.value.filter { it.status == TaskStatus.PENDING }
        for (task in annualCandidates) {
            if (expectedTasksXp >= targetUnlockXp) break
            assertTrue(RoadmapManager.completeTask(app, task.id))
            expectedTasksXp += task.xpBounty.toLong()
            assertEquals(expectedTasksXp, RoadmapManager.totalXp.value)
        }

        // Stations 1..10 unlocked purely from Tasks XP
        val unlockedCount = RoadmapManager.calculateUnlockedStationId(expectedTasksXp)
        assertTrue("Expected Stations 1..10 unlocked from Tasks XP ($expectedTasksXp), got $unlockedCount", unlockedCount >= 10)

        // 4. Claiming Roadmap stations MUST NOT add station.requiredTotalXp (or any XP) to totalXp
        val completedCountBefore = RoadmapManager.completedTaskIds.value.size
        for (stationId in 1..unlockedCount.coerceAtMost(10)) {
            val cumulativeBefore = TaskPools.getCumulativeXpForStation(stationId)
            assertTrue(expectedTasksXp >= cumulativeBefore)
            val claimed = RoadmapManager.claimStationReward(app, stationId)
            assertNotNull("Station $stationId should be claimable once cumulative XP reaches $cumulativeBefore", claimed)
            assertEquals(
                "Claiming Roadmap Station $stationId MUST NOT alter Tasks XP!",
                expectedTasksXp,
                RoadmapManager.totalXp.value
            )
        }
        assertEquals(completedCountBefore, RoadmapManager.completedTaskIds.value.size)
    }

    @Test
    fun testNonCumulativePerStageXpResetsFromZero() {
        val s1Cost = TaskPools.getRequiredXpForStation(1)
        val s2Cost = TaskPools.getRequiredXpForStation(2)
        val s3Cost = TaskPools.getRequiredXpForStation(3)
        assertEquals(1345L, s1Cost)
        assertTrue(s2Cost > s1Cost)

        // At 0 XP -> Station 0 unlocked, stage progress is 0 / s1Cost
        val prog0 = RoadmapManager.getStageProgress(0L)
        assertEquals(0, prog0.unlockedStationId)
        assertEquals(1, prog0.nextStationId)
        assertEquals(0L, prog0.currentStageXp)
        assertEquals(s1Cost, prog0.nextStageRequiredXp)

        // Reach exact Station 1 cost (1,345 XP) -> Station 1 unlocked, Station 2 resets back to 0 / s2Cost!
        RoadmapManager.addXp(app, s1Cost)
        val prog1 = RoadmapManager.getStageProgress(RoadmapManager.totalXp.value)
        assertEquals(1, prog1.unlockedStationId)
        assertEquals(2, prog1.nextStationId)
        assertEquals(0L, prog1.currentStageXp)
        assertEquals(s2Cost, prog1.nextStageRequiredXp)
        assertEquals(StationState.UNLOCKED, RoadmapManager.getStationState(1))
        assertEquals(StationState.LOCKED, RoadmapManager.getStationState(2))

        // Add +500 XP (total 1,845 XP > s2Cost): Station 2 must STILL be LOCKED at 500 / s2Cost!
        RoadmapManager.addXp(app, 500L)
        val progPartialS2 = RoadmapManager.getStageProgress(RoadmapManager.totalXp.value)
        assertEquals(1, progPartialS2.unlockedStationId)
        assertEquals(2, progPartialS2.nextStationId)
        assertEquals(500L, progPartialS2.currentStageXp)
        assertEquals(StationState.LOCKED, RoadmapManager.getStationState(2))

        // Earn remaining XP needed for Station 2 -> Station 2 unlocks, Station 3 starts from 0 / s3Cost
        RoadmapManager.addXp(app, s2Cost - 500L)
        val prog2 = RoadmapManager.getStageProgress(RoadmapManager.totalXp.value)
        assertEquals(2, prog2.unlockedStationId)
        assertEquals(3, prog2.nextStationId)
        assertEquals(0L, prog2.currentStageXp)
        assertEquals(s3Cost, prog2.nextStageRequiredXp)
        assertEquals(StationState.UNLOCKED, RoadmapManager.getStationState(2))
        assertEquals(StationState.LOCKED, RoadmapManager.getStationState(3))
    }
}
