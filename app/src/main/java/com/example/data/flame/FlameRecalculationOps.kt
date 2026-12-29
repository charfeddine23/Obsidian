package com.example.data.flame

import android.content.Context
import android.util.Log
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetString
import com.example.data.withStateLock
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

internal fun FlameManager.getSavedRecalculationConfigImpl(context: Context): StreakRecalculationConfig {
    init(context)
    val prefs = getPrefs(context)
    val today = todayString()
    val defaultStart = prefs.safeGetString(KEY_START_COUNT_DATE, null)?.takeIf { it.isNotBlank() }
        ?: FlameManager.DEFAULT_MAIN_START_DATE
    val defaultEnd = prefs.safeGetString(KEY_END_COUNT_DATE, null)?.takeIf { it.isNotBlank() } ?: today
    val rangesJsonStr = prefs.safeGetString(KEY_PER_ITEM_DATE_RANGES, null)
    val json = if (!rangesJsonStr.isNullOrBlank()) {
        try {
            JSONObject(rangesJsonStr)
        } catch (e: Exception) {
            Log.w("FlameManager", "Failed to parse date ranges config (${e.javaClass.simpleName})")
            null
        }
    } else null

    fun parseRange(key: String): DateRangeConfig? {
        val obj = json?.optJSONObject(key) ?: return null
        val isCustom = obj.optBoolean("isCustom", false)
        val s = obj.optString("startDate", defaultStart).ifBlank { defaultStart }
        val e = obj.optString("endDate", defaultEnd).ifBlank { defaultEnd }
        return DateRangeConfig(startDate = s, endDate = e, isCustom = isCustom)
    }

    return StreakRecalculationConfig(
        globalStartDate = defaultStart,
        globalEndDate = defaultEnd,
        inactivityRange = parseRange("inactivity"),
        strikesRange = parseRange("strikes"),
        girlRange = parseRange("girl") ?: DateRangeConfig(
            startDate = FlameManager.DEFAULT_GIRL_START_DATE,
            endDate = defaultEnd,
            isCustom = true
        ),
        deflameRange = parseRange("deflame") ?: DateRangeConfig(
            startDate = FlameManager.DEFAULT_DEFLAME_START_DATE,
            endDate = defaultEnd,
            isCustom = true
        ),
        girlPerMonth = prefs.safeGetInt(KEY_GIRL_PER_MONTH, 0).coerceAtLeast(0),
        deflamePerMonth = prefs.safeGetInt(KEY_DEFLAME_PER_MONTH, 0).coerceAtLeast(0)
    )
}

private fun resolveEffectiveRange(
    globalStart: String,
    globalEnd: String,
    overrideRange: DateRangeConfig?,
    maxAllowedDate: String
): Pair<String, String> {
    val rawStart = if (overrideRange != null && overrideRange.isCustom) overrideRange.startDate else globalStart
    val rawEnd = if (overrideRange != null && overrideRange.isCustom) overrideRange.endDate else globalEnd
    val clampedEnd = minOf(rawEnd, maxAllowedDate)
    val clampedStart = minOf(rawStart, clampedEnd)
    return clampedStart to clampedEnd
}

private fun normalizeStrikeDate(rawDate: String, fallbackYear: Int): String {
    val trimmed = rawDate.trim()
    if (trimmed.length == 10 && trimmed[4] == '-' && trimmed[7] == '-') {
        return trimmed
    }
    val parts = trimmed.split('-', '/', '.')
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && y in 1950..2100 && m != null && m in 1..12 && d != null && d in 1..31) {
            return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
        }
    }
    return if (fallbackYear in 1950..2100) {
        String.format(Locale.US, "%04d-06-15", fallbackYear)
    } else {
        trimmed
    }
}

