package com.example.data.roadmap

import android.content.Context
import android.util.Log
import com.example.data.local.safeGetString
import com.example.data.profile.SkipKeyType
import org.json.JSONArray
import org.json.JSONObject

internal fun RoadmapManager.timestampsToJsonImpl(map: Map<String, Long>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
}

internal fun RoadmapManager.loadTimestampsMapImpl(raw: String?): Map<String, Long> {
    if (raw.isNullOrBlank()) return emptyMap()
    return try {
        val obj = JSONObject(raw)
        val result = mutableMapOf<String, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optLong(k, 0L)
            if (v > 0L) result[k] = v
        }
        result
    } catch (e: Exception) {
        Log.w("RoadmapManager", "Failed to parse task timestamps (${e.javaClass.simpleName})")
        emptyMap()
    }
}

internal fun RoadmapManager.tasksToJsonArrayImpl(tasks: List<TaskItem>): JSONArray {
    val array = JSONArray()
    for (item in tasks) {
        val obj = JSONObject().apply {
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
        }
        array.put(obj)
    }
    return array
}

internal fun RoadmapManager.jsonArrayToTasksImpl(array: JSONArray, sortForYearly: Boolean = false): List<TaskItem> {
    val list = mutableListOf<TaskItem>()
    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val id = obj.getString("id")
        val catalog = TaskPools.findById(id)
        val skipKeyName = obj.optString("requiredSkipKey", SkipKeyType.WOODEN.name)
        val skipKey = catalog?.requiredSkipKey
            ?: (SkipKeyType.entries.find { it.name == skipKeyName } ?: SkipKeyType.WOODEN)
        val periodName = obj.optString("period", catalog?.period?.name ?: TaskPeriod.DAILY.name)
        val period = catalog?.period ?: (TaskPeriod.entries.find { it.name == periodName } ?: TaskPeriod.DAILY)
        val rawStatus = TaskStatus.entries.find { it.name == obj.optString("status", "PENDING") } ?: TaskStatus.PENDING
        val targetCount = catalog?.targetCount ?: obj.optInt("targetCount", 1)
        val rawCurrent = obj.optInt("currentCount", 0)
        val status = if (rawStatus == TaskStatus.PENDING && rawCurrent >= targetCount) {
            TaskStatus.READY_TO_CLAIM
        } else {
            rawStatus
        }
        val clampedCurrent = when (status) {
            TaskStatus.COMPLETED, TaskStatus.SKIPPED, TaskStatus.READY_TO_CLAIM -> targetCount
            TaskStatus.PENDING -> rawCurrent.coerceIn(0, (targetCount - 1).coerceAtLeast(0))
        }
        val isEternal = period == TaskPeriod.YEARLY || period == TaskPeriod.EVERLASTING
        val unlockAtMillis = if (isEternal) 0L else obj.optLong("unlockAtMillis", 0L).coerceAtLeast(0L)
        val progressStartedAtMillis = if (isEternal) 0L else obj.optLong("progressStartedAtMillis", 0L).coerceAtLeast(0L)

        list.add(
            TaskItem(
                id = id,
                period = period,
                title = catalog?.title ?: obj.optString("title", id),
                description = catalog?.description ?: obj.optString("description", ""),
                xpBounty = catalog?.xpBounty ?: obj.optInt("xpBounty", 50),
                targetCount = targetCount,
                currentCount = clampedCurrent,
                status = status,
                requiredSkipKey = skipKey,
                actionTag = catalog?.actionTag ?: obj.optString("actionTag", "GENERAL"),
                difficultyTier = catalog?.difficultyTier ?: obj.optInt("difficultyTier", 1),
                titleEn = catalog?.titleEn ?: obj.optString("titleEn", catalog?.title ?: obj.optString("title", id)),
                descriptionEn = catalog?.descriptionEn ?: obj.optString("descriptionEn", catalog?.description ?: obj.optString("description", "")),
                unlockAtMillis = unlockAtMillis,
                progressStartedAtMillis = progressStartedAtMillis
            )
        )
    }
    return TaskPools.sortTasksProgressively(list)
}

