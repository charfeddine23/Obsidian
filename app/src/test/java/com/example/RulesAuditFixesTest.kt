package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.deviations.DeviationsManager
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.FlameLogEntry
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.local.DefaultRecordsSeed
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.PotionType
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.data.roadmap.XpCalculationEngine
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RulesAuditFixesTest {

    private lateinit var app: Application
    private lateinit var database: AppDatabase
    private lateinit var repository: IndividualRepository
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun todayDateStr(): String = dateFormat.format(Date())

    private fun offsetDateStr(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return dateFormat.format(cal.time)
    }

    private fun clearAllPrefs() {
        app.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        ProfileManager.resetForTesting(app)
        FlameManager.resetForTesting(app)
        XpCalculationEngine.resetForTesting(app)
        RoadmapManager.resetForTesting(app)
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        clearAllPrefs()
        database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = IndividualRepository(database.individualDao(), database.strikeEventDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun incrementalMultiStrikeWithCryoDoesNotOverDeductOrDuplicateComboShield() {
        FlameManager.setScore(app, 2000.0, "TEST_INIT")
        ProfileManager.grantPotion(app, PotionType.ABSOLUTE_CRYO_INFUSION, qty = 1, notifyRoadmapTask = false)
        assertTrue(ProfileManager.useCryoInfusion(app))

        val today = todayDateStr()
        val yesterday = offsetDateStr(-1)

        // Strike 1 (boost 10) + Cryo (+100) => 110 deducted; base penalty stored in notes = 10
        val s1 = StrikeEvent(id = 1L, individualId = 1L, individualName = "P1", date = today, performanceValue = 10.0)
        val r1 = FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = today,
            boost = 10.0,
            personName = "P1",
            latestDateBeforeInsert = yesterday,
            strikesToday = listOf(s1)
        )
        assertEquals(110.0, r1.penaltyDeducted, 0.001)
        assertEquals(100.0, r1.cryoBonusApplied, 0.001)
        val s1WithNotes = s1.copy(notes = "PENALTY:${r1.penaltyDeducted}|CRYO:${r1.cryoBonusApplied}|RULE:${r1.ruleApplied}")

        // Strike 2 (boost 20) => target double penalty = (10+20)*3 = 90; alreadyAppliedBaseToday = 10 => delta = 80
        val s2 = StrikeEvent(id = 2L, individualId = 2L, individualName = "P2", date = today, performanceValue = 20.0)
        val r2 = FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = today,
            boost = 20.0,
            personName = "P2",
            latestDateBeforeInsert = today,
            strikesToday = listOf(s1WithNotes, s2)
        )
        assertEquals(80.0, r2.penaltyDeducted, 0.001)
        assertEquals(0.0, r2.cryoBonusApplied, 0.001)
        val s2WithNotes = s2.copy(notes = "PENALTY:${r2.penaltyDeducted}|RULE:${r2.ruleApplied}")

        // Strike 3 (boost 30) => target 3-combo = (10+20+30)*3 = 180; alreadyAppliedBase = 90 => delta = 90
        val s3 = StrikeEvent(id = 3L, individualId = 3L, individualName = "P3", date = today, performanceValue = 30.0)
        val r3 = FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = today,
            boost = 30.0,
            personName = "P3",
            latestDateBeforeInsert = today,
            strikesToday = listOf(s1WithNotes, s2WithNotes, s3)
        )
        assertEquals(90.0, r3.penaltyDeducted, 0.001)
        assertEquals("MULTI_STRIKE_COMBO", r3.ruleApplied)
        assertEquals("7_DAYS_AUTO", r3.shieldGranted)
        assertEquals(1, FlameManager.sevenDayAutoShieldCount.value)
        val s3WithNotes = s3.copy(notes = "PENALTY:${r3.penaltyDeducted}|RULE:${r3.ruleApplied}")

        // Expire shield momentarily to verify 4th strike incremental penalty calculation & no 2nd auto-shield grant
        FlameManager.setStreakShieldActive(app, false)
        val s4 = StrikeEvent(id = 4L, individualId = 4L, individualName = "P4", date = today, performanceValue = 40.0)
        val r4 = FlameManager.onStrikeRegistered(
            context = app,
            strikeDate = today,
            boost = 40.0,
            personName = "P4",
            latestDateBeforeInsert = today,
            strikesToday = listOf(s1WithNotes, s2WithNotes, s3WithNotes, s4)
        )
        // Target 4-combo = (10+20+30+40)*4 = 400; alreadyAppliedBase = 10+80+90 = 180 => delta = 220
        assertEquals(220.0, r4.penaltyDeducted, 0.001)
        assertEquals("", r4.shieldGranted)
        assertEquals(1, FlameManager.sevenDayAutoShieldCount.value)
        // Total deducted across all 4 strikes = 400 (combo formula) + 100 (Cryo) = 500 -> remaining = 1500
        assertEquals(1500.0, FlameManager.flameScore.value, 0.001)
    }

    @Test
    fun cryoInfusionAutoArmsAfter30DaysIfUnused() {
        ProfileManager.grantPotion(app, PotionType.ABSOLUTE_CRYO_INFUSION, qty = 1, notifyRoadmapTask = false)
        assertFalse(ProfileManager.hasCryoBuffArmed.value)

        // Backdate auto-arm deadline in preferences to past and re-check
        val prefs = app.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("key_cryo_infusion_auto_expires_at", System.currentTimeMillis() - 1000L).commit()
        ProfileManager.resetForTesting(app)

        assertTrue(ProfileManager.hasCryoBuffArmed.value)
        assertEquals(0, ProfileManager.cryoInfusionCount.value)
        assertEquals(100.0, ProfileManager.consumeCryoBuffIfArmed(app), 0.001)
        assertFalse(ProfileManager.hasCryoBuffArmed.value)
    }

    @Test
    fun deflameAndGirlAtZeroFlameScoreAreNoOpsWithoutConsumingPulseOrXp() {
        FlameManager.setScore(app, 0.0, "TEST_ZERO")
        ProfileManager.grantPotion(app, PotionType.PULSE_ELIXIR, qty = 1, notifyRoadmapTask = false)
        assertTrue(ProfileManager.usePulseElixir(app))
        val usesBefore = ProfileManager.pulseElixirUsesLeft.value
        val xpBefore = RoadmapManager.totalXp.value
        val logsBefore = FlameManager.flameLogs.value.size

        val dScore = FlameManager.deflame(app, 3.0)
        val gScore = FlameManager.girl(app, 2.0)

        assertEquals(0.0, dScore, 0.001)
        assertEquals(0.0, gScore, 0.001)
        assertEquals(usesBefore, ProfileManager.pulseElixirUsesLeft.value)
        assertEquals(xpBefore, RoadmapManager.totalXp.value)
        assertEquals(logsBefore, FlameManager.flameLogs.value.size)
    }

    @Test
    fun consecutivePotionActivationsStackUsesAndDurations() {
        ProfileManager.grantPotion(app, PotionType.PULSE_ELIXIR, qty = 2, notifyRoadmapTask = false)
        assertTrue(ProfileManager.usePulseElixir(app))
        assertTrue(ProfileManager.usePulseElixir(app))
        assertEquals(6, ProfileManager.pulseElixirUsesLeft.value)

        ProfileManager.grantPotion(app, PotionType.SHADOW_GRIP_SERUM, qty = 2, notifyRoadmapTask = false)
        assertTrue(ProfileManager.useShadowSerum(app))
        val firstExpiry = ProfileManager.shadowSerumExpiresAt.value ?: 0L
        assertTrue(ProfileManager.useShadowSerum(app))
        val stackedExpiry = ProfileManager.shadowSerumExpiresAt.value ?: 0L
        assertTrue(stackedExpiry - firstExpiry >= 3L * 24L * 60L * 60L * 1000L - 1000L)

        ProfileManager.grantPotion(app, PotionType.GABRIEL_PURITY_DROPLET, qty = 2, notifyRoadmapTask = false)
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        assertTrue((ProfileManager.gabrielDropletExpiresAt.value ?: 0L) - System.currentTimeMillis() >= (2L * sevenDaysMs) - 5000L)
    }

    @Test
    fun expiredShieldClearsAutomaticallyAndPreventsTierDowngrade() {
        FlameManager.setScore(app, 500.0, "TEST")
        FlameManager.grantManualShield(app, days = 3, count = 1, reason = "Test")
        FlameManager.grant1DayShield(app, count = 1)
        assertTrue(FlameManager.activateManualShield(app))
        assertEquals(ActiveShieldType.SHIELD_72H, FlameManager.activeShieldType.value)

        // Activating a shorter 24h shield while 72h is active extends duration without downgrading tier
        assertTrue(FlameManager.activate1DayShield(app))
        assertEquals(ActiveShieldType.SHIELD_72H, FlameManager.activeShieldType.value)
        assertEquals(0, FlameManager.available1DayShields.value)

        // Expire the shield timestamp and verify isShieldActiveNow() clears it cleanly
        val prefs = app.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("key_active_shield_expires_at", System.currentTimeMillis() - 1000L).commit()
        FlameManager.resetForTesting(app)
        assertFalse(FlameManager.isShieldActiveNow())
        assertFalse(FlameManager.isStreakShieldActive.value)
        assertEquals(ActiveShieldType.NONE, FlameManager.activeShieldType.value)
    }

    @Test
    fun deviationsBoundaryAt2000_5AndTier50ExclusiveAt20000() {
        assertFalse(DeviationsManager.isDarkTrack(2000.5))
        val light2000_5 = DeviationsManager.getLightRank(2000.5)
        assertEquals(1, light2000_5.index)
        assertEquals(2000.0, light2000_5.minScore, 0.001)

        val bio19999 = DeviationsManager.getBiologicalTier(19999.0)
        assertEquals(49, bio19999.index)
        assertEquals("العملاق الأبدي", bio19999.title)

        val bio20000 = DeviationsManager.getBiologicalTier(20000.0)
        assertEquals(50, bio20000.index)
        assertEquals("هرقل", bio20000.title)
    }

    @Test
    fun backupPreservesPre2000YearsAndMergeImportIsIdempotent() = runBlocking<Unit> {
        val personId = repository.save(
            Individual(
                fullName = "Legacy Veteran",
                type = "M",
                length = 12.0,
                width = 10.0,
                size = 120.0,
                sScore = 0.0,
                fScore = 0.0,
                cScore = 0.0,
                boost = 10.0,
                strikeCount = 1,
                dType = "Straight"
            )
        )
        database.strikeEventDao().insertEvent(
            StrikeEvent(
                individualId = personId,
                individualName = "Legacy Veteran",
                year = 1965,
                date = "1965-06-15",
                count = 1,
                strikeType = "Historical Entry",
                performanceValue = 10.0
            )
        )
        FlameManager.setScore(app, 600.0, "TEST")
        RoadmapManager.addXp(app, 2500L)
        FlameManager.grant1DayShield(app, 2)

        val file = File(app.cacheDir, "audit_backup_test.json")
        val uri = Uri.fromFile(file)
        val backupManager = BackupManager(repository)
        assertTrue(backupManager.exportBackup(app, uri, "en").success)

        val xpAfterExport = RoadmapManager.totalXp.value
        val scoreAfterExport = FlameManager.flameScore.value
        val shieldAfterExport = FlameManager.available1DayShields.value

        // Merge import the same backup twice: totals must stay idempotent rather than doubling
        assertTrue(backupManager.importBackup(app, uri, replaceExisting = false, lang = "en").success)
        assertTrue(backupManager.importBackup(app, uri, replaceExisting = false, lang = "en").success)

        assertEquals(xpAfterExport, RoadmapManager.totalXp.value)
        assertEquals(scoreAfterExport, FlameManager.flameScore.value, 0.001)
        assertEquals(shieldAfterExport, FlameManager.available1DayShields.value)

        // Full replace import preserves year 1965 instead of clamping to 2000..2100
        assertTrue(backupManager.importBackup(app, uri, replaceExisting = true, lang = "en").success)
        val restoredEvents = repository.getAllStrikeEventsList()
        assertEquals(1, restoredEvents.size)
        assertEquals(1965, restoredEvents.first().year)
        file.delete()
    }

    @Test
    fun taskPoolsDayAndWeekDeltasStayExactAcrossDstTransition() {
        val originalTz = TimeZone.getDefault()
        try {
            // US Spring Forward on 2026-03-08 makes 2026-03-08 -> 2026-03-09 only 23 hours long
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertEquals(1, TaskPools.daysBetweenDateStrings("2026-03-08", "2026-03-09"))
            assertEquals(1, TaskPools.weeksBetweenWeekStrings("SUN_2026-03-08", "SUN_2026-03-15"))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun baselineResetExcludesEditedPreResetPersonsFromXpAndEternalCount() {
        val preResetTime = System.currentTimeMillis() - 60_000L
        val preResetPerson = Individual(
            id = 10L,
            fullName = "Old Person",
            type = "M",
            length = 20.0,
            width = 15.0,
            size = 300.0,
            sScore = 0.0,
            fScore = 0.0,
            cScore = 0.0,
            boost = 3.0,
            updatedAt = preResetTime
        )
        val editedOldPerson = preResetPerson.copy(updatedAt = System.currentTimeMillis() + 5000L)
        val newlyCreatedPerson = Individual(
            id = 11L,
            fullName = "Brand New Person",
            type = "M",
            length = 20.0,
            width = 15.0,
            size = 300.0,
            sScore = 0.0,
            fScore = 0.0,
            cScore = 0.0,
            boost = 3.0,
            updatedAt = System.currentTimeMillis() + 6000L
        )

        RoadmapManager.resetAllLevelsToZero(app, excludedPersonIds = setOf(preResetPerson.id))
        XpCalculationEngine.excludeBaselinePersonIdIfResetActive(app, preResetPerson.id)

        val breakdown = XpCalculationEngine.syncAllTimeTelemetry(
            context = app,
            flameLogs = emptyList<FlameLogEntry>(),
            strikeEvents = emptyList(),
            individuals = listOf(editedOldPerson, newlyCreatedPerson)
        )

        // Only Brand New Person (500 + 1000 bonus = 1500 XP) counts; edited pre-reset person stays excluded
        assertEquals(1, breakdown.personCount)
        assertEquals(1500L, breakdown.totalTelemetryXp)
        assertEquals(1500L, RoadmapManager.totalXp.value)
    }

    @Test
    fun defaultRecordsSeedV4RepairsAyachMezmazWithoutWaitingForCleanDb() = runBlocking<Unit> {
        // Seed all 48 normally, then corrupt AYACH MEZMAZ back to stale v3 state and reset v4 flag
        assertTrue(DefaultRecordsSeed.seedIfEmpty(app, repository, allowInRobolectric = true))
        val ayach = repository.getAllIndividualsList().first { it.fullName == "AYACH MEZMAZ" }
        repository.replaceHistoricalStrikesForIndividual(ayach.id, listOf(2012 to 2, 2013 to 3), "ar")
        repository.save(repository.getIndividualById(ayach.id)!!.copy(strikeCount = 8))

        val prefs = com.example.data.local.DefaultRecordsSeedPrefs(app)
        prefs.hasAppliedDefaultRecordsV4 = false

        assertTrue(DefaultRecordsSeed.seedIfEmpty(app, repository, allowInRobolectric = true))
        val repairedAyach = repository.getAllIndividualsList().first { it.fullName == "AYACH MEZMAZ" }
        assertEquals(10, repairedAyach.strikeCount)
        assertEquals(
            mapOf(2012 to 2, 2013 to 2, 2014 to 2, 2015 to 2, 2016 to 2),
            repository.getHistoricalStrikesByYear(repairedAyach.id).toMap()
        )
        assertTrue(prefs.hasAppliedDefaultRecordsV4)
    }
}
