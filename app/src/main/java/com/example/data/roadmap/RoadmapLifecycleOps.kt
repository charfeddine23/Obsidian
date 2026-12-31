package com.example.data.roadmap

import android.content.Context
import com.example.data.local.safeGetBoolean
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import com.example.data.local.safeGetStringSet
import com.example.data.profile.ProfileManager

internal fun RoadmapManager.initImpl(context: Context) {
    if (isInitialized) return
    ProfileManager.init(context)
    XpCalculationEngine.init(context)
    val prefs = getPrefs(context)

    _totalXp.value = prefs.safeGetLong(KEY_TOTAL_XP, 0L)

    val claimedStrSet = prefs.safeGetStringSet(KEY_CLAIMED_STATIONS, emptySet()) ?: emptySet()
    _claimedStations.value = claimedStrSet.mapNotNull { it.toIntOrNull() }.toSet()

    val completedStrSet = prefs.safeGetStringSet(KEY_COMPLETED_TASK_IDS, emptySet()) ?: emptySet()
    _completedTaskIds.value = completedStrSet.toSet()

    _completedTaskTimestamps.value = loadTimestampsMapImpl(prefs.safeGetString(KEY_COMPLETED_TASK_TIMESTAMPS, null))

    val hasResetInventory = prefs.safeGetBoolean("has_reset_inventory_to_zero_v3", false)
    if (!hasResetInventory) {
        _shields24h.value = 0
        _shields48h.value = 0
        _shields72h.value = 0
        prefs.edit()
            .putInt(KEY_SHIELDS_24H, 0)
            .putInt(KEY_SHIELDS_48H, 0)
            .putInt(KEY_SHIELDS_72H, 0)
            .putBoolean("has_reset_inventory_to_zero_v3", true)
            .apply()
    } else {
        _shields24h.value = prefs.safeGetInt(KEY_SHIELDS_24H, 0)
        _shields48h.value = prefs.safeGetInt(KEY_SHIELDS_48H, 0)
        _shields72h.value = prefs.safeGetInt(KEY_SHIELDS_72H, 0)
    }

    // Legacy cache purge for old task schema & phantom initial 50 XP fix
    val tasksCacheVersion = prefs.safeGetInt("key_tasks_matrix_version", 0)
    if (tasksCacheVersion < 8) {
        val edit = prefs.edit()
            .remove("key_keys_common")
            .remove("key_keys_normal")
            .remove("key_keys_rare")
            .remove("key_keys_legendary")
            .remove(KEY_DAILY_TASKS_JSON)
            .remove(KEY_WEEKLY_TASKS_JSON)
            .remove(KEY_MONTHLY_TASKS_JSON)
            .remove(KEY_LAST_DAILY_DATE)
            .remove(KEY_LAST_WEEKLY_CODE)
            .remove(KEY_LAST_MONTHLY_CODE)
            .putInt("key_tasks_matrix_version", 8)

        // If user never completed any tasks and never claimed any stations, clear legacy 50 XP default back to 0 XP
        if (_completedTaskIds.value.isEmpty() && _claimedStations.value.isEmpty() && _totalXp.value == 50L) {
            _totalXp.value = 0L
            edit.putLong(KEY_TOTAL_XP, 0L)
        }
        edit.apply()
    }

    // Migrate any completed IDs found in saved task JSONs before cycle evaluation
    val savedDaily = loadTasksImpl(context, KEY_DAILY_TASKS_JSON)
    val savedWeekly = loadTasksImpl(context, KEY_WEEKLY_TASKS_JSON)
    val savedMonthly = loadTasksImpl(context, KEY_MONTHLY_TASKS_JSON)
    val savedYearly = loadTasksImpl(context, KEY_YEARLY_TASKS_JSON)

    val extraCompleted = (savedDaily.orEmpty() + savedWeekly.orEmpty() + savedMonthly.orEmpty() + savedYearly.orEmpty())
        .filter { it.isCompleted }
        .map { it.id }
    if (extraCompleted.isNotEmpty() && !extraCompleted.all { it in _completedTaskIds.value }) {
        val mergedCompleted = _completedTaskIds.value + extraCompleted
        _completedTaskIds.value = mergedCompleted
        prefs.edit().putStringSet(KEY_COMPLETED_TASK_IDS, mergedCompleted).apply()
    }

    syncTimeframeCyclesImpl(context, savedDaily, savedWeekly, savedMonthly)

    // 4. Annual / Master Goals Tasks (Full 250 batch from day 1; completed shift to bottom archive)
    val annualTasks = TaskPools.getEverlastingTasks(_completedTaskIds.value, savedYearly.orEmpty())
    _yearlyTasks.value = annualTasks
    if (savedYearly == null || annualTasks != savedYearly) {
        saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, annualTasks)
    }

    _xpHistory.value = loadXpHistoryImpl(prefs.safeGetString(KEY_XP_HISTORY_JSON, null))

    isInitialized = true
}

