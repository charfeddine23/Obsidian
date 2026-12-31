package com.example.data.roadmap

import android.content.Context
import com.example.data.deviations.DeviationsManager
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager

internal fun RoadmapManager.finalizeAndReplaceTaskImpl(
    context: Context,
    taskId: String,
    allowPendingDirect: Boolean
): Boolean {
    initImpl(context)
    val now = System.currentTimeMillis()
    var found = false
    var awardedXp = 0
    var claimedTask: TaskItem? = null

    val updatedCompleted = _completedTaskIds.value.toMutableSet()
    updatedCompleted.add(taskId)

    fun tryClaimInRotationalList(
        currentList: List<TaskItem>,
        period: TaskPeriod
    ): Pair<List<TaskItem>, Boolean> {
        val idx = currentList.indexOfFirst { item ->
            item.id == taskId && !item.isLocked(now) &&
                (item.status == TaskStatus.READY_TO_CLAIM || (allowPendingDirect && item.status == TaskStatus.PENDING))
        }
        if (idx < 0) return currentList to false

        val target = currentList[idx]
        found = true
        awardedXp = target.xpBounty
        claimedTask = target

        val remaining = currentList.filterNot { it.id == taskId }.toMutableList()
        val excludedIds = updatedCompleted + remaining.map { it.id }
        val replacement = TaskPools.drawReplacementTask(
            period = period,
            excludedIds = excludedIds,
            unlockAtMillis = TaskPools.getNextCycleResetMillis(period, now),
            seedMillis = now
        )
        if (replacement != null) {
            remaining.add(replacement)
        }
        return TaskPools.sortTasksProgressively(remaining, now) to true
    }

    val (nextDaily, dailyMatched) = tryClaimInRotationalList(_dailyTasks.value, TaskPeriod.DAILY)
    if (dailyMatched) {
        _dailyTasks.value = nextDaily
        saveTasksImpl(context, KEY_DAILY_TASKS_JSON, nextDaily)
    }

    if (!found) {
        val (nextWeekly, weeklyMatched) = tryClaimInRotationalList(_weeklyTasks.value, TaskPeriod.WEEKLY)
        if (weeklyMatched) {
            _weeklyTasks.value = nextWeekly
            saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, nextWeekly)
        }
    }

    if (!found) {
        val (nextMonthly, monthlyMatched) = tryClaimInRotationalList(_monthlyTasks.value, TaskPeriod.MONTHLY)
        if (monthlyMatched) {
            _monthlyTasks.value = nextMonthly
            saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, nextMonthly)
        }
    }

    if (!found) {
        val targetYearly = _yearlyTasks.value.find { item ->
            item.id == taskId && !item.isLocked(now) &&
                (item.status == TaskStatus.READY_TO_CLAIM || (allowPendingDirect && item.status == TaskStatus.PENDING))
        }
        if (targetYearly != null) {
            found = true
            awardedXp = targetYearly.xpBounty
            claimedTask = targetYearly
            // Transfer directly out of active Eternal list into Completed Tasks Ledger
            val remainingYearly = TaskPools.sortTasksProgressively(
                _yearlyTasks.value.filterNot { it.id == taskId },
                now
            )
            _yearlyTasks.value = remainingYearly
            saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, remainingYearly)
        }
    }

    if (found) {
        _completedTaskIds.value = updatedCompleted
        val updatedTimestamps = _completedTaskTimestamps.value.toMutableMap().apply {
            put(taskId, now)
        }
        _completedTaskTimestamps.value = updatedTimestamps

        getPrefs(context).edit()
            .putStringSet(KEY_COMPLETED_TASK_IDS, updatedCompleted)
            .putString(KEY_COMPLETED_TASK_TIMESTAMPS, timestampsToJsonImpl(updatedTimestamps))
            .apply()

        if (awardedXp > 0) {
            val t = claimedTask
            if (t != null) {
                addXp(
                    context = context,
                    amount = awardedXp.toLong(),
                    category = XpSourceCategory.TASK,
                    concernedParty = t.title,
                    concernedPartyEn = t.titleEn,
                    detail = "إنجاز مهمة ${periodLabelAr(t.period)}",
                    detailEn = "Completed ${periodLabelEn(t.period)} Task"
                )
            } else {
                addXp(context, awardedXp)
            }
        }
    }
    return found
}

