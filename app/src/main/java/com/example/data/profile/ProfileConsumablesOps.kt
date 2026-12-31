package com.example.data.profile

import android.content.Context
import com.example.data.local.safeGetLong
import com.example.data.roadmap.RoadmapManager
import com.example.data.withStateLock

// POTIONS INVENTORY & USE

internal fun ProfileManager.grantPotionImpl(
    context: Context,
    type: PotionType,
    qty: Int = 1,
    notifyRoadmapTask: Boolean = true
) = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    when (type) {
        PotionType.PULSE_ELIXIR -> {
            val newCount = (_pulseElixirCount.value + qty).coerceAtMost(3)
            _pulseElixirCount.value = newCount
            prefs.edit().putInt(KEY_POTION_PULSE_ELIXIR, newCount).apply()
        }
        PotionType.SHADOW_GRIP_SERUM -> {
            val newCount = (_shadowSerumCount.value + qty).coerceAtMost(3)
            _shadowSerumCount.value = newCount
            prefs.edit().putInt(KEY_POTION_SHADOW_SERUM, newCount).apply()
        }
        PotionType.GABRIEL_PURITY_DROPLET -> {
            // Instantly auto-activates upon receipt (stacks duration by quantity)!
            activateGabrielDroplet(context, qty = qty, notifyRoadmapTask = notifyRoadmapTask)
        }
        PotionType.ABSOLUTE_CRYO_INFUSION -> {
            val newCount = (_cryoInfusionCount.value + qty).coerceAtMost(3)
            _cryoInfusionCount.value = newCount
            val now = System.currentTimeMillis()
            val existingAutoAt = prefs.safeGetLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, 0L)
            prefs.edit().apply {
                putInt(KEY_POTION_CRYO_INFUSION, newCount)
                if (newCount > 0 && existingAutoAt <= 0L) {
                    putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, now + CRYO_AUTO_TRIGGER_DELAY_MILLIS)
                }
                apply()
            }
        }
        PotionType.ETERNAL_REBIRTH_ELIXIR -> {
            val newCount = (_eternalRebirthCount.value + qty).coerceAtMost(3)
            _eternalRebirthCount.value = newCount
            prefs.edit().putInt(KEY_POTION_ETERNAL_REBIRTH, newCount).apply()
        }
    }
}

internal fun ProfileManager.usePulseElixirImpl(context: Context): Boolean = withStateLock {
    init(context)
    if (_pulseElixirCount.value <= 0) return@withStateLock false
    val newCount = _pulseElixirCount.value - 1
    val stackedUses = _pulseElixirUsesLeft.value.coerceAtLeast(0) + 3
    _pulseElixirCount.value = newCount
    _pulseElixirUsesLeft.value = stackedUses
    getPrefs(context).edit()
        .putInt(KEY_POTION_PULSE_ELIXIR, newCount)
        .putInt(KEY_PULSE_ELIXIR_USES_LEFT, stackedUses)
        .apply()
    RoadmapManager.onActionOccurred(context, "POTION")
    true
}

/**
 * Checks if Pulse Elixir is active for Deflame. Consumes 1 use and returns +5.0 bonus.
 */
internal fun ProfileManager.consumePulseElixirUseIfActiveImpl(context: Context): Double = withStateLock {
    init(context)
    if (_pulseElixirUsesLeft.value > 0) {
        val left = _pulseElixirUsesLeft.value - 1
        _pulseElixirUsesLeft.value = left
        getPrefs(context).edit().putInt(KEY_PULSE_ELIXIR_USES_LEFT, left).apply()
        return@withStateLock 5.0
    }
    0.0
}

internal fun ProfileManager.useShadowSerumImpl(context: Context): Boolean = withStateLock {
    init(context)
    if (_shadowSerumCount.value <= 0) return@withStateLock false
    val newCount = _shadowSerumCount.value - 1
    val now = System.currentTimeMillis()
    val base = maxOf(now, _shadowSerumExpiresAt.value ?: now)
    val exp = base + 3L * 24L * 3600L * 1000L
    _shadowSerumCount.value = newCount
    _shadowSerumExpiresAt.value = exp
    getPrefs(context).edit()
        .putInt(KEY_POTION_SHADOW_SERUM, newCount)
        .putLong(KEY_SHADOW_SERUM_EXPIRES_AT, exp)
        .apply()
    RoadmapManager.onActionOccurred(context, "POTION")
    true
}

internal fun ProfileManager.isShadowSerumActiveImpl(): Boolean {
    val exp = _shadowSerumExpiresAt.value ?: return false
    return System.currentTimeMillis() < exp
}

internal fun ProfileManager.activateGabrielDropletImpl(
    context: Context,
    qty: Int = 1,
    notifyRoadmapTask: Boolean = true
) = withStateLock {
    init(context)
    val safeQty = qty.coerceAtLeast(1)
    val now = System.currentTimeMillis()
    val base = maxOf(now, _gabrielDropletExpiresAt.value ?: now)
    val exp = base + (safeQty * 7L * 24L * 3600L * 1000L)
    _gabrielDropletExpiresAt.value = exp
    getPrefs(context).edit()
        .putLong(KEY_GABRIEL_DROPLET_EXPIRES_AT, exp)
        .apply()
    if (notifyRoadmapTask) {
        RoadmapManager.onActionOccurred(context, "POTION")
    }
}

