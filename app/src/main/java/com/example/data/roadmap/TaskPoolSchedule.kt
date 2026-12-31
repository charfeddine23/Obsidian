package com.example.data.roadmap

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.Random

// ==========================================
// DATE SEED, GRANT SCHEDULE & COOLDOWN HELPERS
// ==========================================

internal fun TaskPools.todayDateStringImpl(nowMillis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
}

internal fun TaskPools.daysBetweenDateStringsImpl(startDate: String?, endDate: String): Int {
    if (startDate.isNullOrBlank()) return Int.MAX_VALUE
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val start = sdf.parse(startDate.trim()) ?: return Int.MAX_VALUE
        val end = sdf.parse(endDate.trim()) ?: return Int.MAX_VALUE
        kotlin.math.round((end.time - start.time) / TaskPools.DAILY_FULFILLMENT_WINDOW_MILLIS.toDouble()).toInt()
    } catch (e: Exception) {
        Log.w("TaskPools", "Failed to parse day strings", e)
        Int.MAX_VALUE
    }
}

internal fun TaskPools.currentWeekStringImpl(nowMillis: Long): String {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        val daysSinceSunday = (get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
        add(Calendar.DAY_OF_YEAR, -daysSinceSunday)
    }
    return "SUN_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

internal fun TaskPools.weeksBetweenWeekStringsImpl(startWeek: String?, endWeek: String): Int {
    if (startWeek.isNullOrBlank()) return Int.MAX_VALUE
    val startDate = startWeek.trim().removePrefix("SUN_")
    val endDate = endWeek.trim().removePrefix("SUN_")
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val start = sdf.parse(startDate) ?: return Int.MAX_VALUE
        val end = sdf.parse(endDate) ?: return Int.MAX_VALUE
        kotlin.math.round((end.time - start.time) / TaskPools.WEEKLY_FULFILLMENT_WINDOW_MILLIS.toDouble()).toInt()
    } catch (e: Exception) {
        Log.w("TaskPools", "Failed to parse week strings", e)
        Int.MAX_VALUE
    }
}

internal fun TaskPools.currentMonthStringImpl(nowMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    return "${year}_M${String.format(Locale.US, "%02d", month)}"
}

internal fun TaskPools.monthsBetweenMonthStringsImpl(startMonth: String?, endMonth: String): Int {
    if (startMonth.isNullOrBlank()) return Int.MAX_VALUE
    return try {
        val sParts = startMonth.trim().split("_M")
        val eParts = endMonth.trim().split("_M")
        if (sParts.size != 2 || eParts.size != 2) return Int.MAX_VALUE
        val sYear = sParts[0].toInt()
        val sM = sParts[1].toInt()
        val eYear = eParts[0].toInt()
        val eM = eParts[1].toInt()
        ((eYear - sYear) * 12) + (eM - sM)
    } catch (e: Exception) {
        Log.w("TaskPools", "Failed to parse month strings", e)
        Int.MAX_VALUE
    }
}