internal fun RoadmapManager.refreshCyclesIfNeededImpl(context: Context, nowMillis: Long) {
    if (!isInitialized) {
        initImpl(context)
    }
    syncTimeframeCyclesImpl(context, _dailyTasks.value, _weeklyTasks.value, _monthlyTasks.value, now = nowMillis)
    evaluateMilestoneFeats(context)
}

internal fun RoadmapManager.syncTimeframeCyclesImpl(
    context: Context,
    currentDaily: List<TaskItem>?,
    currentWeekly: List<TaskItem>?,
    currentMonthly: List<TaskItem>?,
    now: Long = System.currentTimeMillis()
) {
    val prefs = getPrefs(context)
    val completed = _completedTaskIds.value

    fun normalizeInCycleList(list: List<TaskItem>, period: TaskPeriod): Pair<List<TaskItem>, Boolean> {
        var modified = false
        val filtered = list.filter { !it.isCompleted && it.id !in completed }.map { item ->
            var nextItem = item
            if (nextItem.unlockAtMillis in 1L..now) {
                modified = true
                nextItem = nextItem.copy(unlockAtMillis = 0L)
            }
            if (period == TaskPeriod.DAILY &&
                nextItem.status == TaskStatus.PENDING &&
                nextItem.currentCount > 0 &&
                (nextItem.isDailyWindowExpired(now) || nextItem.progressStartedAtMillis <= 0L)
            ) {
                modified = true
                nextItem = nextItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }
            if (period == TaskPeriod.WEEKLY &&
                nextItem.status == TaskStatus.PENDING &&
                nextItem.currentCount > 0 &&
                (nextItem.isWeeklyWindowExpired(now) || nextItem.progressStartedAtMillis <= 0L)
            ) {
                modified = true
                nextItem = nextItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }
            if (period == TaskPeriod.MONTHLY &&
                nextItem.status == TaskStatus.PENDING &&
                nextItem.currentCount > 0 &&
                (nextItem.isMonthlyWindowExpired(now) || nextItem.progressStartedAtMillis <= 0L)
            ) {
                modified = true
                nextItem = nextItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }
            nextItem
        }
        if (filtered.size != list.size) modified = true
        return TaskPools.sortTasksProgressively(filtered, now) to modified
    }

    // 1. Daily Cycle (Capacity 5, new tasks unlock at 12:00 AM midnight; partial attempts expire after 24h)
    val today = TaskPools.todayDateString(now)
    val lastDate = prefs.safeGetString(KEY_LAST_DAILY_DATE, null)
    if (lastDate != today || currentDaily == null) {
        val daysDelta = TaskPools.daysBetweenDateStrings(lastDate, today)
        val freshDaily = TaskPools.fillActiveBatch(
            period = TaskPeriod.DAILY,
            existingPending = currentDaily.orEmpty(),
            completedIds = completed,
            seedKey = today,
            batchSize = 5,
            nowMillis = now,
            expireStaleDailyProgress = daysDelta >= 2 || daysDelta < 0
        )
        _dailyTasks.value = freshDaily
        saveTasksImpl(context, KEY_DAILY_TASKS_JSON, freshDaily)
        prefs.edit().putString(KEY_LAST_DAILY_DATE, today).apply()
    } else {
        val (activeOnly, changed) = normalizeInCycleList(currentDaily, TaskPeriod.DAILY)
        _dailyTasks.value = activeOnly
        if (changed) {
            saveTasksImpl(context, KEY_DAILY_TASKS_JSON, activeOnly)
        }
    }

    // 2. Weekly Cycle (Capacity 7, Sunday 12:00 AM grant day; partial attempts expire after 7 days)
    val currentWeek = TaskPools.currentWeekString(now)
    val lastWeek = prefs.safeGetString(KEY_LAST_WEEKLY_CODE, null)
    if (lastWeek != currentWeek || currentWeekly == null) {
        val weeksDelta = TaskPools.weeksBetweenWeekStrings(lastWeek, currentWeek)
        val freshWeekly = TaskPools.fillActiveBatch(
            period = TaskPeriod.WEEKLY,
            existingPending = currentWeekly.orEmpty(),
            completedIds = completed,
            seedKey = currentWeek,
            batchSize = 7,
            nowMillis = now,
            expireStaleWeeklyProgress = weeksDelta >= 2 || weeksDelta < 0
        )
        _weeklyTasks.value = freshWeekly
        saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, freshWeekly)
        prefs.edit().putString(KEY_LAST_WEEKLY_CODE, currentWeek).apply()
    } else {
        val (activeOnly, changed) = normalizeInCycleList(currentWeekly, TaskPeriod.WEEKLY)
        _weeklyTasks.value = activeOnly
        if (changed) {
            saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, activeOnly)
        }
    }

    // 3. Monthly Cycle (Capacity 10, 1st of month 12:00 AM grant day; partial attempts expire after 1 month)
    val currentMonth = TaskPools.currentMonthString(now)
    val lastMonth = prefs.safeGetString(KEY_LAST_MONTHLY_CODE, null)
    if (lastMonth != currentMonth || currentMonthly == null) {
        val monthsDelta = TaskPools.monthsBetweenMonthStrings(lastMonth, currentMonth)
        val freshMonthly = TaskPools.fillActiveBatch(
            period = TaskPeriod.MONTHLY,
            existingPending = currentMonthly.orEmpty(),
            completedIds = completed,
            seedKey = currentMonth,
            batchSize = 10,
            nowMillis = now,
            expireStaleMonthlyProgress = monthsDelta >= 2 || monthsDelta < 0
        )
        _monthlyTasks.value = freshMonthly
        saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, freshMonthly)
        prefs.edit().putString(KEY_LAST_MONTHLY_CODE, currentMonth).apply()
    } else {
        val (activeOnly, changed) = normalizeInCycleList(currentMonthly, TaskPeriod.MONTHLY)
        _monthlyTasks.value = activeOnly
        if (changed) {
            saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, activeOnly)
        }
    }
}

