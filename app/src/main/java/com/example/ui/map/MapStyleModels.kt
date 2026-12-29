package com.example.ui.map

import android.os.Build
import com.example.data.model.Individual

enum class MapVisualTheme {
    OBSIDIAN_DARK,
    CLASSIC_LIGHT
}

enum class HeatmapDisplayMode {
    HYBRID,
    HEATMAP_GLOW,
    CLUSTER_PINS
}

data class MappedStrikePoint(
    val key: String,
    val individualId: Long,
    val individualName: String,
    val individualType: String,
    val boost: Double,
    val strikeCount: Int,
    val lat: Double,
    val lng: Double,
    val placeName: String,
    val isFirstStrike: Boolean,
    val eventId: Long? = null,
    val date: String = "",
    val weight: Double = 1.0,
    val regionName: String = ""
)

data class FirstStrikeHotspot(
    val id: String,
    val lat: Double,
    val lng: Double,
    val placeName: String,
    val individuals: List<Individual>,
    val heatScore: Double = 0.0,
    val points: List<MappedStrikePoint> = emptyList(),
    val hasFirstStrikes: Boolean = true,
    val hasRoutineStrikes: Boolean = false,
    val firstStrikeCount: Int = 0,
    val routineStrikeCount: Int = 0,
    val regionName: String = ""
)

data class HottestRegionTarget(
    val lat: Double,
    val lng: Double,
    val placeName: String,
    val heatScore: Double,
    val recommendedZoom: Double,
    val peopleCount: Int
)

fun isRobolectricRuntime(): Boolean {
    val fingerprint = Build.FINGERPRINT ?: ""
    val hardware = Build.HARDWARE ?: ""
    val product = Build.PRODUCT ?: ""
    return fingerprint.contains("robolectric", ignoreCase = true) ||
        hardware.contains("robolectric", ignoreCase = true) ||
        product.contains("robolectric", ignoreCase = true)
}
