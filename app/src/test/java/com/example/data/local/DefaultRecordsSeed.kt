package com.example.data.local

import android.content.Context
import com.example.data.model.Individual
import com.example.data.repository.IndividualRepository
import com.example.ui.map.isRobolectricRuntime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DefaultRecordSeedEntry(
    val fullName: String,
    val length: Double = 0.0,
    val width: Double = 0.0,
    val dType: String = "",
    val count: Int = 0,
    val recordsByYear: Map<Int, Int> = emptyMap()
)

class DefaultRecordsSeedPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE)

    var hasSeededDefaultRecords: Boolean
        get() = prefs.getBoolean("default_records_seeded", false)
        set(value) = prefs.edit().putBoolean("default_records_seeded", value).apply()

    var hasAppliedDefaultSpecsV2: Boolean
        get() = prefs.getBoolean("default_specs_v2_applied", false)
        set(value) = prefs.edit().putBoolean("default_specs_v2_applied", value).apply()

    var hasAppliedDefaultRecordsV3: Boolean
        get() = prefs.getBoolean("default_records_v3_applied", false)
        set(value) = prefs.edit().putBoolean("default_records_v3_applied", value).apply()

    var hasAppliedDefaultRecordsV4: Boolean
        get() = prefs.getBoolean("default_records_v4_applied", false)
        set(value) = prefs.edit().putBoolean("default_records_v4_applied", value).apply()
}

/**
 * Test fixture containing the 48-individual legacy default Records & yearly historical strike
 * breakdowns (moved out of src/main so production APK carries zero bundled seed data).
 */
object DefaultRecordsSeed {

    private val seedMutex = Mutex()

