package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LiquidGlassConfigDefaults
import org.json.JSONObject

class SecurityPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("strikepulse_security_prefs", Context.MODE_PRIVATE)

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
        val glass = liquidGlassConfig
        return JSONObject().apply {
            put("isFingerprintLockEnabled", isFingerprintLockEnabled)
            put("selectedLanguage", selectedLanguage)
            put("isHapticFeedbackEnabled", isHapticFeedbackEnabled)
            put("isAutoUpdateEnabled", isAutoUpdateEnabled)
            put("isScreenshotBlockingEnabled", isScreenshotBlockingEnabled)
            put("isAutoCloudSyncEnabled", isAutoCloudSyncEnabled)
            put("themeMode", themeMode.prefValue)
            put("recordsSortOrder", recordsSortOrderName)
            put("customGlassEnabled", glass.customGlassEnabled)
            put("glassCornerRadiusDp", glass.cornerRadiusDp.toDouble())
            put("glassBlurIntensityDp", glass.blurIntensityDp.toDouble())
            put("glassRefraction", glass.refraction.toDouble())
            put("glassSpecularRim", glass.specularRim.toDouble())
            put("glassTintScrim", glass.tintScrim.toDouble())
            put("glassAccentGlow", glass.accentGlow.toDouble())
            put("glassEdgeFalloff", glass.edgeFalloff.toDouble())
            put("glassLensZoom", glass.lensZoom.toDouble())
            put("glassRefractionCurve", glass.refractionCurve.toDouble())
            put("glassDispersion", glass.dispersion.toDouble())
        }
    }

    fun restoreSnapshot(json: JSONObject) {
        val rawLang = json.optString("selectedLanguage", selectedLanguage)
        val lang = if (rawLang in setOf("ar", "fr", "en")) rawLang else selectedLanguage
        val fingerprintEnabled = json.optBoolean("isFingerprintLockEnabled", isFingerprintLockEnabled)
        val haptic = json.optBoolean("isHapticFeedbackEnabled", isHapticFeedbackEnabled)
        val autoUpdate = json.optBoolean("isAutoUpdateEnabled", isAutoUpdateEnabled)
        val screenshotBlocking = json.optBoolean("isScreenshotBlockingEnabled", isScreenshotBlockingEnabled)
        val autoCloudSync = json.optBoolean("isAutoCloudSyncEnabled", isAutoCloudSyncEnabled)
        val restoredThemeMode = AppThemeMode.fromPref(json.optString("themeMode", themeMode.prefValue))
        val restoredSortOrder = json.optString("recordsSortOrder", recordsSortOrderName)
        val currentGlass = liquidGlassConfig
        val restoredGlass = LiquidGlassConfig(
            customGlassEnabled = json.optBoolean("customGlassEnabled", currentGlass.customGlassEnabled),
            cornerRadiusDp = json.optDouble("glassCornerRadiusDp", currentGlass.cornerRadiusDp.toDouble()).toFloat(),
            blurIntensityDp = json.optDouble("glassBlurIntensityDp", currentGlass.blurIntensityDp.toDouble()).toFloat(),
            refraction = json.optDouble("glassRefraction", currentGlass.refraction.toDouble()).toFloat(),
            specularRim = json.optDouble("glassSpecularRim", currentGlass.specularRim.toDouble()).toFloat(),
            tintScrim = json.optDouble("glassTintScrim", currentGlass.tintScrim.toDouble()).toFloat(),
            accentGlow = json.optDouble("glassAccentGlow", currentGlass.accentGlow.toDouble()).toFloat(),
            edgeFalloff = json.optDouble("glassEdgeFalloff", currentGlass.edgeFalloff.toDouble()).toFloat(),
            lensZoom = json.optDouble("glassLensZoom", currentGlass.lensZoom.toDouble()).toFloat(),
            refractionCurve = json.optDouble("glassRefractionCurve", currentGlass.refractionCurve.toDouble()).toFloat(),
            dispersion = json.optDouble("glassDispersion", currentGlass.dispersion.toDouble()).toFloat()
        ).clamped()

        prefs.edit().apply {
            putString(KEY_APP_LANGUAGE, lang)
            putBoolean(KEY_FINGERPRINT_LOCK_ENABLED, fingerprintEnabled)
            remove(LEGACY_KEY_SAVED_PATTERN)
            remove(LEGACY_KEY_PATTERN_LOCK_ENABLED)
            putBoolean(KEY_HAPTIC_ENABLED, haptic)
            putBoolean(KEY_AUTO_UPDATE_ENABLED, autoUpdate)
            putBoolean(KEY_SCREENSHOT_BLOCKING_ENABLED, screenshotBlocking)
            putBoolean(KEY_AUTO_CLOUD_SYNC_ENABLED, autoCloudSync)
            putString(KEY_THEME_MODE, restoredThemeMode.prefValue)
            putString(KEY_RECORDS_SORT_ORDER, restoredSortOrder)
            putBoolean(KEY_CUSTOM_GLASS_ENABLED, restoredGlass.customGlassEnabled)
            putFloat(KEY_GLASS_CORNER_RADIUS, restoredGlass.cornerRadiusDp)
            putFloat(KEY_GLASS_BLUR_INTENSITY, restoredGlass.blurIntensityDp)
            putFloat(KEY_GLASS_REFRACTION, restoredGlass.refraction)
            putFloat(KEY_GLASS_SPECULAR_RIM, restoredGlass.specularRim)
            putFloat(KEY_GLASS_TINT_SCRIM, restoredGlass.tintScrim)
            putFloat(KEY_GLASS_ACCENT_GLOW, restoredGlass.accentGlow)
            putFloat(KEY_GLASS_EDGE_FALLOFF, restoredGlass.edgeFalloff)
            putFloat(KEY_GLASS_LENS_ZOOM, restoredGlass.lensZoom)
            putFloat(KEY_GLASS_REFRACTION_CURVE, restoredGlass.refractionCurve)
            putFloat(KEY_GLASS_DISPERSION, restoredGlass.dispersion)
            commit()
        }
    }

    /**
     * Erases all locally persisted app preferences (language, theme, lock, optics, sync metadata, flags)
     * synchronously so zero user configuration remains on device after sign-out.
     */
    fun clearAllPreferences() {
        prefs.edit().clear().commit()
    }
}