internal fun RoadmapManager.useSkipKeyForTaskImpl(context: Context, taskId: String): Boolean {
    initImpl(context)
    val now = System.currentTimeMillis()
    val allTasks = _dailyTasks.value + _weeklyTasks.value + _monthlyTasks.value + _yearlyTasks.value
    val task = allTasks.find { it.id == taskId } ?: return false
    if (task.status != TaskStatus.PENDING) return false
    if (!task.canBeSkipped) return false
    if (task.isLocked(now)) return false

    val hasKey = ProfileManager.consumeSkipKey(context, task.requiredSkipKey)
    if (!hasKey) return false

    val prefs = getPrefs(context)
    val awardedXp = task.xpBounty

    val updatedCompleted = _completedTaskIds.value.toMutableSet()
    updatedCompleted.add(taskId)
    _completedTaskIds.value = updatedCompleted

    val updatedTimestamps = _completedTaskTimestamps.value.toMutableMap().apply {
        put(taskId, now)
    }
    _completedTaskTimestamps.value = updatedTimestamps

    fun replaceInPeriod(list: List<TaskItem>, period: TaskPeriod): List<TaskItem>? {
        if (list.none { it.id == taskId }) return null
        val remaining = list.filterNot { it.id == taskId }.toMutableList()
        val replacement = TaskPools.drawReplacementTask(
            period = period,
            excludedIds = updatedCompleted + remaining.map { it.id },
            unlockAtMillis = TaskPools.getNextCycleResetMillis(period, now),
            seedMillis = now
        )
        if (replacement != null) {
            remaining.add(replacement)
        }
        return TaskPools.sortTasksProgressively(remaining, now)
    }

    replaceInPeriod(_dailyTasks.value, TaskPeriod.DAILY)?.let {
        _dailyTasks.value = it
        saveTasksImpl(context, KEY_DAILY_TASKS_JSON, it)
    }
    replaceInPeriod(_weeklyTasks.value, TaskPeriod.WEEKLY)?.let {
        _weeklyTasks.value = it
        saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, it)
    }
    replaceInPeriod(_monthlyTasks.value, TaskPeriod.MONTHLY)?.let {
        _monthlyTasks.value = it
        saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, it)
    }

    prefs.edit()
        .putStringSet(KEY_COMPLETED_TASK_IDS, updatedCompleted)
        .putString(KEY_COMPLETED_TASK_TIMESTAMPS, timestampsToJsonImpl(updatedTimestamps))
        .apply()

    if (awardedXp > 0) {
        addXp(
            context = context,
            amount = awardedXp.toLong(),
            category = XpSourceCategory.SKIP_KEY,
            concernedParty = task.title,
            concernedPartyEn = task.titleEn,
            detail = "تجاوز بمفتاح تخطي (${keyLabelAr(task.requiredSkipKey)})",
            detailEn = "Skipped with ${keyLabelEn(task.requiredSkipKey)}"
        )
    }
    onActionOccurredImpl(context, "KEY", System.currentTimeMillis())
    return true
}

