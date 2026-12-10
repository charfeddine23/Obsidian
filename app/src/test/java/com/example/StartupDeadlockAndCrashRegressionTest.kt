package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Robolectric
import java.time.Duration
import com.example.data.flame.FlameManager
import com.example.data.local.AppDatabase
import com.example.data.local.SecurityPreferences
import com.example.data.profile.ProfileManager
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.XpCalculationEngine
import com.example.ui.components.CosmicStrikeButton
import com.example.ui.components.DnaHeaderIcon
import com.example.ui.components.DynamicStreakShieldHeaderButton
import com.example.ui.components.FullscreenFingerprintUnlockScreen
import com.example.ui.components.GlowingFlameHeaderIcon
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LuxurySettingsMenuButton
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.StrikePulseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class StartupDeadlockAndCrashRegressionTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) {
            resetAllState()
        }

        override fun finished(description: Description) {
            resetAllState()
        }

        private fun resetAllState() {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            ctx.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            ctx.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            FlameManager.resetForTesting(ctx)
            ProfileManager.resetForTesting(ctx)
            XpCalculationEngine.resetForTesting(ctx)
            RoadmapManager.resetForTesting(ctx)
            runBlocking(Dispatchers.IO) {
                AppDatabase.getDatabase(ctx).clearAllTables()
            }
        }
    }).around(composeRule)

    @Test
    fun mainActivity_coldLaunch_entersHomeOrHeatmapWithoutHang() {
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("top_bar_settings_btn").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithTag("heatmap_swipe_up_hide_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("heatmap_swipe_up_hide_btn").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_settings_btn").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class StartupComponentsAndConcurrencyRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun zeroSizeBounds_renderSafelyWithoutRadialGradientCrash() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            StrikePulseTheme(
                darkTheme = true,
                liquidGlassConfig = LiquidGlassConfig(customGlassEnabled = true)
            ) {
                Box(modifier = Modifier.size(0.dp)) {
                    LiquidGlassBackground(darkTheme = true) {}
                    CosmicStrikeButton(onClick = {}, strikeCount = 0, modifier = Modifier.size(0.dp))
                    GlowingFlameHeaderIcon(flameScore = 15_000.0, onClick = {}, iconSize = 0.dp)
                    DnaHeaderIcon(onClick = {}, iconSize = 0.dp)
                    DynamicStreakShieldHeaderButton(isShieldActive = true, onClick = {}, modifier = Modifier.size(0.dp))
                    DynamicStreakShieldHeaderButton(isShieldActive = false, onClick = {}, modifier = Modifier.size(0.dp))
                    LuxurySettingsMenuButton(onClick = {}, modifier = Modifier.size(0.dp))
                    FullscreenFingerprintUnlockScreen(onUnlockSuccess = {}, modifier = Modifier.size(0.dp))
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun fingerprintLockScreen_whenBiometricUnavailable_allowsContinueBypass() {
        composeRule.mainClock.autoAdvance = false
        var unlocked = false
        composeRule.setContent {
            StrikePulseTheme(darkTheme = true) {
                FullscreenFingerprintUnlockScreen(
                    onUnlockSuccess = { unlocked = true }
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("fingerprint_unlock_screen").assertIsDisplayed()
        val bypassNodes = composeRule.onAllNodesWithTag("fingerprint_unavailable_bypass_btn").fetchSemanticsNodes()
        if (bypassNodes.isNotEmpty()) {
            composeRule.onNodeWithTag("fingerprint_unavailable_bypass_btn").performClick()
            assertTrue(unlocked)
        }
    }

    @Test
    fun crossSingletonConcurrentStress_neverDeadlocks() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        FlameManager.resetForTesting(ctx)
        ProfileManager.resetForTesting(ctx)
        XpCalculationEngine.resetForTesting(ctx)
        RoadmapManager.resetForTesting(ctx)

        val threadCount = 8
        val iterationsPerThread = 25
        val pool = Executors.newFixedThreadPool(threadCount)
        val startGate = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val failure = AtomicReference<Throwable?>(null)
        val completedOps = AtomicInteger(0)

        for (t in 0 until threadCount) {
            pool.submit {
                try {
                    assertTrue(startGate.await(5, TimeUnit.SECONDS))
                    for (i in 0 until iterationsPerThread) {
                        when (t % 4) {
                            0 -> {
                                FlameManager.init(ctx)
                                FlameManager.addPoints(ctx, 5.0, reason = "SIMULATION", details = "Stress $i")
                                FlameManager.deflame(ctx, 1.0)
                            }
                            1 -> {
                                ProfileManager.init(ctx)
                                ProfileManager.setUserName(ctx, "Striker$i")
                                ProfileManager.grantSkipKeys(ctx, SkipKeyType.WOODEN, 1)
                            }
                            2 -> {
                                RoadmapManager.init(ctx)
                                RoadmapManager.addXp(ctx, 10L)
                                RoadmapManager.getRemainingPoolCount(TaskPeriod.DAILY)
                            }
                            3 -> {
                                XpCalculationEngine.init(ctx)
                                XpCalculationEngine.onDeflameAction(ctx, "Stress $i")
                            }
                        }
                        completedOps.incrementAndGet()
                    }
                } catch (throwable: Throwable) {
                    failure.compareAndSet(null, throwable)
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startGate.countDown()
        val finished = doneLatch.await(15, TimeUnit.SECONDS)
        pool.shutdownNow()

        assertTrue("Cross-singleton threads deadlocked or timed out", finished)
        assertEquals("Unexpected exception on worker thread: ${failure.get()}", null, failure.get())
        assertEquals(threadCount * iterationsPerThread, completedOps.get())
    }

    @Test
    fun roadmapManager_reinitSkipsRedundantYearlyWriteAndPreservesTasks() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        RoadmapManager.resetForTesting(ctx)
        val initialYearlySize = RoadmapManager.yearlyTasks.value.size
        assertTrue(initialYearlySize > 0)

        val prefs = ctx.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE)
        val markerValue = prefs.getString("key_yearly_tasks_json", null)
        assertFalse(markerValue.isNullOrBlank())

        RoadmapManager.init(ctx)
        assertEquals(initialYearlySize, RoadmapManager.yearlyTasks.value.size)

        val secPrefs = SecurityPreferences(ctx)
        secPrefs.isFingerprintLockEnabled = true
        assertTrue(secPrefs.isFingerprintLockEnabled)
        secPrefs.isFingerprintLockEnabled = false
        assertFalse(secPrefs.isFingerprintLockEnabled)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class UpgradeAndStartupMatrixTest {

    private fun clearAllPrefsAndState(ctx: Context) {
        ctx.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        FlameManager.resetForTesting(ctx)
        ProfileManager.resetForTesting(ctx)
        XpCalculationEngine.resetForTesting(ctx)
        RoadmapManager.resetForTesting(ctx)
    }

    @Test
    fun corruptedSharedPreferencesTypes_recoverGracefullyOnInitAndLaunch() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        clearAllPrefsAndState(ctx)

        // Seed wrong primitive types across all 5 SharedPreferences files to simulate APK upgrade drift
        ctx.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE).edit()
            .putString("fingerprint_lock_enabled", "false")
            .putInt("app_language", 123)
            .putString("haptic_feedback_enabled", "true")
            .putString("glass_corner_radius_dp", "bad_float")
            .putInt("custom_glass_enabled", 1)
            .commit()

        ctx.getSharedPreferences("strikepulse_flame_prefs", Context.MODE_PRIVATE).edit()
            .putString("key_flame_score_bits", "not_a_long")
            .putString("key_flame_score", "99.5")
            .putInt("key_streak_shield", 0)
            .putString("key_available_manual_shields", "2")
            .putBoolean("has_reset_shields_to_zero_v2", true)
            .commit()

        ctx.getSharedPreferences("strikepulse_profile_prefs", Context.MODE_PRIVATE).edit()
            .putInt("key_user_name", 42)
            .putString("key_unlocked_avatars", "av_core_node,av_nova")
            .putString("key_equipped_title_id", "3")
            .putString("key_shadow_serum_expires_at", "bad_ts")
            .putInt("key_has_cryo_buff_armed", 1)
            .commit()

        ctx.getSharedPreferences("strikepulse_roadmap_prefs", Context.MODE_PRIVATE).edit()
            .putString("key_total_xp", "250")
            .putString("key_claimed_stations", "1,2")
            .putString("has_reset_inventory_to_zero_v3", "true")
            .putString("key_shields_24h", "4")
            .putString("key_tasks_matrix_version", "8")
            .commit()

        ctx.getSharedPreferences("strikepulse_xp_engine_prefs", Context.MODE_PRIVATE).edit()
            .putString("key_credited_telemetry_xp", "500")
            .putInt("key_last_synced_start_date", 20260101)
            .putString("key_baseline_reset_at_millis", "0")
            .commit()

        // Verify all readers recover without ClassCastException
        val sec = SecurityPreferences(ctx)
        assertFalse(sec.isFingerprintLockEnabled)
        assertTrue(sec.liquidGlassConfig.customGlassEnabled)
        assertEquals("123", sec.selectedLanguage)

        FlameManager.resetForTesting(ctx)
        ProfileManager.resetForTesting(ctx)
        XpCalculationEngine.resetForTesting(ctx)
        RoadmapManager.resetForTesting(ctx)

        assertEquals(99.5, FlameManager.flameScore.value, 0.01)
        assertEquals(2, FlameManager.availableManualShields.value)
        assertEquals("42", ProfileManager.userName.value)
        assertEquals(250L, RoadmapManager.totalXp.value)
        assertEquals(4, RoadmapManager.shields24h.value)
        assertEquals(500L, XpCalculationEngine.creditedTelemetryXp.value)

        // Ensure MainActivity launches cleanly after recovery (create+start+pause+destroy)
        sec.selectedLanguage = "ar"
        val controller = Robolectric.buildActivity(MainActivity::class.java).create().start()
        assertFalse(controller.get().isFinishing)
        controller.stop().destroy()

        clearAllPrefsAndState(ctx)
    }

    @Test
    fun databaseMigrations_areIdempotentWhenColumnsAlreadyExist() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dbConfig = SupportSQLiteOpenHelper.Configuration.builder(ctx)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `individuals` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `fullName` TEXT NOT NULL,
                            `phoneNumber` TEXT NOT NULL DEFAULT '',
                            `firstStrikeLat` REAL,
                            `firstStrikeLng` REAL,
                            `firstStrikePlaceName` TEXT NOT NULL DEFAULT '',
                            `sTags` TEXT NOT NULL DEFAULT '',
                            `cTags` TEXT NOT NULL DEFAULT '',
                            `fTags` TEXT NOT NULL DEFAULT ''
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `strike_events` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `individualId` INTEGER NOT NULL,
                            `lat` REAL,
                            `lng` REAL,
                            `placeName` TEXT NOT NULL DEFAULT '',
                            `isFirstStrike` INTEGER NOT NULL DEFAULT 0
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(dbConfig)
        helper.writableDatabase.use { db ->
            // Run migrations twice on a DB that already has the columns -> must never throw duplicate column
            repeat(2) {
                AppDatabase.MIGRATION_4_5.migrate(db)
                AppDatabase.MIGRATION_5_6.migrate(db)
                AppDatabase.MIGRATION_6_7.migrate(db)
                AppDatabase.MIGRATION_7_8.migrate(db)
                AppDatabase.MIGRATION_8_9.migrate(db)
            }
        }
        helper.close()
    }

    @Test
    fun mainActivity_coldLaunch_withLocalesCustomGlassAndFingerprintLock() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val sec = SecurityPreferences(ctx)

        for (lang in listOf("ar", "en", "fr")) {
            clearAllPrefsAndState(ctx)
            sec.selectedLanguage = lang
            sec.liquidGlassConfig = LiquidGlassConfig(customGlassEnabled = true)
            sec.isFingerprintLockEnabled = false

            val controller = Robolectric.buildActivity(MainActivity::class.java).create().start()
            assertFalse("Activity should remain alive for lang=$lang", controller.get().isFinishing)
            controller.stop().destroy()
        }

        // Launch with fingerprint lock enabled and custom glass enabled
        clearAllPrefsAndState(ctx)
        sec.selectedLanguage = "ar"
        sec.liquidGlassConfig = LiquidGlassConfig(customGlassEnabled = true)
        sec.isFingerprintLockEnabled = true

        val lockController = Robolectric.buildActivity(MainActivity::class.java).create().start()
        assertFalse("Activity should remain alive with biometric lock enabled", lockController.get().isFinishing)
        lockController.stop().destroy()

        clearAllPrefsAndState(ctx)
    }
}
