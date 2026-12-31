package com.example.data.roadmap

import android.util.Log
import com.example.data.flame.FlameLogEntry
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal data class SyncLogCopy(
    val partyAr: String,
    val partyEn: String,
    val detailAr: String,
    val detailEn: String
)

internal object XpCalculationTelemetry {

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
        val largePersonBonusCount = relevantPersons.count { it.size > XpCalculationEngine.PERSON_SIZE_BONUS_THRESHOLD }

        val deflameXp = deflameCount * XpCalculationEngine.XP_PER_DEFLAME
        val girlXp = girlCount * XpCalculationEngine.XP_PER_GIRL
        val strikeXp = strikeCount * XpCalculationEngine.XP_PER_STRIKE
        val personBaseXp = personCount * XpCalculationEngine.XP_PER_PERSON_BASE
        val personSizeBonusXp = largePersonBonusCount * XpCalculationEngine.XP_PER_PERSON_SIZE_BONUS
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
        val largePersonBonusCount = relevantPersons.count { it.size > XpCalculationEngine.PERSON_SIZE_BONUS_THRESHOLD }

        val deflameXp = deflameCount * XpCalculationEngine.XP_PER_DEFLAME
        val girlXp = girlCount * XpCalculationEngine.XP_PER_GIRL
        val strikeXp = strikeCount * XpCalculationEngine.XP_PER_STRIKE
        val personBaseXp = personCount * XpCalculationEngine.XP_PER_PERSON_BASE
        val personSizeBonusXp = largePersonBonusCount * XpCalculationEngine.XP_PER_PERSON_SIZE_BONUS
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

    fun buildAllTimeSyncCopy(
        computed: RetroactiveXpBreakdown,
        triggerPersonName: String?,
        triggerReasonAr: String,
        triggerReasonEn: String
    ): SyncLogCopy {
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
        return SyncLogCopy(partyAr, partyEn, detailAr, detailEn)
    }

    fun buildRetroactiveSyncCopy(
        computed: RetroactiveXpBreakdown,
        trackingStartDate: String,
        trackingEndDate: String?,
        triggerPersonName: String?,
        triggerReasonAr: String,
        triggerReasonEn: String
    ): SyncLogCopy {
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
        return SyncLogCopy(partyAr, partyEn, detailAr, detailEn)
    }

    fun parseStartOfDayMillis(dateStr: String): Long? {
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

    fun parseEndOfDayMillis(dateStr: String): Long? {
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
}
