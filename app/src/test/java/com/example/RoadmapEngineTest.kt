package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.RewardType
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

internal fun resetRoadmapEngineTestState(app: Application) {
    val prefs = app.getSharedPreferences("strikepulse_roadmap_prefs", Application.MODE_PRIVATE)
    prefs.edit().clear().commit()
    RoadmapManager.resetForTesting(app)

    val flamePrefs = app.getSharedPreferences("strikepulse_flame_prefs", Application.MODE_PRIVATE)
    flamePrefs.edit().clear().commit()
    FlameManager.resetForTesting(app)

    val profilePrefs = app.getSharedPreferences("strikepulse_profile_prefs", Application.MODE_PRIVATE)
    profilePrefs.edit().clear().commit()
    ProfileManager.resetForTesting(app)

    val xpEnginePrefs = app.getSharedPreferences("strikepulse_xp_engine_prefs", Application.MODE_PRIVATE)
    xpEnginePrefs.edit().clear().commit()
    XpCalculationEngine.resetForTesting(app)

    RoadmapManager.resetForTesting(app)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapEngineTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        resetRoadmapEngineTestState(app)
    }

    @Test
    fun test1000TaskMatrixAndExactTotalXp() {
        val daily = TaskPools.ALL_DAILY_TASKS
        val weekly = TaskPools.ALL_WEEKLY_TASKS
        val monthly = TaskPools.ALL_MONTHLY_TASKS
        val everlasting = TaskPools.ALL_EVERLASTING_TASKS

        assertEquals(250, daily.size)
        assertEquals(250, weekly.size)
        assertEquals(250, monthly.size)
        assertEquals(250, everlasting.size)
        assertEquals(1000, TaskPools.ALL_1000_TASKS.size)

        // Exact XP ranges
        assertEquals(50, daily.minOf { it.xpBounty })
        assertEquals(240, daily.maxOf { it.xpBounty })

        assertEquals(100, weekly.minOf { it.xpBounty })
        assertEquals(290, weekly.maxOf { it.xpBounty })

        assertEquals(200, monthly.minOf { it.xpBounty })
        assertEquals(635, monthly.maxOf { it.xpBounty })

        assertEquals(500, everlasting.minOf { it.xpBounty })
        assertEquals(1480, everlasting.maxOf { it.xpBounty })

        // Category sums
        assertEquals(36250, daily.sumOf { it.xpBounty })
        assertEquals(48750, weekly.sumOf { it.xpBounty })
        assertEquals(104375, monthly.sumOf { it.xpBounty })
        assertEquals(245350, everlasting.sumOf { it.xpBounty })

        // Grand Total XP Pool across all 1000 tasks must equal EXACTLY 434,725 XP
        val totalXp = TaskPools.ALL_1000_TASKS.sumOf { it.xpBounty.toLong() }
        assertEquals(434725L, totalXp)
        assertEquals(TaskPools.TOTAL_XP_POOL, totalXp)
    }

    @Test
    fun testExponentialRoadmapCurve() {
        val s1Xp = TaskPools.getRequiredXpForStation(1)
        val s500Xp = TaskPools.getRequiredXpForStation(500)
        val s700Xp = TaskPools.getRequiredXpForStation(700)

        // Station 1: exactly 1,345 XP
        assertEquals(1345L, s1Xp)

        // Station 500: exactly 1,000,000 XP
        assertEquals(1_000_000L, s500Xp)

        // Station 700 (Frozen Abyss Cap): exactly 20,000,000 XP
        assertEquals(20_000_000L, s700Xp)

        // Strictly increasing smooth difficulty progression across all 700 stations
        var prevXp = 0L
        var prevStepDelta = 0L
        for (s in 1..700) {
            val req = TaskPools.getRequiredXpForStation(s)
            assertTrue("Station $s required XP ($req) must strictly exceed prev ($prevXp)", req > prevXp)
            if (s > 1) {
                val delta = req - prevXp
                assertTrue("Step delta ($delta) at station $s should rise smoothly from prior ($prevStepDelta)", delta >= prevStepDelta - 1L)
                prevStepDelta = delta
            }
            prevXp = req
        }
    }

    @Test
    fun testGenerate700Stations() {
        val stations = RoadmapManager.generateStations(totalXp = 1345L, claimedStations = emptySet())
        assertEquals(700, stations.size)

        // Station 1 requires 1,345 XP, with 1,345 XP it is UNLOCKED
        assertEquals(1, stations[0].id)
        assertEquals(1345L, stations[0].requiredTotalXp)
        assertEquals(StationState.UNLOCKED, stations[0].state)

        // Station 2 requires > 1,345 XP, should be LOCKED at 1,345 XP
        assertEquals(2, stations[1].id)
        assertTrue(stations[1].requiredTotalXp > 1345L)
        assertEquals(StationState.LOCKED, stations[1].state)

        // Station 500 requires 1,000,000 XP
        assertEquals(500, stations[499].id)
        assertEquals(1_000_000L, stations[499].requiredTotalXp)
        assertEquals(StationState.LOCKED, stations[499].state)

        // Station 501 enters Frozen Zone (> 1,000,000 XP)
        assertEquals(501, stations[500].id)
        assertTrue(stations[500].requiredTotalXp > 1_000_000L)

        // Station 700 reaches 20,000,000 XP ceiling
        assertEquals(700, stations[699].id)
        assertEquals(20_000_000L, stations[699].requiredTotalXp)
        assertEquals(StationState.LOCKED, stations[699].state)
    }

    @Test
    fun testNonRepeatingConsumptionRotation() {
        val allDaily = TaskPools.ALL_DAILY_TASKS
        val firstBatch = TaskPools.getRotatedDailyTasks(emptySet(), "2026-11-11")
        assertEquals(5, firstBatch.size)

        // Simulate completing the first task
        val completedId = firstBatch[0].id
        val secondBatch = TaskPools.getRotatedDailyTasks(setOf(completedId), "2026-11-11")
        assertEquals(5, secondBatch.size)

        // The completed task MUST NEVER appear in subsequent rotations
        assertFalse(secondBatch.any { it.id == completedId })
    }

    @Test
    fun testEverlastingMasterGoalsTransferOutUponCompletion() {
        val completedSet = setOf("everlasting_1", "everlasting_5")
        val activeGoals = TaskPools.getEverlastingTasks(completedSet)

        // Claimed Eternal tasks transfer out of the active Eternal list into Completed Tasks Ledger
        assertEquals(248, activeGoals.size)
        assertFalse(activeGoals.any { it.id == "everlasting_1" || it.id == "everlasting_5" })

        val task2 = activeGoals.first { it.id == "everlasting_2" }
        assertEquals(TaskStatus.PENDING, task2.status)
    }

    @Test
    fun testMilestoneStrategicRewards() {
        val reward20 = TaskPools.getRewardForStation(20)
        val reward100 = TaskPools.getRewardForStation(100)
        val reward500 = TaskPools.getRewardForStation(500)
        val reward600 = TaskPools.getRewardForStation(600)
        val reward700 = TaskPools.getRewardForStation(700)

        assertNotNull(reward20)
        assertNotNull(reward100)
        assertNotNull(reward500)
        assertNotNull(reward600)
        assertNotNull(reward700)

        // Station 20 and 100 have extra Silver Skip-Key rewards
        assertEquals(RewardType.KEY_SILVER, reward20.type)
        assertEquals(RewardType.KEY_SILVER, reward100.type)

        // Station 500 preserves Eternal Rebirth Elixir (1x)
        assertEquals(RewardType.POTION_ETERNAL_REBIRTH, reward500.type)
        assertEquals(1, reward500.quantity)

        // Glacial milestone rewards (600 & 700)
        assertEquals(RewardType.POTION_CRYO_INFUSION, reward600.type)
        assertEquals(3, reward600.quantity)
        assertEquals(RewardType.POTION_ETERNAL_REBIRTH, reward700.type)
        assertEquals(2, reward700.quantity)
    }

    @Test
    fun testCompleteTaskAndXpProgression() {
        val initialXp = RoadmapManager.totalXp.value
        RoadmapManager.addXp(app, 250)
        assertEquals(initialXp + 250L, RoadmapManager.totalXp.value)
    }

    @Test
    fun test1000TasksMatrixDistribution() {
        assertEquals(250, TaskPools.ALL_DAILY_TASKS.size)
        assertEquals(250, TaskPools.ALL_WEEKLY_TASKS.size)
        assertEquals(250, TaskPools.ALL_MONTHLY_TASKS.size)
        assertEquals(250, TaskPools.ALL_EVERLASTING_TASKS.size)
        assertEquals(1000, TaskPools.ALL_1000_TASKS.size)
    }

    @Test
    fun testAnnualTasksStrictlyDisallowSkippingWithKeys() {
        val everlastingTasks = RoadmapManager.yearlyTasks.value
        assertFalse(everlastingTasks.isEmpty())

        for (task in everlastingTasks) {
            assertFalse("Annual tasks must have canBeSkipped == false", task.canBeSkipped)
        }

        // Give player abundant Inventory skip-keys of all tiers
        RoadmapManager.addKey(app, SkipKeyType.WOODEN, 10)
        RoadmapManager.addKey(app, SkipKeyType.BRONZE, 10)
        RoadmapManager.addKey(app, SkipKeyType.SILVER, 10)

        val targetAnnualTask = everlastingTasks.first()
        val skipAttempt = RoadmapManager.useSkipKeyForTask(app, targetAnnualTask.id)

        assertFalse("Skipping an annual task using keys must be strictly forbidden", skipAttempt)
        assertEquals(TaskStatus.PENDING, targetAnnualTask.status)
    }

    @Test
    fun testInitialInventoryIsZero() {
        assertEquals(0, RoadmapManager.woodenKeysCount.value)
        assertEquals(0, RoadmapManager.bronzeKeysCount.value)
        assertEquals(0, RoadmapManager.silverKeysCount.value)
        assertEquals(0, ProfileManager.woodenKeysCount.value)
        assertEquals(0, ProfileManager.bronzeKeysCount.value)
        assertEquals(0, ProfileManager.silverKeysCount.value)

        assertEquals(0, RoadmapManager.shields24h.value)
        assertEquals(0, RoadmapManager.shields48h.value)
        assertEquals(0, RoadmapManager.shields72h.value)
        assertEquals(0, FlameManager.available1DayShields.value)
        assertEquals(0, FlameManager.availableManualShields.value)
    }

    @Test
    fun testSkipKeyConsumptionQueuesLockedReplacement() {
        val daily = RoadmapManager.dailyTasks.value
        val targetTask = daily.first()
        val now = System.currentTimeMillis()

        RoadmapManager.addKey(app, targetTask.requiredSkipKey, 1)

        val used = RoadmapManager.useSkipKeyForTask(app, targetTask.id)
        assertTrue(used)

        val remainingCount = when (targetTask.requiredSkipKey) {
            SkipKeyType.WOODEN -> ProfileManager.woodenKeysCount.value
            SkipKeyType.BRONZE -> ProfileManager.bronzeKeysCount.value
            SkipKeyType.SILVER -> ProfileManager.silverKeysCount.value
        }
        assertEquals(0, remainingCount)

        val updatedDaily = RoadmapManager.dailyTasks.value
        assertEquals(5, updatedDaily.size)
        assertFalse("Skipped Daily task must disappear immediately from active list", updatedDaily.any { it.id == targetTask.id })
        assertTrue(RoadmapManager.completedTaskIds.value.contains(targetTask.id))

        val lockedReplacement = updatedDaily.firstOrNull { it.isLocked(now) }
        assertNotNull("Skipped slot should be replaced by a task locked until midnight", lockedReplacement)
        assertFalse("Locked replacement cannot be skipped before midnight unlock", RoadmapManager.useSkipKeyForTask(app, lockedReplacement!!.id))
    }

    @Test
    fun testManualCollectHoldAndMidnightReplacementLifecycle() {
        val initialDaily = RoadmapManager.dailyTasks.value
        assertEquals(5, initialDaily.size)
        val xpBefore = RoadmapManager.totalXp.value

        // Trigger an action that completes at least one 1-step daily task (e.g. SHIELD or DEFLAME)
        val singleStepTask = initialDaily.firstOrNull { it.targetCount == 1 }
            ?: initialDaily.first().also { RoadmapManager.onActionOccurred(app, it.actionTag) }

        RoadmapManager.onActionOccurred(app, singleStepTask.actionTag)

        // Ensure single-step task reached READY_TO_CLAIM and stayed visible with 0 XP awarded yet
        val afterAction = RoadmapManager.dailyTasks.value
        val readyTask = afterAction.firstOrNull { it.id == singleStepTask.id && it.status == TaskStatus.READY_TO_CLAIM }
            ?: afterAction.firstOrNull { it.status == TaskStatus.READY_TO_CLAIM }

        if (readyTask != null) {
            assertEquals("XP MUST NOT be awarded before manual Collect click", xpBefore, RoadmapManager.totalXp.value)
            assertTrue("Ready task must stay visible until user clicks Collect", afterAction.any { it.id == readyTask.id })

            // Now tap Collect ("جمع")
            assertTrue(RoadmapManager.claimTaskReward(app, readyTask.id))
            assertEquals(xpBefore + readyTask.xpBounty, RoadmapManager.totalXp.value)
            assertTrue(RoadmapManager.completedTaskIds.value.contains(readyTask.id))
            assertTrue(RoadmapManager.completedTaskTimestamps.value.containsKey(readyTask.id))

            val afterClaim = RoadmapManager.dailyTasks.value
            assertEquals(5, afterClaim.size)
            assertFalse(afterClaim.any { it.id == readyTask.id })

            // Replacement task must be locked until next midnight and ignore actions until then
            val replacement = afterClaim.firstOrNull { it.isLocked() }
            assertNotNull("Claimed slot must draw a replacement waiting until 12:00 AM", replacement)
            RoadmapManager.onActionOccurred(app, replacement!!.actionTag)
            val afterLockedAction = RoadmapManager.dailyTasks.value.first { it.id == replacement.id }
            assertEquals("Locked replacement must not gain progress before unlock time", 0, afterLockedAction.currentCount)
        }
    }

    @Test
    fun testCarryOverPendingTasksAndDynamicRefillAcrossCycles() {
        val initialDaily = RoadmapManager.dailyTasks.value
        assertEquals(5, initialDaily.size)

        // 1. Complete 1 daily task and skip another
        val completedId = initialDaily.first().id
        assertTrue(RoadmapManager.completeTask(app, completedId))

        val skippedTask = RoadmapManager.dailyTasks.value.first { !it.isLocked() }
        RoadmapManager.addKey(app, skippedTask.requiredSkipKey, 1)
        assertTrue(RoadmapManager.useSkipKeyForTask(app, skippedTask.id))

        // Partial progress on a multi-step Daily task vs Weekly task before cycle rollover
        val partialDaily = RoadmapManager.dailyTasks.value.firstOrNull { !it.isLocked() && it.targetCount > 1 }
        if (partialDaily != null) {
            RoadmapManager.onActionOccurred(app, partialDaily.actionTag)
        }
        val partialWeekly = RoadmapManager.weeklyTasks.value.firstOrNull { !it.isLocked() && it.targetCount > 1 }
        if (partialWeekly != null) {
            RoadmapManager.onActionOccurred(app, partialWeekly.actionTag)
        }

        val activeDailyIds = RoadmapManager.dailyTasks.value
            .filter { it.status == TaskStatus.PENDING || it.status == TaskStatus.READY_TO_CLAIM }
            .map { it.id }
        assertEquals(5, activeDailyIds.size)

        // 2. Simulate multi-day / week / month rollover (>24h later -> expired incomplete Daily progress resets to 0)
        val prefs = app.getSharedPreferences("strikepulse_roadmap_prefs", Application.MODE_PRIVATE)
        prefs.edit()
            .putString("key_last_daily_date", "2020-01-01")
            .putString("key_last_weekly_code", "SUN_2020-01-05")
            .putString("key_last_monthly_code", "2020_M01")
            .apply()

        RoadmapManager.resetForTesting(app)

        val nextDayDaily = RoadmapManager.dailyTasks.value
        assertEquals(5, nextDayDaily.size)
        if (partialDaily != null) {
            val reloadedDaily = nextDayDaily.find { it.id == partialDaily.id }
            assertNotNull("Pending Daily task slot must remain in pool", reloadedDaily)
            if (reloadedDaily!!.status == TaskStatus.PENDING) {
                assertEquals(
                    "Incomplete Daily partial progress must reset to 0 after >24h / cycle expiry",
                    0,
                    reloadedDaily.currentCount
                )
                assertEquals(0L, reloadedDaily.progressStartedAtMillis)
            }
        }
        if (partialWeekly != null) {
            val reloadedWeekly = RoadmapManager.weeklyTasks.value.find { it.id == partialWeekly.id }
            assertNotNull("Weekly task slot must remain in pool", reloadedWeekly)
            if (reloadedWeekly!!.status == TaskStatus.PENDING) {
                assertEquals(
                    "Incomplete Weekly partial progress must reset to 0 after >1 week / cycle expiry",
                    0,
                    reloadedWeekly.currentCount
                )
                assertEquals(0L, reloadedWeekly.progressStartedAtMillis)
            }
        }
        // Completed/skipped tasks must NEVER reappear
        assertFalse(nextDayDaily.any { it.id == completedId || it.id == skippedTask.id })
        // Weekly and Monthly capacities remain 7 and 10
        assertEquals(7, RoadmapManager.weeklyTasks.value.size)
        assertEquals(10, RoadmapManager.monthlyTasks.value.size)
    }

    private fun ensureUnlockedMultiStepTask(
        period: com.example.data.roadmap.TaskPeriod,
        currentList: List<com.example.data.roadmap.TaskItem>,
        pool: List<com.example.data.roadmap.TaskItem>,
        prefsKey: String
    ): com.example.data.roadmap.TaskItem {
        currentList.firstOrNull { !it.isLocked() && it.targetCount >= 2 }?.let { return it }
        val chosen = pool.first { it.targetCount >= 2 && it.id !in RoadmapManager.completedTaskIds.value }
        val updated = listOf(chosen.copy(unlockAtMillis = 0L, progressStartedAtMillis = 0L)) +
            currentList.filter { it.id != chosen.id }.take((currentList.size - 1).coerceAtLeast(0))
        val arr = org.json.JSONArray()
        updated.forEach { item ->
            arr.put(org.json.JSONObject().apply {
                put("id", item.id)
                put("period", item.period.name)
                put("title", item.title)
                put("description", item.description)
                put("titleEn", item.titleEn)
                put("descriptionEn", item.descriptionEn)
                put("xpBounty", item.xpBounty)
                put("targetCount", item.targetCount)
                put("currentCount", item.currentCount)
                put("status", item.status.name)
                put("requiredSkipKey", item.requiredSkipKey.name)
                put("actionTag", item.actionTag)
                put("difficultyTier", item.difficultyTier)
                put("unlockAtMillis", item.unlockAtMillis)
                put("progressStartedAtMillis", item.progressStartedAtMillis)
            })
        }
        val prefs = app.getSharedPreferences("strikepulse_roadmap_prefs", Application.MODE_PRIVATE)
        prefs.edit().putString(prefsKey, arr.toString()).commit()
        RoadmapManager.resetForTesting(app)
        return when (period) {
            com.example.data.roadmap.TaskPeriod.DAILY -> RoadmapManager.dailyTasks.value
            com.example.data.roadmap.TaskPeriod.WEEKLY -> RoadmapManager.weeklyTasks.value
            else -> RoadmapManager.monthlyTasks.value
        }.first { !it.isLocked() && it.targetCount >= 2 }
    }

    @Test
    fun testDailyTaskRequiresCompletionWithin24HoursOrProgressResetsToZero() {
        val multiStepDaily = ensureUnlockedMultiStepTask(
            com.example.data.roadmap.TaskPeriod.DAILY,
            RoadmapManager.dailyTasks.value,
            TaskPools.ALL_DAILY_TASKS,
            "key_daily_tasks_json"
        )

        val triggerAction = if (multiStepDaily.actionTag == "BALANCE") "DEFLAME" else multiStepDaily.actionTag
        val t0 = System.currentTimeMillis()
        // 1. Trigger 1 step at t0
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = t0)
        val afterFirst = RoadmapManager.dailyTasks.value.first { it.id == multiStepDaily.id }
        assertEquals(1, afterFirst.currentCount)
        assertEquals(TaskStatus.PENDING, afterFirst.status)
        assertEquals(t0, afterFirst.progressStartedAtMillis)

        // 2. Check right at 23h59m (< 24h) -> progress is still alive
        val within24h = t0 + TaskPools.DAILY_FULFILLMENT_WINDOW_MILLIS - 60_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = within24h)
        val stillActive = RoadmapManager.dailyTasks.value.first { it.id == multiStepDaily.id }
        assertEquals(1, stillActive.currentCount)

        // 3. Cross 24h deadline without achieving targetCount -> ALL partial progress resets to 0
        val after24h = t0 + TaskPools.DAILY_FULFILLMENT_WINDOW_MILLIS + 1_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = after24h)
        val expiredTask = RoadmapManager.dailyTasks.value.first { it.id == multiStepDaily.id }
        assertEquals("Expired >24h Daily task must reset partial progress to 0", 0, expiredTask.currentCount)
        assertEquals(TaskStatus.PENDING, expiredTask.status)
        assertEquals(0L, expiredTask.progressStartedAtMillis)

        // 4. Performing another action after >24h starts fresh at 1 (never carries over old count to finish a 2-step task)
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = after24h + 2_000L)
        val restarted = RoadmapManager.dailyTasks.value.first { it.id == multiStepDaily.id }
        assertEquals(1, restarted.currentCount)
        assertEquals(TaskStatus.PENDING, restarted.status)
        assertEquals(after24h + 2_000L, restarted.progressStartedAtMillis)

        // 5. Completing remaining steps within the fresh 24h window marks READY_TO_CLAIM
        repeat(multiStepDaily.targetCount - 1) { step ->
            RoadmapManager.onActionOccurred(
                app,
                triggerAction,
                nowMillis = after24h + 60_000L * (step + 2)
            )
        }
        val achieved = RoadmapManager.dailyTasks.value.first { it.id == multiStepDaily.id }
        assertEquals(multiStepDaily.targetCount, achieved.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, achieved.status)
    }

    @Test
    fun testWeeklyTaskRequiresCompletionWithinOneWeekOrProgressResetsToZero() {
        val multiStepWeekly = ensureUnlockedMultiStepTask(
            com.example.data.roadmap.TaskPeriod.WEEKLY,
            RoadmapManager.weeklyTasks.value,
            TaskPools.ALL_WEEKLY_TASKS,
            "key_weekly_tasks_json"
        )

        val triggerAction = if (multiStepWeekly.actionTag == "BALANCE") "DEFLAME" else multiStepWeekly.actionTag
        val t0 = System.currentTimeMillis()
        // 1. Trigger 1 step at t0
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = t0)
        val afterFirst = RoadmapManager.weeklyTasks.value.first { it.id == multiStepWeekly.id }
        assertEquals(1, afterFirst.currentCount)
        assertEquals(TaskStatus.PENDING, afterFirst.status)
        assertEquals(t0, afterFirst.progressStartedAtMillis)

        // 2. Check at 6d 23h 59m (< 1 week) -> progress is still alive
        val withinWeek = t0 + TaskPools.WEEKLY_FULFILLMENT_WINDOW_MILLIS - 60_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = withinWeek)
        val stillActive = RoadmapManager.weeklyTasks.value.first { it.id == multiStepWeekly.id }
        assertEquals(1, stillActive.currentCount)

        // 3. Cross 1-week deadline without achieving targetCount -> ALL partial progress resets to 0
        val afterWeek = t0 + TaskPools.WEEKLY_FULFILLMENT_WINDOW_MILLIS + 1_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = afterWeek)
        val expiredTask = RoadmapManager.weeklyTasks.value.first { it.id == multiStepWeekly.id }
        assertEquals("Expired >7d Weekly task must reset partial progress to 0", 0, expiredTask.currentCount)
        assertEquals(TaskStatus.PENDING, expiredTask.status)
        assertEquals(0L, expiredTask.progressStartedAtMillis)

        // 4. Performing another action after >7 days starts fresh at 1 (never carries over expired count)
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = afterWeek + 2_000L)
        val restarted = RoadmapManager.weeklyTasks.value.first { it.id == multiStepWeekly.id }
        assertEquals(1, restarted.currentCount)
        assertEquals(TaskStatus.PENDING, restarted.status)
        assertEquals(afterWeek + 2_000L, restarted.progressStartedAtMillis)

        // 5. Completing remaining steps within the fresh 7-day window marks READY_TO_CLAIM
        repeat(multiStepWeekly.targetCount - 1) { step ->
            RoadmapManager.onActionOccurred(
                app,
                triggerAction,
                nowMillis = afterWeek + 60_000L * (step + 2)
            )
        }
        val achieved = RoadmapManager.weeklyTasks.value.first { it.id == multiStepWeekly.id }
        assertEquals(multiStepWeekly.targetCount, achieved.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, achieved.status)
    }

    @Test
    fun testMonthlyTaskRequiresCompletionWithinOneMonthOrProgressResetsToZero() {
        val multiStepMonthly = ensureUnlockedMultiStepTask(
            com.example.data.roadmap.TaskPeriod.MONTHLY,
            RoadmapManager.monthlyTasks.value,
            TaskPools.ALL_MONTHLY_TASKS,
            "key_monthly_tasks_json"
        )

        val triggerAction = if (multiStepMonthly.actionTag == "BALANCE") "DEFLAME" else multiStepMonthly.actionTag
        val t0 = System.currentTimeMillis()
        // 1. Trigger 1 step at t0
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = t0)
        val afterFirst = RoadmapManager.monthlyTasks.value.first { it.id == multiStepMonthly.id }
        assertEquals(1, afterFirst.currentCount)
        assertEquals(TaskStatus.PENDING, afterFirst.status)
        assertEquals(t0, afterFirst.progressStartedAtMillis)

        // 2. Check at 29d 23h 59m (< 1 month) -> progress is still alive
        val withinMonth = t0 + TaskPools.MONTHLY_FULFILLMENT_WINDOW_MILLIS - 60_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = withinMonth)
        val stillActive = RoadmapManager.monthlyTasks.value.first { it.id == multiStepMonthly.id }
        assertEquals(1, stillActive.currentCount)

        // 3. Cross 1-month deadline without achieving targetCount -> ALL partial progress resets to 0
        val afterMonth = t0 + TaskPools.MONTHLY_FULFILLMENT_WINDOW_MILLIS + 1_000L
        RoadmapManager.refreshCyclesIfNeeded(app, nowMillis = afterMonth)
        val expiredTask = RoadmapManager.monthlyTasks.value.first { it.id == multiStepMonthly.id }
        assertEquals("Expired >30d Monthly task must reset partial progress to 0", 0, expiredTask.currentCount)
        assertEquals(TaskStatus.PENDING, expiredTask.status)
        assertEquals(0L, expiredTask.progressStartedAtMillis)

        // 4. Performing another action after >1 month starts fresh at 1 (never carries over expired count)
        RoadmapManager.onActionOccurred(app, triggerAction, nowMillis = afterMonth + 2_000L)
        val restarted = RoadmapManager.monthlyTasks.value.first { it.id == multiStepMonthly.id }
        assertEquals(1, restarted.currentCount)
        assertEquals(TaskStatus.PENDING, restarted.status)
        assertEquals(afterMonth + 2_000L, restarted.progressStartedAtMillis)

        // 5. Completing remaining steps within the fresh 30-day window marks READY_TO_CLAIM
        repeat(multiStepMonthly.targetCount - 1) { step ->
            RoadmapManager.onActionOccurred(
                app,
                triggerAction,
                nowMillis = afterMonth + 60_000L * (step + 2)
            )
        }
        val achieved = RoadmapManager.monthlyTasks.value.first { it.id == multiStepMonthly.id }
        assertEquals(multiStepMonthly.targetCount, achieved.currentCount)
        assertEquals(TaskStatus.READY_TO_CLAIM, achieved.status)
    }
}


