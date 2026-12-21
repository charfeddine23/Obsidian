package com.example.data.roadmap

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.withStateLock
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import com.example.data.flame.FlameLogEntry
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Breakdown of XP credited from real-time & retroactive user telemetry
 * starting from the player's trackingStartDate ("تاريخ بداية العد").
 */
data class RetroactiveXpBreakdown(
    val trackingStartDate: String? = null,
    val deflameCount: Int = 0,
    val girlCount: Int = 0,
    val strikeCount: Int = 0,
    val personCount: Int = 0,
    val largePersonBonusCount: Int = 0,
    val deflameXp: Long = 0L,
    val girlXp: Long = 0L,
    val strikeXp: Long = 0L,
    val personBaseXp: Long = 0L,
    val personSizeBonusXp: Long = 0L,
    val totalTelemetryXp: Long = 0L,
    val deltaCreditedXp: Long = 0L
)

/**
 * Unified XP Calculation Engine:
 * - Independent 500-Station level threshold formula (Level 1 = 1,345 XP -> Level 500 = 1,000,000 XP)
 * - Real-time user action XP hooks:
 *   * Deflame tap: +20 XP
 *   * Girl activation: +50 XP
 *   * Single Strike recorded: +100 XP
 *   * New Person added: +500 XP (+1,000 XP additional bonus if Size > 200 -> 1,500 XP total)
 * - Retroactive start-date telemetry scanner from `trackingStartDate` ("تاريخ بداية العد")
 *   with strict idempotency so historical entries are never double-counted.
 */
object XpCalculationEngine {

    const val XP_PER_DEFLAME = 20L
    const val XP_PER_GIRL = 50L
    const val XP_PER_STRIKE = 100L
    const val XP_PER_PERSON_BASE = 500L
    const val XP_PER_PERSON_SIZE_BONUS = 1_000L
    const val PERSON_SIZE_BONUS_THRESHOLD = 200.0

    const val LEVEL_1_THRESHOLD_XP = TaskPools.ROADMAP_LEVEL_1_XP
    const val LEVEL_500_THRESHOLD_XP = TaskPools.ROADMAP_LEVEL_500_XP
    const val LEVEL_700_THRESHOLD_XP = TaskPools.ROADMAP_LEVEL_700_XP

    private const val PREFS_NAME = "strikepulse_xp_engine_prefs"
    private const val KEY_CREDITED_TELEMETRY_XP = "key_credited_telemetry_xp"
    private const val KEY_LAST_SYNCED_START_DATE = "key_last_synced_start_date"
    private const val KEY_BASELINE_RESET_AT_MILLIS = "key_baseline_reset_at_millis"
    private const val KEY_BASELINE_EXCLUDED_PERSON_IDS = "key_baseline_excluded_person_ids"

    private val _creditedTelemetryXp = MutableStateFlow(0L)
    val creditedTelemetryXp: StateFlow<Long> = _creditedTelemetryXp.asStateFlow()

    private val _lastBreakdown = MutableStateFlow(RetroactiveXpBreakdown())
    val lastBreakdown: StateFlow<RetroactiveXpBreakdown> = _lastBreakdown.asStateFlow()

    private var isInitialized = false

    private fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun init(context: Context) = withStateLock {
        if (isInitialized) return@withStateLock
        val prefs = getPrefs(context)
        _creditedTelemetryXp.value = prefs.safeGetLong(KEY_CREDITED_TELEMETRY_XP, 0L).coerceAtLeast(0L)
        val savedDate = prefs.safeGetString(KEY_LAST_SYNCED_START_DATE, null)
        if (!savedDate.isNullOrBlank()) {
            _lastBreakdown.value = _lastBreakdown.value.copy(trackingStartDate = savedDate)
        }
        isInitialized = true
    }

    fun resetForTesting(context: Context) = withStateLock {
        isInitialized = false
        init(context)
    }

    fun clearForOfflineState(context: Context) = withStateLock {
        _creditedTelemetryXp.value = 0L
        _lastBreakdown.value = RetroactiveXpBreakdown()
        getPrefs(context).edit().clear().apply()
        isInitialized = true
    }