internal fun RoadmapManager.saveTasksImpl(context: Context, key: String, tasks: List<TaskItem>) {
    getPrefs(context).edit().putString(key, tasksToJsonArrayImpl(tasks).toString()).apply()
}

internal fun RoadmapManager.loadTasksImpl(context: Context, key: String, sortForYearly: Boolean = false): List<TaskItem>? {
    val str = getPrefs(context).safeGetString(key, null) ?: return null
    return try {
        jsonArrayToTasksImpl(JSONArray(str), sortForYearly = sortForYearly)
    } catch (e: Exception) {
        Log.w("RoadmapManager", "Failed to parse saved tasks for key=$key (${e.javaClass.simpleName})")
        null
    }
}

internal fun RoadmapManager.exportSnapshotImpl(context: Context): JSONObject {
    initImpl(context)
    val prefs = getPrefs(context)
    return JSONObject().apply {
        put("totalXp", _totalXp.value)
        put("claimedStations", JSONArray(_claimedStations.value.sorted()))
        put("completedTaskIds", JSONArray(_completedTaskIds.value.sorted()))
        put("completedTaskTimestamps", JSONObject().apply {
            _completedTaskTimestamps.value.forEach { (k, v) -> put(k, v) }
        })
        put("lastDailyDate", prefs.safeGetString(KEY_LAST_DAILY_DATE, TaskPools.todayDateString()))
        put("lastWeeklyCode", prefs.safeGetString(KEY_LAST_WEEKLY_CODE, TaskPools.currentWeekString()))
        put("lastMonthlyCode", prefs.safeGetString(KEY_LAST_MONTHLY_CODE, TaskPools.currentMonthString()))
        put("dailyTasks", tasksToJsonArrayImpl(_dailyTasks.value))
        put("weeklyTasks", tasksToJsonArrayImpl(_weeklyTasks.value))
        put("monthlyTasks", tasksToJsonArrayImpl(_monthlyTasks.value))
        put("yearlyTasks", tasksToJsonArrayImpl(_yearlyTasks.value))
        put("shields24h", _shields24h.value)
        put("shields48h", _shields48h.value)
        put("shields72h", _shields72h.value)
        put("xpHistory", xpHistoryToJsonArrayImpl(_xpHistory.value))
    }
}

internal fun periodLabelAr(period: TaskPeriod): String = when (period) {
    TaskPeriod.DAILY -> "يومي"
    TaskPeriod.WEEKLY -> "أسبوعي"
    TaskPeriod.MONTHLY -> "شهري"
    TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> "أبدي"
}

internal fun periodLabelEn(period: TaskPeriod): String = when (period) {
    TaskPeriod.DAILY -> "Daily"
    TaskPeriod.WEEKLY -> "Weekly"
    TaskPeriod.MONTHLY -> "Monthly"
    TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> "Eternal"
}

internal fun keyLabelAr(type: SkipKeyType): String = when (type) {
    SkipKeyType.WOODEN -> "خشبي"
    SkipKeyType.BRONZE -> "برونزي"
    SkipKeyType.SILVER -> "فضي"
}

internal fun keyLabelEn(type: SkipKeyType): String = when (type) {
    SkipKeyType.WOODEN -> "Wooden Key"
    SkipKeyType.BRONZE -> "Bronze Key"
    SkipKeyType.SILVER -> "Silver Key"
}

internal fun RoadmapManager.xpHistoryToJsonArrayImpl(list: List<XpHistoryEntry>): JSONArray {
    val array = JSONArray()
    for (item in list) {
        val obj = JSONObject().apply {
            put("id", item.id)
            put("amount", item.amount)
            put("category", item.category.name)
            put("concernedParty", item.concernedParty)
            put("concernedPartyEn", item.concernedPartyEn)
            put("detail", item.detail)
            put("detailEn", item.detailEn)
            put("timestamp", item.timestamp)
        }
        array.put(obj)
    }
    return array
}

