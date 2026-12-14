package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.flame.FlameLogEntry
import com.example.data.flame.FlameManager
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.RewardType
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.StationState
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.TaskStatus
import com.example.data.roadmap.XpCalculationEngine
import com.example.data.roadmap.XpSourceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapEngineTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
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

