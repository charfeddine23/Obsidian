package com.example.data.flame

import android.content.Context
import com.example.data.local.safeGetString
import com.example.data.withStateLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun FlameManager.evaluateDailyInactivityImpl(
    context: Context,
    latestRecordedStrikeDate: String?
): Int = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    val today = todayString()

    val baseDate = prefs.safeGetString(KEY_LAST_INACTIVITY_DATE, null)
        ?: latestRecordedStrikeDate
        ?: today

    val days = daysBetween(baseDate, today).toInt()

    if (isShieldActiveNow()) {
        prefs.edit().putString(KEY_LAST_INACTIVITY_DATE, today).apply()
        val remainingStr = formatRemaining(getActiveShieldRemainingMillis())
        if (days > 0) {
            logEvent(
                context = context,
                title = "Streak Shield Active",
                change = 0.0,
                resultingScore = _flameScore.value,
                reason = "STREAK_SHIELD",
                details = "Protected against $days day${if (days > 1) "s" else ""} inactivity accrual (Countdown remaining: $remainingStr)"
            )
        }
        return@withStateLock 0
    }

    if (days > 0) {
        val addedPoints = days * 3.0
        val shadowFactor = if (com.example.data.profile.ProfileManager.isShadowSerumActive()) 0.5 else 1.0
        val gabrielFactor = if (com.example.data.profile.ProfileManager.isGabrielDropletActive()) 1.5 else 1.0
        val effectiveAdded = addedPoints * shadowFactor * gabrielFactor
        addPoints(
            context = context,
            delta = addedPoints,
            reason = "INACTIVITY",
            details = "$days calendar day${if (days > 1) "s" else ""} elapsed without strike (+${format(effectiveAdded)} pts)",
            title = "Daily Inactivity Accrual"
        )
        prefs.edit().putString(KEY_LAST_INACTIVITY_DATE, today).apply()
        days
    } else {
        if (prefs.safeGetString(KEY_LAST_INACTIVITY_DATE, null) == null) {
            prefs.edit().putString(KEY_LAST_INACTIVITY_DATE, today).apply()
        }
        0
    }
}