internal fun RoadmapManager.onActionOccurredImpl(context: Context, actionType: String, nowMillis: Long) {
    initImpl(context)
    val now = nowMillis

    fun advanceList(list: List<TaskItem>): Pair<List<TaskItem>, Boolean> {
        var changed = false
        val updated = list.map { item ->
            val isEternal = item.period == TaskPeriod.YEARLY || item.period == TaskPeriod.EVERLASTING
            var effectiveItem = when {
                isEternal && (item.unlockAtMillis != 0L || item.progressStartedAtMillis != 0L) -> {
                    changed = true
                    item.copy(unlockAtMillis = 0L, progressStartedAtMillis = 0L)
                }
                !isEternal && item.unlockAtMillis in 1L..now -> {
                    changed = true
                    item.copy(unlockAtMillis = 0L)
                }
                else -> item
            }

            // Daily Tasks Rule: target MUST be reached within 24 hours; otherwise prior partial progress is voided
            if (effectiveItem.period == TaskPeriod.DAILY &&
                effectiveItem.status == TaskStatus.PENDING &&
                effectiveItem.currentCount > 0 &&
                (effectiveItem.progressStartedAtMillis <= 0L ||
                    (now - effectiveItem.progressStartedAtMillis) > TaskPools.DAILY_FULFILLMENT_WINDOW_MILLIS)
            ) {
                changed = true
                effectiveItem = effectiveItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }

            // Weekly Tasks Rule: target MUST be reached within 1 week (7 days); otherwise prior partial progress is voided
            if (effectiveItem.period == TaskPeriod.WEEKLY &&
                effectiveItem.status == TaskStatus.PENDING &&
                effectiveItem.currentCount > 0 &&
                (effectiveItem.progressStartedAtMillis <= 0L ||
                    (now - effectiveItem.progressStartedAtMillis) > TaskPools.WEEKLY_FULFILLMENT_WINDOW_MILLIS)
            ) {
                changed = true
                effectiveItem = effectiveItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }

            // Monthly Tasks Rule: target MUST be reached within 1 month (30 days); otherwise prior partial progress is voided
            if (effectiveItem.period == TaskPeriod.MONTHLY &&
                effectiveItem.status == TaskStatus.PENDING &&
                effectiveItem.currentCount > 0 &&
                (effectiveItem.progressStartedAtMillis <= 0L ||
                    (now - effectiveItem.progressStartedAtMillis) > TaskPools.MONTHLY_FULFILLMENT_WINDOW_MILLIS)
            ) {
                changed = true
                effectiveItem = effectiveItem.copy(currentCount = 0, progressStartedAtMillis = 0L)
            }

            if (effectiveItem.status == TaskStatus.PENDING &&
                !effectiveItem.isLocked(now) &&
                shouldIncrementTask(effectiveItem, actionType)
            ) {
                changed = true
                val startedAt = if (
                    effectiveItem.period == TaskPeriod.DAILY ||
                    effectiveItem.period == TaskPeriod.WEEKLY ||
                    effectiveItem.period == TaskPeriod.MONTHLY
                ) {
                    if (effectiveItem.currentCount == 0 || effectiveItem.progressStartedAtMillis <= 0L) now
                    else effectiveItem.progressStartedAtMillis
                } else {
                    0L
                }
                val newCount = effectiveItem.currentCount + 1
                if (newCount >= effectiveItem.targetCount) {
                    effectiveItem.copy(
                        currentCount = effectiveItem.targetCount,
                        status = TaskStatus.READY_TO_CLAIM,
                        progressStartedAtMillis = startedAt
                    )
                } else {
                    effectiveItem.copy(
                        currentCount = newCount,
                        progressStartedAtMillis = startedAt
                    )
                }
            } else {
                effectiveItem
            }
        }
        return if (changed) TaskPools.sortTasksProgressively(updated, now) to true else list to false
    }

    val (newDaily, dailyChanged) = advanceList(_dailyTasks.value)
    if (dailyChanged) {
        _dailyTasks.value = newDaily
        saveTasksImpl(context, KEY_DAILY_TASKS_JSON, newDaily)
    }

    val (newWeekly, weeklyChanged) = advanceList(_weeklyTasks.value)
    if (weeklyChanged) {
        _weeklyTasks.value = newWeekly
        saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, newWeekly)
    }

    val (newMonthly, monthlyChanged) = advanceList(_monthlyTasks.value)
    if (monthlyChanged) {
        _monthlyTasks.value = newMonthly
        saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, newMonthly)
    }

    val (newYearly, yearlyChanged) = advanceList(_yearlyTasks.value)
    if (yearlyChanged) {
        _yearlyTasks.value = newYearly
        saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, newYearly)
    }
}

