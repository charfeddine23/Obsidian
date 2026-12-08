package com.example.data.local

import android.content.SharedPreferences

/**
 * Type-safe SharedPreferences readers that catch [ClassCastException] when upgrading
 * across builds where a preference key changed primitive type (e.g., Int -> Long, String -> Int,
 * Float <-> Double), coerce compatible values where possible, self-heal storage, and return
 * [defaultValue] instead of crashing on startup.
 */
fun SharedPreferences.safeGetBoolean(key: String, defaultValue: Boolean): Boolean {
    return try {
        getBoolean(key, defaultValue)
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is Boolean -> raw
            is Number -> raw.toInt() != 0
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> defaultValue
            }
            else -> defaultValue
        }
        edit().putBoolean(key, coerced).apply()
        coerced
    }
}

fun SharedPreferences.safeGetInt(key: String, defaultValue: Int): Int {
    return try {
        getInt(key, defaultValue)
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: defaultValue
            is Boolean -> if (raw) 1 else 0
            else -> defaultValue
        }
        edit().putInt(key, coerced).apply()
        coerced
    }
}

fun SharedPreferences.safeGetLong(key: String, defaultValue: Long): Long {
    return try {
        getLong(key, defaultValue)
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: defaultValue
            else -> defaultValue
        }
        edit().putLong(key, coerced).apply()
        coerced
    }
}

fun SharedPreferences.safeGetFloat(key: String, defaultValue: Float): Float {
    return try {
        val value = getFloat(key, defaultValue)
        if (value.isFinite()) value else defaultValue
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is Number -> raw.toFloat().let { if (it.isFinite()) it else defaultValue }
            is String -> raw.trim().toFloatOrNull()?.takeIf { it.isFinite() } ?: defaultValue
            else -> defaultValue
        }
        edit().putFloat(key, coerced).apply()
        coerced
    }
}

fun SharedPreferences.safeGetString(key: String, defaultValue: String?): String? {
    return try {
        getString(key, defaultValue)
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> defaultValue
        }
        if (coerced != null) {
            edit().putString(key, coerced).apply()
        } else {
            edit().remove(key).apply()
        }
        coerced
    }
}

fun SharedPreferences.safeGetStringSet(key: String, defaultValue: Set<String>?): Set<String>? {
    return try {
        getStringSet(key, defaultValue)?.toSet()
    } catch (_: ClassCastException) {
        val raw = all[key]
        val coerced = when (raw) {
            is Set<*> -> raw.mapNotNull { it?.toString() }.toSet()
            is String -> raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            else -> defaultValue?.toSet()
        }
        if (coerced != null) {
            edit().putStringSet(key, coerced).apply()
        } else {
            edit().remove(key).apply()
        }
        coerced
    }
}
