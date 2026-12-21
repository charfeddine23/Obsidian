package com.example.data.profile

import android.content.Context
import com.example.ui.components.StrikerDossierBackground
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Persists each striker's manually selected dynamic dossier background locally on the device
 * and supports full cloud/backup snapshot export, restore, and sign-out wipe so choices sync
 * across devices without leaking between accounts.
 */
object StrikerDossierBackgroundPrefs {
    private const val PREFS_NAME = "strikepulse_dossier_bg_prefs"
    private const val KEY_PREFIX = "dossier_bg_"

    private val lock = Any()
    private val _selections = MutableStateFlow<Map<Long, StrikerDossierBackground>>(emptyMap())
    val selections: StateFlow<Map<Long, StrikerDossierBackground>> = _selections.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val appCtx = context.applicationContext ?: context
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val map = mutableMapOf<Long, StrikerDossierBackground>()
            prefs.all.forEach { (key, value) ->
                if (key.startsWith(KEY_PREFIX) && value is String) {
                    val id = key.removePrefix(KEY_PREFIX).toLongOrNull()
                    val bg = runCatching { StrikerDossierBackground.valueOf(value) }.getOrNull()
                    if (id != null && bg != null) {
                        map[id] = bg
                    }
                }
            }
            _selections.value = map
            loaded = true
        }
    }

    fun getSelection(context: Context, individualId: Long): StrikerDossierBackground? {
        ensureLoaded(context)
        return _selections.value[individualId]
    }

    fun setSelection(context: Context, individualId: Long, background: StrikerDossierBackground?) {
        ensureLoaded(context)
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(lock) {
            val editor = prefs.edit()
            val updated = _selections.value.toMutableMap()
            if (background == null) {
                editor.remove("$KEY_PREFIX$individualId")
                updated.remove(individualId)
            } else {
                editor.putString("$KEY_PREFIX$individualId", background.name)
                updated[individualId] = background
            }
            editor.apply()
            _selections.value = updated
        }
    }

    fun exportSnapshot(context: Context): JSONObject {
        ensureLoaded(context)
        return synchronized(lock) {
            JSONObject().apply {
                _selections.value.forEach { (id, bg) ->
                    put(id.toString(), bg.name)
                }
            }
        }
    }

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean = true) {
        ensureLoaded(context)
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(lock) {
            val merged = if (replaceExisting) {
                mutableMapOf()
            } else {
                _selections.value.toMutableMap()
            }
            val keys = json.keys()
            while (keys.hasNext()) {
                val rawId = keys.next()
                val id = rawId.toLongOrNull() ?: continue
                val rawBg = json.optString(rawId, "")
                val bg = runCatching { StrikerDossierBackground.valueOf(rawBg) }.getOrNull() ?: continue
                if (replaceExisting || id !in merged) {
                    merged[id] = bg
                }
            }
            val editor = prefs.edit()
            if (replaceExisting) {
                editor.clear()
            }
            merged.forEach { (id, bg) ->
                editor.putString("$KEY_PREFIX$id", bg.name)
            }
            editor.commit()
            _selections.value = merged
            loaded = true
        }
    }

    fun clearForOfflineState(context: Context) {
        val appCtx = context.applicationContext ?: context
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(lock) {
            prefs.edit().clear().commit()
            _selections.value = emptyMap()
            loaded = true
        }
    }

    /**
     * Resolves the effective background for [individualId] given its [unlockedBackgrounds]
     * (expected sorted highest-prestige first). Honors a persisted manual choice whenever
     * that background is still unlocked; otherwise falls back to the highest unlocked one.
     */
    fun resolveActive(
        unlockedBackgrounds: List<StrikerDossierBackground>,
        manualSelection: StrikerDossierBackground?
    ): StrikerDossierBackground? {
        if (unlockedBackgrounds.isEmpty()) return null
        return manualSelection?.takeIf { it in unlockedBackgrounds } ?: unlockedBackgrounds.first()
    }
}