internal fun RoadmapManager.getTasksLedgerSnapshotImpl(): List<TaskLedgerEntry> {
    val activeById = (_dailyTasks.value + _weeklyTasks.value + _monthlyTasks.value + _yearlyTasks.value)
        .associateBy { it.id }
    val completedIds = _completedTaskIds.value
    val timestamps = _completedTaskTimestamps.value

    return TaskPools.ALL_1000_TASKS.map { catalogTask ->
        val live = activeById[catalogTask.id]
        when {
            live != null -> TaskLedgerEntry(task = live, completedAtMillis = null)
            catalogTask.id in completedIds -> TaskLedgerEntry(
                task = catalogTask.copy(
                    status = TaskStatus.COMPLETED,
                    currentCount = catalogTask.targetCount,
                    unlockAtMillis = 0L
                ),
                completedAtMillis = timestamps[catalogTask.id]
            )
            else -> TaskLedgerEntry(
                task = catalogTask.copy(
                    status = TaskStatus.PENDING,
                    currentCount = 0,
                    unlockAtMillis = 0L
                ),
                completedAtMillis = null
            )
        }
    }
}

internal fun RoadmapManager.toggleTaskCompletionPreservingXpImpl(context: Context, taskId: String): Boolean? {
    initImpl(context)
    val catalogTask = TaskPools.findById(taskId) ?: return null
    val now = System.currentTimeMillis()
    val activeLive = (_dailyTasks.value + _weeklyTasks.value + _monthlyTasks.value + _yearlyTasks.value)
        .find { it.id == taskId }
    val wasCompleted = (taskId in _completedTaskIds.value) || (activeLive?.isCompleted == true)
    val prefs = getPrefs(context)

    if (wasCompleted) {
        // Toggle COMPLETED -> UNCOMPLETED (PENDING) without deducting any earned XP
        val updatedCompleted = _completedTaskIds.value.toMutableSet().apply { remove(taskId) }
        val updatedTimestamps = _completedTaskTimestamps.value.toMutableMap().apply { remove(taskId) }
        _completedTaskIds.value = updatedCompleted
        _completedTaskTimestamps.value = updatedTimestamps

        fun resetIfInRotationalList(list: List<TaskItem>): Pair<List<TaskItem>, Boolean> {
            var matched = false
            val updated = list.map { item ->
                if (item.id == taskId) {
                    matched = true
                    item.copy(
                        status = TaskStatus.PENDING,
                        currentCount = 0,
                        unlockAtMillis = 0L,
                        progressStartedAtMillis = 0L
                    )
                } else {
                    item
                }
            }
            return if (matched) TaskPools.sortTasksProgressively(updated, now) to true else list to false
        }

        when (catalogTask.period) {
            TaskPeriod.DAILY -> {
                val (next, changed) = resetIfInRotationalList(_dailyTasks.value)
                if (changed) {
                    _dailyTasks.value = next
                    saveTasksImpl(context, KEY_DAILY_TASKS_JSON, next)
                }
            }
            TaskPeriod.WEEKLY -> {
                val (next, changed) = resetIfInRotationalList(_weeklyTasks.value)
                if (changed) {
                    _weeklyTasks.value = next
                    saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, next)
                }
            }
            TaskPeriod.MONTHLY -> {
                val (next, changed) = resetIfInRotationalList(_monthlyTasks.value)
                if (changed) {
                    _monthlyTasks.value = next
                    saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, next)
                }
            }
            TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> {
                val currentYearly = _yearlyTasks.value.toMutableList()
                val existingIdx = currentYearly.indexOfFirst { it.id == taskId }
                val pendingCopy = catalogTask.copy(
                    status = TaskStatus.PENDING,
                    currentCount = 0,
                    unlockAtMillis = 0L
                )
                if (existingIdx >= 0) {
                    currentYearly[existingIdx] = pendingCopy
                } else {
                    currentYearly.add(pendingCopy)
                }
                val sortedYearly = TaskPools.sortTasksProgressively(currentYearly, now)
                _yearlyTasks.value = sortedYearly
                saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, sortedYearly)
            }
        }

        prefs.edit()
            .putStringSet(KEY_COMPLETED_TASK_IDS, updatedCompleted)
            .putString(KEY_COMPLETED_TASK_TIMESTAMPS, timestampsToJsonImpl(updatedTimestamps))
            .apply()
        return false
    } else {
        // Toggle UNCOMPLETED -> COMPLETED without granting or altering XP
        val updatedCompleted = _completedTaskIds.value.toMutableSet().apply { add(taskId) }
        val updatedTimestamps = _completedTaskTimestamps.value.toMutableMap().apply { put(taskId, now) }
        _completedTaskIds.value = updatedCompleted
        _completedTaskTimestamps.value = updatedTimestamps

        fun replaceIfInRotationalList(list: List<TaskItem>, period: TaskPeriod): List<TaskItem>? {
            if (list.none { it.id == taskId }) return null
            val remaining = list.filterNot { it.id == taskId }.toMutableList()
            val excludedIds = updatedCompleted + remaining.map { it.id }
            val replacement = TaskPools.drawReplacementTask(
                period = period,
                excludedIds = excludedIds,
                unlockAtMillis = TaskPools.getNextCycleResetMillis(period, now),
                seedMillis = now
            )
            if (replacement != null) {
                remaining.add(replacement)
            }
            return TaskPools.sortTasksProgressively(remaining, now)
        }

        when (catalogTask.period) {
            TaskPeriod.DAILY -> replaceIfInRotationalList(_dailyTasks.value, TaskPeriod.DAILY)?.let {
                _dailyTasks.value = it
                saveTasksImpl(context, KEY_DAILY_TASKS_JSON, it)
            }
            TaskPeriod.WEEKLY -> replaceIfInRotationalList(_weeklyTasks.value, TaskPeriod.WEEKLY)?.let {
                _weeklyTasks.value = it
                saveTasksImpl(context, KEY_WEEKLY_TASKS_JSON, it)
            }
            TaskPeriod.MONTHLY -> replaceIfInRotationalList(_monthlyTasks.value, TaskPeriod.MONTHLY)?.let {
                _monthlyTasks.value = it
                saveTasksImpl(context, KEY_MONTHLY_TASKS_JSON, it)
            }
            TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> {
                val remainingYearly = TaskPools.sortTasksProgressively(
                    _yearlyTasks.value.filterNot { it.id == taskId },
                    now
                )
                _yearlyTasks.value = remainingYearly
                saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, remainingYearly)
            }
        }

        prefs.edit()
            .putStringSet(KEY_COMPLETED_TASK_IDS, updatedCompleted)
            .putString(KEY_COMPLETED_TASK_TIMESTAMPS, timestampsToJsonImpl(updatedTimestamps))
            .apply()
        return true
    }
}

