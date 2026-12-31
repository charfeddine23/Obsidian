package com.example.data.flame

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetString
import com.example.data.withStateLock
import org.json.JSONArray
import org.json.JSONObject

internal fun FlameManager.logEventImpl(
    context: Context,
    title: String,
    change: Double,
    resultingScore: Double,
    reason: String,
    details: String = "",
    isRetroactiveEstimate: Boolean = false,
    actionCount: Int = 1,
    customTimestamp: Long? = null
) {
    val ts = customTimestamp ?: System.currentTimeMillis()
    val entry = FlameLogEntry(
        id = System.currentTimeMillis() + (0..999).random(),
        timestamp = ts,
        title = title,
        change = change,
        resultingScore = resultingScore,
        reason = reason,
        details = details,
        isRetroactiveEstimate = isRetroactiveEstimate,
        actionCount = actionCount.coerceAtLeast(1)
    )
    val current = _flameLogs.value.toMutableList()
    current.add(0, entry)
    _flameLogs.value = current
    persistLogs(context, current)
}

internal fun FlameManager.persistLogsImpl(context: Context, logs: List<FlameLogEntry>) {
    try {
        val array = logsToJsonArray(logs)
        getPrefs(context).edit().putString(KEY_FLAME_LOGS, array.toString()).apply()
    } catch (e: Exception) {
        Log.w("FlameManager", "Failed to persist flame logs (${e.javaClass.simpleName})")
    }
}

internal fun FlameManager.logsToJsonArrayImpl(logs: List<FlameLogEntry>): JSONArray {
    val array = JSONArray()
    for (item in logs) {
        val obj = JSONObject().apply {
            put("id", item.id)
            put("timestamp", item.timestamp)
            put("title", item.title)
            put("change", item.change)
            put("resultingScore", item.resultingScore)
            put("reason", item.reason)
            put("details", item.details)
            if (item.isRetroactiveEstimate) put("isRetroactiveEstimate", true)
            if (item.actionCount != 1) put("actionCount", item.actionCount.coerceAtLeast(1))
        }
        array.put(obj)
    }
    return array
}

internal fun FlameManager.exportSnapshotImpl(context: Context): JSONObject = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    JSONObject().apply {
        put("score", _preSimulationScore.value ?: _flameScore.value)
        put("peakScore", _peakScore.value)
        put("totalPointsGained", _totalPointsGained.value)
        put("totalPointsExtinguished", _totalPointsExtinguished.value)
        put("isStreakShieldActive", _isStreakShieldActive.value)
        put("activeShieldExpiresAt", _activeShieldExpiresAt.value ?: 0L)
        put("activeShieldType", _activeShieldType.value.name)
        put("availableManualShields", _availableManualShields.value)
        put("available48hShields", _available48hShields.value)
        put("available1DayShields", _available1DayShields.value)
        put("sevenDayAutoShieldCount", _sevenDayAutoShieldCount.value)
        put("startCountDate", prefs.safeGetString(KEY_START_COUNT_DATE, "") ?: "")
        put("endCountDate", prefs.safeGetString(KEY_END_COUNT_DATE, "") ?: "")
        put("perItemDateRanges", prefs.safeGetString(KEY_PER_ITEM_DATE_RANGES, "") ?: "")
        put("lastInactivityDate", prefs.safeGetString(KEY_LAST_INACTIVITY_DATE, "") ?: "")
        put("lastStrikeDate", prefs.safeGetString(KEY_LAST_STRIKE_DATE, "") ?: "")
        put("girlPerMonth", prefs.safeGetInt(KEY_GIRL_PER_MONTH, 0))
        put("deflamePerMonth", prefs.safeGetInt(KEY_DEFLAME_PER_MONTH, 0))
        put("girlDeductionPoints", _girlDeductionPoints.value)
        put("logs", logsToJsonArray(_flameLogs.value))
        put("deflame24hTimestamps", read24hTimestampsArray(prefs, KEY_DEFLAME_24H_TIMESTAMPS))
        put("girl24hTimestamps", read24hTimestampsArray(prefs, KEY_GIRL_24H_TIMESTAMPS))
    }
}

private fun read24hTimestampsArray(
    prefs: SharedPreferences,
    key: String,
    now: Long = System.currentTimeMillis()
): JSONArray {
    val cutoff = now - FlameManager.CHALLENGE_24H_WINDOW_MILLIS
    val out = JSONArray()
    val raw = prefs.safeGetString(key, null) ?: return out
    try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val ts = arr.optLong(i, -1L)
            if (ts >= cutoff) out.put(ts)
        }
    } catch (e: Exception) {
        Log.w("FlameManager", "Failed to parse 24h timestamps array (${e.javaClass.simpleName})")
    }
    return out
}

