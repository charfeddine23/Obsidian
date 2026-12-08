package com.example.data

/**
 * Single reentrant synchronization monitor shared across FlameManager, ProfileManager,
 * RoadmapManager, and XpCalculationEngine. Replacing distinct per-object @Synchronized
 * monitors eliminates AB-BA cross-singleton deadlocks while preserving mutual exclusion.
 */
object StateSyncLock {
    val LOCK: Any = Any()
}

inline fun <T> withStateLock(block: () -> T): T = synchronized(StateSyncLock.LOCK) {
    block()
}