internal fun FlameManager.previewRecalculationImpl(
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
): FlameRecalculationResult {
    val today = todayString()
    val effectiveGlobalEnd = endDateStr?.takeIf { it.isNotBlank() && it <= today } ?: today
    val effectiveGlobalStart = if (startDateStr <= effectiveGlobalEnd) startDateStr else effectiveGlobalEnd

    val (inactStart, inactEnd) = resolveEffectiveRange(effectiveGlobalStart, effectiveGlobalEnd, inactivityRange, today)
    val (strikesStart, strikesEnd) = resolveEffectiveRange(effectiveGlobalStart, effectiveGlobalEnd, strikesRange, today)
    val (girlStart, girlEnd) = resolveEffectiveRange(effectiveGlobalStart, effectiveGlobalEnd, girlRange, today)
    val (deflameStart, deflameEnd) = resolveEffectiveRange(effectiveGlobalStart, effectiveGlobalEnd, deflameRange, today)

    val daysElapsed = daysBetween(inactStart, inactEnd).toInt().coerceAtLeast(0)
    val inactivityPointsAdded = daysElapsed * 3.0

    val boostByIndividualId = individuals.associate { it.id to it.boost.coerceAtLeast(0.0) }

    val relevantStrikes = strikeEvents.mapNotNull { ev ->
        val normDate = normalizeStrikeDate(ev.date, ev.year)
        if (normDate >= strikesStart && normDate <= strikesEnd && normDate <= today) {
            normDate to ev
        } else {
            null
        }
    }
    val strikesByDate = relevantStrikes.groupBy({ it.first }, { it.second })

    val dailyStrikePenalties = mutableMapOf<String, Double>()
    var totalDeductions = 0.0
    var totalStrikeUnitsCount = 0
    for ((date, dayStrikesRaw) in strikesByDate) {
        var count = 0
        var dayPenalty = 0.0
        for (ev in dayStrikesRaw) {
            val n = ev.count.coerceAtLeast(1)
            val strikerBoost = boostByIndividualId[ev.individualId]
                ?: ev.performanceValue.coerceAtLeast(0.0)
            count += n
            dayPenalty += n * strikerBoost
        }
        totalStrikeUnitsCount += count
        dailyStrikePenalties[date] = dayPenalty
        totalDeductions += dayPenalty
    }

    val girlDays = daysBetween(girlStart, girlEnd).toInt().coerceAtLeast(0)
    val deflameDays = daysBetween(deflameStart, deflameEnd).toInt().coerceAtLeast(0)

    val safeGirlPerMonth = girlPerMonth.coerceAtLeast(0)
    val safeDeflamePerMonth = deflamePerMonth.coerceAtLeast(0)
    val girlMonthsElapsed = girlDays / 30.0
    val deflameMonthsElapsed = deflameDays / 30.0

    val girlPressesCount = if (safeGirlPerMonth > 0 && girlDays > 0) {
        kotlin.math.round(safeGirlPerMonth * girlMonthsElapsed).toInt().coerceAtLeast(0)
    } else {
        0
    }
    val deflamePressesCount = if (safeDeflamePerMonth > 0 && deflameDays > 0) {
        kotlin.math.round(safeDeflamePerMonth * deflameMonthsElapsed).toInt().coerceAtLeast(0)
    } else {
        0
    }
    val effectiveGirlPerPress = (girlDeductionPerPress ?: _girlDeductionPoints.value)
        .takeIf { it.isFinite() && it >= 0.1 } ?: 3.0
    val girlPointsDeducted = girlPressesCount * effectiveGirlPerPress
    val deflamePointsDeducted = deflamePressesCount * 3.0

    val totalExtinguishedPoints = sanitizeScore(totalDeductions + girlPointsDeducted + deflamePointsDeducted)
    val resultingScore = sanitizeScore(inactivityPointsAdded - totalExtinguishedPoints)

    val timelineDates = sortedSetOf<String>().apply {
        add(effectiveGlobalStart)
        add(effectiveGlobalEnd)
        add(inactStart)
        add(inactEnd)
        add(girlStart)
        add(girlEnd)
        add(deflameStart)
        add(deflameEnd)
        addAll(dailyStrikePenalties.keys)
    }.toList()

    var runningScore = 0.0
    var peakAcrossPeriod = resultingScore
    for (idx in timelineDates.indices) {
        val d = timelineDates[idx]
        if (idx > 0) {
            val prev = timelineDates[idx - 1]
            val oInactStart = maxOf(prev, inactStart)
            val oInactEnd = minOf(d, inactEnd)
            if (oInactEnd > oInactStart) {
                val addDays = daysBetween(oInactStart, oInactEnd).toDouble()
                runningScore = sanitizeScore(runningScore + addDays * 3.0)
            }
            if (girlDays > 0 && girlPointsDeducted > 0.0) {
                val oGirlStart = maxOf(prev, girlStart)
                val oGirlEnd = minOf(d, girlEnd)
                if (oGirlEnd > oGirlStart) {
                    val frac = daysBetween(oGirlStart, oGirlEnd).toDouble() / girlDays.toDouble()
                    runningScore = sanitizeScore(runningScore - girlPointsDeducted * frac)
                }
            }
            if (deflameDays > 0 && deflamePointsDeducted > 0.0) {
                val oDefStart = maxOf(prev, deflameStart)
                val oDefEnd = minOf(d, deflameEnd)
                if (oDefEnd > oDefStart) {
                    val frac = daysBetween(oDefStart, oDefEnd).toDouble() / deflameDays.toDouble()
                    runningScore = sanitizeScore(runningScore - deflamePointsDeducted * frac)
                }
            }
        }
        if (runningScore > peakAcrossPeriod) {
            peakAcrossPeriod = runningScore
        }
        val strikeDed = dailyStrikePenalties[d] ?: 0.0
        if (strikeDed > 0.0) {
            runningScore = sanitizeScore(runningScore - strikeDed)
        }
    }
    val estimatedPeakScore = maxOf(peakAcrossPeriod, resultingScore)

    return FlameRecalculationResult(
        startDate = effectiveGlobalStart,
        todayDate = effectiveGlobalEnd,
        endDate = effectiveGlobalEnd,
        daysElapsed = daysElapsed,
        inactivityStartDate = inactStart,
        inactivityEndDate = inactEnd,
        inactivityPointsAdded = inactivityPointsAdded,
        strikesStartDate = strikesStart,
        strikesEndDate = strikesEnd,
        totalStrikesCount = totalStrikeUnitsCount,
        totalDeductions = totalDeductions,
        girlStartDate = girlStart,
        girlEndDate = girlEnd,
        girlDaysElapsed = girlDays,
        girlPerMonth = safeGirlPerMonth,
        girlPressesCount = girlPressesCount,
        girlPointsPerPress = effectiveGirlPerPress,
        girlPointsDeducted = girlPointsDeducted,
        deflameStartDate = deflameStart,
        deflameEndDate = deflameEnd,
        deflameDaysElapsed = deflameDays,
        deflamePerMonth = safeDeflamePerMonth,
        deflamePressesCount = deflamePressesCount,
        deflamePointsDeducted = deflamePointsDeducted,
        resultingScore = resultingScore,
        estimatedPeakScore = estimatedPeakScore,
        totalExtinguishedPoints = totalExtinguishedPoints
    )
}