internal fun TaskPools.nextDailyResetMillisImpl(nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

internal fun TaskPools.nextSundayResetMillisImpl(nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        val daysUntilSunday = ((Calendar.SUNDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7).let { if (it == 0) 7 else it }
        add(Calendar.DAY_OF_YEAR, daysUntilSunday)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

internal fun TaskPools.nextMonthlyResetMillisImpl(nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.MONTH, 1)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

internal fun TaskPools.getNextCycleResetMillisImpl(period: TaskPeriod, nowMillis: Long): Long {
    return when (period) {
        TaskPeriod.DAILY -> nextDailyResetMillis(nowMillis)
        TaskPeriod.WEEKLY -> nextSundayResetMillis(nowMillis)
        TaskPeriod.MONTHLY -> nextMonthlyResetMillis(nowMillis)
        TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> 0L
    }
}

internal fun TaskPools.formatRemainingCountdownImpl(unlockAtMillis: Long, nowMillis: Long, lang: String): String {
    val diff = (unlockAtMillis - nowMillis).coerceAtLeast(0L)
    val totalSeconds = diff / 1000L
    val days = totalSeconds / 86400L
    val hours = (totalSeconds % 86400L) / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val hms = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    return if (days > 0L) {
        if (lang == "ar") "${days}ي $hms" else "${days}d $hms"
    } else {
        hms
    }
}

internal fun TaskPools.sortTasksProgressivelyImpl(tasks: List<TaskItem>, nowMillis: Long): List<TaskItem> {
    return tasks.sortedWith(
        compareBy<TaskItem> { !it.isReadyToClaim }
            .thenBy { it.isLocked(nowMillis) }
            .thenBy { it.difficultyTier }
            .thenBy { it.xpBounty }
            .thenBy { it.targetCount }
            .thenBy { it.id }
    )
}

internal fun TaskPools.fillActiveBatchImpl(
    period: TaskPeriod,
    existingPending: List<TaskItem>,
    completedIds: Set<String>,
    seedKey: String,
    batchSize: Int,
    nowMillis: Long,
    expireStaleDailyProgress: Boolean,
    expireStaleWeeklyProgress: Boolean,
    expireStaleMonthlyProgress: Boolean
): List<TaskItem> {
    val pool = when (period) {
        TaskPeriod.DAILY -> ALL_DAILY_TASKS
        TaskPeriod.WEEKLY -> ALL_WEEKLY_TASKS
        TaskPeriod.MONTHLY -> ALL_MONTHLY_TASKS
        TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> ALL_EVERLASTING_TASKS
    }
    val carriedOver = existingPending
        .filter { !it.isCompleted && it.id !in completedIds }
        .distinctBy { it.id }
        .map { existing ->
            val freshMeta = findById(existing.id) ?: existing
            val unlockedTime = if (existing.unlockAtMillis <= nowMillis) 0L else existing.unlockAtMillis
            val resolvedStatus = when {
                existing.status == TaskStatus.READY_TO_CLAIM || existing.currentCount >= freshMeta.targetCount -> TaskStatus.READY_TO_CLAIM
                else -> TaskStatus.PENDING
            }
            val isDailyPendingExpired = period == TaskPeriod.DAILY &&
                resolvedStatus == TaskStatus.PENDING &&
                existing.currentCount > 0 &&
                (expireStaleDailyProgress || existing.isDailyWindowExpired(nowMillis) || existing.progressStartedAtMillis <= 0L)
            val isWeeklyPendingExpired = period == TaskPeriod.WEEKLY &&
                resolvedStatus == TaskStatus.PENDING &&
                existing.currentCount > 0 &&
                (expireStaleWeeklyProgress || existing.isWeeklyWindowExpired(nowMillis) || existing.progressStartedAtMillis <= 0L)
            val isMonthlyPendingExpired = period == TaskPeriod.MONTHLY &&
                resolvedStatus == TaskStatus.PENDING &&
                existing.currentCount > 0 &&
                (expireStaleMonthlyProgress || existing.isMonthlyWindowExpired(nowMillis) || existing.progressStartedAtMillis <= 0L)
            val resolvedCount = when {
                resolvedStatus == TaskStatus.READY_TO_CLAIM -> freshMeta.targetCount
                isDailyPendingExpired || isWeeklyPendingExpired || isMonthlyPendingExpired -> 0
                else -> existing.currentCount.coerceIn(0, (freshMeta.targetCount - 1).coerceAtLeast(0))
            }
            val resolvedProgressStart = when {
                period != TaskPeriod.DAILY && period != TaskPeriod.WEEKLY && period != TaskPeriod.MONTHLY -> 0L
                resolvedCount == 0 -> 0L
                else -> existing.progressStartedAtMillis.coerceAtLeast(0L)
            }
            freshMeta.copy(
                currentCount = resolvedCount,
                status = resolvedStatus,
                unlockAtMillis = unlockedTime,
                progressStartedAtMillis = resolvedProgressStart
            )
        }
        .take(batchSize)

    val existingIds = carriedOver.map { it.id }.toSet()
    val needed = (batchSize - carriedOver.size).coerceAtLeast(0)
    val candidates = pool.filter { it.id !in completedIds && it.id !in existingIds }
    val newlyDrawn = if (needed > 0 && candidates.isNotEmpty()) {
        candidates.shuffled(Random(seedKey.hashCode().toLong())).take(needed)
    } else {
        emptyList()
    }
    return sortTasksProgressively(carriedOver + newlyDrawn, nowMillis)
}

internal fun TaskPools.drawReplacementTaskImpl(
    period: TaskPeriod,
    excludedIds: Set<String>,
    unlockAtMillis: Long,
    seedMillis: Long
): TaskItem? {
    val pool = when (period) {
        TaskPeriod.DAILY -> ALL_DAILY_TASKS
        TaskPeriod.WEEKLY -> ALL_WEEKLY_TASKS
        TaskPeriod.MONTHLY -> ALL_MONTHLY_TASKS
        TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> return null
    }
    val candidates = pool.filter { it.id !in excludedIds }
    if (candidates.isEmpty()) return null
    return candidates.shuffled(Random(seedMillis xor excludedIds.size.toLong())).first()
        .copy(
            currentCount = 0,
            status = TaskStatus.PENDING,
            unlockAtMillis = unlockAtMillis,
            progressStartedAtMillis = 0L
        )
}

internal fun TaskPools.getEverlastingTasksImpl(
    completedIds: Set<String>,
    existingSaved: List<TaskItem>
): List<TaskItem> {
    val savedById = existingSaved.associateBy { it.id }
    val activeUnclaimed = ALL_EVERLASTING_TASKS.mapNotNull { task ->
        val saved = savedById[task.id]
        val alreadyClaimed = (task.id in completedIds) || (saved != null && saved.isCompleted)
        if (alreadyClaimed) {
            null
        } else {
            val isReady = saved != null && (saved.status == TaskStatus.READY_TO_CLAIM || saved.currentCount >= task.targetCount)
            if (isReady) {
                task.copy(
                    status = TaskStatus.READY_TO_CLAIM,
                    currentCount = task.targetCount,
                    unlockAtMillis = 0L,
                    progressStartedAtMillis = 0L
                )
            } else {
                val savedProgress = (saved?.currentCount ?: 0).coerceIn(0, (task.targetCount - 1).coerceAtLeast(0))
                task.copy(
                    status = TaskStatus.PENDING,
                    currentCount = savedProgress,
                    unlockAtMillis = 0L,
                    progressStartedAtMillis = 0L
                )
            }
        }
    }
    return sortTasksProgressively(activeUnclaimed)
}