private fun merge24hTimestamps(
    prefs: SharedPreferences,
    key: String,
    importedArr: JSONArray?,
    replaceExisting: Boolean,
    now: Long
): JSONArray? {
    if (importedArr == null && !replaceExisting) return null
    val cutoff = now - FlameManager.CHALLENGE_24H_WINDOW_MILLIS
    val combined = mutableSetOf<Long>()
    if (!replaceExisting) {
        val localArr = read24hTimestampsArray(prefs, key, now)
        for (i in 0 until localArr.length()) {
            val ts = localArr.optLong(i, -1L)
            if (ts >= cutoff) combined.add(ts)
        }
    }
    importedArr?.let { arr ->
        for (i in 0 until arr.length()) {
            val ts = arr.optLong(i, -1L)
            if (ts >= cutoff) combined.add(ts)
        }
    }
    return JSONArray().apply {
        combined.sorted().forEach { put(it) }
    }
}

internal fun FlameManager.restoreSnapshotImpl(
    context: Context,
    json: JSONObject,
    replaceExisting: Boolean
) = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    val now = System.currentTimeMillis()

    val importedScore = sanitizeScore(json.optDouble("score", _flameScore.value))
    val importedPeak = sanitizeScore(json.optDouble("peakScore", importedScore))
    val importedGained = json.optDouble("totalPointsGained", 0.0).coerceAtLeast(0.0)
    val importedExt = json.optDouble("totalPointsExtinguished", 0.0).coerceAtLeast(0.0)

    val finalScore = if (replaceExisting) importedScore else maxOf(_flameScore.value, importedScore)
    val finalPeak = if (replaceExisting) maxOf(importedScore, importedPeak) else maxOf(_peakScore.value, importedPeak, finalScore)
    val finalGained = if (replaceExisting) importedGained else maxOf(_totalPointsGained.value, importedGained)
    val finalExt = if (replaceExisting) importedExt else maxOf(_totalPointsExtinguished.value, importedExt)

    val rawExpires = json.optLong("activeShieldExpiresAt", 0L)
    val finalExpires: Long? = if (replaceExisting) {
        if (rawExpires > now) rawExpires else null
    } else {
        val best = maxOf(_activeShieldExpiresAt.value ?: 0L, rawExpires)
        if (best > now) best else null
    }

    val importedShieldActive = json.optBoolean("isStreakShieldActive", false)
    val finalShieldActive = if (finalExpires != null) {
        true
    } else if (replaceExisting) {
        importedShieldActive && rawExpires == 0L
    } else {
        _isStreakShieldActive.value || (importedShieldActive && rawExpires == 0L)
    }

    val importedTypeName = json.optString("activeShieldType", ActiveShieldType.NONE.name)
    val importedType = ActiveShieldType.entries.find { it.name == importedTypeName } ?: ActiveShieldType.NONE
    val finalType = if (finalShieldActive) {
        if (importedType != ActiveShieldType.NONE) importedType else _activeShieldType.value
    } else {
        ActiveShieldType.NONE
    }

    val s72 = if (replaceExisting) json.optInt("availableManualShields", 0) else maxOf(_availableManualShields.value, json.optInt("availableManualShields", 0))
    val s48 = if (replaceExisting) json.optInt("available48hShields", 0) else maxOf(_available48hShields.value, json.optInt("available48hShields", 0))
    val s24 = if (replaceExisting) json.optInt("available1DayShields", 0) else maxOf(_available1DayShields.value, json.optInt("available1DayShields", 0))
    val autoCount = if (replaceExisting) json.optInt("sevenDayAutoShieldCount", 0) else maxOf(_sevenDayAutoShieldCount.value, json.optInt("sevenDayAutoShieldCount", 0))

    val importedLogs = mutableListOf<FlameLogEntry>()
    json.optJSONArray("logs")?.let { arr ->
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            importedLogs.add(
                FlameLogEntry(
                    id = obj.optLong("id", System.currentTimeMillis()),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    title = obj.optString("title", ""),
                    change = obj.optDouble("change", 0.0),
                    resultingScore = obj.optDouble("resultingScore", 0.0),
                    reason = obj.optString("reason", "EVENT"),
                    details = obj.optString("details", ""),
                    isRetroactiveEstimate = obj.optBoolean("isRetroactiveEstimate", false),
                    actionCount = obj.optInt("actionCount", 1).coerceAtLeast(1)
                )
            )
        }
    }
    val finalLogs = if (replaceExisting) {
        importedLogs
    } else {
        (importedLogs + _flameLogs.value)
            .distinctBy { "${it.id}_${it.timestamp}_${it.reason}" }
            .sortedByDescending { it.timestamp }
    }

    _preSimulationScore.value = null
    _isSimulating.value = false
    _flameScore.value = finalScore
    _peakScore.value = finalPeak
    _totalPointsGained.value = finalGained
    _totalPointsExtinguished.value = finalExt
    _isStreakShieldActive.value = finalShieldActive
    _activeShieldExpiresAt.value = finalExpires
    _activeShieldType.value = finalType
    _availableManualShields.value = s72.coerceAtLeast(0)
    _available48hShields.value = s48.coerceAtLeast(0)
    _available1DayShields.value = s24.coerceAtLeast(0)
    _sevenDayAutoShieldCount.value = autoCount.coerceAtLeast(0)
    _flameLogs.value = finalLogs

    val startDate = json.optString("startCountDate", "").trim()
    val endDate = json.optString("endCountDate", "").trim()
    val perItemRanges = json.optString("perItemDateRanges", "").trim()
    val lastInact = json.optString("lastInactivityDate", "").trim()
    val lastStrike = json.optString("lastStrikeDate", "").trim()
    val importedGirlPerMonth = json.optInt("girlPerMonth", 0).coerceAtLeast(0)
    val importedDeflamePerMonth = json.optInt("deflamePerMonth", 0).coerceAtLeast(0)
    val hasImportedGirlDeduction = json.has("girlDeductionPoints")
    val importedGirlDeduction = json.optDouble("girlDeductionPoints", 3.0)
        .takeIf { it.isFinite() && it >= 0.1 } ?: 3.0
    val finalGirlDeduction = if (replaceExisting || hasImportedGirlDeduction) {
        importedGirlDeduction
    } else {
        _girlDeductionPoints.value
    }
    _girlDeductionPoints.value = finalGirlDeduction

    prefs.edit().apply {
        saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, finalScore)
        saveDouble(this, KEY_PEAK_SCORE, KEY_PEAK_SCORE_BITS, finalPeak)
        saveDouble(this, KEY_TOTAL_POINTS_GAINED, KEY_TOTAL_POINTS_GAINED_BITS, finalGained)
        saveDouble(this, KEY_TOTAL_POINTS_EXTINGUISHED, KEY_TOTAL_POINTS_EXTINGUISHED_BITS, finalExt)
        saveDouble(this, KEY_GIRL_DEDUCTION_POINTS, KEY_GIRL_DEDUCTION_POINTS_BITS, finalGirlDeduction)
        putBoolean(KEY_STREAK_SHIELD, finalShieldActive)
        if (finalExpires != null) putLong(KEY_ACTIVE_SHIELD_EXPIRES_AT, finalExpires) else remove(KEY_ACTIVE_SHIELD_EXPIRES_AT)
        if (finalShieldActive && finalType != ActiveShieldType.NONE) {
            putString(KEY_ACTIVE_SHIELD_TYPE, finalType.name)
        } else {
            remove(KEY_ACTIVE_SHIELD_TYPE)
        }
        putInt(KEY_AVAILABLE_MANUAL_SHIELDS, _availableManualShields.value)
        putInt(KEY_AVAILABLE_48H_SHIELDS, _available48hShields.value)
        putInt(KEY_AVAILABLE_1DAY_SHIELDS, _available1DayShields.value)
        putInt(KEY_SEVEN_DAY_AUTO_TRIGGERS, _sevenDayAutoShieldCount.value)
        putBoolean("has_reset_shields_to_zero_v2", true)
        putString(KEY_FLAME_LOGS, logsToJsonArray(finalLogs).toString())
        if (startDate.isNotEmpty()) putString(KEY_START_COUNT_DATE, startDate) else if (replaceExisting) remove(KEY_START_COUNT_DATE)
        if (endDate.isNotEmpty()) putString(KEY_END_COUNT_DATE, endDate) else if (replaceExisting) remove(KEY_END_COUNT_DATE)
        if (perItemRanges.isNotEmpty()) putString(KEY_PER_ITEM_DATE_RANGES, perItemRanges) else if (replaceExisting) remove(KEY_PER_ITEM_DATE_RANGES)
        if (lastInact.isNotEmpty()) putString(KEY_LAST_INACTIVITY_DATE, lastInact) else if (replaceExisting) remove(KEY_LAST_INACTIVITY_DATE)
        if (lastStrike.isNotEmpty()) putString(KEY_LAST_STRIKE_DATE, lastStrike) else if (replaceExisting) remove(KEY_LAST_STRIKE_DATE)
        if (replaceExisting || importedGirlPerMonth > 0) putInt(KEY_GIRL_PER_MONTH, importedGirlPerMonth)
        if (replaceExisting || importedDeflamePerMonth > 0) putInt(KEY_DEFLAME_PER_MONTH, importedDeflamePerMonth)
        val mergedDeflame24h = merge24hTimestamps(
            prefs = prefs,
            key = KEY_DEFLAME_24H_TIMESTAMPS,
            importedArr = json.optJSONArray("deflame24hTimestamps"),
            replaceExisting = replaceExisting,
            now = now
        )
        if (mergedDeflame24h != null) {
            if (mergedDeflame24h.length() > 0) putString(KEY_DEFLAME_24H_TIMESTAMPS, mergedDeflame24h.toString())
            else remove(KEY_DEFLAME_24H_TIMESTAMPS)
        }
        val mergedGirl24h = merge24hTimestamps(
            prefs = prefs,
            key = KEY_GIRL_24H_TIMESTAMPS,
            importedArr = json.optJSONArray("girl24hTimestamps"),
            replaceExisting = replaceExisting,
            now = now
        )
        if (mergedGirl24h != null) {
            if (mergedGirl24h.length() > 0) putString(KEY_GIRL_24H_TIMESTAMPS, mergedGirl24h.toString())
            else remove(KEY_GIRL_24H_TIMESTAMPS)
        }
        apply()
    }
    isInitialized = true
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(
        context,
        _available1DayShields.value,
        _available48hShields.value,
        _availableManualShields.value
    )
}