internal fun FlameManager.recalculateFromStartDateImpl(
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
): FlameRecalculationResult = withStateLock {
    init(context)
    val result = previewRecalculationImpl(
        startDateStr = startDateStr,
        strikeEvents = strikeEvents,
        girlPerMonth = girlPerMonth,
        deflamePerMonth = deflamePerMonth,
        endDateStr = endDateStr,
        inactivityRange = inactivityRange,
        strikesRange = strikesRange,
        girlRange = girlRange,
        deflameRange = deflameRange,
        individuals = individuals,
        girlDeductionPerPress = girlDeductionPerPress
    )
    val oldScore = _flameScore.value
    val newScore = result.resultingScore
    val diff = newScore - oldScore
    val syncedPeak = sanitizeScore(maxOf(result.estimatedPeakScore, newScore))
    val syncedGained = sanitizeScore(result.inactivityPointsAdded)
    val syncedExtinguished = sanitizeScore(result.totalExtinguishedPoints)

    _flameScore.value = newScore
    _peakScore.value = syncedPeak
    _totalPointsGained.value = syncedGained
    _totalPointsExtinguished.value = syncedExtinguished

    getPrefs(context).edit().apply {
        saveDouble(this, KEY_PEAK_SCORE, KEY_PEAK_SCORE_BITS, syncedPeak)
        saveDouble(this, KEY_TOTAL_POINTS_GAINED, KEY_TOTAL_POINTS_GAINED_BITS, syncedGained)
        saveDouble(this, KEY_TOTAL_POINTS_EXTINGUISHED, KEY_TOTAL_POINTS_EXTINGUISHED_BITS, syncedExtinguished)
        apply()
    }

    com.example.data.profile.ProfileManager.checkMilestonePeakUnlock(
        context = context,
        flameScore = syncedPeak,
        totalGainedPoints = syncedGained
    )

    val rangesJson = JSONObject().apply {
        fun putRange(key: String, range: DateRangeConfig?) {
            if (range != null) {
                put(key, JSONObject().apply {
                    put("isCustom", range.isCustom)
                    put("startDate", range.startDate)
                    put("endDate", range.endDate)
                })
            }
        }
        putRange("inactivity", inactivityRange)
        putRange("strikes", strikesRange)
        putRange("girl", girlRange)
        putRange("deflame", deflameRange)
    }.toString()

    val hasExplicitEndDate = !endDateStr.isNullOrBlank()
    getPrefs(context).edit().apply {
        saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, newScore)
        putString(KEY_START_COUNT_DATE, result.startDate)
        if (hasExplicitEndDate) {
            putString(KEY_END_COUNT_DATE, result.endDate)
        } else {
            remove(KEY_END_COUNT_DATE)
        }
        putString(KEY_PER_ITEM_DATE_RANGES, rangesJson)
        putString(KEY_LAST_INACTIVITY_DATE, todayString())
        putInt(KEY_GIRL_PER_MONTH, result.girlPerMonth)
        putInt(KEY_DEFLAME_PER_MONTH, result.deflamePerMonth)
        apply()
    }

    val cleanedLogs = _flameLogs.value.filterNot { it.isRetroactiveEstimate }
    if (cleanedLogs.size != _flameLogs.value.size) {
        _flameLogs.value = cleanedLogs
        persistLogs(context, cleanedLogs)
    }

    val scoreAfterStrikes = sanitizeScore(result.inactivityPointsAdded - result.totalDeductions)
    val scoreAfterGirl = sanitizeScore(scoreAfterStrikes - result.girlPointsDeducted)

    if (result.girlPressesCount > 0) {
        val girlXp = result.girlPressesCount * 50L
        val girlTitle = when (lang) {
            "ar" -> "تسجيل Girl التلقائي (×${result.girlPressesCount})"
            "fr" -> "Action Girl rétroactive (×${result.girlPressesCount})"
            else -> "Retroactive Girl Action (×${result.girlPressesCount})"
        }
        val formattedPerPress = if (result.girlPointsPerPress % 1.0 == 0.0) {
            "${result.girlPointsPerPress.toInt()}"
        } else {
            String.format(Locale.US, "%.1f", result.girlPointsPerPress)
        }
        val girlDetails = when (lang) {
            "ar" -> "${result.girlPerMonth}/شهر × ${result.girlDaysElapsed} يوم (${result.girlStartDate} → ${result.girlEndDate}) = ${result.girlPressesCount} مرة × -$formattedPerPress (+$girlXp XP، دون تعديل عداد المهام)"
            "fr" -> "${result.girlPerMonth}/mois × ${result.girlDaysElapsed} j (${result.girlStartDate} → ${result.girlEndDate}) = ${result.girlPressesCount} fois × -$formattedPerPress (+$girlXp XP)"
            else -> "${result.girlPerMonth}/mo × ${result.girlDaysElapsed} days (${result.girlStartDate} → ${result.girlEndDate}) = ${result.girlPressesCount} presses × -$formattedPerPress (+$girlXp XP)"
        }
        logEvent(
            context = context,
            title = girlTitle,
            change = -result.girlPointsDeducted,
            resultingScore = scoreAfterGirl,
            reason = "GIRL",
            details = girlDetails,
            isRetroactiveEstimate = true,
            actionCount = result.girlPressesCount,
            customTimestamp = dateMiddayMillis(result.girlEndDate)
        )
    }

    if (result.deflamePressesCount > 0) {
        val deflameXp = result.deflamePressesCount * 20L
        val deflameTitle = when (lang) {
            "ar" -> "تبريد Deflame التلقائي (×${result.deflamePressesCount})"
            "fr" -> "Refroidissement Deflame rétroactif (×${result.deflamePressesCount})"
            else -> "Retroactive Deflame Action (×${result.deflamePressesCount})"
        }
        val deflameDetails = when (lang) {
            "ar" -> "${result.deflamePerMonth}/شهر × ${result.deflameDaysElapsed} يوم (${result.deflameStartDate} → ${result.deflameEndDate}) = ${result.deflamePressesCount} مرة (+$deflameXp XP، دون تعديل عداد المهام)"
            "fr" -> "${result.deflamePerMonth}/mois × ${result.deflameDaysElapsed} j (${result.deflameStartDate} → ${result.deflameEndDate}) = ${result.deflamePressesCount} fois (+$deflameXp XP)"
            else -> "${result.deflamePerMonth}/mo × ${result.deflameDaysElapsed} days (${result.deflameStartDate} → ${result.deflameEndDate}) = ${result.deflamePressesCount} presses (+$deflameXp XP)"
        }
        logEvent(
            context = context,
            title = deflameTitle,
            change = -result.deflamePointsDeducted,
            resultingScore = newScore,
            reason = "DEFLAME",
            details = deflameDetails,
            isRetroactiveEstimate = true,
            actionCount = result.deflamePressesCount,
            customTimestamp = dateMiddayMillis(result.deflameEndDate)
        )
    }

    val details = when (lang) {
        "ar" -> buildString {
            append("الفترة الرئيسية: ${result.startDate} → ${result.endDate}")
            append(" | الأيام: ${result.daysElapsed} (+${result.inactivityPointsAdded.toInt()} نقطة)")
            append(" | السترايكات: ${result.totalStrikesCount} (-${format(result.totalDeductions)} نقطة)")
            if (result.girlPressesCount > 0) append(" | Girl: ${result.girlPressesCount} (-${format(result.girlPointsDeducted)})")
            if (result.deflamePressesCount > 0) append(" | Deflame: ${result.deflamePressesCount} (-${format(result.deflamePointsDeducted)})")
        }
        "fr" -> buildString {
            append("Période : ${result.startDate} → ${result.endDate}")
            append(" | Jours : ${result.daysElapsed} (+${result.inactivityPointsAdded.toInt()} pts)")
            append(" | Strikes : ${result.totalStrikesCount} (-${format(result.totalDeductions)} pts)")
            if (result.girlPressesCount > 0) append(" | Girl : ${result.girlPressesCount} (-${format(result.girlPointsDeducted)})")
            if (result.deflamePressesCount > 0) append(" | Deflame : ${result.deflamePressesCount} (-${format(result.deflamePointsDeducted)})")
        }
        else -> buildString {
            append("Period: ${result.startDate} → ${result.endDate}")
            append(" | Days: ${result.daysElapsed} (+${result.inactivityPointsAdded.toInt()} pts)")
            append(" | Strikes: ${result.totalStrikesCount} (-${format(result.totalDeductions)} pts)")
            if (result.girlPressesCount > 0) append(" | Girl: ${result.girlPressesCount} (-${format(result.girlPointsDeducted)})")
            if (result.deflamePressesCount > 0) append(" | Deflame: ${result.deflamePressesCount} (-${format(result.deflamePointsDeducted)})")
        }
    }
    logEvent(
        context = context,
        title = when (lang) {
            "ar" -> "إعادة حساب تاريخ بداية العد"
            "fr" -> "Recalcul sur période sélectionnée"
            else -> "Streak Period Recalculation"
        },
        change = diff,
        resultingScore = newScore,
        reason = "START_DATE_RECALCULATION",
        details = details
    )

    if (!_isSimulating.value) {
        com.example.data.roadmap.RoadmapManager.evaluateMilestoneFeats(context, flameScore = newScore)
    }

    result
}

private fun dateMiddayMillis(dateStr: String): Long {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = sdf.parse(dateStr.trim()) ?: return System.currentTimeMillis()
        val midday = parsed.time + (12 * 3600 * 1000L)
        midday.coerceAtMost(System.currentTimeMillis())
    } catch (e: Exception) {
        Log.w("FlameManager", "Failed to parse midday date (${e.javaClass.simpleName})")
        System.currentTimeMillis()
    }
}

internal fun daysBetween(fromDateStr: String, toDateStr: String): Long {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val from = sdf.parse(fromDateStr) ?: return 0
        val to = sdf.parse(toDateStr) ?: return 0
        val diff = to.time - from.time
        kotlin.math.round(diff / (24.0 * 60 * 60 * 1000.0)).toLong().coerceAtLeast(0L)
    } catch (e: Exception) {
        Log.w("FlameManager", "Failed to compute day difference (${e.javaClass.simpleName})")
        0
    }
}
