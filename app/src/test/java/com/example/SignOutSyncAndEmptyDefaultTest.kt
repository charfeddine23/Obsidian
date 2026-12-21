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
    fun wipeAllLocalDataAfterSignOut_erasesAccountData_keepsLocalLanguageAndAppearance() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SecurityPreferences(app)
        prefs.selectedLanguage = "fr"
        prefs.themeMode = AppThemeMode.DARK
        prefs.liquidGlassConfig = prefs.liquidGlassConfig.copy(customGlassEnabled = true)
        prefs.isAutoCloudSyncEnabled = false
        prefs.isHapticFeedbackEnabled = false
        prefs.recordsSortOrderName = "NAME_ASC"

        // Export account settings snapshot (must NOT include language, theme, or glass appearance)
        val snapshot = prefs.exportSnapshot()
        assertFalse(snapshot.has("selectedLanguage"))
        assertFalse(snapshot.has("themeMode"))
        assertFalse(snapshot.has("customGlassEnabled"))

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

        // Verify ALL 5 account-scoped SharedPreferences files are completely wiped
        listOf(
            "strikepulse_profile_prefs",
            "strikepulse_flame_prefs",
            "strikepulse_roadmap_prefs",
            "strikepulse_xp_engine_prefs",
            "strikepulse_knowledge_graph_prefs"
        ).forEach { name ->
            val sp = app.getSharedPreferences(name, Context.MODE_PRIVATE)
            assertTrue("Expected $name to be empty after sign-out wipe", sp.all.isEmpty())
        }

        // Verify device-local language, theme, and appearance survived sign-out
        assertEquals("fr", prefs.selectedLanguage)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
        assertTrue(prefs.liquidGlassConfig.customGlassEnabled)

        // Verify account-scoped prefs were cleared back to defaults
        assertTrue(prefs.isAutoCloudSyncEnabled)
        assertTrue(prefs.isHapticFeedbackEnabled)
        assertEquals("SCORE_DESC", prefs.recordsSortOrderName)

        // Verify restoring a cloud snapshot with foreign language/theme/appearance does NOT overwrite local values
        snapshot.put("selectedLanguage", "en")
        snapshot.put("themeMode", "light")
        snapshot.put("customGlassEnabled", false)
        prefs.restoreSnapshot(snapshot)
        assertEquals("fr", prefs.selectedLanguage)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
        assertTrue(prefs.liquidGlassConfig.customGlassEnabled)
        assertFalse(prefs.isAutoCloudSyncEnabled)
        assertFalse(prefs.isHapticFeedbackEnabled)
        assertEquals("NAME_ASC", prefs.recordsSortOrderName)
    }
}