internal fun RoadmapManager.resetForTestingImpl(context: Context) {
    isInitialized = false
    XpCalculationEngine.resetForTesting(context)
    initImpl(context)
}

internal fun RoadmapManager.resetStateForFreshOnlineSessionImpl(context: Context) {
    isInitialized = false
    XpCalculationEngine.resetForTesting(context)
    initImpl(context)
}

internal fun RoadmapManager.clearForOfflineStateImpl(context: Context) {
    XpCalculationEngine.clearForOfflineState(context)
    _totalXp.value = 0L
    _claimedStations.value = emptySet()
    _completedTaskIds.value = emptySet()
    _completedTaskTimestamps.value = emptyMap()
    _dailyTasks.value = emptyList()
    _weeklyTasks.value = emptyList()
    _monthlyTasks.value = emptyList()
    _yearlyTasks.value = emptyList()
    _shields24h.value = 0
    _shields48h.value = 0
    _shields72h.value = 0
    _xpHistory.value = emptyList()
    getPrefs(context).edit().clear().apply()
    isInitialized = true
}

internal fun RoadmapManager.resetInventoryToZeroImpl(context: Context) {
    initImpl(context)
    ProfileManager.resetSkipKeysToZero(context)
    _shields24h.value = 0
    _shields48h.value = 0
    _shields72h.value = 0
    getPrefs(context).edit()
        .putInt(KEY_SHIELDS_24H, 0)
        .putInt(KEY_SHIELDS_48H, 0)
        .putInt(KEY_SHIELDS_72H, 0)
        .apply()
}