private fun shouldIncrementTask(item: TaskItem, actionType: String): Boolean {
    return when (actionType) {
        "DEFLAME" -> item.actionTag == "DEFLAME" || item.actionTag == "BALANCE"
        "GIRL" -> item.actionTag == "GIRL" || item.actionTag == "BALANCE"
        "STRIKE" -> item.actionTag == "STRIKE"
        "SHIELD" -> item.actionTag == "SHIELD"
        "KEY" -> item.actionTag == "KEY"
        "POTION" -> item.actionTag == "POTION"
        "PERSON" -> item.actionTag == "PERSON"
        else -> false
    }
}

internal fun RoadmapManager.evaluateMilestoneFeatsImpl(
    context: Context,
    flameScore: Double,
    totalXp: Long,
    hasRebirthImmunity: Boolean
) {
    if (FlameManager.isSimulating.value) return
    initImpl(context)
    val yearly = _yearlyTasks.value
    if (yearly.isEmpty()) return

    val bioPercent = DeviationsManager
        .getBiologicalTier(flameScore)
        .testosteronePercent
    val unlockedStationId = calculateUnlockedStationId(totalXp)

    var changed = false
    val updated = yearly.map { item ->
        if (item.status != TaskStatus.PENDING || item.actionTag != "GENERAL") {
            item
        } else {
            val achieved = when (item.titleEn) {
                "First Luminous Stability: 1,500 Flame Pts" -> flameScore >= 1_500.0
                "Luminous Threshold: 2,000 Pure Flame Pts" -> flameScore >= 2_000.0
                "Bio Calibration: 60% Testosterone" -> bioPercent >= 0.60f
                "Radiant Ascent: 3,500 Flame Pts" -> flameScore >= 3_500.0
                "High Bio Calibration: 75% Testosterone" -> bioPercent >= 0.75f
                "Midway Steadfastness: 5,000 Flame Pts" -> flameScore >= 5_000.0
                "Biological Sovereignty: 90% Testosterone" -> bioPercent >= 0.90f
                "Elite Radiance: 7,500 Flame Pts" -> flameScore >= 7_500.0
                "100% Pure Calibration: Hercules Tier" -> bioPercent >= 1.0f
                "Gabriel Luminous Summit: 10,000 Flame Pts" -> flameScore >= 10_000.0
                "Supreme Ascent: 12,500 Flame Pts" -> flameScore >= 12_500.0
                "High Light Guardian: 15,000 Flame Pts" -> flameScore >= 15_000.0
                "Horizon of Perfection: 17,500 Flame Pts" -> flameScore >= 17_500.0
                "Lord of Penitent Embers: 20,000 Flame Pts" -> flameScore >= 20_000.0
                "Eternal Resurgence Pinnacle: Station 500" -> unlockedStationId >= 500 && hasRebirthImmunity
                else -> false
            }
            if (achieved) {
                changed = true
                item.copy(
                    currentCount = item.targetCount,
                    status = TaskStatus.READY_TO_CLAIM
                )
            } else {
                item
            }
        }
    }
    if (changed) {
        val sorted = TaskPools.sortTasksProgressively(updated)
        _yearlyTasks.value = sorted
        saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, sorted)
    }
}

