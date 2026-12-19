package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DefaultRecordsSeed
import com.example.data.local.DefaultRecordsSeedPrefs
import com.example.data.model.Individual
import com.example.data.repository.IndividualRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DefaultRecordsSeedTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: IndividualRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = IndividualRepository(database.individualDao(), database.strikeEventDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedEntriesMatchAll48ProvidedDimensionsDTypeCountsAndYears() {
        assertEquals(48, DefaultRecordsSeed.entries.size)
        assertEquals(719, DefaultRecordsSeed.entries.sumOf { it.count })
        assertEquals(719, DefaultRecordsSeed.entries.sumOf { it.recordsByYear.values.sum() })
        assertTrue(DefaultRecordsSeed.entries.all { it.length > 0.0 && it.width > 0.0 && it.dType.isNotBlank() })

        val zohir = DefaultRecordsSeed.entries.first { it.fullName == "ZOHIR CHOUFI" }
        assertEquals(14.0, zohir.length, 0.001)
        assertEquals(10.0, zohir.width, 0.001)
        assertEquals("Straight", zohir.dType)
        assertEquals(61, zohir.count)
        assertEquals(61, zohir.recordsByYear.values.sum())

        val azzedine = DefaultRecordsSeed.entries.first { it.fullName == "AZZEDINE BOUCHAMA" }
        assertEquals(10, azzedine.count)
        assertEquals(10, azzedine.recordsByYear.values.sum())

        val walid = DefaultRecordsSeed.entries.first { it.fullName == "WALID MOUSSAOUI" }
        assertEquals(8.0, walid.length, 0.001)
        assertEquals(8.0, walid.width, 0.001)
        assertEquals("Micro", walid.dType)
        assertEquals(6, walid.count)
        assertEquals(6, walid.recordsByYear.values.sum())

        val abdelouakil = DefaultRecordsSeed.entries.first { it.fullName == "ABDELOUAKIL" }
        assertEquals(14.0, abdelouakil.length, 0.001)
        assertEquals(12.0, abdelouakil.width, 0.001)
        assertEquals(0, abdelouakil.count)

        val ayach = DefaultRecordsSeed.entries.first { it.fullName == "AYACH MEZMAZ" }
        assertEquals(10, ayach.count)
        assertEquals(mapOf(2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2), ayach.recordsByYear)

        val anwer = DefaultRecordsSeed.entries.first { it.fullName == "ANWER SERAOUI" }
        assertEquals(12.0, anwer.length, 0.001)
        assertEquals(10.0, anwer.width, 0.001)
        assertEquals("Straight", anwer.dType)
        assertEquals(2, anwer.count)
        assertEquals(mapOf(2026 to 2), anwer.recordsByYear)
    }

    @Test
    fun seedIfEmptyPopulatesAll48WithDimensionsDTypeAndHistoricalEvents() = runBlocking {
        // Default Robolectric guard keeps existing tests clean
        assertFalse(DefaultRecordsSeed.seedIfEmpty(context, repository))
        assertEquals(0, repository.getAllIndividualsList().size)

        // Fresh device DB: seeds all 48 records + 707 yearly historical events
        assertTrue(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        val prefs = DefaultRecordsSeedPrefs(context)
        assertTrue(prefs.hasSeededDefaultRecords)
        assertTrue(prefs.hasAppliedDefaultSpecsV2)
        assertTrue(prefs.hasAppliedDefaultRecordsV3)
        assertTrue(prefs.hasAppliedDefaultRecordsV4)

        val individuals = repository.getAllIndividualsList()
        assertEquals(48, individuals.size)
        assertEquals(719, individuals.sumOf { it.strikeCount })

        val events = repository.getAllStrikeEventsList()
        assertEquals(719, events.size)

        val fethi = individuals.first { it.fullName == "FETHI BECHNOUNE" }
        assertEquals(14.0, fethi.length, 0.001)
        assertEquals(12.0, fethi.width, 0.001)
        assertEquals(168.0, fethi.size, 0.001)
        assertEquals("Digger", fethi.dType)
        assertEquals(45, fethi.strikeCount)
        val fethiYears = repository.getHistoricalStrikesByYear(fethi.id).toMap()
        assertEquals(13, fethiYears[2024])
        assertEquals(9, fethiYears[2025])

        val walid = individuals.first { it.fullName == "WALID MOUSSAOUI" }
        assertEquals(6, walid.strikeCount)
        val walidYears = repository.getHistoricalStrikesByYear(walid.id).toMap()
        assertEquals(2, walidYears[2000])
        assertEquals(2, walidYears[2001])
        assertEquals(1, walidYears[2023])
        assertEquals(1, walidYears[2024])

        // Second call is a no-op (never duplicates)
        assertFalse(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        assertEquals(48, repository.getAllIndividualsList().size)
    }

    @Test
    fun seedIfEmptyUpgradesV2PartialRecordsToAll48AndBackfillsMissingCounts() = runBlocking {
        // Simulate a v2 device that had 38 entries where #29-#38 had count = 0 and #28 lacked years
        val first38 = DefaultRecordsSeed.entries.take(38)
        for ((index, entry) in first38.withIndex()) {
            val isLegacyZeroCount = index >= 28
            val id = repository.save(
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
                    strikeCount = if (isLegacyZeroCount) 0 else entry.count,
                    dType = entry.dType
                )
            )
            // Assume #1-#27 had historical rows, #28 (AZZEDINE) did not
            if (index < 27 && entry.recordsByYear.isNotEmpty()) {
                repository.recordHistoricalStrikes(
                    individualId = id,
                    historicalEntries = entry.recordsByYear.entries.filter { it.value > 0 }.map { it.key to it.value },
                    lang = "ar"
                )
            }
        }
        val prefs = DefaultRecordsSeedPrefs(context)
        prefs.hasSeededDefaultRecords = true
        prefs.hasAppliedDefaultSpecsV2 = true
        prefs.hasAppliedDefaultRecordsV3 = false

        assertTrue(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        assertTrue(prefs.hasAppliedDefaultRecordsV3)
        assertTrue(prefs.hasAppliedDefaultRecordsV4)

        val updatedList = repository.getAllIndividualsList()
        assertEquals(48, updatedList.size)
        assertEquals(719, updatedList.sumOf { it.strikeCount })
        assertEquals(719, repository.getAllStrikeEventsList().size)

        val azzedine = updatedList.first { it.fullName == "AZZEDINE BOUCHAMA" }
        assertEquals(mapOf(2004 to 2, 2005 to 2, 2006 to 2, 2007 to 2, 2008 to 2), repository.getHistoricalStrikesByYear(azzedine.id).toMap())

        val ayach = updatedList.first { it.fullName == "AYACH MEZMAZ" }
        assertEquals(10, ayach.strikeCount)
        assertEquals(mapOf(2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2), repository.getHistoricalStrikesByYear(ayach.id).toMap())

        val anwer = updatedList.first { it.fullName == "ANWER SERAOUI" }
        assertEquals(2, anwer.strikeCount)
        assertEquals(mapOf(2026 to 2), repository.getHistoricalStrikesByYear(anwer.id).toMap())
        assertEquals(12.0, anwer.length, 0.001)
        assertEquals(10.0, anwer.width, 0.001)
    }

    @Test
    fun seedIfEmptyUpgradesV3InstallAnwerSeraouiAndAyachMezmaz() = runBlocking {
        // Seed full 48 first, then simulate an existing v3 device with ANWER at count=1 (no history) and AYACH with no history
        assertTrue(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        val allSeeded = repository.getAllIndividualsList()
        val anwerBefore = allSeeded.first { it.fullName == "ANWER SERAOUI" }
        repository.replaceHistoricalStrikesForIndividual(anwerBefore.id, emptyList(), lang = "ar")
        repository.save(anwerBefore.copy(strikeCount = 1))

        val ayachBefore = allSeeded.first { it.fullName == "AYACH MEZMAZ" }
        repository.replaceHistoricalStrikesForIndividual(ayachBefore.id, emptyList(), lang = "ar")
        repository.save(ayachBefore.copy(strikeCount = 10))

        val prefs = DefaultRecordsSeedPrefs(context)
        prefs.hasAppliedDefaultRecordsV3 = true
        prefs.hasAppliedDefaultRecordsV4 = false

        assertTrue(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        assertTrue(prefs.hasAppliedDefaultRecordsV4)

        val updatedAll = repository.getAllIndividualsList()
        val anwerAfter = updatedAll.first { it.fullName == "ANWER SERAOUI" }
        assertEquals(2, anwerAfter.strikeCount)
        assertEquals(mapOf(2026 to 2), repository.getHistoricalStrikesByYear(anwerAfter.id).toMap())

        val ayachAfter = updatedAll.first { it.fullName == "AYACH MEZMAZ" }
        assertEquals(10, ayachAfter.strikeCount)
        assertEquals(mapOf(2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2), repository.getHistoricalStrikesByYear(ayachAfter.id).toMap())

        // Subsequent launch is a no-op
        assertFalse(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
    }

    @Test
    fun seedIfEmptySkipsWhenUserHasCustomRecordsOnly() = runBlocking {
        repository.save(
            Individual(
                fullName = "EXISTING USER",
                type = "M",
                length = 10.0,
                width = 5.0,
                size = 50.0,
                sScore = 1.0,
                fScore = 1.0,
                cScore = 1.0,
                boost = 3.5,
                strikeCount = 4
            )
        )

        assertFalse(DefaultRecordsSeed.seedIfEmpty(context, repository, allowInRobolectric = true))
        val prefs = DefaultRecordsSeedPrefs(context)
        assertTrue(prefs.hasSeededDefaultRecords)
        assertTrue(prefs.hasAppliedDefaultRecordsV3)
        val individuals = repository.getAllIndividualsList()
        assertEquals(1, individuals.size)
        assertEquals("EXISTING USER", individuals.first().fullName)
    }
}