internal fun RoadmapManager.hardResetAllTaskCompletionStatesImpl(context: Context) {
    initImpl(context)
    _completedTaskIds.value = emptySet()
    _completedTaskTimestamps.value = emptyMap()

    val today = TaskPools.todayDateString()
    val currentWeek = TaskPools.currentWeekString()
    val currentMonth = TaskPools.currentMonthString()

    val freshDaily = TaskPools.getRotatedDailyTasks(emptySet(), today)
    val freshWeekly = TaskPools.getRotatedWeeklyTasks(emptySet(), currentWeek)
    val freshMonthly = TaskPools.getRotatedMonthlyTasks(emptySet(), currentMonth)
    val freshEverlasting = TaskPools.getEverlastingTasks(emptySet())

    _dailyTasks.value = freshDaily
    _weeklyTasks.value = freshWeekly
    _monthlyTasks.value = freshMonthly
    _yearlyTasks.value = freshEverlasting

    getPrefs(context).edit()
        .remove(KEY_COMPLETED_TASK_IDS)
        .remove(KEY_COMPLETED_TASK_TIMESTAMPS)
        .remove(KEY_DAILY_TASKS_JSON)
        .remove(KEY_WEEKLY_TASKS_JSON)
        .remove(KEY_MONTHLY_TASKS_JSON)
        .remove(KEY_YEARLY_TASKS_JSON)
        .putString(KEY_LAST_DAILY_DATE, today)
        .putString(KEY_LAST_WEEKLY_CODE, currentWeek)
        .putString(KEY_LAST_MONTHLY_CODE, currentMonth)
        .apply()

    saveTasksImpl(context, KEY_DAILY_TASKS_JSON, freshDaily)
    saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, freshWeekly)
    saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, freshMonthly)
    saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, freshEverlasting)
}

internal fun RoadmapManager.syncShieldInventoryCountsImpl(
    context: Context,
    shields24h: Int,
    shields48h: Int,
    shields72h: Int
) {
    initImpl(context)
    val safe24 = shields24h.coerceAtLeast(0)
    val safe48 = shields48h.coerceAtLeast(0)
    val safe72 = shields72h.coerceAtLeast(0)
    _shields24h.value = safe24
    _shields48h.value = safe48
    _shields72h.value = safe72
    getPrefs(context).edit()
        .putInt(KEY_SHIELDS_24H, safe24)
        .putInt(KEY_SHIELDS_48H, safe48)
        .putInt(KEY_SHIELDS_72H, safe72)
        .apply()
}

internal fun RoadmapManager.resetAllLevelsToZeroImpl(
    context: Context,
    excludedPersonIds: Set<Long>
) {
    initImpl(context)
    XpCalculationEngine.resetAllToZero(context, excludedPersonIds)
    _totalXp.value = 0L
    _claimedStations.value = emptySet()
    _completedTaskIds.value = emptySet()
    _completedTaskTimestamps.value = emptyMap()
    _shields24h.value = 0
    _shields48h.value = 0
    _shields72h.value = 0
    _xpHistory.value = emptyList()

    val today = TaskPools.todayDateString()
    val currentWeek = TaskPools.currentWeekString()
    val currentMonth = TaskPools.currentMonthString()

    val freshDaily = TaskPools.getRotatedDailyTasks(emptySet(), today)
    val freshWeekly = TaskPools.getRotatedWeeklyTasks(emptySet(), currentWeek)
    val freshMonthly = TaskPools.getRotatedMonthlyTasks(emptySet(), currentMonth)
    val freshEverlasting = TaskPools.getEverlastingTasks(emptySet())

    _dailyTasks.value = freshDaily
    _weeklyTasks.value = freshWeekly
    _monthlyTasks.value = freshMonthly
    _yearlyTasks.value = freshEverlasting

    getPrefs(context).edit()
        .putLong(KEY_TOTAL_XP, 0L)
        .remove(KEY_CLAIMED_STATIONS)
        .remove(KEY_COMPLETED_TASK_IDS)
        .remove(KEY_COMPLETED_TASK_TIMESTAMPS)
        .remove(KEY_DAILY_TASKS_JSON)
        .remove(KEY_WEEKLY_TASKS_JSON)
        .remove(KEY_MONTHLY_TASKS_JSON)
        .remove(KEY_YEARLY_TASKS_JSON)
        .remove(KEY_XP_HISTORY_JSON)
        .putString(KEY_LAST_DAILY_DATE, today)
        .putString(KEY_LAST_WEEKLY_CODE, currentWeek)
        .putString(KEY_LAST_MONTHLY_CODE, currentMonth)
        .putInt(KEY_SHIELDS_24H, 0)
        .putInt(KEY_SHIELDS_48H, 0)
        .putInt(KEY_SHIELDS_72H, 0)
        .putBoolean("has_reset_inventory_to_zero_v3", true)
        .apply()

    saveTasksImpl(context, KEY_DAILY_TASKS_JSON, freshDaily)
    saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, freshWeekly)
    saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, freshMonthly)
    saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, freshEverlasting)
}
