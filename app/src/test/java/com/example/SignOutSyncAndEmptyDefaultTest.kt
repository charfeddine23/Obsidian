package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import com.example.data.model.Individual
import com.example.data.repository.IndividualRepository
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.IndividualViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SignOutSyncAndEmptyDefaultTest {

    @Test
    fun defaultState_startsCompletelyEmptyWithNoSeededRecords() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        repo.clearAllLocalRecords()

        val vm = IndividualViewModel(app, repo)
        Thread.sleep(250)

        assertTrue(repo.getAllIndividualsList().isEmpty())
        assertTrue(repo.getAllStrikeEventsList().isEmpty())
        assertEquals(0, vm.allIndividuals.value.size)
    }

    @Test
    fun offlineSignOut_isBlockedByCloudSyncGate() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        val vm = IndividualViewModel(app, repo)

        vm.setNetworkOnlineForTesting(false)
        val result = vm.syncAllBeforeSignOut()
        assertTrue(result is IndividualViewModel.SignOutSyncResult.Blocked)
    }

    @Test
    fun wipeAllLocalDataAfterSignOut_erasesRoomAndAllPrefs_andSnapshotRestoresSettings() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SecurityPreferences(app)
        prefs.selectedLanguage = "fr"
        prefs.themeMode = AppThemeMode.DARK
        prefs.isAutoCloudSyncEnabled = false
        prefs.isHapticFeedbackEnabled = false
        prefs.recordsSortOrderName = "NAME_ASC"

        // Export full settings snapshot as cloud backup would store it
        val snapshot = prefs.exportSnapshot()

        val db = AppDatabase.getDatabase(app)
        val repo = IndividualRepository(db.individualDao(), db.strikeEventDao())
        repo.restoreBackup(
            individuals = listOf(
                Individual(
                    id = 1L,
                    fullName = "Test Target",
                    type = "Normal",
                    length = 10.0,
                    width = 8.0,
                    size = 80.0,
                    strikeCount = 1,
                    sScore = 10.0,
                    fScore = 5.0,
                    cScore = 10.0,
                    boost = 1.0
                )
            ),
            strikeEvents = emptyList(),
            replaceExisting = true
        )
        assertTrue(repo.getAllIndividualsList().isNotEmpty())

        val vm = IndividualViewModel(app, repo)
        vm.wipeAllLocalDataAfterSignOut()

        // Verify Room DB is 100% empty
        assertTrue(repo.getAllIndividualsList().isEmpty())
        assertTrue(repo.getAllStrikeEventsList().isEmpty())

        // Verify ALL 7 SharedPreferences files are completely wiped
        listOf(
            "strikepulse_profile_prefs",
            "strikepulse_flame_prefs",
            "strikepulse_roadmap_prefs",
            "strikepulse_xp_engine_prefs",
            "strikepulse_knowledge_graph_prefs",
            "strikepulse_security_prefs",
            "obsidian_crash_diag"
        ).forEach { name ->
            val sp = app.getSharedPreferences(name, Context.MODE_PRIVATE)
            assertTrue("Expected $name to be empty after sign-out wipe", sp.all.isEmpty())
        }

        // Verify restoring snapshot brings back EVERY preference including language, theme & auto-sync
        prefs.restoreSnapshot(snapshot)
        assertEquals("fr", prefs.selectedLanguage)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
        assertFalse(prefs.isAutoCloudSyncEnabled)
        assertFalse(prefs.isHapticFeedbackEnabled)
        assertEquals("NAME_ASC", prefs.recordsSortOrderName)
    }
}
