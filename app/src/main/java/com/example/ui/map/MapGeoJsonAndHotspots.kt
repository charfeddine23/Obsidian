package com.example.ui.map

import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

internal fun MapStyleHelper.pointHeatWeightImpl(person: Individual): Double {
    return (1.0 + (person.strikeCount.coerceAtLeast(1) * 0.15)).coerceAtMost(4.0)
}

internal fun MapStyleHelper.eventHeatWeightImpl(event: StrikeEvent, person: Individual?): Double {
    val base = if (event.isFirstStrike) 1.25 else 0.85
    val countBoost = event.count.coerceAtLeast(1) * 0.18
    val personBoost = ((person?.strikeCount ?: 0) * 0.05)
    return (base + countBoost + personBoost).coerceAtMost(4.0)
}

internal fun MapStyleHelper.collectAllMappedPointsImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
): List<MappedStrikePoint> {
    val byId = individuals.associateBy { it.id }
    val result = mutableListOf<MappedStrikePoint>()
    val mappedEvents = strikeEvents.filter { it.hasLocation }

    for (event in mappedEvents) {
        val lat = event.lat ?: continue
        val lng = event.lng ?: continue
        val person = byId[event.individualId]
        result.add(
            MappedStrikePoint(
                key = "ev_${event.id}",
                individualId = event.individualId,
                individualName = person?.fullName ?: event.individualName,
                individualType = person?.type ?: "M",
                boost = person?.boost ?: 0.0,
                strikeCount = event.count.coerceAtLeast(1),
                lat = lat,
                lng = lng,
                placeName = event.placeName,
                isFirstStrike = event.isFirstStrike,
                eventId = event.id,
                date = event.date,
                weight = eventHeatWeight(event, person),
                regionName = event.regionName
            )
        )
    }

    for (person in individuals) {
        if (!person.hasFirstStrikeLocation) continue
        val pLat = person.firstStrikeLat ?: continue
        val pLng = person.firstStrikeLng ?: continue
        val alreadyInEvents = mappedEvents.any { ev ->
            ev.individualId == person.id &&
                ev.isFirstStrike &&
                abs((ev.lat ?: 0.0) - pLat) <= 0.0005 &&
                abs((ev.lng ?: 0.0) - pLng) <= 0.0005
        }
        if (!alreadyInEvents) {
            result.add(
                MappedStrikePoint(
                    key = "ind_${person.id}",
                    individualId = person.id,
                    individualName = person.fullName,
                    individualType = person.type,
                    boost = person.boost,
                    strikeCount = person.strikeCount.coerceAtLeast(1),
                    lat = pLat,
                    lng = pLng,
                    placeName = person.firstStrikePlaceName,
                    isFirstStrike = true,
                    eventId = null,
                    date = "",
                    weight = pointHeatWeight(person)
                )
            )
        }
    }
    return result
}

internal fun MapStyleHelper.buildFirstStrikeGeoJsonImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
): String {
    val points = collectAllMappedPoints(individuals, strikeEvents).filter { it.isFirstStrike }
    return buildGeoJsonFromPointsImpl(points)
}

internal fun MapStyleHelper.buildRoutineStrikeGeoJsonImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
): String {
    val points = collectAllMappedPoints(individuals, strikeEvents).filter { !it.isFirstStrike }
    return buildGeoJsonFromPointsImpl(points)
}