internal fun RoadmapManager.jsonArrayToXpHistoryImpl(array: JSONArray?): List<XpHistoryEntry> {
    if (array == null) return emptyList()
    val result = mutableListOf<XpHistoryEntry>()
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val catName = obj.optString("category", XpSourceCategory.SYSTEM.name)
        val category = XpSourceCategory.entries.find { it.name == catName } ?: XpSourceCategory.SYSTEM
        val party = obj.optString("concernedParty", "النظام")
        val partyEn = obj.optString("concernedPartyEn", party)
        val detail = obj.optString("detail", "")
        val detailEn = obj.optString("detailEn", detail)
        result.add(
            XpHistoryEntry(
                id = obj.optString("id", "xp_${i}_${obj.optLong("timestamp", 0L)}"),
                amount = obj.optLong("amount", 0L),
                category = category,
                concernedParty = party,
                concernedPartyEn = partyEn,
                detail = detail,
                detailEn = detailEn,
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        )
    }
    return result.sortedByDescending { it.timestamp }.take(RoadmapManager.MAX_XP_HISTORY_ENTRIES)
}

internal fun RoadmapManager.loadXpHistoryImpl(raw: String?): List<XpHistoryEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        jsonArrayToXpHistoryImpl(JSONArray(raw))
    } catch (e: Exception) {
        Log.w("RoadmapManager", "Failed to parse XP history (${e.javaClass.simpleName})")
        emptyList()
    }
}

