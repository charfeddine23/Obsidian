package com.example.data.flame

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.local.safeGetBoolean
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import com.example.data.withStateLock
import org.json.JSONArray

internal fun FlameManager.initImpl(context: Context) = withStateLock {
    if (isInitialized) return@withStateLock
    val prefs = getPrefs(context)
    val savedScore = loadDouble(prefs, FlameManager.KEY_SCORE, FlameManager.KEY_SCORE_BITS, 45.0)
    _flameScore.value = savedScore

    val now = System.currentTimeMillis()
    val expiresAt = if (prefs.contains(FlameManager.KEY_ACTIVE_SHIELD_EXPIRES_AT)) {
        prefs.safeGetLong(FlameManager.KEY_ACTIVE_SHIELD_EXPIRES_AT, 0L)
    } else null

    if (expiresAt != null && expiresAt > now) {
        _activeShieldExpiresAt.value = expiresAt
        _isStreakShieldActive.value = true
        val savedTypeName = prefs.safeGetString(FlameManager.KEY_ACTIVE_SHIELD_TYPE, ActiveShieldType.SHIELD_72H.name)
        _activeShieldType.value = try {
            ActiveShieldType.valueOf(savedTypeName ?: ActiveShieldType.SHIELD_72H.name)
        } catch (e: Exception) {
            Log.w("FlameManager", "Unknown active shield type (${e.javaClass.simpleName})")
            ActiveShieldType.SHIELD_72H
        }
    } else {
        _activeShieldExpiresAt.value = null
        val wasActive = prefs.safeGetBoolean(FlameManager.KEY_STREAK_SHIELD, false)
        if (expiresAt != null && expiresAt <= now) {
            _isStreakShieldActive.value = false
            _activeShieldType.value = ActiveShieldType.NONE
            prefs.edit()
                .putBoolean(FlameManager.KEY_STREAK_SHIELD, false)
                .remove(FlameManager.KEY_ACTIVE_SHIELD_EXPIRES_AT)
                .remove(FlameManager.KEY_ACTIVE_SHIELD_TYPE)
                .apply()
        } else {
            _isStreakShieldActive.value = wasActive
            _activeShieldType.value = if (wasActive) {
                val savedTypeName = prefs.safeGetString(FlameManager.KEY_ACTIVE_SHIELD_TYPE, ActiveShieldType.SHIELD_72H.name)
                try {
                    ActiveShieldType.valueOf(savedTypeName ?: ActiveShieldType.SHIELD_72H.name)
                } catch (e: Exception) {
                    Log.w("FlameManager", "Unknown fallback shield type (${e.javaClass.simpleName})")
                    ActiveShieldType.SHIELD_72H
                }
            } else {
                ActiveShieldType.NONE
            }
        }
    }

    val hasResetShields = prefs.safeGetBoolean("has_reset_shields_to_zero_v2", false)
    if (!hasResetShields) {
        _availableManualShields.value = 0
        _available48hShields.value = 0
        _available1DayShields.value = 0
        _sevenDayAutoShieldCount.value = 0
        prefs.edit()
            .putInt(FlameManager.KEY_AVAILABLE_MANUAL_SHIELDS, 0)
            .putInt(FlameManager.KEY_AVAILABLE_48H_SHIELDS, 0)
            .putInt(FlameManager.KEY_AVAILABLE_1DAY_SHIELDS, 0)
            .putInt(FlameManager.KEY_SEVEN_DAY_AUTO_TRIGGERS, 0)
            .putBoolean("has_reset_shields_to_zero_v2", true)
            .apply()
    } else {
        _availableManualShields.value = prefs.safeGetInt(FlameManager.KEY_AVAILABLE_MANUAL_SHIELDS, 0)
        _available48hShields.value = prefs.safeGetInt(FlameManager.KEY_AVAILABLE_48H_SHIELDS, 0)
        _available1DayShields.value = prefs.safeGetInt(FlameManager.KEY_AVAILABLE_1DAY_SHIELDS, 0)
        _sevenDayAutoShieldCount.value = prefs.safeGetInt(FlameManager.KEY_SEVEN_DAY_AUTO_TRIGGERS, 0)
    }
    val savedPeak = loadDouble(prefs, FlameManager.KEY_PEAK_SCORE, FlameManager.KEY_PEAK_SCORE_BITS, savedScore)
    _peakScore.value = maxOf(savedScore, savedPeak)
    _totalPointsGained.value = loadDouble(prefs, FlameManager.KEY_TOTAL_POINTS_GAINED, FlameManager.KEY_TOTAL_POINTS_GAINED_BITS, 0.0)
    _totalPointsExtinguished.value = loadDouble(prefs, FlameManager.KEY_TOTAL_POINTS_EXTINGUISHED, FlameManager.KEY_TOTAL_POINTS_EXTINGUISHED_BITS, 0.0)
    _girlDeductionPoints.value = loadDouble(
        prefs,
        FlameManager.KEY_GIRL_DEDUCTION_POINTS,
        FlameManager.KEY_GIRL_DEDUCTION_POINTS_BITS,
        3.0
    ).coerceAtLeast(0.1)

    val logsJson = prefs.safeGetString(FlameManager.KEY_FLAME_LOGS, null)
    if (!logsJson.isNullOrBlank()) {
        try {
            val list = mutableListOf<FlameLogEntry>()
            val array = JSONArray(logsJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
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
            _flameLogs.value = list
        } catch (e: Exception) {
            Log.w("FlameManager", "Failed to parse stored flame logs (${e.javaClass.simpleName})")
            _flameLogs.value = emptyList()
        }
    } else {
        _flameLogs.value = emptyList()
    }
    isInitialized = true
}

internal fun FlameManager.clearForOfflineStateImpl(context: Context) = withStateLock {
    _preSimulationScore.value = null
    _isSimulating.value = false
    _flameScore.value = 0.0
    _peakScore.value = 0.0
    _totalPointsGained.value = 0.0
    _totalPointsExtinguished.value = 0.0
    _flameLogs.value = emptyList()
    _isStreakShieldActive.value = false
    _activeShieldExpiresAt.value = null
    _activeShieldType.value = ActiveShieldType.NONE
    _availableManualShields.value = 0
    _available48hShields.value = 0
    _available1DayShields.value = 0
    _sevenDayAutoShieldCount.value = 0
    _girlDeductionPoints.value = 3.0
    getPrefs(context).edit().clear().apply()
    isInitialized = true
}

internal fun FlameManager.resetShieldsInventoryToZeroImpl(context: Context) = withStateLock {
    init(context)
    _availableManualShields.value = 0
    _available48hShields.value = 0
    _available1DayShields.value = 0
    _sevenDayAutoShieldCount.value = 0
    _activeShieldType.value = ActiveShieldType.NONE
    getPrefs(context).edit()
        .putInt(FlameManager.KEY_AVAILABLE_MANUAL_SHIELDS, 0)
        .putInt(FlameManager.KEY_AVAILABLE_48H_SHIELDS, 0)
        .putInt(FlameManager.KEY_AVAILABLE_1DAY_SHIELDS, 0)
        .putInt(FlameManager.KEY_SEVEN_DAY_AUTO_TRIGGERS, 0)
        .remove(FlameManager.KEY_ACTIVE_SHIELD_TYPE)
        .apply()
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(context, 0, 0, 0)
}

internal fun FlameManager.resetAllLevelsToZeroImpl(context: Context) = withStateLock {
    init(context)
    val today = todayString()
    _preSimulationScore.value = null
    _isSimulating.value = false
    _flameScore.value = 0.0
    _peakScore.value = 0.0
    _totalPointsGained.value = 0.0
    _totalPointsExtinguished.value = 0.0
    _flameLogs.value = emptyList()
    _isStreakShieldActive.value = false
    _activeShieldExpiresAt.value = null
    _activeShieldType.value = ActiveShieldType.NONE
    _availableManualShields.value = 0
    _available48hShields.value = 0
    _available1DayShields.value = 0
    _sevenDayAutoShieldCount.value = 0
    _girlDeductionPoints.value = 3.0

    getPrefs(context).edit().apply {
        saveDouble(this, FlameManager.KEY_SCORE, FlameManager.KEY_SCORE_BITS, 0.0)
        saveDouble(this, FlameManager.KEY_PEAK_SCORE, FlameManager.KEY_PEAK_SCORE_BITS, 0.0)
        saveDouble(this, FlameManager.KEY_TOTAL_POINTS_GAINED, FlameManager.KEY_TOTAL_POINTS_GAINED_BITS, 0.0)
        saveDouble(this, FlameManager.KEY_TOTAL_POINTS_EXTINGUISHED, FlameManager.KEY_TOTAL_POINTS_EXTINGUISHED_BITS, 0.0)
        remove(FlameManager.KEY_FLAME_LOGS)
        putBoolean(FlameManager.KEY_STREAK_SHIELD, false)
        remove(FlameManager.KEY_ACTIVE_SHIELD_EXPIRES_AT)
        remove(FlameManager.KEY_ACTIVE_SHIELD_TYPE)
        putInt(FlameManager.KEY_AVAILABLE_MANUAL_SHIELDS, 0)
        putInt(FlameManager.KEY_AVAILABLE_48H_SHIELDS, 0)
        putInt(FlameManager.KEY_AVAILABLE_1DAY_SHIELDS, 0)
        putInt(FlameManager.KEY_SEVEN_DAY_AUTO_TRIGGERS, 0)
        putBoolean("has_reset_shields_to_zero_v2", true)
        remove(FlameManager.KEY_START_COUNT_DATE)
        remove(FlameManager.KEY_END_COUNT_DATE)
        remove(FlameManager.KEY_PER_ITEM_DATE_RANGES)
        remove(FlameManager.KEY_LAST_STRIKE_DATE)
        remove(FlameManager.KEY_GIRL_PER_MONTH)
        remove(FlameManager.KEY_DEFLAME_PER_MONTH)
        remove(FlameManager.KEY_GIRL_DEDUCTION_POINTS)
        remove(FlameManager.KEY_GIRL_DEDUCTION_POINTS_BITS)
        remove(FlameManager.KEY_DEFLAME_24H_TIMESTAMPS)
        remove(FlameManager.KEY_GIRL_24H_TIMESTAMPS)
        putString(FlameManager.KEY_LAST_INACTIVITY_DATE, today)
        apply()
    }
    com.example.data.roadmap.RoadmapManager.syncShieldInventoryCounts(context, 0, 0, 0)
}

internal fun FlameManager.record24hPressAndCheckUnlockImpl(
    context: Context,
    prefs: SharedPreferences,
    key: String,
    titleId: Int,
    now: Long = System.currentTimeMillis()
) {
    val cutoff = now - FlameManager.CHALLENGE_24H_WINDOW_MILLIS
    val timestamps = mutableListOf<Long>()
    val raw = prefs.safeGetString(key, null)
    if (!raw.isNullOrBlank()) {
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val ts = arr.optLong(i, -1L)
                if (ts >= cutoff) {
                    timestamps.add(ts)
                }
            }
        } catch (e: Exception) {
            Log.w("FlameManager", "Failed to parse 24h challenge timestamps (${e.javaClass.simpleName})")
        }
    }
    timestamps.add(now)
    val out = JSONArray().apply { timestamps.forEach { put(it) } }
    prefs.edit().putString(key, out.toString()).apply()
    if (timestamps.size >= FlameManager.CHALLENGE_PRESS_THRESHOLD) {
        com.example.data.profile.ProfileManager.unlockChallengeTitle(context, titleId)
    }
}