    private fun normalizeNameKey(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").uppercase()

    val entries: List<DefaultRecordSeedEntry> = listOf(
        DefaultRecordSeedEntry(
            fullName = "ZOHIR CHOUFI",
            length = 14.0,
            width = 10.0,
            dType = "Straight",
            count = 61,
            recordsByYear = mapOf(
                2011 to 4, 2012 to 4, 2013 to 4, 2014 to 4, 2015 to 4, 2016 to 4, 2017 to 4,
                2018 to 3, 2019 to 3, 2020 to 3, 2021 to 3, 2023 to 3, 2024 to 8, 2025 to 10
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "BILLAL BEN DJEDOU",
            length = 15.0,
            width = 11.0,
            dType = "Reverse Curve",
            count = 32,
            recordsByYear = mapOf(
                2006 to 3, 2007 to 3, 2008 to 3, 2009 to 3, 2010 to 2, 2011 to 2, 2012 to 2,
                2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2, 2017 to 2, 2022 to 2, 2023 to 1, 2024 to 1
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUSSAB KAHLESSENANE",
            length = 12.0,
            width = 10.0,
            dType = "Curved Up",
            count = 15,
            recordsByYear = mapOf(2022 to 2, 2023 to 10, 2024 to 2, 2026 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUHAMED CHOUFI",
            length = 14.0,
            width = 12.0,
            dType = "Mechrhoom",
            count = 17,
            recordsByYear = mapOf(2020 to 1, 2021 to 1, 2022 to 1, 2023 to 2, 2024 to 10, 2025 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "MEHDI BOURBIH",
            length = 17.0,
            width = 14.0,
            dType = "High Straight",
            count = 11,
            recordsByYear = mapOf(2020 to 4, 2021 to 3, 2022 to 3, 2024 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "SAMI MEAOUI",
            length = 18.0,
            width = 15.0,
            dType = "Reverse Curve Mechrhoom",
            count = 13,
            recordsByYear = mapOf(2024 to 5, 2025 to 7, 2026 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "IDRIS CHTIOUI",
            length = 18.0,
            width = 10.0,
            dType = "Curved Up Mechrhoom",
            count = 9,
            recordsByYear = mapOf(2024 to 3, 2025 to 6)
        ),
        DefaultRecordSeedEntry(
            fullName = "AYMEN ABEREZZAK",
            length = 18.0,
            width = 15.0,
            dType = "High Straight",
            count = 10,
            recordsByYear = mapOf(2021 to 2, 2022 to 1, 2023 to 5, 2024 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "FATEH BAOUTA",
            length = 14.0,
            width = 12.0,
            dType = "C-Shaped",
            count = 70,
            recordsByYear = mapOf(
                1999 to 6, 2000 to 6, 2001 to 6, 2002 to 6, 2003 to 6, 2004 to 6,
                2005 to 6, 2006 to 6, 2007 to 6, 2008 to 6, 2009 to 5, 2010 to 5
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUKHTAR KAHLESSENANE",
            length = 11.0,
            width = 10.0,
            dType = "Straight",
            count = 5,
            recordsByYear = mapOf(2023 to 2, 2024 to 2, 2025 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "AYACH MEZMAZ",
            length = 15.0,
            width = 13.0,
            dType = "Curved Up Mechrhoom",
            count = 10,
            recordsByYear = mapOf(2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "FETHI BECHNOUNE",
            length = 14.0,
            width = 12.0,
            dType = "Digger",
            count = 45,
            recordsByYear = mapOf(
                2011 to 2, 2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2, 2017 to 2,
                2018 to 2, 2019 to 2, 2020 to 2, 2021 to 1, 2022 to 1, 2023 to 1, 2024 to 13, 2025 to 9
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "CHARFEDDINE BOUTFIS",
            length = 11.0,
            width = 10.0,
            dType = "Mechrhoom",
            count = 10,
            recordsByYear = mapOf(
                2008 to 2, 2009 to 2, 2010 to 2, 2011 to 1, 2012 to 1, 2013 to 1, 2014 to 1
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "FOUAD BOUCHAMA",
            length = 19.0,
            width = 15.0,
            dType = "High Straight",
            count = 18,
            recordsByYear = mapOf(2005 to 1, 2023 to 6, 2024 to 6, 2025 to 4, 2026 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "AYOUB KAHLESSENANE",
            length = 12.0,
            width = 11.0,
            dType = "Curved Up",
            count = 80,
            recordsByYear = mapOf(
                2005 to 5, 2006 to 5, 2007 to 5, 2008 to 5, 2009 to 5, 2010 to 5, 2011 to 5, 2012 to 5,
                2013 to 5, 2014 to 5, 2015 to 5, 2016 to 5, 2017 to 5, 2018 to 5, 2019 to 5, 2020 to 5
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "AISSAM BRICHEN",
            length = 12.0,
            width = 10.0,
            dType = "Straight",
            count = 50,
            recordsByYear = mapOf(
                1999 to 4, 2000 to 4, 2001 to 4, 2002 to 4, 2003 to 4,
                2004 to 3, 2005 to 3, 2006 to 3, 2007 to 3, 2008 to 3,
                2009 to 3, 2010 to 3, 2011 to 3, 2012 to 3, 2013 to 3
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "OUSSAMA BOUCENNA",
            length = 16.0,
            width = 11.0,
            dType = "Reverse Curve",
            count = 26,
            recordsByYear = mapOf(
                2016 to 4, 2017 to 3, 2018 to 3, 2019 to 3, 2020 to 3,
                2021 to 3, 2022 to 3, 2023 to 3, 2024 to 1
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "BILAL LADRAA",
            length = 14.0,
            width = 11.0,
            dType = "Straight",
            count = 60,
            recordsByYear = mapOf(
                2005 to 10, 2006 to 10, 2007 to 10, 2008 to 10, 2009 to 10, 2010 to 10
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "AMINE BAOUTA",
            length = 12.0,
            width = 12.0,
            dType = "Straight",
            count = 8,
            recordsByYear = mapOf(2005 to 8)
        ),
        DefaultRecordSeedEntry(
            fullName = "AHMED BOUDJOUADA",
            length = 10.0,
            width = 9.0,
            dType = "Straight",
            count = 6,
            recordsByYear = mapOf(2004 to 6)
        ),
        DefaultRecordSeedEntry(
            fullName = "ALI BOUCKEK",
            length = 15.0,
            width = 17.0,
            dType = "Crazy Wide",
            count = 3,
            recordsByYear = mapOf(2023 to 1, 2024 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "HSIN BOUZENACHA",
            length = 12.0,
            width = 10.0,
            dType = "Straight",
            count = 3,
            recordsByYear = mapOf(2024 to 3)
        ),
        DefaultRecordSeedEntry(
            fullName = "AHMED KAHLESSENANE",
            length = 10.0,
            width = 9.0,
            dType = "Straight",
            count = 50,
            recordsByYear = mapOf(
                1998 to 4, 1999 to 4, 2000 to 3, 2001 to 3, 2002 to 3, 2003 to 3,
                2004 to 3, 2005 to 3, 2006 to 3, 2007 to 3, 2008 to 3, 2009 to 3,
                2010 to 3, 2011 to 3, 2012 to 3, 2013 to 3
            )
        ),
        DefaultRecordSeedEntry(
            fullName = "CHEMSEDDINE BOUCHAMA",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 15,
            recordsByYear = mapOf(2000 to 3, 2001 to 3, 2002 to 3, 2003 to 3, 2004 to 3)
        ),
        DefaultRecordSeedEntry(
            fullName = "YASSIN SAIOUD",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 20,
            recordsByYear = mapOf(2004 to 5, 2005 to 5, 2006 to 5, 2007 to 5)
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUHAMED CHATTER",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 20,
            recordsByYear = mapOf(2004 to 5, 2005 to 5, 2006 to 5, 2007 to 5)
        ),
        DefaultRecordSeedEntry(
            fullName = "ISLAM CHETIOUI",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 15,
            recordsByYear = mapOf(2001 to 3, 2002 to 3, 2003 to 3, 2004 to 2, 2005 to 2, 2006 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "AZZEDINE BOUCHAMA",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 10,
            recordsByYear = mapOf(2004 to 2, 2005 to 2, 2006 to 2, 2007 to 2, 2008 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "HICHAM MEAOUI",
            length = 12.0,
            width = 10.0,
            dType = "Straight",
            count = 2,
            recordsByYear = mapOf(2012 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "ABDELHAK BOUCHAIRE",
            length = 15.0,
            width = 11.0,
            dType = "Mechrhoom",
            count = 2,
            recordsByYear = mapOf(2025 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "WALID MOUSSAOUI",
            length = 8.0,
            width = 8.0,
            dType = "Micro",
            count = 6,
            recordsByYear = mapOf(2000 to 2, 2001 to 2, 2023 to 1, 2024 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "SABER SOUAHLA",
            length = 14.0,
            width = 11.0,
            dType = "Straight",
            count = 1,
            recordsByYear = mapOf(2024 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "HAMZA KAHLESSENANE",
            length = 11.0,
            width = 10.0,
            dType = "Straight",
            count = 2,
            recordsByYear = mapOf(2012 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "ALAEDDINE HAREK",
            length = 12.0,
            width = 10.0,
            dType = "Straight",
            count = 2,
            recordsByYear = mapOf(2021 to 2)
        ),
        DefaultRecordSeedEntry(
            fullName = "SOUFIAN BECHNOUN",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 1,
            recordsByYear = mapOf(2004 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "ABDELLALI BEN BEKHMA",
            length = 6.0,
            width = 8.0,
            dType = "Micro",
            count = 3,
            recordsByYear = mapOf(2021 to 1, 2022 to 1, 2026 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "KAMEL BOUCENNA",
            length = 10.0,
            width = 9.0,
            dType = "Straight",
            count = 3,
            recordsByYear = mapOf(2017 to 3)
        ),
        DefaultRecordSeedEntry(
            fullName = "HEMARA SALAFI",
            length = 10.0,
            width = 11.0,
            dType = "Straight",
            count = 1,
            recordsByYear = mapOf(2007 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "HEMARA HAMZA",
            length = 10.0,
            width = 10.0,
            dType = "Straight",
            count = 1,
            recordsByYear = mapOf(2005 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "KAMEL BOUZENACHA",
            length = 13.0,
            width = 10.0,
            dType = "Straight",
            count = 1,
            recordsByYear = mapOf(2024 to 1)
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUHAMED MEKHLOUFI",
            length = 15.0,
            width = 13.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "CHARFEDDINE KAHLESSENANE",
            length = 13.0,
            width = 13.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "SIYAF BELFATEMI",
            length = 12.0,
            width = 10.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "MOUHAMED BOUROUISA",
            length = 11.0,
            width = 10.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "ABDELMALEK LOUADIA",
            length = 13.0,
            width = 11.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "ABDELOUAKIL",
            length = 14.0,
            width = 12.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "HAROUN BOUSSAID",
            length = 12.0,
            width = 10.0,
            dType = "Straight"
        ),
        DefaultRecordSeedEntry(
            fullName = "ANWER SERAOUI",
            length = 12.0,
            width = 10.0,
            dType = "Straight",
            count = 2,
            recordsByYear = mapOf(2026 to 2)
        )
    )

    suspend fun seedIfEmpty(
        context: Context,
        repository: IndividualRepository,
        lang: String = "ar",
        allowInRobolectric: Boolean = false
    ): Boolean {
        if (!allowInRobolectric && isRobolectricRuntime()) return false
        return seedMutex.withLock {
            val prefs = DefaultRecordsSeedPrefs(context)
            val existing = repository.getAllIndividualsList()

            if (existing.isEmpty() && !prefs.hasSeededDefaultRecords) {
                for (entry in entries) {
                    insertEntry(entry, repository, lang)
                }
                prefs.hasSeededDefaultRecords = true
                prefs.hasAppliedDefaultSpecsV2 = true
                prefs.hasAppliedDefaultRecordsV3 = true
                prefs.hasAppliedDefaultRecordsV4 = true
                return@withLock true
            }

            prefs.hasSeededDefaultRecords = true
            if (prefs.hasAppliedDefaultRecordsV3 && prefs.hasAppliedDefaultRecordsV4) return@withLock false

            val existingByKey = existing.associateBy { normalizeNameKey(it.fullName) }
            val matchedSeedKeys = entries.count { normalizeNameKey(it.fullName) in existingByKey }
            var changed = false

            for (entry in entries) {
                val key = normalizeNameKey(entry.fullName)
                val match = existingByKey[key]
                if (match != null) {
                    val needsDimensions = match.length <= 0.0 && match.width <= 0.0 &&
                        entry.length > 0.0 && entry.width > 0.0
                    val needsDType = match.dType.isBlank() && entry.dType.isNotBlank()
                    val existingHistory = if (matchedSeedKeys >= 5 && entry.recordsByYear.isNotEmpty()) {
                        repository.getHistoricalStrikesByYear(match.id)
                    } else {
                        emptyList()
                    }
                    val expectedRecordsMap = entry.recordsByYear.filterValues { it > 0 }
                    val expectedYearlyPairs = expectedRecordsMap.entries
                        .sortedByDescending { it.key }
                        .map { it.key to it.value }
                    val needsAnwerV4Bump = matchedSeedKeys >= 5 &&
                        !prefs.hasAppliedDefaultRecordsV4 &&
                        key == "ANWER SERAOUI" &&
                        match.strikeCount == 1 &&
                        existingHistory.isEmpty()
                    val needsAyachV4Fix = matchedSeedKeys >= 5 &&
                        !prefs.hasAppliedDefaultRecordsV4 &&
                        key == "AYACH MEZMAZ" &&
                        (match.strikeCount != entry.count || existingHistory.toMap() != expectedRecordsMap)
                    val needsCountRestore = (matchedSeedKeys >= 5 && match.strikeCount == 0 && entry.count > 0) ||
                        needsAnwerV4Bump ||
                        (needsAyachV4Fix && existingHistory.isEmpty())

                    val effectiveCount = if (needsCountRestore) entry.count else match.strikeCount
                    if (needsDimensions || needsDType || needsCountRestore) {
                        val nextLength = if (needsDimensions) entry.length else match.length
                        val nextWidth = if (needsDimensions) entry.width else match.width
                        val nextDType = if (needsDType) entry.dType else match.dType
                        repository.save(
                            match.copy(
                                length = nextLength,
                                width = nextWidth,
                                dType = nextDType,
                                strikeCount = effectiveCount
                            )
                        )
                        changed = true
                    }

                    if (matchedSeedKeys >= 5 && expectedYearlyPairs.isNotEmpty()) {
                        if (needsAyachV4Fix && existingHistory.isNotEmpty()) {
                            val liveEventsSum = repository.getEventsForIndividualList(match.id)
                                .filterNot { IndividualRepository.isHistoricalStrikeType(it.strikeType) }
                                .sumOf { it.count.coerceAtLeast(1) }
                            val newTotal = repository.replaceHistoricalStrikesForIndividual(
                                individualId = match.id,
                                historicalEntries = expectedYearlyPairs,
                                lang = lang
                            )
                            val desiredTotal = entry.count + liveEventsSum
                            if (newTotal != desiredTotal) {
                                repository.getIndividualById(match.id)?.let { latest ->
                                    repository.save(latest.copy(strikeCount = desiredTotal))
                                }
                            }
                            changed = true
                        } else if (existingHistory.isEmpty() && (effectiveCount == entry.count)) {
                            repository.recordHistoricalStrikes(
                                individualId = match.id,
                                historicalEntries = expectedYearlyPairs,
                                lang = lang
                            )
                            changed = true
                        }
                    }
                } else if (matchedSeedKeys >= 5) {
                    insertEntry(entry, repository, lang)
                    changed = true
                }
            }

            prefs.hasAppliedDefaultSpecsV2 = true
            prefs.hasAppliedDefaultRecordsV3 = true
            prefs.hasAppliedDefaultRecordsV4 = true
            changed
        }
    }

    private suspend fun insertEntry(
        entry: DefaultRecordSeedEntry,
        repository: IndividualRepository,
        lang: String
    ) {
        val individualId = repository.save(
            Individual(
                fullName = entry.fullName,
                type = "M",
                length = entry.length,
                width = entry.width,
                size = Individual.calculateSize(entry.length, entry.width),
                sScore = 0.0,
                fScore = 0.0,
                cScore = 0.0,
                boost = 0.0,
                strikeCount = entry.count,
                dType = entry.dType
            )
        )
        val yearlyPairs = entry.recordsByYear.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
            .map { it.key to it.value }
        if (individualId > 0L && yearlyPairs.isNotEmpty()) {
            repository.recordHistoricalStrikes(
                individualId = individualId,
                historicalEntries = yearlyPairs,
                lang = lang
            )
        }
    }
}