internal fun RoadmapManager.syncEternalTasksFromRecordsImpl(
    context: Context,
    totalPersons: Int,
    totalStrikes: Int,
    totalDeflame: Int,
    totalGirl: Int
) {
    initImpl(context)
    val yearly = _yearlyTasks.value
    if (yearly.isEmpty()) return

    val safePersons = totalPersons.coerceAtLeast(0)
    val safeStrikes = totalStrikes.coerceAtLeast(0)
    val safeDeflame = totalDeflame.coerceAtLeast(0)
    val safeGirl = totalGirl.coerceAtLeast(0)
    val safeBalance = safeDeflame + safeGirl

    var changed = false
    val updated = yearly.map { item ->
        if (item.status != TaskStatus.PENDING) {
            item
        } else {
            val recordCount = when (item.actionTag) {
                "PERSON" -> safePersons
                "STRIKE" -> safeStrikes
                "DEFLAME" -> safeDeflame
                "GIRL" -> safeGirl
                "BALANCE" -> safeBalance
                else -> 0
            }
            if (recordCount > item.currentCount) {
                changed = true
                val capped = minOf(recordCount, item.targetCount)
                if (capped >= item.targetCount) {
                    item.copy(
                        currentCount = item.targetCount,
                        status = TaskStatus.READY_TO_CLAIM
                    )
                } else {
                    item.copy(currentCount = capped)
                }
            } else {
                item
            }
        }
    }
    if (changed) {
        val sorted = TaskPools.sortTasksProgressively(updated)
        _yearlyTasks.value = sorted
        saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, sorted)
    }
}

internal fun RoadmapManager.advanceEternalActionByImpl(
    context: Context,
    actionType: String,
    delta: Int
) {
    if (delta <= 0) return
    initImpl(context)
    val yearly = _yearlyTasks.value
    if (yearly.isEmpty()) return

    var changed = false
    val updated = yearly.map { item ->
        if (item.status == TaskStatus.PENDING && shouldIncrementTask(item, actionType)) {
            changed = true
            val nextCount = (item.currentCount + delta).coerceAtMost(item.targetCount)
            if (nextCount >= item.targetCount) {
                item.copy(
                    currentCount = item.targetCount,
                    status = TaskStatus.READY_TO_CLAIM
                )
            } else {
                item.copy(currentCount = nextCount)
            }
        } else {
            item
        }
    }
    if (changed) {
        val sorted = TaskPools.sortTasksProgressively(updated)
        _yearlyTasks.value = sorted
        saveTasksImpl(context, KEY_YEARLY_TASKS_JSON, sorted)
    }
}
