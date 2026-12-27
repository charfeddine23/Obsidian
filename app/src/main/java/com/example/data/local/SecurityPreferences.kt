package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LiquidGlassConfigDefaults
import org.json.JSONObject

class SecurityPreferences(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_FINGERPRINT_LOCK_ENABLED = "fingerprint_lock_enabled"
        private const val LEGACY_KEY_PATTERN_LOCK_ENABLED = "pattern_lock_enabled"
        private const val LEGACY_KEY_SAVED_PATTERN = "saved_pattern"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_HAPTIC_ENABLED = "haptic_feedback_enabled"
        private const val KEY_AUTO_UPDATE_ENABLED = "auto_update_enabled"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_SCREENSHOT_BLOCKING_ENABLED = "screenshot_blocking_enabled"
        private const val KEY_CUSTOM_GLASS_ENABLED = "custom_glass_enabled"
        private const val KEY_GLASS_CORNER_RADIUS = "glass_corner_radius_dp"
        private const val KEY_GLASS_BLUR_INTENSITY = "glass_blur_intensity_dp"
        private const val KEY_GLASS_REFRACTION = "glass_refraction"
        private const val KEY_GLASS_SPECULAR_RIM = "glass_specular_rim"
        private const val KEY_GLASS_TINT_SCRIM = "glass_tint_scrim"
        private const val KEY_GLASS_ACCENT_GLOW = "glass_accent_glow"
        private const val KEY_GLASS_EDGE_FALLOFF = "glass_edge_falloff"
        private const val KEY_GLASS_LENS_ZOOM = "glass_lens_zoom"
        private const val KEY_GLASS_REFRACTION_CURVE = "glass_refraction_curve"
        private const val KEY_GLASS_DISPERSION = "glass_dispersion"
        private const val KEY_AUTO_CLOUD_SYNC_ENABLED = "auto_cloud_sync_enabled"
        private const val KEY_LAST_CLOUD_SYNC_AT = "last_cloud_sync_at"
        private const val KEY_LAST_CLOUD_UID = "last_cloud_uid"
        private const val KEY_DEFAULT_RECORDS_SEEDED = "default_records_seeded"
        private const val KEY_DEFAULT_SPECS_V2_APPLIED = "default_specs_v2_applied"
        private const val KEY_DEFAULT_RECORDS_V3_APPLIED = "default_records_v3_applied"
        private const val KEY_DEFAULT_RECORDS_V4_APPLIED = "default_records_v4_applied"
        private const val KEY_RECORDS_SORT_ORDER = "records_sort_order"
        private const val KEY_RECORDS_GRID_VIEW = "records_grid_view"
    }

    init {
        if (prefs.contains(LEGACY_KEY_SAVED_PATTERN) || prefs.contains(LEGACY_KEY_PATTERN_LOCK_ENABLED)) {
            prefs.edit()
                .remove(LEGACY_KEY_SAVED_PATTERN)
                .remove(LEGACY_KEY_PATTERN_LOCK_ENABLED)
                .apply()
        }
    }

    var isAutoCloudSyncEnabled: Boolean
        get() = prefs.safeGetBoolean(KEY_AUTO_CLOUD_SYNC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CLOUD_SYNC_ENABLED, value).apply()

    var lastCloudSyncAtMillis: Long
        get() = runCatching { prefs.getLong(KEY_LAST_CLOUD_SYNC_AT, 0L) }.getOrDefault(0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CLOUD_SYNC_AT, value.coerceAtLeast(0L)).apply()

    var lastCloudUid: String
        get() = prefs.safeGetString(KEY_LAST_CLOUD_UID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_CLOUD_UID, value).apply()

    var hasSeededDefaultRecords: Boolean
        get() = prefs.safeGetBoolean(KEY_DEFAULT_RECORDS_SEEDED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEFAULT_RECORDS_SEEDED, value).apply()

    var hasAppliedDefaultSpecsV2: Boolean
        get() = prefs.safeGetBoolean(KEY_DEFAULT_SPECS_V2_APPLIED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEFAULT_SPECS_V2_APPLIED, value).apply()

    var hasAppliedDefaultRecordsV3: Boolean
        get() = prefs.safeGetBoolean(KEY_DEFAULT_RECORDS_V3_APPLIED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEFAULT_RECORDS_V3_APPLIED, value).apply()

    var hasAppliedDefaultRecordsV4: Boolean
        get() = prefs.safeGetBoolean(KEY_DEFAULT_RECORDS_V4_APPLIED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEFAULT_RECORDS_V4_APPLIED, value).apply()

    var isFingerprintLockEnabled: Boolean
        get() = prefs.safeGetBoolean(KEY_FINGERPRINT_LOCK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_FINGERPRINT_LOCK_ENABLED, value).apply()

    var selectedLanguage: String
        get() = prefs.safeGetString(KEY_APP_LANGUAGE, "ar") ?: "ar"
        set(value) = prefs.edit().putString(KEY_APP_LANGUAGE, value).apply()

    var isHapticFeedbackEnabled: Boolean
        get() = prefs.safeGetBoolean(KEY_HAPTIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, value).apply()

    var isAutoUpdateEnabled: Boolean
        get() = prefs.safeGetBoolean(KEY_AUTO_UPDATE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_UPDATE_ENABLED, value).apply()

    var isScreenshotBlockingEnabled: Boolean
        get() = prefs.safeGetBoolean(KEY_SCREENSHOT_BLOCKING_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SCREENSHOT_BLOCKING_ENABLED, value).apply()

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromPref(prefs.safeGetString(KEY_THEME_MODE, AppThemeMode.SYSTEM.prefValue))
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.prefValue).apply()

    var recordsSortOrderName: String
        get() = prefs.safeGetString(KEY_RECORDS_SORT_ORDER, "SCORE_DESC") ?: "SCORE_DESC"
        set(value) = prefs.edit().putString(KEY_RECORDS_SORT_ORDER, value).apply()

    var recordsIsGridView: Boolean
        get() = prefs.safeGetBoolean(KEY_RECORDS_GRID_VIEW, false)
        set(value) = prefs.edit().putBoolean(KEY_RECORDS_GRID_VIEW, value).apply()

    var liquidGlassConfig: LiquidGlassConfig
        get() = LiquidGlassConfig(
            customGlassEnabled = prefs.safeGetBoolean(KEY_CUSTOM_GLASS_ENABLED, false),
            cornerRadiusDp = prefs.safeGetFloat(KEY_GLASS_CORNER_RADIUS, LiquidGlassConfigDefaults.CORNER_RADIUS_DP),
            blurIntensityDp = prefs.safeGetFloat(KEY_GLASS_BLUR_INTENSITY, LiquidGlassConfigDefaults.BLUR_INTENSITY_DP),
            refraction = prefs.safeGetFloat(KEY_GLASS_REFRACTION, LiquidGlassConfigDefaults.REFRACTION),
            specularRim = prefs.safeGetFloat(KEY_GLASS_SPECULAR_RIM, LiquidGlassConfigDefaults.SPECULAR_RIM),
            tintScrim = prefs.safeGetFloat(KEY_GLASS_TINT_SCRIM, LiquidGlassConfigDefaults.TINT_SCRIM),
            accentGlow = prefs.safeGetFloat(KEY_GLASS_ACCENT_GLOW, LiquidGlassConfigDefaults.ACCENT_GLOW),
            edgeFalloff = prefs.safeGetFloat(KEY_GLASS_EDGE_FALLOFF, LiquidGlassConfigDefaults.EDGE_FALLOFF),
            lensZoom = prefs.safeGetFloat(KEY_GLASS_LENS_ZOOM, LiquidGlassConfigDefaults.LENS_ZOOM),
            refractionCurve = prefs.safeGetFloat(KEY_GLASS_REFRACTION_CURVE, LiquidGlassConfigDefaults.REFRACTION_CURVE),
            dispersion = prefs.safeGetFloat(KEY_GLASS_DISPERSION, LiquidGlassConfigDefaults.DISPERSION)
        ).clamped()
        set(value) {
            val safe = value.clamped()
            prefs.edit()
                .putBoolean(KEY_CUSTOM_GLASS_ENABLED, safe.customGlassEnabled)
                .putFloat(KEY_GLASS_CORNER_RADIUS, safe.cornerRadiusDp)
                .putFloat(KEY_GLASS_BLUR_INTENSITY, safe.blurIntensityDp)
                .putFloat(KEY_GLASS_REFRACTION, safe.refraction)
                .putFloat(KEY_GLASS_SPECULAR_RIM, safe.specularRim)
                .putFloat(KEY_GLASS_TINT_SCRIM, safe.tintScrim)
                .putFloat(KEY_GLASS_ACCENT_GLOW, safe.accentGlow)
                .putFloat(KEY_GLASS_EDGE_FALLOFF, safe.edgeFalloff)
                .putFloat(KEY_GLASS_LENS_ZOOM, safe.lensZoom)
                .putFloat(KEY_GLASS_REFRACTION_CURVE, safe.refractionCurve)
                .putFloat(KEY_GLASS_DISPERSION, safe.dispersion)
                .apply()
        }

    fun exportSnapshot(): JSONObject {
        return JSONObject().apply {
            put("isFingerprintLockEnabled", isFingerprintLockEnabled)
            put("isHapticFeedbackEnabled", isHapticFeedbackEnabled)
            put("isAutoUpdateEnabled", isAutoUpdateEnabled)
            put("isScreenshotBlockingEnabled", isScreenshotBlockingEnabled)
            put("isAutoCloudSyncEnabled", isAutoCloudSyncEnabled)
            put("recordsSortOrder", recordsSortOrderName)
            put("recordsIsGridView", recordsIsGridView)
            put("dossierBackgrounds", StrikerDossierBackgroundPrefs.exportSnapshot(appContext))
        }
    }

    fun restoreSnapshot(json: JSONObject, replaceExisting: Boolean = true) {
        val fingerprintEnabled = json.optBoolean("isFingerprintLockEnabled", isFingerprintLockEnabled)
        val haptic = json.optBoolean("isHapticFeedbackEnabled", isHapticFeedbackEnabled)
        val autoUpdate = json.optBoolean("isAutoUpdateEnabled", isAutoUpdateEnabled)
        val screenshotBlocking = json.optBoolean("isScreenshotBlockingEnabled", isScreenshotBlockingEnabled)
        val autoCloudSync = json.optBoolean("isAutoCloudSyncEnabled", isAutoCloudSyncEnabled)
        val restoredSortOrder = json.optString("recordsSortOrder", recordsSortOrderName)
        val restoredGridView = json.optBoolean("recordsIsGridView", recordsIsGridView)

        // Language, theme mode, and Liquid Glass appearance are strictly device-local
        // and intentionally ignored during cloud/backup restore so switching accounts never interferes.
        prefs.edit().apply {
            putBoolean(KEY_FINGERPRINT_LOCK_ENABLED, fingerprintEnabled)
            remove(LEGACY_KEY_SAVED_PATTERN)
            remove(LEGACY_KEY_PATTERN_LOCK_ENABLED)
            putBoolean(KEY_HAPTIC_ENABLED, haptic)
            putBoolean(KEY_AUTO_UPDATE_ENABLED, autoUpdate)
            putBoolean(KEY_SCREENSHOT_BLOCKING_ENABLED, screenshotBlocking)
            putBoolean(KEY_AUTO_CLOUD_SYNC_ENABLED, autoCloudSync)
            putString(KEY_RECORDS_SORT_ORDER, restoredSortOrder)
            putBoolean(KEY_RECORDS_GRID_VIEW, restoredGridView)
            commit()
        }
        json.optJSONObject("dossierBackgrounds")?.let { bgSnapshot ->
            StrikerDossierBackgroundPrefs.restoreSnapshot(appContext, bgSnapshot, replaceExisting)
        }
    }

    /**
     * Erases account-scoped preferences on sign-out while preserving device-local
     * appearance (theme mode, Liquid Glass optics) and language settings.
     */
    fun clearAccountScopedPreferences() {
        val savedLanguage = prefs.safeGetString(KEY_APP_LANGUAGE, null)
        val savedTheme = prefs.safeGetString(KEY_THEME_MODE, null)
        val hasCustomGlass = prefs.contains(KEY_CUSTOM_GLASS_ENABLED)
        val savedGlass = liquidGlassConfig
        val savedGlassKeysPresent = listOf(
            KEY_GLASS_CORNER_RADIUS,
            KEY_GLASS_BLUR_INTENSITY,
            KEY_GLASS_REFRACTION,
            KEY_GLASS_SPECULAR_RIM,
            KEY_GLASS_TINT_SCRIM,
            KEY_GLASS_ACCENT_GLOW,
            KEY_GLASS_EDGE_FALLOFF,
            KEY_GLASS_LENS_ZOOM,
            KEY_GLASS_REFRACTION_CURVE,
            KEY_GLASS_DISPERSION
        ).any { prefs.contains(it) }

        prefs.edit().apply {
            clear()
            if (savedLanguage != null) putString(KEY_APP_LANGUAGE, savedLanguage)
            if (savedTheme != null) putString(KEY_THEME_MODE, savedTheme)
            if (hasCustomGlass || savedGlassKeysPresent) {
                putBoolean(KEY_CUSTOM_GLASS_ENABLED, savedGlass.customGlassEnabled)
                putFloat(KEY_GLASS_CORNER_RADIUS, savedGlass.cornerRadiusDp)
                putFloat(KEY_GLASS_BLUR_INTENSITY, savedGlass.blurIntensityDp)
                putFloat(KEY_GLASS_REFRACTION, savedGlass.refraction)
                putFloat(KEY_GLASS_SPECULAR_RIM, savedGlass.specularRim)
                putFloat(KEY_GLASS_TINT_SCRIM, savedGlass.tintScrim)
                putFloat(KEY_GLASS_ACCENT_GLOW, savedGlass.accentGlow)
                putFloat(KEY_GLASS_EDGE_FALLOFF, savedGlass.edgeFalloff)
                putFloat(KEY_GLASS_LENS_ZOOM, savedGlass.lensZoom)
                putFloat(KEY_GLASS_REFRACTION_CURVE, savedGlass.refractionCurve)
                putFloat(KEY_GLASS_DISPERSION, savedGlass.dispersion)
            }
            commit()
        }
    }

    /**
     * Erases all locally persisted app preferences (language, theme, lock, optics, sync metadata, flags)
     * synchronously so zero user configuration remains on device.
     */
    fun clearAllPreferences() {
        prefs.edit().clear().commit()
    }
}