internal fun RoadmapManager.restoreSnapshotImpl(context: Context, json: JSONObject, replaceExisting: Boolean) {
    initImpl(context)
    val prefs = getPrefs(context)

    val importedXp = json.optLong("totalXp", 0L).coerceAtLeast(0L)
    val finalXp = if (replaceExisting) importedXp else maxOf(_totalXp.value, importedXp)

    val importedStations = mutableSetOf<Int>()
    json.optJSONArray("claimedStations")?.let { arr ->
        for (i in 0 until arr.length()) {
            val sid = arr.optInt(i, -1)
            if (sid in 1..TaskPools.TOTAL_STATIONS_COUNT) importedStations.add(sid)
        }
    }
    val finalStations = if (replaceExisting) importedStations else (_claimedStations.value + importedStations)

    val importedCompleted = mutableSetOf<String>()
    json.optJSONArray("completedTaskIds")?.let { arr ->
        for (i in 0 until arr.length()) {
            arr.optString(i).takeIf { it.isNotBlank() }?.let { importedCompleted.add(it) }
        }
    }
    val finalCompleted = if (replaceExisting) importedCompleted else (_completedTaskIds.value + importedCompleted)

    val importedTimestamps = loadTimestampsMapImpl(json.optJSONObject("completedTaskTimestamps")?.toString())
    val finalTimestamps = if (replaceExisting) {
        importedTimestamps
    } else {
        _completedTaskTimestamps.value + importedTimestamps
    }

    val importedDaily = json.optJSONArray("dailyTasks")?.let { jsonArrayToTasksImpl(it) }
    val importedWeekly = json.optJSONArray("weeklyTasks")?.let { jsonArrayToTasksImpl(it) }
    val importedMonthly = json.optJSONArray("monthlyTasks")?.let { jsonArrayToTasksImpl(it) }
    val importedYearly = json.optJSONArray("yearlyTasks")?.let { jsonArrayToTasksImpl(it, sortForYearly = true) }

    val today = TaskPools.todayDateString()
    val currentWeek = TaskPools.currentWeekString()
    val currentMonth = TaskPools.currentMonthString()

    val lastDaily = json.optString("lastDailyDate", today).ifBlank { today }
    val lastWeekly = json.optString("lastWeeklyCode", currentWeek).ifBlank { currentWeek }
    val lastMonthly = json.optString("lastMonthlyCode", currentMonth).ifBlank { currentMonth }

    fun mergeRotational(current: List<TaskItem>, imported: List<TaskItem>?, fallback: List<TaskItem>): List<TaskItem> {
        return if (replaceExisting) {
            TaskPools.sortTasksProgressively(
                (imported ?: fallback).filter { !it.isCompleted && it.id !in finalCompleted }
            )
        } else {
            val mergedMap = (current + imported.orEmpty())
                .filter { !it.isCompleted && it.id !in finalCompleted }
                .groupBy { it.id }
                .map { (_, items) -> items.maxBy { it.currentCount } }
            TaskPools.sortTasksProgressively(mergedMap)
        }
    }

    val finalDaily = mergeRotational(_dailyTasks.value, importedDaily, TaskPools.getRotatedDailyTasks(finalCompleted, lastDaily))
    val finalWeekly = mergeRotational(_weeklyTasks.value, importedWeekly, TaskPools.getRotatedWeeklyTasks(finalCompleted, lastWeekly))
    val finalMonthly = mergeRotational(_monthlyTasks.value, importedMonthly, TaskPools.getRotatedMonthlyTasks(finalCompleted, lastMonthly))

    val finalYearly = if (replaceExisting) {
        TaskPools.getEverlastingTasks(finalCompleted, importedYearly.orEmpty())
    } else {
        val mergedSaved = (_yearlyTasks.value + importedYearly.orEmpty())
            .groupBy { it.id }
            .map { (_, items) -> items.maxBy { it.currentCount } }
        TaskPools.getEverlastingTasks(finalCompleted, mergedSaved)
    }

    val s24 = if (replaceExisting) json.optInt("shields24h", 0) else maxOf(_shields24h.value, json.optInt("shields24h", 0))
    val s48 = if (replaceExisting) json.optInt("shields48h", 0) else maxOf(_shields48h.value, json.optInt("shields48h", 0))
    val s72 = if (replaceExisting) json.optInt("shields72h", 0) else maxOf(_shields72h.value, json.optInt("shields72h", 0))

    val importedXpHistory = jsonArrayToXpHistoryImpl(json.optJSONArray("xpHistory"))
    val finalXpHistory = if (replaceExisting) {
        importedXpHistory
    } else {
        (importedXpHistory + _xpHistory.value)
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }
            .take(RoadmapManager.MAX_XP_HISTORY_ENTRIES)
    }

    _totalXp.value = finalXp
    _claimedStations.value = finalStations
    _completedTaskIds.value = finalCompleted
    _completedTaskTimestamps.value = finalTimestamps
    _shields24h.value = s24.coerceAtLeast(0)
    _shields48h.value = s48.coerceAtLeast(0)
    _shields72h.value = s72.coerceAtLeast(0)
    _xpHistory.value = finalXpHistory

    _dailyTasks.value = finalDaily
    _weeklyTasks.value = finalWeekly
    _monthlyTasks.value = finalMonthly
    _yearlyTasks.value = finalYearly

    prefs.edit().apply {
        putLong(KEY_TOTAL_XP, finalXp)
        putStringSet(KEY_CLAIMED_STATIONS, finalStations.map { it.toString() }.toSet())
        putStringSet(KEY_COMPLETED_TASK_IDS, finalCompleted)
        putString(KEY_COMPLETED_TASK_TIMESTAMPS, timestampsToJsonImpl(finalTimestamps))
        putString(KEY_LAST_DAILY_DATE, lastDaily)
        putString(KEY_LAST_WEEKLY_CODE, lastWeekly)
        putString(KEY_LAST_MONTHLY_CODE, lastMonthly)
        putString(KEY_DAILY_TASKS_JSON, tasksToJsonArrayImpl(finalDaily).toString())
        putString(KEY_WEEKLY_TASKS_JSON, tasksToJsonArrayImpl(finalWeekly).toString())
        putString(KEY_MONTHLY_TASKS_JSON, tasksToJsonArrayImpl(finalMonthly).toString())
        putString(KEY_YEARLY_TASKS_JSON, tasksToJsonArrayImpl(finalYearly).toString())
        putString(KEY_XP_HISTORY_JSON, xpHistoryToJsonArrayImpl(finalXpHistory).toString())
        putInt(KEY_SHIELDS_24H, _shields24h.value)
        putInt(KEY_SHIELDS_48H, _shields48h.value)
        putInt(KEY_SHIELDS_72H, _shields72h.value)
        putBoolean("has_reset_inventory_to_zero_v3", true)
        putInt("key_tasks_matrix_version", 8)
        apply()
    }

    isInitialized = true
}