    @JvmOverloads
    fun resetAllToZero(
        context: Context,
        excludedPersonIds: Set<Long> = emptySet()
    ) = withStateLock {
        init(context)
        _creditedTelemetryXp.value = 0L
        _lastBreakdown.value = RetroactiveXpBreakdown()
        getPrefs(context).edit()
            .putLong(KEY_CREDITED_TELEMETRY_XP, 0L)
            .putLong(KEY_BASELINE_RESET_AT_MILLIS, System.currentTimeMillis())
            .putStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, excludedPersonIds.map { it.toString() }.toSet())
            .remove(KEY_LAST_SYNCED_START_DATE)
            .apply()
    }

    fun isBaselineResetActive(context: Context): Boolean {
        return getPrefs(context).safeGetLong(KEY_BASELINE_RESET_AT_MILLIS, 0L) > 0L
    }

    fun excludeBaselinePersonIdIfResetActive(context: Context, personId: Long) = withStateLock {
        if (personId <= 0L) return@withStateLock
        val prefs = getPrefs(context)
        if (prefs.safeGetLong(KEY_BASELINE_RESET_AT_MILLIS, 0L) <= 0L) return@withStateLock
        val current = runCatching {
            prefs.getStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, emptySet())?.toMutableSet()
        }.getOrNull() ?: mutableSetOf()
        if (current.add(personId.toString())) {
            prefs.edit().putStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, current).apply()
        }
    }

    /**
     * Independent smooth progression threshold for Station [level] (1..500),
     * scaling monotonically from 1,345 XP (Level 1) to 1,000,000 XP (Level 500).
     */
    fun getRequiredXpForLevel(level: Int): Long = TaskPools.getRequiredXpForStation(level)

    fun getCumulativeXpForLevel(level: Int): Long = TaskPools.getCumulativeXpForStation(level)

    fun calculateLevelForXp(totalXp: Long): Int = RoadmapManager.calculateUnlockedStationId(totalXp)

    fun getStageProgress(totalXp: Long): RoadmapManager.StageXpProgress = RoadmapManager.getStageProgress(totalXp)

    fun xpRemainingToNextLevel(totalXp: Long): Long {
        return RoadmapManager.getStageProgress(totalXp).remainingXpForNextStage
    }

    fun calculatePersonAdditionXp(size: Double): Long {
        return XP_PER_PERSON_BASE + if (size > PERSON_SIZE_BONUS_THRESHOLD) XP_PER_PERSON_SIZE_BONUS else 0L
    }

    private fun recordLiveTelemetryXp(
        context: Context,
        xpAmount: Long,
        category: XpSourceCategory = XpSourceCategory.SYSTEM,
        concernedParty: String = "نقاط اللعبة المباشرة",
        concernedPartyEn: String = "Live Game Telemetry",
        detail: String = "",
        detailEn: String = detail
    ): Long = withStateLock {
        if (xpAmount <= 0L) return@withStateLock 0L
        init(context)
        val updatedCredited = (_creditedTelemetryXp.value + xpAmount).coerceAtLeast(0L)
        _creditedTelemetryXp.value = updatedCredited
        getPrefs(context).edit().putLong(KEY_CREDITED_TELEMETRY_XP, updatedCredited).apply()
        RoadmapManager.addXp(
            context = context,
            amount = xpAmount,
            category = category,
            concernedParty = concernedParty,
            concernedPartyEn = concernedPartyEn,
            detail = detail,
            detailEn = detailEn
        )
        xpAmount
    }

    /**
     * Awards +20 XP for a single Deflame button tap.
     */
    fun onDeflameAction(context: Context, bonusNote: String = ""): Long = withStateLock {
        val detailAr = if (bonusNote.isNotBlank()) "ضغطة زر التبريد • $bonusNote" else "ضغطة زر التبريد (Deflame)"
        val detailEn = if (bonusNote.isNotBlank()) "Deflame tap • $bonusNote" else "Deflame button tap"
        recordLiveTelemetryXp(
            context = context,
            xpAmount = XP_PER_DEFLAME,
            category = XpSourceCategory.DEFLAME,
            concernedParty = "زر التبريد (Deflame)",
            concernedPartyEn = "Deflame Action",
            detail = detailAr,
            detailEn = detailEn
        )
    }

    /**
     * Awards +50 XP for a single Girl button activation.
     */
    fun onGirlAction(context: Context): Long = withStateLock {
        recordLiveTelemetryXp(
            context = context,
            xpAmount = XP_PER_GIRL,
            category = XpSourceCategory.GIRL,
            concernedParty = "تفعيل (Girl)",
            concernedPartyEn = "Girl Action",
            detail = "تبريد عبر زر Girl",
            detailEn = "Cooldown via Girl action"
        )
    }

    /**
     * Awards +100 XP per recorded Strike (+100 * strikeCount).
     */
    fun onStrikeRecorded(
        context: Context,
        strikeCount: Int = 1,
        personName: String? = null
    ): Long = withStateLock {
        val count = strikeCount.coerceAtLeast(1)
        val cleanName = personName?.trim()?.takeIf { it.isNotEmpty() }
        val partyAr = if (cleanName != null) "سترايك: $cleanName" else "تسجيل سترايك"
        val partyEn = if (cleanName != null) "Strike: $cleanName" else "Strike Recorded"
        val detailAr = if (count > 1) "تسجيل $count سترايك" else "تسجيل سترايك واحد (+100 XP)"
        val detailEn = if (count > 1) "$count strikes recorded" else "Single strike recorded (+100 XP)"
        recordLiveTelemetryXp(
            context = context,
            xpAmount = XP_PER_STRIKE * count,
            category = XpSourceCategory.STRIKE,
            concernedParty = partyAr,
            concernedPartyEn = partyEn,
            detail = detailAr,
            detailEn = detailEn
        )
    }

    /**
     * Awards +500 XP for adding a new person, plus an additional +1,000 XP
     * if their total Size is strictly greater than 200 (1,500 XP total).
     */
    fun onNewPersonAdded(
        context: Context,
        size: Double,
        personName: String? = null
    ): Long = withStateLock {
        val cleanName = personName?.trim()?.takeIf { it.isNotEmpty() }
        val hasSizeBonus = size > PERSON_SIZE_BONUS_THRESHOLD
        val partyAr = if (cleanName != null) "فرد جديد: $cleanName" else "إضافة فرد جديد"
        val partyEn = if (cleanName != null) "New Person: $cleanName" else "New Person Added"
        val detailAr = if (hasSizeBonus) {
            "إضافة فرد (+500 XP) + مكافأة الحجم Size > 200 (+1,000 XP)"
        } else {
            "إضافة فرد جديد (+500 XP)"
        }
        val detailEn = if (hasSizeBonus) {
            "New person (+500 XP) + Size > 200 bonus (+1,000 XP)"
        } else {
            "New person added (+500 XP)"
        }
        recordLiveTelemetryXp(
            context = context,
            xpAmount = calculatePersonAdditionXp(size),
            category = XpSourceCategory.PERSON,
            concernedParty = partyAr,
            concernedPartyEn = partyEn,
            detail = detailAr,
            detailEn = detailEn
        )
    }

    /**
     * Computes exact all-time XP earned from all Flame logs (DEFLAME, GIRL), Strike events
     * (including any legacy Individual.strikeCount excess without event rows), and added Individuals.
     * Used when no Flame trackingStartDate filter is configured so all real player data counts
     * immediately toward Roadmap Level.
     */
    @JvmOverloads
    fun calculateAllTimeTelemetryFromLogs(
        flameLogs: List<FlameLogEntry>,
        strikeEvents: List<StrikeEvent>,
        individuals: List<Individual>,
        minTimestampExclusiveMillis: Long = 0L,
        excludedBaselinePersonIds: Set<Long> = emptySet()
    ): RetroactiveXpBreakdown {
        val afterResetLogs = if (minTimestampExclusiveMillis > 0L) {
            flameLogs.filter { it.timestamp > minTimestampExclusiveMillis }
        } else {
            flameLogs
        }
        val deflameCount = afterResetLogs
            .filter { it.reason == "DEFLAME" }
            .sumOf { it.actionCount.coerceAtLeast(1) }
        val girlCount = afterResetLogs
            .filter { it.reason == "GIRL" }
            .sumOf { it.actionCount.coerceAtLeast(1) }

        val relevantEvents = if (minTimestampExclusiveMillis > 0L) {
            strikeEvents.filter { it.timestamp > minTimestampExclusiveMillis }
        } else {
            strikeEvents
        }
        val eventStrikeCount = relevantEvents.sumOf { it.count.coerceAtLeast(1) }
        val legacyUntrackedStrikes = if (minTimestampExclusiveMillis == 0L) {
            val eventUnitsByPerson = strikeEvents.groupBy { it.individualId }
                .mapValues { (_, list) -> list.sumOf { it.count.coerceAtLeast(1) } }
            individuals.sumOf { person ->
                val tracked = eventUnitsByPerson[person.id] ?: 0
                (person.strikeCount - tracked).coerceAtLeast(0)
            }
        } else {
            0
        }
        val strikeCount = eventStrikeCount + legacyUntrackedStrikes

        val relevantPersons = if (minTimestampExclusiveMillis > 0L) {
            individuals.filter { it.updatedAt > minTimestampExclusiveMillis && it.id !in excludedBaselinePersonIds }
        } else {
            individuals
        }
        val personCount = relevantPersons.size
        val largePersonBonusCount = relevantPersons.count { it.size > PERSON_SIZE_BONUS_THRESHOLD }

        val deflameXp = deflameCount * XP_PER_DEFLAME
        val girlXp = girlCount * XP_PER_GIRL
        val strikeXp = strikeCount * XP_PER_STRIKE
        val personBaseXp = personCount * XP_PER_PERSON_BASE
        val personSizeBonusXp = largePersonBonusCount * XP_PER_PERSON_SIZE_BONUS
        val total = deflameXp + girlXp + strikeXp + personBaseXp + personSizeBonusXp

        return RetroactiveXpBreakdown(
            trackingStartDate = null,
            deflameCount = deflameCount,
            girlCount = girlCount,
            strikeCount = strikeCount,
            personCount = personCount,
            largePersonBonusCount = largePersonBonusCount,
            deflameXp = deflameXp,
            girlXp = girlXp,
            strikeXp = strikeXp,
            personBaseXp = personBaseXp,
            personSizeBonusXp = personSizeBonusXp,
            totalTelemetryXp = total,
            deltaCreditedXp = 0L
        )
    }

    /**
     * Scans all-time user telemetry (when no start-date filter is active) and idempotently
     * credits any uncredited XP up to [maxOf(prevCredited, computed.totalTelemetryXp)].
     */
    fun syncAllTimeTelemetry(
        context: Context,
        flameLogs: List<FlameLogEntry>,
        strikeEvents: List<StrikeEvent>,
        individuals: List<Individual>,
        triggerPersonName: String? = null,
        triggerReasonAr: String = "",
        triggerReasonEn: String = ""
    ): RetroactiveXpBreakdown = withStateLock {
        init(context)
        RoadmapManager.init(context)

        val prefs = getPrefs(context)
        val baselineResetAt = prefs.safeGetLong(KEY_BASELINE_RESET_AT_MILLIS, 0L)
        val excludedPersonIds = runCatching {
            prefs.getStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, emptySet())
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet()
        }.getOrNull() ?: emptySet()
        val computed = calculateAllTimeTelemetryFromLogs(
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            minTimestampExclusiveMillis = baselineResetAt,
            excludedBaselinePersonIds = excludedPersonIds
        )

        val prevCredited = _creditedTelemetryXp.value
        val targetCredited = maxOf(prevCredited, computed.totalTelemetryXp)
        val delta = targetCredited - prevCredited

        if (delta > 0L) {
            val statsAr = buildList {
                if (computed.strikeCount > 0) add("${computed.strikeCount} سترايك")
                if (computed.deflameCount > 0) add("${computed.deflameCount} Deflame")
                if (computed.girlCount > 0) add("${computed.girlCount} Girl")
                if (computed.personCount > 0) add("${computed.personCount} أفراد")
            }.joinToString(" • ").ifBlank { "مزامنة السجلات الفعلية" }
            val statsEn = buildList {
                if (computed.strikeCount > 0) add("${computed.strikeCount} strikes")
                if (computed.deflameCount > 0) add("${computed.deflameCount} Deflame")
                if (computed.girlCount > 0) add("${computed.girlCount} Girl")
                if (computed.personCount > 0) add("${computed.personCount} persons")
            }.joinToString(" • ").ifBlank { "Actual telemetry sync" }

            val cleanPerson = triggerPersonName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanReasonAr = triggerReasonAr.trim()
            val cleanReasonEn = triggerReasonEn.trim()
            val partyAr = if (cleanPerson != null) {
                "مزامنة التقدم: $cleanPerson"
            } else {
                "مزامنة التقدم الفعلي"
            }
            val partyEn = if (cleanPerson != null) {
                "Actual Telemetry Sync: $cleanPerson"
            } else {
                "Actual Telemetry Sync"
            }
            val detailAr = when {
                cleanPerson != null && cleanReasonAr.isNotEmpty() ->
                    "الشخص: $cleanPerson • $cleanReasonAr ($statsAr)"
                cleanReasonAr.isNotEmpty() ->
                    "$cleanReasonAr • $statsAr"
                cleanPerson != null ->
                    "الشخص: $cleanPerson • $statsAr"
                else -> statsAr
            }
            val detailEn = when {
                cleanPerson != null && cleanReasonEn.isNotEmpty() ->
                    "Person: $cleanPerson • $cleanReasonEn ($statsEn)"
                cleanReasonEn.isNotEmpty() ->
                    "$cleanReasonEn • $statsEn"
                cleanPerson != null ->
                    "Person: $cleanPerson • $statsEn"
                else -> statsEn
            }

            RoadmapManager.addXp(
                context = context,
                amount = delta,
                category = XpSourceCategory.RETROACTIVE,
                concernedParty = partyAr,
                concernedPartyEn = partyEn,
                detail = detailAr,
                detailEn = detailEn
            )
            _creditedTelemetryXp.value = targetCredited
            getPrefs(context).edit()
                .putLong(KEY_CREDITED_TELEMETRY_XP, targetCredited)
                .apply()
        }

        val nonEstimateDeflame = flameLogs
            .filter {
                it.reason == "DEFLAME" && !it.isRetroactiveEstimate &&
                    (baselineResetAt <= 0L || it.timestamp > baselineResetAt)
            }
            .sumOf { it.actionCount.coerceAtLeast(1) }
        val nonEstimateGirl = flameLogs
            .filter {
                it.reason == "GIRL" && !it.isRetroactiveEstimate &&
                    (baselineResetAt <= 0L || it.timestamp > baselineResetAt)
            }
            .sumOf { it.actionCount.coerceAtLeast(1) }
        RoadmapManager.syncEternalTasksFromRecords(
            context = context,
            totalPersons = computed.personCount,
            totalStrikes = computed.strikeCount,
            totalDeflame = nonEstimateDeflame,
            totalGirl = nonEstimateGirl
        )
        RoadmapManager.evaluateMilestoneFeats(context)

        val result = computed.copy(deltaCreditedXp = delta)
        _lastBreakdown.value = result
        result
    }

    /**
     * Computes exact XP earned from Flame logs (DEFLAME, GIRL), Strike events, and added Individuals
     * starting strictly at 00:00:00 local time on each element's start date up to 23:59:59.999 on
     * its end date (unbounded at end when end date is null).
     */
    fun calculateTelemetryFromLogs(
        trackingStartDate: String?,
        flameLogs: List<FlameLogEntry>,
        strikeEvents: List<StrikeEvent>,
        individuals: List<Individual>,
        trackingEndDate: String? = null,
        strikesStartDate: String? = trackingStartDate,
        strikesEndDate: String? = trackingEndDate,
        girlStartDate: String? = trackingStartDate,
        girlEndDate: String? = trackingEndDate,
        deflameStartDate: String? = trackingStartDate,
        deflameEndDate: String? = trackingEndDate,
        includeAllHistoricalStrikes: Boolean = false,
        includeAllIndividuals: Boolean = false
    ): RetroactiveXpBreakdown {
        if (trackingStartDate.isNullOrBlank()) {
            return RetroactiveXpBreakdown(trackingStartDate = null)
        }
        val startMillis = parseStartOfDayMillis(trackingStartDate)
            ?: return RetroactiveXpBreakdown(trackingStartDate = trackingStartDate)
        val endMillis = trackingEndDate?.takeIf { it.isNotBlank() }?.let { parseEndOfDayMillis(it) }

        val effDeflameStart = deflameStartDate?.takeIf { it.isNotBlank() }?.let { parseStartOfDayMillis(it) } ?: startMillis
        val effDeflameEnd = deflameEndDate?.takeIf { it.isNotBlank() }?.let { parseEndOfDayMillis(it) } ?: endMillis

        val effGirlStart = girlStartDate?.takeIf { it.isNotBlank() }?.let { parseStartOfDayMillis(it) } ?: startMillis
        val effGirlEnd = girlEndDate?.takeIf { it.isNotBlank() }?.let { parseEndOfDayMillis(it) } ?: endMillis

        val effStrikesStartStr = strikesStartDate?.takeIf { it.isNotBlank() } ?: trackingStartDate
        val effStrikesEndStr = strikesEndDate?.takeIf { it.isNotBlank() } ?: trackingEndDate

        val deflameCount = flameLogs
            .filter {
                it.reason == "DEFLAME" &&
                    it.timestamp >= effDeflameStart &&
                    (effDeflameEnd == null || it.timestamp <= effDeflameEnd)
            }
            .sumOf { it.actionCount.coerceAtLeast(1) }
        val girlCount = flameLogs
            .filter {
                it.reason == "GIRL" &&
                    it.timestamp >= effGirlStart &&
                    (effGirlEnd == null || it.timestamp <= effGirlEnd)
            }
            .sumOf { it.actionCount.coerceAtLeast(1) }

        val relevantStrikes = strikeEvents.filter { ev ->
            val inDateWindow = ev.date >= effStrikesStartStr && (effStrikesEndStr.isNullOrBlank() || ev.date <= effStrikesEndStr)
            val isHistoricalEntry = ev.strikeType.startsWith("Historical", ignoreCase = true)
            inDateWindow || (includeAllHistoricalStrikes && isHistoricalEntry)
        }
        val strikeCount = relevantStrikes.sumOf { it.count.coerceAtLeast(1) }

        val relevantPersons = if (includeAllIndividuals) {
            individuals
        } else {
            individuals.filter {
                it.updatedAt >= startMillis && (endMillis == null || it.updatedAt <= endMillis)
            }
        }
        val personCount = relevantPersons.size
        val largePersonBonusCount = relevantPersons.count { it.size > PERSON_SIZE_BONUS_THRESHOLD }

        val deflameXp = deflameCount * XP_PER_DEFLAME
        val girlXp = girlCount * XP_PER_GIRL
        val strikeXp = strikeCount * XP_PER_STRIKE
        val personBaseXp = personCount * XP_PER_PERSON_BASE
        val personSizeBonusXp = largePersonBonusCount * XP_PER_PERSON_SIZE_BONUS
        val total = deflameXp + girlXp + strikeXp + personBaseXp + personSizeBonusXp

        return RetroactiveXpBreakdown(
            trackingStartDate = trackingStartDate,
            deflameCount = deflameCount,
            girlCount = girlCount,
            strikeCount = strikeCount,
            personCount = personCount,
            largePersonBonusCount = largePersonBonusCount,
            deflameXp = deflameXp,
            girlXp = girlXp,
            strikeXp = strikeXp,
            personBaseXp = personBaseXp,
            personSizeBonusXp = personSizeBonusXp,
            totalTelemetryXp = total,
            deltaCreditedXp = 0L
        )
    }

    /**
     * Scans all historical user logs/records within the configured start/end bounds
     * and credits any missing retroactive XP without double-counting previously credited actions.
     *
     * When [recalculateExact] is true (e.g., user explicitly updates date ranges),
     * reconciles exact telemetry delta (positive or negative) relative to previous credited telemetry XP.
     */
    fun syncRetroactiveTelemetry(
        context: Context,
        trackingStartDate: String?,
        flameLogs: List<FlameLogEntry>,
        strikeEvents: List<StrikeEvent>,
        individuals: List<Individual>,
        recalculateExact: Boolean = false,
        trackingEndDate: String? = null,
        strikesStartDate: String? = trackingStartDate,
        strikesEndDate: String? = trackingEndDate,
        girlStartDate: String? = trackingStartDate,
        girlEndDate: String? = trackingEndDate,
        deflameStartDate: String? = trackingStartDate,
        deflameEndDate: String? = trackingEndDate,
        includeAllHistoricalStrikes: Boolean = false,
        includeAllIndividuals: Boolean = false,
        triggerPersonName: String? = null,
        triggerReasonAr: String = "",
        triggerReasonEn: String = ""
    ): RetroactiveXpBreakdown = withStateLock {
        init(context)
        RoadmapManager.init(context)

        if (trackingStartDate.isNullOrBlank()) {
            return@withStateLock RetroactiveXpBreakdown(trackingStartDate = null)
        }

        val computed = calculateTelemetryFromLogs(
            trackingStartDate = trackingStartDate,
            flameLogs = flameLogs,
            strikeEvents = strikeEvents,
            individuals = individuals,
            trackingEndDate = trackingEndDate,
            strikesStartDate = strikesStartDate,
            strikesEndDate = strikesEndDate,
            girlStartDate = girlStartDate,
            girlEndDate = girlEndDate,
            deflameStartDate = deflameStartDate,
            deflameEndDate = deflameEndDate,
            includeAllHistoricalStrikes = includeAllHistoricalStrikes,
            includeAllIndividuals = includeAllIndividuals
        )

        val prevCredited = _creditedTelemetryXp.value
        val targetCredited = if (recalculateExact) {
            computed.totalTelemetryXp
        } else {
            maxOf(prevCredited, computed.totalTelemetryXp)
        }
        val delta = targetCredited - prevCredited

        if (delta != 0L) {
            val statsAr = buildList {
                if (computed.strikeCount > 0) add("${computed.strikeCount} سترايك")
                if (computed.deflameCount > 0) add("${computed.deflameCount} Deflame")
                if (computed.girlCount > 0) add("${computed.girlCount} Girl")
                if (computed.personCount > 0) add("${computed.personCount} أفراد")
            }.joinToString(" • ").ifBlank { "فحص السجلات التاريخية" }
            val statsEn = buildList {
                if (computed.strikeCount > 0) add("${computed.strikeCount} strikes")
                if (computed.deflameCount > 0) add("${computed.deflameCount} Deflame")
                if (computed.girlCount > 0) add("${computed.girlCount} Girl")
                if (computed.personCount > 0) add("${computed.personCount} persons")
            }.joinToString(" • ").ifBlank { "Historical log scan" }
            val rangeLabel = if (!trackingEndDate.isNullOrBlank()) "$trackingStartDate → $trackingEndDate" else trackingStartDate
            val cleanPerson = triggerPersonName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanReasonAr = triggerReasonAr.trim()
            val cleanReasonEn = triggerReasonEn.trim()
            val partyAr = if (cleanPerson != null) {
                "مزامنة السجل: $cleanPerson ($rangeLabel)"
            } else {
                "مزامنة السجل التاريخي ($rangeLabel)"
            }
            val partyEn = if (cleanPerson != null) {
                "Retroactive Sync: $cleanPerson ($rangeLabel)"
            } else {
                "Retroactive Sync ($rangeLabel)"
            }
            val detailAr = when {
                cleanPerson != null && cleanReasonAr.isNotEmpty() ->
                    "الشخص: $cleanPerson • $cleanReasonAr ($statsAr)"
                cleanReasonAr.isNotEmpty() ->
                    "$cleanReasonAr • $statsAr"
                cleanPerson != null ->
                    "الشخص: $cleanPerson • $statsAr"
                else -> statsAr
            }
            val detailEn = when {
                cleanPerson != null && cleanReasonEn.isNotEmpty() ->
                    "Person: $cleanPerson • $cleanReasonEn ($statsEn)"
                cleanReasonEn.isNotEmpty() ->
                    "$cleanReasonEn • $statsEn"
                cleanPerson != null ->
                    "Person: $cleanPerson • $statsEn"
                else -> statsEn
            }
            RoadmapManager.addXp(
                context = context,
                amount = delta,
                category = XpSourceCategory.RETROACTIVE,
                concernedParty = partyAr,
                concernedPartyEn = partyEn,
                detail = detailAr,
                detailEn = detailEn
            )
        }

        _creditedTelemetryXp.value = targetCredited
        getPrefs(context).edit()
            .putLong(KEY_CREDITED_TELEMETRY_XP, targetCredited)
            .putString(KEY_LAST_SYNCED_START_DATE, trackingStartDate)
            .remove(KEY_BASELINE_RESET_AT_MILLIS)
            .remove(KEY_BASELINE_EXCLUDED_PERSON_IDS)
            .apply()

        val effDeflameStart = deflameStartDate?.takeIf { it.isNotBlank() }?.let { parseStartOfDayMillis(it) }
            ?: parseStartOfDayMillis(trackingStartDate)
        val effDeflameEnd = (deflameEndDate ?: trackingEndDate)?.takeIf { it.isNotBlank() }?.let { parseEndOfDayMillis(it) }
        val effGirlStart = girlStartDate?.takeIf { it.isNotBlank() }?.let { parseStartOfDayMillis(it) }
            ?: parseStartOfDayMillis(trackingStartDate)
        val effGirlEnd = (girlEndDate ?: trackingEndDate)?.takeIf { it.isNotBlank() }?.let { parseEndOfDayMillis(it) }
        val nonEstimateDeflame = if (effDeflameStart != null) {
            flameLogs.filter {
                it.reason == "DEFLAME" && !it.isRetroactiveEstimate &&
                    it.timestamp >= effDeflameStart && (effDeflameEnd == null || it.timestamp <= effDeflameEnd)
            }.sumOf { it.actionCount.coerceAtLeast(1) }
        } else 0
        val nonEstimateGirl = if (effGirlStart != null) {
            flameLogs.filter {
                it.reason == "GIRL" && !it.isRetroactiveEstimate &&
                    it.timestamp >= effGirlStart && (effGirlEnd == null || it.timestamp <= effGirlEnd)
            }.sumOf { it.actionCount.coerceAtLeast(1) }
        } else 0
        RoadmapManager.syncEternalTasksFromRecords(
            context = context,
            totalPersons = computed.personCount,
            totalStrikes = computed.strikeCount,
            totalDeflame = nonEstimateDeflame,
            totalGirl = nonEstimateGirl
        )
        RoadmapManager.evaluateMilestoneFeats(context)

        val result = computed.copy(deltaCreditedXp = delta)
        _lastBreakdown.value = result
        result
    }

    private fun parseStartOfDayMillis(dateStr: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateStr.trim()) ?: return null
            val cal = Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (e: Exception) {
            Log.w("XpCalculationEngine", "Invalid start-of-day date format (${e.javaClass.simpleName})")
            null
        }
    }

    private fun parseEndOfDayMillis(dateStr: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateStr.trim()) ?: return null
            val cal = Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            cal.timeInMillis
        } catch (e: Exception) {
            Log.w("XpCalculationEngine", "Invalid end-of-day date format (${e.javaClass.simpleName})")
            null
        }
    }

    fun exportSnapshot(context: Context): JSONObject = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        val excludedSet = prefs.getStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, emptySet()).orEmpty()
        JSONObject().apply {
            put("creditedTelemetryXp", _creditedTelemetryXp.value)
            put("lastSyncedStartDate", prefs.safeGetString(KEY_LAST_SYNCED_START_DATE, "") ?: "")
            put("baselineResetAtMillis", prefs.safeGetLong(KEY_BASELINE_RESET_AT_MILLIS, 0L))
            put("baselineExcludedPersonIds", JSONArray(excludedSet.sorted()))
        }
    }

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean) = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        val importedCredited = json.optLong("creditedTelemetryXp", 0L).coerceAtLeast(0L)
        val finalCredited = if (replaceExisting) {
            importedCredited
        } else {
            maxOf(_creditedTelemetryXp.value, importedCredited).coerceAtLeast(0L)
        }
        val importedDate = json.optString("lastSyncedStartDate", "").trim()

        val hasBaselineResetField = json.has("baselineResetAtMillis")
        val importedResetAt = json.optLong("baselineResetAtMillis", 0L).coerceAtLeast(0L)
        val localResetAt = prefs.safeGetLong(KEY_BASELINE_RESET_AT_MILLIS, 0L).coerceAtLeast(0L)

        val importedExcluded = mutableSetOf<String>()
        json.optJSONArray("baselineExcludedPersonIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { importedExcluded.add(it) }
            }
        }
        val localExcluded = prefs.getStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, emptySet()).orEmpty().toSet()

        val finalResetAt: Long
        val finalExcluded: Set<String>
        when {
            replaceExisting && hasBaselineResetField -> {
                finalResetAt = importedResetAt
                finalExcluded = importedExcluded
            }
            !replaceExisting && hasBaselineResetField -> {
                when {
                    importedResetAt > localResetAt -> {
                        finalResetAt = importedResetAt
                        finalExcluded = importedExcluded
                    }
                    importedResetAt == localResetAt -> {
                        finalResetAt = localResetAt
                        finalExcluded = localExcluded + importedExcluded
                    }
                    else -> {
                        finalResetAt = localResetAt
                        finalExcluded = localExcluded
                    }
                }
            }
            else -> {
                finalResetAt = localResetAt
                finalExcluded = localExcluded
            }
        }

        _creditedTelemetryXp.value = finalCredited
        prefs.edit().apply {
            putLong(KEY_CREDITED_TELEMETRY_XP, finalCredited)
            if (importedDate.isNotEmpty()) {
                putString(KEY_LAST_SYNCED_START_DATE, importedDate)
            } else if (replaceExisting) {
                remove(KEY_LAST_SYNCED_START_DATE)
            }
            if (finalResetAt > 0L) {
                putLong(KEY_BASELINE_RESET_AT_MILLIS, finalResetAt)
                if (finalExcluded.isNotEmpty()) {
                    putStringSet(KEY_BASELINE_EXCLUDED_PERSON_IDS, finalExcluded)
                } else {
                    remove(KEY_BASELINE_EXCLUDED_PERSON_IDS)
                }
            } else if (replaceExisting && hasBaselineResetField) {
                remove(KEY_BASELINE_RESET_AT_MILLIS)
                remove(KEY_BASELINE_EXCLUDED_PERSON_IDS)
            }
            apply()
        }
        if (importedDate.isNotEmpty()) {
            _lastBreakdown.value = _lastBreakdown.value.copy(trackingStartDate = importedDate)
        }
        isInitialized = true
    }
}