internal fun ProfileManager.isGabrielDropletActiveImpl(): Boolean {
    val exp = _gabrielDropletExpiresAt.value ?: return false
    return System.currentTimeMillis() < exp
}

internal fun ProfileManager.useCryoInfusionImpl(context: Context): Boolean = withStateLock {
    init(context)
    if (_cryoInfusionCount.value <= 0) return@withStateLock false
    val newCount = _cryoInfusionCount.value - 1
    _cryoInfusionCount.value = newCount
    _hasCryoBuffArmed.value = true
    val now = System.currentTimeMillis()
    getPrefs(context).edit().apply {
        putInt(KEY_POTION_CRYO_INFUSION, newCount)
        putBoolean(KEY_HAS_CRYO_BUFF_ARMED, true)
        if (newCount > 0) {
            putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, now + CRYO_AUTO_TRIGGER_DELAY_MILLIS)
        } else {
            remove(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT)
        }
        apply()
    }
    RoadmapManager.onActionOccurred(context, "POTION")
    recordGlacialControlAction(context)
    true
}

internal fun ProfileManager.consumeCryoBuffIfArmedImpl(context: Context): Double = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    checkAndAutoArmCryoIfExpired(prefs, System.currentTimeMillis())
    if (_hasCryoBuffArmed.value) {
        _hasCryoBuffArmed.value = false
        prefs.edit().putBoolean(KEY_HAS_CRYO_BUFF_ARMED, false).apply()
        return@withStateLock 100.0
    }
    0.0
}

internal fun ProfileManager.useEternalRebirthImpl(context: Context): Boolean = withStateLock {
    init(context)
    if (_eternalRebirthCount.value <= 0) return@withStateLock false
    val newCount = _eternalRebirthCount.value - 1
    _eternalRebirthCount.value = newCount
    _hasRebirthImmunity.value = true
    val editor = getPrefs(context).edit()
        .putInt(KEY_POTION_ETERNAL_REBIRTH, newCount)
        .putBoolean(KEY_HAS_REBIRTH_ACTIVE, true)
        .putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false)
    if (_titleRegrindTargets.value.containsKey(50)) {
        val updated = _titleRegrindTargets.value.toMutableMap().apply { remove(50) }
        _titleRegrindTargets.value = updated
        editor.putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updated).toString())
    }
    editor.apply()
    unlockTitle(context, 50) // Unlock Gary Master
    unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN)
    RoadmapManager.onActionOccurred(context, "POTION")
    RoadmapManager.evaluateMilestoneFeats(context, hasRebirthImmunity = true)
    true
}

// SKIP KEYS INVENTORY (Cap: 30 keys per type)

internal fun ProfileManager.grantSkipKeysImpl(context: Context, type: SkipKeyType, qty: Int = 1) = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    when (type) {
        SkipKeyType.WOODEN -> {
            val count = (_woodenKeysCount.value + qty).coerceAtMost(30)
            _woodenKeysCount.value = count
            prefs.edit().putInt(KEY_KEYS_WOODEN, count).apply()
        }
        SkipKeyType.BRONZE -> {
            val count = (_bronzeKeysCount.value + qty).coerceAtMost(30)
            _bronzeKeysCount.value = count
            prefs.edit().putInt(KEY_KEYS_BRONZE, count).apply()
        }
        SkipKeyType.SILVER -> {
            val count = (_silverKeysCount.value + qty).coerceAtMost(30)
            _silverKeysCount.value = count
            prefs.edit().putInt(KEY_KEYS_SILVER, count).apply()
        }
    }
}

internal fun ProfileManager.consumeSkipKeyImpl(context: Context, type: SkipKeyType): Boolean = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    when (type) {
        SkipKeyType.WOODEN -> {
            if (_woodenKeysCount.value > 0) {
                val count = _woodenKeysCount.value - 1
                _woodenKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_WOODEN, count).apply()
                true
            } else false
        }
        SkipKeyType.BRONZE -> {
            if (_bronzeKeysCount.value > 0) {
                val count = _bronzeKeysCount.value - 1
                _bronzeKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_BRONZE, count).apply()
                true
            } else false
        }
        SkipKeyType.SILVER -> {
            if (_silverKeysCount.value > 0) {
                val count = _silverKeysCount.value - 1
                _silverKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_SILVER, count).apply()
                true
            } else false
        }
    }
}

internal fun ProfileManager.resetSkipKeysToZeroImpl(context: Context) = withStateLock {
    init(context)
    _woodenKeysCount.value = 0
    _bronzeKeysCount.value = 0
    _silverKeysCount.value = 0
    getPrefs(context).edit()
        .putInt(KEY_KEYS_WOODEN, 0)
        .putInt(KEY_KEYS_BRONZE, 0)
        .putInt(KEY_KEYS_SILVER, 0)
        .apply()
}