internal fun FlameManager.onStrikeRegisteredImpl(
    context: Context,
    strikeDate: String,
    boost: Double,
    personName: String,
    latestDateBeforeInsert: String?,
    strikesToday: List<com.example.data.model.StrikeEvent> = emptyList(),
    strikeCount: Int = 1
): StrikeRegistrationResult = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    val liveToday = todayString()
    val isLiveToday = (strikeDate == liveToday)
    val isFutureDate = (strikeDate > liveToday)
    val isPastDate = (strikeDate < liveToday)
    val effectiveLatestBefore = latestDateBeforeInsert?.takeIf { it.isNotBlank() && it <= liveToday }
    val isBeforeLatest = effectiveLatestBefore != null && strikeDate < effectiveLatestBefore

    // Strictly isolate Double Strike, Multi-Strike Combo, Extreme Overload, and live deductions
    // to the current live calendar day (Real-Time Today). Past and future days never trigger live penalties.
    if (!isLiveToday || isBeforeLatest) {
        val detailsMsg = when {
            isFutureDate -> "Future date ($strikeDate > today $liveToday). Isolated from live today flame penalties, combos, & overload triggers."
            isBeforeLatest -> "Date ($strikeDate) is before latest ($effectiveLatestBefore). Protected from flame deduction & combo triggers."
            isPastDate -> "Historical/past date ($strikeDate < today $liveToday). Isolated from live today combo/overload triggers."
            else -> "Date ($strikeDate != today $liveToday). Isolated from live today combo/overload triggers."
        }
        logEvent(
            context = context,
            title = if (isFutureDate) "Future Strike Isolated" else "Retroactive Strike Ignored",
            change = 0.0,
            resultingScore = _flameScore.value,
            reason = "RETROACTIVE",
            details = detailsMsg
        )
        return@withStateLock StrikeRegistrationResult(0.0, "RETROACTIVE")
    }

    // Only count real-time non-historical strikes matching live today's calendar date
    val liveTodayStrikes = strikesToday.filter {
        it.date == liveToday && !it.strikeType.startsWith("Historical", ignoreCase = true)
    }
    val expandedToday = liveTodayStrikes.flatMap { ev ->
        val n = ev.count.coerceAtLeast(1).coerceAtMost(20)
        if (n == 1) listOf(ev) else List(n) { ev }
    }
    val strikesCount = liveTodayStrikes.sumOf { it.count.coerceAtLeast(1) }.coerceAtLeast(1)

    // Check same-day same-person strike milestones (3, 4, and 5 strikes -> dynamic striker name titles/frames)
    val perPersonCounts = mutableMapOf<String, Pair<String, Int>>()
    for (ev in liveTodayStrikes) {
        val key = if (ev.individualId > 0L) "id:${ev.individualId}" else "name:${ev.individualName.trim().lowercase(Locale.US)}"
        val existing = perPersonCounts[key]
        val displayName = ev.individualName.trim().ifBlank { existing?.first.orEmpty() }.ifBlank { personName.trim() }
        perPersonCounts[key] = displayName to ((existing?.second ?: 0) + ev.count.coerceAtLeast(1))
    }
    val cleanCurrentPerson = personName.trim()
    if (perPersonCounts.isEmpty() && cleanCurrentPerson.isNotBlank()) {
        perPersonCounts["name:${cleanCurrentPerson.lowercase(Locale.US)}"] = cleanCurrentPerson to strikeCount.coerceAtLeast(1)
    }
    fun bestStrikerForThreshold(minStrikes: Int): String? {
        val qualifying = perPersonCounts.values.filter { it.second >= minStrikes && it.first.isNotBlank() }
        if (qualifying.isEmpty()) return null
        return qualifying.firstOrNull { it.first.trim().equals(cleanCurrentPerson, ignoreCase = true) }?.first
            ?: qualifying.maxByOrNull { it.second }?.first
    }
    bestStrikerForThreshold(3)?.let { striker ->
        com.example.data.profile.ProfileManager.unlockSpecialStrikerTitle(
            context = context,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER,
            strikerName = striker
        )
    }
    bestStrikerForThreshold(4)?.let { striker ->
        com.example.data.profile.ProfileManager.unlockSpecialStrikerTitle(
            context = context,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER,
            strikerName = striker
        )
    }
    bestStrikerForThreshold(5)?.let { striker ->
        com.example.data.profile.ProfileManager.unlockSpecialStrikerTitle(
            context = context,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER,
            strikerName = striker
        )
    }
    // Check 5+ distinct individuals striking on the same live day -> Multi-Target Sovereign (#110)
    if (perPersonCounts.size >= 5) {
        com.example.data.profile.ProfileManager.unlockChallengeTitle(
            context = context,
            titleId = com.example.data.profile.ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER
        )
    }

    fun parseAppliedBasePenalty(notes: String): Double {
        if (!notes.contains("PENALTY:")) return 0.0
        val total = notes.substringAfter("PENALTY:").substringBefore("|").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val cryo = if (notes.contains("CRYO:")) {
            notes.substringAfter("CRYO:").substringBefore("|").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        } else 0.0
        return (total - cryo).coerceAtLeast(0.0)
    }

    val alreadyAppliedBaseToday = liveTodayStrikes.sumOf { parseAppliedBasePenalty(it.notes) }
    val actionUnits = strikeCount.coerceIn(1, 20)
    val result = when {
        // Case 4: Extreme Overload Reset Rule (6 or more Strikes on live today)
        strikesCount >= 6 -> {
            val oldScore = _flameScore.value
            _flameScore.value = 0.0
            val updatedExt = _totalPointsExtinguished.value + oldScore
            _totalPointsExtinguished.value = updatedExt
            prefs.edit().apply {
                saveDouble(this, KEY_SCORE, KEY_SCORE_BITS, 0.0)
                saveDouble(this, KEY_TOTAL_POINTS_EXTINGUISHED, KEY_TOTAL_POINTS_EXTINGUISHED_BITS, updatedExt)
                apply()
            }
            com.example.data.profile.ProfileManager.markExtremeOverloadExperienced(context)

            val namesList = expandedToday.distinctBy { it.individualId to it.id }.joinToString(", ") { it.individualName }
            val details = "Extreme system overload triggered! $strikesCount strikes registered today ($namesList). Flame score completely reset to 0.0 PTS. Visuals frozen to initial static state. Counting restarts from zero."
            logEvent(
                context = context,
                title = "Extreme System Overload (Score Reset to 0)",
                change = -oldScore,
                resultingScore = 0.0,
                reason = "EXTREME_OVERLOAD",
                details = details
            )
            repeat(actionUnits) {
                com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "STRIKE")
            }
            StrikeRegistrationResult(oldScore, "EXTREME_OVERLOAD")
        }

        // Case 3: Multi-Strike Combo Penalty Rule (3 to 5 Strikes on live today)
        strikesCount in 3..5 && expandedToday.size >= 3 -> {
            val sumBoosts = expandedToday.sumOf {
                if (it.performanceValue > 0.0) it.performanceValue else boost.coerceAtLeast(0.1)
            }
            val targetTotalPenalty = sumBoosts * strikesCount
            val incrementalBase = (targetTotalPenalty - alreadyAppliedBaseToday).coerceAtLeast(0.0)
            val cryoBonus = com.example.data.profile.ProfileManager.consumeCryoBuffIfArmed(context)
            val deductionToApply = incrementalBase + cryoBonus
            val scoreBefore = _flameScore.value
            val scoreAfter = deductPoints(
                context = context,
                delta = deductionToApply,
                reason = "MULTI_STRIKE_COMBO",
                details = "",
                title = "${strikesCount}x Multi-Strike Combo (-${format(deductionToApply)} PTS)"
            )
            val actualDeducted = (scoreBefore - scoreAfter).coerceAtLeast(0.0)

            val alreadyGrantedComboShieldToday = liveTodayStrikes.any { it.notes.contains("RULE:MULTI_STRIKE_COMBO") }
            val rewardSuffix = if (!alreadyGrantedComboShieldToday) {
                val expiresAt = grantAndActivateAutoShield(context, days = 7, reason = "Multi-Strike Combo Reward")
                val expiryStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(expiresAt))
                val countdown = formatRemaining(expiresAt - System.currentTimeMillis())
                " Reward: 7-Day Auto Streak Shield activated (Active until $expiryStr, countdown: $countdown)."
            } else {
                " (7-Day Auto Streak Shield already active for today's combo)."
            }

            val namesList = expandedToday.joinToString(", ") {
                "${it.individualName} (BOOST ${format(if (it.performanceValue > 0.0) it.performanceValue else boost)})"
            }
            val cryoNote = if (cryoBonus > 0.0) " [Cryo-Infusion: +${format(cryoBonus)} pts]" else ""
            val deltaNote = if (alreadyAppliedBaseToday > 0.0) {
                " (Previously deducted today: ${format(alreadyAppliedBaseToday)}, additional combo delta: ${format(incrementalBase)})"
            } else ""
            val details = "${strikesCount} strikes today: $namesList. Formula: Sum of Boosts (${format(sumBoosts)}) × $strikesCount strikes = ${format(targetTotalPenalty)} PTS$deltaNote.$cryoNote$rewardSuffix"

            val currentLogs = _flameLogs.value.toMutableList()
            if (currentLogs.isNotEmpty() && currentLogs[0].reason == "MULTI_STRIKE_COMBO") {
                currentLogs[0] = currentLogs[0].copy(details = details)
                _flameLogs.value = currentLogs
                persistLogs(context, currentLogs)
            }

            repeat(actionUnits) {
                com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "STRIKE")
            }
            StrikeRegistrationResult(
                penaltyDeducted = actualDeducted,
                ruleApplied = "MULTI_STRIKE_COMBO",
                shieldGranted = if (!alreadyGrantedComboShieldToday) "7_DAYS_AUTO" else "",
                cryoBonusApplied = cryoBonus
            )
        }

        // Case 2: Double Strike Penalty Rule (2 Strikes on live today)
        strikesCount == 2 && expandedToday.size >= 2 -> {
            val s1 = expandedToday[0]
            val s2 = expandedToday[1]
            val b1 = if (s1.performanceValue > 0.0) s1.performanceValue else boost.coerceAtLeast(0.1)
            val b2 = if (s2.performanceValue > 0.0) s2.performanceValue else boost.coerceAtLeast(0.1)
            val sumBoosts = b1 + b2
            val targetTotalPenalty = sumBoosts * 3.0
            val incrementalBase = (targetTotalPenalty - alreadyAppliedBaseToday).coerceAtLeast(0.0)
            val cryoBonus = com.example.data.profile.ProfileManager.consumeCryoBuffIfArmed(context)
            val deductionToApply = incrementalBase + cryoBonus
            val scoreBefore = _flameScore.value
            val scoreAfter = deductPoints(
                context = context,
                delta = deductionToApply,
                reason = "DOUBLE_STRIKE",
                details = "",
                title = "Double Strike Penalty (-${format(deductionToApply)} PTS)"
            )
            val actualDeducted = (scoreBefore - scoreAfter).coerceAtLeast(0.0)

            // Grant 3-day manual shield
            val availableCount = grantManualShield(context, days = 3, reason = "Double Strike Reward")
            val cryoNote = if (cryoBonus > 0.0) " [Cryo-Infusion: +${format(cryoBonus)} pts]" else ""
            val deltaNote = if (alreadyAppliedBaseToday > 0.0) {
                " (Previously deducted today: ${format(alreadyAppliedBaseToday)}, additional penalty: ${format(incrementalBase)})"
            } else ""
            val details = "2 strikes today: ${s1.individualName} (BOOST ${format(b1)}) + ${s2.individualName} (BOOST ${format(b2)}). Formula: (${format(b1)} + ${format(b2)}) × 3 = ${format(targetTotalPenalty)} PTS$deltaNote.$cryoNote Reward: 3-Day Manual Streak Shield unlocked (Available: $availableCount, tap Shield to activate)."

            val currentLogs = _flameLogs.value.toMutableList()
            if (currentLogs.isNotEmpty() && currentLogs[0].reason == "DOUBLE_STRIKE") {
                currentLogs[0] = currentLogs[0].copy(details = details)
                _flameLogs.value = currentLogs
                persistLogs(context, currentLogs)
            }

            repeat(actionUnits) {
                com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "STRIKE")
            }
            StrikeRegistrationResult(
                penaltyDeducted = actualDeducted,
                ruleApplied = "DOUBLE_STRIKE",
                shieldGranted = "3_DAYS_MANUAL",
                cryoBonusApplied = cryoBonus
            )
        }

        // Case 1: Normal Single Strike on live today
        else -> {
            val cryoBonus = com.example.data.profile.ProfileManager.consumeCryoBuffIfArmed(context)
            val rawDeduction = boost.coerceAtLeast(0.0) + cryoBonus
            val cryoNote = if (cryoBonus > 0.0) " [Cryo-Infusion: +${format(cryoBonus)} pts]" else ""
            val scoreBefore = _flameScore.value
            val scoreAfter = deductPoints(
                context = context,
                delta = rawDeduction,
                reason = "STRIKE_DEDUCTION",
                details = "Strike registered for $personName (-${format(rawDeduction)} PTS)$cryoNote",
                title = "New Strike Registered"
            )
            val actualDeducted = (scoreBefore - scoreAfter).coerceAtLeast(0.0)
            repeat(actionUnits) {
                com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "STRIKE")
            }
            StrikeRegistrationResult(
                penaltyDeducted = actualDeducted,
                ruleApplied = "SINGLE_STRIKE",
                cryoBonusApplied = cryoBonus
            )
        }
    }

    if (result.ruleApplied != "EXTREME_OVERLOAD") {
        com.example.data.profile.ProfileManager.onOverloadRecoveryAction(context)
    }

    // Award +100 XP per recorded Strike with concerned individual's name
    com.example.data.roadmap.XpCalculationEngine.onStrikeRecorded(
        context = context,
        strikeCount = strikeCount,
        personName = personName
    )

    // Update last strike date & reset inactivity baseline date strictly to liveToday
    prefs.edit()
        .putString(KEY_LAST_STRIKE_DATE, liveToday)
        .putString(KEY_LAST_INACTIVITY_DATE, liveToday)
        .apply()

    result
}

internal fun FlameManager.onStrikeDeletedImpl(
    context: Context,
    penaltyValue: Double,
    strikeDate: String,
    personName: String
): Double = withStateLock {
    init(context)
    if (penaltyValue <= 0.0) return@withStateLock _flameScore.value
    addPoints(
        context = context,
        delta = penaltyValue,
        reason = "STRIKE_DELETED_REFUND",
        details = "Penalty refunded for deleted strike ($strikeDate) of $personName (+${String.format(Locale.US, "%.1f", penaltyValue)} BOOST)",
        title = "Strike Deleted Refund"
    )
}

internal fun FlameManager.onStrikeRestoredAfterUndoImpl(
    context: Context,
    penaltyValue: Double,
    personName: String
): Double = withStateLock {
    init(context)
    if (penaltyValue <= 0.0) return@withStateLock _flameScore.value
    deductPoints(
        context = context,
        delta = penaltyValue,
        reason = "STRIKE_RESTORED_UNDO",
        details = "Undo Action: Re-applied Strike for $personName (-${String.format(Locale.US, "%.1f", penaltyValue)} BOOST)",
        title = "Undo Strike Delete"
    )
}
