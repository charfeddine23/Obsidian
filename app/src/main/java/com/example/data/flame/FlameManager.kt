package com.example.data.flame

import android.content.Context
import android.content.SharedPreferences
import com.example.data.withStateLock
import com.example.data.local.safeGetFloat
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FlameManager {
    const val DEFAULT_MAIN_START_DATE = "1998-01-01"
    const val DEFAULT_GIRL_START_DATE = "2012-10-01"
    const val DEFAULT_DEFLAME_START_DATE = "2008-01-01"
    internal const val PREFS_NAME = "strikepulse_flame_prefs"
    internal const val KEY_SCORE = "key_flame_score"
    internal const val KEY_START_COUNT_DATE = "key_start_count_date"
    internal const val KEY_END_COUNT_DATE = "key_end_count_date"
    internal const val KEY_PER_ITEM_DATE_RANGES = "key_per_item_date_ranges_json"
    internal const val KEY_LAST_INACTIVITY_DATE = "key_last_inactivity_date"
    internal const val KEY_LAST_STRIKE_DATE = "key_last_strike_date"
    internal const val KEY_FLAME_LOGS = "key_flame_logs_json"
    internal const val KEY_STREAK_SHIELD = "key_streak_shield_active"
    internal const val KEY_ACTIVE_SHIELD_EXPIRES_AT = "key_active_shield_expires_at"
    internal const val KEY_ACTIVE_SHIELD_TYPE = "key_active_shield_type"
    internal const val KEY_AVAILABLE_MANUAL_SHIELDS = "key_available_manual_shields"
    internal const val KEY_AVAILABLE_48H_SHIELDS = "key_available_48h_shields"
    internal const val KEY_AVAILABLE_1DAY_SHIELDS = "key_available_1day_shields"
    internal const val KEY_SEVEN_DAY_AUTO_TRIGGERS = "key_seven_day_auto_triggers"
    internal const val KEY_PEAK_SCORE = "key_peak_flame_score"
    internal const val KEY_TOTAL_POINTS_GAINED = "key_total_points_gained"
    internal const val KEY_TOTAL_POINTS_EXTINGUISHED = "key_total_points_extinguished"
    internal const val KEY_GIRL_PER_MONTH = "key_start_date_girl_per_month"
    internal const val KEY_DEFLAME_PER_MONTH = "key_start_date_deflame_per_month"
    internal const val KEY_GIRL_DEDUCTION_POINTS = "key_girl_deduction_points"
    internal const val KEY_GIRL_DEDUCTION_POINTS_BITS = "key_girl_deduction_points_bits"
    internal const val KEY_SCORE_BITS = "key_flame_score_bits"
    internal const val KEY_PEAK_SCORE_BITS = "key_peak_flame_score_bits"
    internal const val KEY_TOTAL_POINTS_GAINED_BITS = "key_total_points_gained_bits"
    internal const val KEY_TOTAL_POINTS_EXTINGUISHED_BITS = "key_total_points_extinguished_bits"
    internal const val KEY_DEFLAME_24H_TIMESTAMPS = "key_deflame_24h_timestamps_json"
    internal const val KEY_GIRL_24H_TIMESTAMPS = "key_girl_24h_timestamps_json"
    internal const val CHALLENGE_24H_WINDOW_MILLIS = 86_400_000L
    internal const val CHALLENGE_PRESS_THRESHOLD = 5

    internal val _flameScore = MutableStateFlow(45.0) // Initial starting score
    val flameScore: StateFlow<Double> = _flameScore.asStateFlow()

    internal val _girlDeductionPoints = MutableStateFlow(3.0)
    val girlDeductionPoints: StateFlow<Double> = _girlDeductionPoints.asStateFlow()

    internal val _flameLogs = MutableStateFlow<List<FlameLogEntry>>(emptyList())
    val flameLogs: StateFlow<List<FlameLogEntry>> = _flameLogs.asStateFlow()

    internal val _isStreakShieldActive = MutableStateFlow(false)
    val isStreakShieldActive: StateFlow<Boolean> = _isStreakShieldActive.asStateFlow()

    internal val _activeShieldExpiresAt = MutableStateFlow<Long?>(null)
    val activeShieldExpiresAt: StateFlow<Long?> = _activeShieldExpiresAt.asStateFlow()

    internal val _activeShieldType = MutableStateFlow(ActiveShieldType.NONE)
    val activeShieldType: StateFlow<ActiveShieldType> = _activeShieldType.asStateFlow()

    internal val _availableManualShields = MutableStateFlow(0) // 72h (3-Day) Shields from Double Strike & Rewards
    val availableManualShields: StateFlow<Int> = _availableManualShields.asStateFlow()

    internal val _available48hShields = MutableStateFlow(0) // 48h (2-Day) Shields earned via rewards
    val available48hShields: StateFlow<Int> = _available48hShields.asStateFlow()

    internal val _available1DayShields = MutableStateFlow(0) // 24h (1-Day) Shields earned via tasks & rewards
    val available1DayShields: StateFlow<Int> = _available1DayShields.asStateFlow()

    internal val _sevenDayAutoShieldCount = MutableStateFlow(0) // Total 7-day automated shields triggered
    val sevenDayAutoShieldCount: StateFlow<Int> = _sevenDayAutoShieldCount.asStateFlow()

    internal val _peakScore = MutableStateFlow(45.0)
    val peakScore: StateFlow<Double> = _peakScore.asStateFlow()

    internal val _totalPointsGained = MutableStateFlow(0.0)
    val totalPointsGained: StateFlow<Double> = _totalPointsGained.asStateFlow()

    internal val _totalPointsExtinguished = MutableStateFlow(0.0)
    val totalPointsExtinguished: StateFlow<Double> = _totalPointsExtinguished.asStateFlow()

    internal val _isSimulating = MutableStateFlow(false)
    val isSimulating: StateFlow<Boolean> = _isSimulating.asStateFlow()

    internal val _preSimulationScore = MutableStateFlow<Double?>(null)
    val preSimulationScore: StateFlow<Double?> = _preSimulationScore.asStateFlow()

    internal var isInitialized = false

    internal fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    internal fun todayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    internal fun sanitizeScore(value: Double): Double {
        return if (!value.isFinite()) 0.0 else value.coerceAtLeast(0.0)
    }

    internal fun saveDouble(
        editor: SharedPreferences.Editor,
        floatKey: String,
        bitsKey: String,
        value: Double
    ): SharedPreferences.Editor {
        val safe = sanitizeScore(value)
        val floatSafe = safe.coerceAtMost(Float.MAX_VALUE.toDouble()).toFloat()
        return editor
            .putFloat(floatKey, floatSafe)
            .putLong(bitsKey, java.lang.Double.doubleToRawLongBits(safe))
    }

    internal fun loadDouble(
        prefs: SharedPreferences,
        floatKey: String,
        bitsKey: String,
        defaultValue: Double
    ): Double {
        val rawBitsEntry = prefs.all[bitsKey]
        val raw = if (rawBitsEntry is Long) {
            java.lang.Double.longBitsToDouble(rawBitsEntry)
        } else if (prefs.contains(floatKey)) {
            prefs.safeGetFloat(floatKey, defaultValue.toFloat()).toDouble()
        } else if (prefs.contains(bitsKey)) {
            java.lang.Double.longBitsToDouble(
                prefs.safeGetLong(bitsKey, java.lang.Double.doubleToRawLongBits(defaultValue))
            )
        } else {
            defaultValue
        }
        return sanitizeScore(raw)
    }

    internal fun format(value: Double): String {
        return if (value % 1.0 == 0.0 && value <= Long.MAX_VALUE.toDouble()) {
            "${value.toLong()}"
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun isShieldActiveNow(): Boolean {
        val expires = _activeShieldExpiresAt.value
        if (expires != null) {
            val now = System.currentTimeMillis()
            if (now < expires) return true
            _activeShieldExpiresAt.value = null
            _isStreakShieldActive.value = false
            _activeShieldType.value = ActiveShieldType.NONE
            return false
        }
        return _isStreakShieldActive.value
    }

    internal fun resolveShieldTypeOnActivate(newType: ActiveShieldType, wasActiveBefore: Boolean): ActiveShieldType {
        if (!wasActiveBefore) return newType
        return if (_activeShieldType.value.ordinal > newType.ordinal) _activeShieldType.value else newType
    }

    fun getActiveShieldRemainingMillis(): Long {
        if (!isShieldActiveNow()) return 0L
        val expires = _activeShieldExpiresAt.value ?: return 0L
        return (expires - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun formatRemaining(millis: Long): String {
        if (millis <= 0L) return "0s"
        val totalSecs = millis / 1000
        val days = totalSecs / (24 * 3600)
        val hours = (totalSecs % (24 * 3600)) / 3600
        val mins = (totalSecs % 3600) / 60
        val secs = totalSecs % 60
        return when {
            days > 0 -> "${days}d ${hours}h ${mins}m"
            hours > 0 -> "${hours}h ${mins}m ${secs}s"
            mins > 0 -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    fun init(context: Context) = initImpl(context)

    fun resetForTesting(context: Context) = withStateLock {
        _preSimulationScore.value = null
        _isSimulating.value = false
        isInitialized = false
        init(context)
    }

    /**
     * Clears all displayed in-memory and cached local Flame data when offline
     * so zero user/gameplay data renders without an internet connection.
     */
    fun clearForOfflineState(context: Context) = clearForOfflineStateImpl(context)

    fun resetShieldsInventoryToZero(context: Context) = resetShieldsInventoryToZeroImpl(context)

    /**
     * Literally resets all Flame scores, shields, stats, dates, and history logs back to 0.
     */
    fun resetAllLevelsToZero(context: Context) = resetAllLevelsToZeroImpl(context)

    fun getScore(context: Context): Double {
        init(context)
        return _flameScore.value
    }

    fun grantManualShield(
        context: Context,
        days: Int = 3,
        count: Int = 1,
        reason: String = "Double Strike Reward"
    ): Int = grantManualShieldImpl(context, days, count, reason)

    fun activateManualShield(context: Context, days: Int = 3, notifyRoadmapTask: Boolean = true): Boolean =
        activateManualShieldImpl(context, days, notifyRoadmapTask)

    fun grant48hShield(context: Context, count: Int = 1): Int = grant48hShieldImpl(context, count)

    fun activate48hShield(context: Context, notifyRoadmapTask: Boolean = true): Boolean =
        activate48hShieldImpl(context, notifyRoadmapTask)

    fun grant1DayShield(context: Context, count: Int = 1): Int = grant1DayShieldImpl(context, count)

    fun activate1DayShield(context: Context, notifyRoadmapTask: Boolean = true): Boolean =
        activate1DayShieldImpl(context, notifyRoadmapTask)

    fun grantAndActivateAutoShield(context: Context, days: Int = 7, reason: String = "Multi-Strike Combo Reward"): Long =
        grantAndActivateAutoShieldImpl(context, days, reason)

    fun setStreakShieldActive(context: Context, active: Boolean) = setStreakShieldActiveImpl(context, active)

    const val MAX_SCORE = Double.MAX_VALUE

    fun beginSimulation(context: Context): Double = withStateLock {
        init(context)
        val existingBaseline = _preSimulationScore.value
        if (_isSimulating.value && existingBaseline != null) {
            return@withStateLock existingBaseline
        }
        val baseline = _flameScore.value
        _preSimulationScore.value = baseline
        _isSimulating.value = true
        baseline
    }

    fun previewSimulatedScore(context: Context, simulatedScore: Double): Double = withStateLock {
        init(context)
        if (!_isSimulating.value || _preSimulationScore.value == null) {
            beginSimulation(context)
        }
        val clamped = sanitizeScore(simulatedScore)
        _flameScore.value = clamped
        clamped
    }

    fun endSimulation(context: Context): Double = withStateLock {
        init(context)
        val baseline = _preSimulationScore.value
        if (_isSimulating.value && baseline != null) {
            _flameScore.value = baseline
        }
        _preSimulationScore.value = null
        _isSimulating.value = false
        _flameScore.value
    }

    fun setScore(context: Context, newScore: Double, reason: String = "SIMULATION", details: String = ""): Double = withStateLock {
        init(context)
        val clamped = sanitizeScore(newScore)
        val diff = clamped - _flameScore.value
        _flameScore.value = clamped

        if (clamped > _peakScore.value) {
            _peakScore.value = clamped
            getPrefs(context).edit().apply {
                saveDouble(this, KEY_PEAK_SCORE, KEY_PEAK_SCORE_BITS, clamped)
                apply()
            }
        }

        val projectedGained = _totalPointsGained.value + if (diff > 0) diff else 0.0
        // Check Milestone Peak Title unlock at 20,000+ pts
        com.example.data.profile.ProfileManager.checkMilestonePeakUnlock(
            context = context,
            flameScore = clamped,
            totalGainedPoints = projectedGained
        )

        if (diff > 0) {
            val updatedGained = _totalPointsGained.value + diff
            _totalPointsGained.value = updatedGained
            getPrefs(context).edit().apply {
                saveDouble(this, KEY_TOTAL_POINTS_GAINED, KEY_TOTAL_POINTS_GAINED_BITS, updatedGained)
                apply()
            }
        } else if (diff < 0) {
            val updatedExt = _totalPointsExtinguished.value + (-diff)
            _totalPointsExtinguished.value = updatedExt
            getPrefs(context).edit().apply {
                saveDouble(this, KEY_TOTAL_POINTS_EXTINGUISHED, KEY_TOTAL_POINTS_EXTINGUISHED_BITS, updatedExt)
                apply()
            }
        }

        val prefs = getPrefs(context)
        prefs.edit().apply {
            saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, clamped)
            apply()
        }

        if (diff != 0.0) {
            logEvent(
                context = context,
                title = "Interactive Score Simulator",
                change = diff,
                resultingScore = clamped,
                reason = reason,
                details = details.ifBlank { "Score manually set to ${String.format(Locale.US, "%.1f", clamped)} pts" }
            )
        }
        if (!_isSimulating.value) {
            com.example.data.roadmap.RoadmapManager.evaluateMilestoneFeats(context, flameScore = clamped)
        }
        clamped
    }

    fun addPoints(context: Context, delta: Double, reason: String, details: String, title: String = ""): Double = withStateLock {
        init(context)
        // If Shadow-Grip Serum is active, flame score growth rate is reduced by 50%
        val shadowFactor = if (com.example.data.profile.ProfileManager.isShadowSerumActive() && reason == "INACTIVITY") 0.5 else 1.0
        // If Gabriel's Purity Droplet is active, flame score growth is accelerated by 50%
        val gabrielFactor = if (com.example.data.profile.ProfileManager.isGabrielDropletActive() && reason == "INACTIVITY") 1.5 else 1.0
        val effectiveDelta = delta * shadowFactor * gabrielFactor

        val old = _flameScore.value
        val updated = sanitizeScore(old + effectiveDelta)
        _flameScore.value = updated

        if (updated > _peakScore.value) {
            _peakScore.value = updated
            getPrefs(context).edit().apply {
                saveDouble(this, KEY_PEAK_SCORE, KEY_PEAK_SCORE_BITS, updated)
                apply()
            }
        }

        val updatedGained = _totalPointsGained.value + effectiveDelta
        _totalPointsGained.value = updatedGained
        getPrefs(context).edit().apply {
            saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, updated)
            saveDouble(this, KEY_TOTAL_POINTS_GAINED, KEY_TOTAL_POINTS_GAINED_BITS, updatedGained)
            apply()
        }

        // Check Milestone Peak Title unlock at 20,000+ pts
        com.example.data.profile.ProfileManager.checkMilestonePeakUnlock(
            context = context,
            flameScore = updated,
            totalGainedPoints = updatedGained
        )

        val eventTitle = title.ifBlank {
            when (reason) {
                "INACTIVITY" -> "Daily Inactivity Accrual"
                "CONTACT_CALL" -> "Contact Call Detected"
                "STRIKE_DELETED_REFUND" -> "Strike Deleted Refund"
                else -> "Flame Energy Accrual"
            }
        }
        logEvent(context, eventTitle, effectiveDelta, updated, reason, details)
        if (!_isSimulating.value) {
            com.example.data.roadmap.RoadmapManager.evaluateMilestoneFeats(context, flameScore = updated)
        }
        updated
    }

    fun deductPoints(context: Context, delta: Double, reason: String, details: String, title: String = ""): Double = withStateLock {
        init(context)
        val old = _flameScore.value
        val updated = sanitizeScore(old - delta)
        val actualDeducted = old - updated
        _flameScore.value = updated

        val updatedExt = _totalPointsExtinguished.value + actualDeducted
        _totalPointsExtinguished.value = updatedExt
        getPrefs(context).edit().apply {
            saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, updated)
            saveDouble(this, KEY_TOTAL_POINTS_EXTINGUISHED, KEY_TOTAL_POINTS_EXTINGUISHED_BITS, updatedExt)
            apply()
        }

        val eventTitle = title.ifBlank {
            when (reason) {
                "DEFLAME" -> "Deflame Button Action"
                "GIRL" -> "Girl Button Action"
                "STRIKE_DEDUCTION" -> "New Strike Registered"
                "STRIKE_RESTORED_UNDO" -> "Undo Strike Delete"
                else -> "Flame Energy Deduction"
            }
        }
        logEvent(context, eventTitle, -actualDeducted, updated, reason, details)
        updated
    }

    fun setGirlDeductionPoints(context: Context, points: Double): Double = withStateLock {
        init(context)
        val safe = if (!points.isFinite()) 3.0 else points.coerceAtLeast(0.1)
        _girlDeductionPoints.value = safe
        getPrefs(context).edit().apply {
            saveDouble(this, KEY_GIRL_DEDUCTION_POINTS, KEY_GIRL_DEDUCTION_POINTS_BITS, safe)
            apply()
        }
        safe
    }

    /**
     * "Deflame" Button: Each tap instantly decreases the total Flame score by 3 points (ensuring score >= 0).
     * If Pulse Elixir is active, grants +5 extra points (consumes 1 of 3 uses). Also awards +20 XP.
     */
    fun deflame(context: Context, delta: Double = 3.0): Double = withStateLock {
        init(context)
        if (_flameScore.value <= 0.0) return@withStateLock 0.0
        record24hPressAndCheckUnlock(
            context = context,
            prefs = getPrefs(context),
            key = KEY_DEFLAME_24H_TIMESTAMPS,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_CHOKED_COBRA
        )
        com.example.data.profile.ProfileManager.recordGlacialControlAction(context)
        com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "DEFLAME")
        val pulseElixirBonus = com.example.data.profile.ProfileManager.consumePulseElixirUseIfActive(context)
        val safeDelta = (delta + pulseElixirBonus).coerceAtLeast(0.1)
        val formatted = if (safeDelta % 1.0 == 0.0) "${safeDelta.toInt()}" else String.format(Locale.US, "%.1f", safeDelta)
        val bonusNote = if (pulseElixirBonus > 0) " [Pulse Elixir: +5 pts]" else ""
        val updated = deductPoints(
            context = context,
            delta = safeDelta,
            reason = "DEFLAME",
            details = "Manual instant decrease (-$formatted pts)$bonusNote",
            title = "Deflame Button Action"
        )
        val bonusArg = if (pulseElixirBonus > 0) "Pulse Elixir +5" else ""
        com.example.data.roadmap.XpCalculationEngine.onDeflameAction(context, bonusNote = bonusArg)
        updated
    }

    /**
     * "Girl" Button / Custom Points Adjustment: Each tap decreases the total Flame score by [delta]
     * (defaulting to the persisted [_girlDeductionPoints] setting). Also awards +50 XP.
     */
    fun girl(context: Context, delta: Double? = null): Double = withStateLock {
        init(context)
        if (_flameScore.value <= 0.0) return@withStateLock 0.0
        record24hPressAndCheckUnlock(
            context = context,
            prefs = getPrefs(context),
            key = KEY_GIRL_24H_TIMESTAMPS,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR
        )
        com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "GIRL")
        val safeDelta = (delta ?: _girlDeductionPoints.value).coerceAtLeast(0.1)
        val formatted = if (safeDelta % 1.0 == 0.0) "${safeDelta.toInt()}" else String.format(Locale.US, "%.1f", safeDelta)
        val updated = deductPoints(
            context = context,
            delta = safeDelta,
            reason = "GIRL",
            details = "Manual cooldown decrease (-$formatted pts)",
            title = "Girl Button Action"
        )
        com.example.data.roadmap.XpCalculationEngine.onGirlAction(context)
        updated
    }

    private fun record24hPressAndCheckUnlock(
        context: Context,
        prefs: SharedPreferences,
        key: String,
        titleId: Int,
        now: Long = System.currentTimeMillis()
    ) = record24hPressAndCheckUnlockImpl(context, prefs, key, titleId, now)

    /**
     * Handles incoming contact call: Automatically adds 5 points to total Flame score.
     */
    fun onContactCallDetected(context: Context, contactName: String): Double = withStateLock {
        addPoints(
            context = context,
            delta = 5.0,
            reason = "CONTACT_CALL",
            details = "Incoming call from linked contact: $contactName (+5.0 pts)",
            title = "Contact Call Detected"
        )
    }

    /**
     * Daily Inactivity Accrual:
     * Automatically adds 3 points to the total Flame score for every single day
     * that passes since the last recorded strike.
     * If Streak Shield is active, accrual is paused and protected.
     */
    fun evaluateDailyInactivity(context: Context, latestRecordedStrikeDate: String?): Int =
        evaluateDailyInactivityImpl(context, latestRecordedStrikeDate)

    fun onStrikeRegistered(
        context: Context,
        strikeDate: String,
        boost: Double,
        personName: String,
        latestDateBeforeInsert: String?,
        strikesToday: List<com.example.data.model.StrikeEvent> = emptyList(),
        strikeCount: Int = 1
    ): StrikeRegistrationResult = onStrikeRegisteredImpl(
        context,
        strikeDate,
        boost,
        personName,
        latestDateBeforeInsert,
        strikesToday,
        strikeCount
    )

    fun onStrikeDeleted(
        context: Context,
        penaltyValue: Double,
        strikeDate: String,
        personName: String
    ): Double = onStrikeDeletedImpl(context, penaltyValue, strikeDate, personName)

    fun onStrikeRestoredAfterUndo(
        context: Context,
        penaltyValue: Double,
        personName: String
    ): Double = onStrikeRestoredAfterUndoImpl(context, penaltyValue, personName)

    fun clearLogs(context: Context) = withStateLock {
        init(context)
        _flameLogs.value = emptyList()
        getPrefs(context).edit().remove(KEY_FLAME_LOGS).apply()
    }

    fun getStreakStartDate(context: Context): String? {
        init(context)
        return getPrefs(context).safeGetString(KEY_START_COUNT_DATE, null)
    }

    fun getStreakEndDate(context: Context): String? {
        init(context)
        return getPrefs(context).safeGetString(KEY_END_COUNT_DATE, null)
    }

    fun getSavedGirlPerMonth(context: Context): Int {
        init(context)
        return getPrefs(context).safeGetInt(KEY_GIRL_PER_MONTH, 0).coerceAtLeast(0)
    }

    fun getSavedDeflamePerMonth(context: Context): Int {
        init(context)
        return getPrefs(context).safeGetInt(KEY_DEFLAME_PER_MONTH, 0).coerceAtLeast(0)
    }

    fun getSavedRecalculationConfig(context: Context): StreakRecalculationConfig =
        getSavedRecalculationConfigImpl(context)

    fun previewRecalculation(
        startDateStr: String,
        strikeEvents: List<com.example.data.model.StrikeEvent>,
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: DateRangeConfig? = null,
        strikesRange: DateRangeConfig? = null,
        girlRange: DateRangeConfig? = null,
        deflameRange: DateRangeConfig? = null,
        individuals: List<com.example.data.model.Individual> = emptyList(),
        girlDeductionPerPress: Double? = null
    ): FlameRecalculationResult = previewRecalculationImpl(
        startDateStr, strikeEvents, girlPerMonth, deflamePerMonth, endDateStr,
        inactivityRange, strikesRange, girlRange, deflameRange, individuals, girlDeductionPerPress
    )

    fun recalculateFromStartDate(
        context: Context,
        startDateStr: String,
        strikeEvents: List<com.example.data.model.StrikeEvent>,
        lang: String = "ar",
        girlPerMonth: Int = 0,
        deflamePerMonth: Int = 0,
        endDateStr: String? = null,
        inactivityRange: DateRangeConfig? = null,
        strikesRange: DateRangeConfig? = null,
        girlRange: DateRangeConfig? = null,
        deflameRange: DateRangeConfig? = null,
        individuals: List<com.example.data.model.Individual> = emptyList(),
        girlDeductionPerPress: Double? = null
    ): FlameRecalculationResult = recalculateFromStartDateImpl(
        context, startDateStr, strikeEvents, lang, girlPerMonth, deflamePerMonth, endDateStr,
        inactivityRange, strikesRange, girlRange, deflameRange, individuals, girlDeductionPerPress
    )

    internal fun logEvent(
        context: Context,
        title: String,
        change: Double,
        resultingScore: Double,
        reason: String,
        details: String = "",
        isRetroactiveEstimate: Boolean = false,
        actionCount: Int = 1,
        customTimestamp: Long? = null
    ) = logEventImpl(
        context, title, change, resultingScore, reason, details,
        isRetroactiveEstimate, actionCount, customTimestamp
    )

    internal fun persistLogs(context: Context, logs: List<FlameLogEntry>) = persistLogsImpl(context, logs)

    internal fun logsToJsonArray(logs: List<FlameLogEntry>): JSONArray = logsToJsonArrayImpl(logs)

    fun exportSnapshot(context: Context): JSONObject = exportSnapshotImpl(context)

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean) =
        restoreSnapshotImpl(context, json, replaceExisting)
}