internal fun MapStyleHelper.buildRoutineHotspotClusterGeoJsonImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
): String {
    val hotspots = groupHotspots(individuals, strikeEvents).filter { it.hasRoutineStrikes }
    val features = JSONArray()
    for (hs in hotspots) {
        if (!hs.lat.isFinite() || !hs.lng.isFinite()) continue
        if (hs.lat !in -90.0..90.0 || hs.lng !in -180.0..180.0) continue

        val feature = JSONObject().apply {
            put("type", "Feature")
            put("geometry", JSONObject().apply {
                put("type", "Point")
                put("coordinates", JSONArray().apply {
                    put(hs.lng)
                    put(hs.lat)
                })
            })
            put("properties", JSONObject().apply {
                put("hotspotId", hs.id)
                put("placeName", hs.placeName)
                put("heatScore", hs.heatScore)
                put("routineStrikeCount", hs.routineStrikeCount)
            })
        }
        features.put(feature)
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

internal fun buildGeoJsonFromPointsImpl(points: List<MappedStrikePoint>): String {
    val features = JSONArray()
    for (pt in points) {
        val lat = pt.lat
        val lng = pt.lng
        if (!lat.isFinite() || !lng.isFinite()) continue
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue

        val geometry = JSONObject().apply {
            put("type", "Point")
            put("coordinates", JSONArray().apply {
                put(lng)
                put(lat)
            })
        }
        val properties = JSONObject().apply {
            put("key", pt.key)
            put("id", pt.individualId)
            put("eventId", pt.eventId ?: -1L)
            put("name", pt.individualName)
            put("type", pt.individualType)
            put("boost", pt.boost)
            put("strikeCount", pt.strikeCount)
            put("placeName", pt.placeName)
            put("isFirstStrike", pt.isFirstStrike)
            put("date", pt.date)
            put("weight", pt.weight)
            put("lat", pt.lat)
            put("lng", pt.lng)
        }
        val feature = JSONObject().apply {
            put("type", "Feature")
            put("geometry", geometry)
            put("properties", properties)
        }
        features.put(feature)
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

internal fun buildUserLocationGeoJsonImpl(lat: Double?, lng: Double?): String {
    val features = JSONArray()
    if (lat != null && lng != null && lat.isFinite() && lng.isFinite()) {
        val feature = JSONObject().apply {
            put("type", "Feature")
            put("geometry", JSONObject().apply {
                put("type", "Point")
                put("coordinates", JSONArray().apply {
                    put(lng)
                    put(lat)
                })
            })
            put("properties", JSONObject())
        }
        features.put(feature)
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

internal fun MapStyleHelper.groupHotspotsImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>,
    thresholdDegrees: Double = 0.018
): List<FirstStrikeHotspot> {
    val points = collectAllMappedPoints(individuals, strikeEvents)
    if (points.isEmpty()) return emptyList()

    val byId = individuals.associateBy { it.id }
    val clusters = mutableListOf<MutableList<MappedStrikePoint>>()
    for (pt in points) {
        val ptRegion = pt.regionName.trim()
        val existing = if (ptRegion.isNotBlank()) {
            clusters.firstOrNull { cluster ->
                cluster.any { it.regionName.trim().equals(ptRegion, ignoreCase = true) }
            }
        } else {
            clusters.firstOrNull { cluster ->
                val hasNamedRegion = cluster.any { it.regionName.trim().isNotBlank() }
                if (hasNamedRegion) {
                    false
                } else {
                    val anchor = cluster.first()
                    abs(pt.lat - anchor.lat) <= thresholdDegrees && abs(pt.lng - anchor.lng) <= thresholdDegrees
                }
            }
        }
        if (existing != null) {
            existing.add(pt)
        } else {
            clusters.add(mutableListOf(pt))
        }
    }

    return clusters.mapIndexed { idx, group ->
        val avgLat = group.map { it.lat }.average()
        val avgLng = group.map { it.lng }.average()
        val dominantRegion = group
            .map { it.regionName.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val rawPlace = group.firstOrNull { it.placeName.isNotBlank() }?.placeName
            ?: String.format(java.util.Locale.US, "%.4f, %.4f", avgLat, avgLng)
        val place = if (dominantRegion.isNotBlank()) dominantRegion else rawPlace
        val totalHeat = group.sumOf { it.weight }
        val uniquePeople = group.mapNotNull { pt ->
            byId[pt.individualId] ?: Individual(
                id = pt.individualId,
                fullName = pt.individualName,
                type = pt.individualType,
                length = 0.0,
                width = 0.0,
                size = 0.0,
                sScore = 0.0,
                fScore = 0.0,
                cScore = 0.0,
                boost = pt.boost,
                strikeCount = pt.strikeCount,
                firstStrikeLat = pt.lat,
                firstStrikeLng = pt.lng,
                firstStrikePlaceName = pt.placeName
            )
        }.distinctBy { it.id }.sortedByDescending { it.boost }
        val firstCount = group.count { it.isFirstStrike }
        val routineCount = group.count { !it.isFirstStrike }
        val leadId = group.first().individualId

        FirstStrikeHotspot(
            id = "hotspot_${idx}_${leadId}",
            lat = avgLat,
            lng = avgLng,
            placeName = place,
            individuals = uniquePeople,
            heatScore = totalHeat,
            points = group,
            hasFirstStrikes = firstCount > 0,
            hasRoutineStrikes = routineCount > 0,
            firstStrikeCount = firstCount,
            routineStrikeCount = routineCount,
            regionName = dominantRegion
        )
    }.sortedWith(
        compareByDescending<FirstStrikeHotspot> { it.heatScore }
            .thenByDescending { it.individuals.size }
            .thenByDescending { it.individuals.sumOf { person -> person.strikeCount } }
            .thenByDescending { it.individuals.sumOf { person -> person.boost } }
    )
}

internal fun MapStyleHelper.findHottestRegionImpl(
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>,
    regionRadiusDegrees: Double = 0.08
): HottestRegionTarget? {
    val points = collectAllMappedPoints(individuals, strikeEvents).filter {
        it.lat.isFinite() && it.lng.isFinite() &&
            it.lat in -90.0..90.0 && it.lng in -180.0..180.0
    }
    if (points.isEmpty()) return null

    val radiusSq = regionRadiusDegrees * regionRadiusDegrees
    var bestCluster: List<MappedStrikePoint> = emptyList()
    var bestHeat = -1.0
    var bestStrikes = -1
    var bestBoost = -1.0

    for (anchor in points) {
        val neighbors = points.filter { candidate ->
            val dLat = candidate.lat - anchor.lat
            val dLng = candidate.lng - anchor.lng
            (dLat * dLat + dLng * dLng) <= radiusSq
        }
        val heat = neighbors.sumOf { it.weight }
        val strikes = neighbors.distinctBy { it.individualId }.sumOf { it.strikeCount }
        val boost = neighbors.distinctBy { it.individualId }.sumOf { it.boost }
        val distinctCount = neighbors.distinctBy { it.individualId }.size
        val bestDistinctCount = bestCluster.distinctBy { it.individualId }.size
        val isBetter = heat > bestHeat + 1e-6 ||
            (abs(heat - bestHeat) <= 1e-6 && distinctCount > bestDistinctCount) ||
            (abs(heat - bestHeat) <= 1e-6 && distinctCount == bestDistinctCount && strikes > bestStrikes) ||
            (abs(heat - bestHeat) <= 1e-6 && distinctCount == bestDistinctCount && strikes == bestStrikes && boost > bestBoost)
        if (isBetter) {
            bestCluster = neighbors
            bestHeat = heat
            bestStrikes = strikes
            bestBoost = boost
        }
    }

    if (bestCluster.isEmpty()) return null

    var weightedLatSum = 0.0
    var weightedLngSum = 0.0
    var weightTotal = 0.0
    for (pt in bestCluster) {
        weightedLatSum += pt.lat * pt.weight
        weightedLngSum += pt.lng * pt.weight
        weightTotal += pt.weight
    }
    val centerLat = weightedLatSum / weightTotal.coerceAtLeast(1e-6)
    val centerLng = weightedLngSum / weightTotal.coerceAtLeast(1e-6)

    val maxSpreadDeg = bestCluster.maxOf { pt ->
        val dLat = pt.lat - centerLat
        val dLng = pt.lng - centerLng
        kotlin.math.hypot(dLat, dLng)
    }
    val recommendedZoom = when {
        maxSpreadDeg <= 0.015 -> 13.2
        maxSpreadDeg <= 0.045 -> 12.4
        else -> 11.8
    }

    val namedLeader = bestCluster
        .filter { it.placeName.isNotBlank() }
        .maxByOrNull { it.weight }
    val placeLabel = namedLeader?.placeName
        ?: String.format(java.util.Locale.US, "%.4f, %.4f", centerLat, centerLng)

    return HottestRegionTarget(
        lat = centerLat,
        lng = centerLng,
        placeName = placeLabel,
        heatScore = bestHeat,
        recommendedZoom = recommendedZoom,
        peopleCount = bestCluster.distinctBy { it.individualId }.size
    )
}

internal fun findNearestHotspotImpl(
    tapLat: Double,
    tapLng: Double,
    hotspots: List<FirstStrikeHotspot>,
    zoomLevel: Double
): FirstStrikeHotspot? {
    if (hotspots.isEmpty()) return null
    val hitRadiusDeg = when {
        zoomLevel >= 15.0 -> 0.008
        zoomLevel >= 12.0 -> 0.025
        zoomLevel >= 9.0 -> 0.12
        zoomLevel >= 6.0 -> 0.55
        else -> 1.6
    }
    return hotspots
        .map { hotspot ->
            val dLat = hotspot.lat - tapLat
            val dLng = hotspot.lng - tapLng
            hotspot to (dLat * dLat + dLng * dLng)
        }
        .filter { (_, distSq) -> distSq <= hitRadiusDeg * hitRadiusDeg }
        .minByOrNull { it.second }
        ?.first
}

internal fun findNearestStrikePointImpl(
    tapLat: Double,
    tapLng: Double,
    points: List<MappedStrikePoint>,
    zoomLevel: Double
): MappedStrikePoint? {
    if (points.isEmpty()) return null
    val hitRadiusDeg = when {
        zoomLevel >= 18.0 -> 0.0018
        zoomLevel >= 15.0 -> 0.0065
        zoomLevel >= 12.0 -> 0.022
        zoomLevel >= 9.0 -> 0.11
        zoomLevel >= 6.0 -> 0.50
        else -> 1.5
    }
    return points
        .map { pt ->
            val dLat = pt.lat - tapLat
            val dLng = pt.lng - tapLng
            pt to (dLat * dLat + dLng * dLng)
        }
        .filter { (_, distSq) -> distSq <= hitRadiusDeg * hitRadiusDeg }
        .minWithOrNull(
            compareBy<Pair<MappedStrikePoint, Double>> { it.second }
                .thenByDescending { it.first.isFirstStrike }
                .thenByDescending { it.first.weight }
        )
        ?.first
}
