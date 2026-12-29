package com.example.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.DisplayMetrics
import android.util.Log
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.offline.OfflineManager
import java.util.WeakHashMap
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

object MapStyleHelper {

    const val OPEN_FREE_MAP_LIBERTY_STYLE_URI = "https://tiles.openfreemap.org/styles/liberty"

    const val FIRST_STRIKE_SOURCE_ID = "obsidian-first-strike-source"
    const val HEATMAP_LAYER_ID = "obsidian-first-strike-heatmap"
    const val FIRST_STRIKE_AURA_LAYER_ID = "obsidian-first-strike-aura"
    const val CIRCLE_LAYER_ID = "obsidian-first-strike-circles"
    const val FIRST_STRIKE_CORE_SPARK_LAYER_ID = "obsidian-first-strike-spark"
    const val SYMBOL_LAYER_ID = "obsidian-first-strike-labels"

    const val ROUTINE_STRIKE_SOURCE_ID = "obsidian-routine-strike-source"
    const val ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID = "obsidian-routine-hotspot-cluster-source"
    const val ROUTINE_HEATMAP_LAYER_ID = "obsidian-routine-strike-heatmap"
    const val ROUTINE_HEAT_OUTER_BLUE_LAYER_ID = "obsidian-routine-heat-vec-blue"
    const val ROUTINE_HEAT_CYAN_LAYER_ID = "obsidian-routine-heat-vec-cyan"
    const val ROUTINE_HEAT_GREEN_LAYER_ID = "obsidian-routine-heat-vec-green"
    const val ROUTINE_HEAT_YELLOW_LAYER_ID = "obsidian-routine-heat-vec-yellow"
    const val ROUTINE_HEAT_RED_LAYER_ID = "obsidian-routine-heat-vec-red"
    const val ROUTINE_HEAT_VECTOR_CORE_LAYER_ID = "obsidian-routine-heat-vector-core"
    const val ROUTINE_LIVE_PULSE_RING_LAYER_ID = "obsidian-routine-strike-pulse-ring"
    const val ROUTINE_HALO_LAYER_ID = "obsidian-routine-strike-halo-outer"
    const val ROUTINE_INNER_HALO_LAYER_ID = "obsidian-routine-strike-halo-inner"
    const val ROUTINE_CIRCLE_LAYER_ID = "obsidian-routine-strike-circles"
    const val ROUTINE_SYMBOL_LAYER_ID = "obsidian-routine-strike-labels"

    const val HEAT_SPRITE_BLUE_ID = "obsidian-heat-sprite-blue"
    const val HEAT_SPRITE_CYAN_ID = "obsidian-heat-sprite-cyan"
    const val HEAT_SPRITE_GREEN_ID = "obsidian-heat-sprite-green"
    const val HEAT_SPRITE_YELLOW_ID = "obsidian-heat-sprite-yellow"
    const val HEAT_SPRITE_RED_ID = "obsidian-heat-sprite-red"
    const val HEAT_SPRITE_SIZE_PX = 768
    const val HEATMAP_ANIMATION_CYCLE_MS = 30_000L
    const val HOTSPOT_ANIMATION_MIN_ZOOM = Double.POSITIVE_INFINITY

    const val USER_LOCATION_SOURCE_ID = "obsidian-user-location-source"
    const val USER_LOCATION_HALO_LAYER_ID = "obsidian-user-location-halo"
    const val USER_LOCATION_CORE_LAYER_ID = "obsidian-user-location-core"

    const val PICKER_PERSON_SOURCE_ID = "obsidian-picker-person-source"
    const val PICKER_PERSON_AURA_LAYER_ID = "obsidian-picker-person-aura"
    const val PICKER_PERSON_FIRST_LAYER_ID = "obsidian-picker-person-first-pins"
    const val PICKER_PERSON_ROUTINE_LAYER_ID = "obsidian-picker-person-routine-pins"
    const val PICKER_PERSON_SPARK_LAYER_ID = "obsidian-picker-person-sparks"
    const val PICKER_PERSON_LABEL_LAYER_ID = "obsidian-picker-person-labels"

    const val BUILDINGS_3D_LAYER_ID = "obsidian-3d-buildings"

    // Default camera overview (used only when no first-strike locations exist yet)
    val DEFAULT_CENTER = LatLng(32.5, 4.0)
    const val DEFAULT_ZOOM = 4.2

    // Obsidian Dark Mode Palette
    internal val DARK_LAND_PRIMARY = AndroidColor.parseColor("#0F172A")
    internal val DARK_LAND_SECONDARY = AndroidColor.parseColor("#17263C")
    internal val DARK_WATER = AndroidColor.parseColor("#0E1626")
    internal val DARK_PARK = AndroidColor.parseColor("#18332E")
    internal val DARK_HIGHWAY_FILL = AndroidColor.parseColor("#38414E")
    internal val DARK_HIGHWAY_CASING_MAJOR = AndroidColor.parseColor("#D97706")
    internal val DARK_HIGHWAY_CASING_SECONDARY = AndroidColor.parseColor("#64748B")
    internal val DARK_LOCAL_ROAD = AndroidColor.parseColor("#2C3646")
    internal val DARK_BUILDING_FLAT = AndroidColor.parseColor("#162238")
    internal val DARK_BUILDING_3D = AndroidColor.parseColor("#1E293B")
    internal val DARK_LABEL_TEXT = AndroidColor.parseColor("#E2E8F0")
    internal val DARK_LABEL_HALO = AndroidColor.parseColor("#0F172A")

    // Classic Light Mode Palette
    internal val LIGHT_LAND = AndroidColor.parseColor("#F8F9FA")
    internal val LIGHT_WATER = AndroidColor.parseColor("#AADAFF")
    internal val LIGHT_PARK = AndroidColor.parseColor("#CEEAD6")
    internal val LIGHT_HIGHWAY_FILL = AndroidColor.parseColor("#FCD34D")
    internal val LIGHT_HIGHWAY_CASING = AndroidColor.parseColor("#F59E0B")
    internal val LIGHT_LOCAL_ROAD = AndroidColor.parseColor("#FFFFFF")
    internal val LIGHT_BUILDING_FLAT = AndroidColor.parseColor("#E9ECEF")
    internal val LIGHT_BUILDING_3D = AndroidColor.parseColor("#CBD5E1")
    internal val LIGHT_LABEL_TEXT = AndroidColor.parseColor("#1E293B")
    internal val LIGHT_LABEL_HALO = AndroidColor.parseColor("#FFFFFF")

    private val cachedHeatSprites = arrayOfNulls<Bitmap>(5)
    private val cachedAtlasHeatSprites = arrayOfNulls<Bitmap>(5)
    private val lastAppliedGeoJsonByStyle = WeakHashMap<Style, MutableMap<String, String>>()
    private val cameraAnimatingMaps = WeakHashMap<MapLibreMap, Boolean>()

    fun buildFallbackMapStyleJson(theme: MapVisualTheme): String {
        val bgHex = if (theme == MapVisualTheme.OBSIDIAN_DARK) "#0F172A" else "#F8F9FA"
        return JSONObject().apply {
            put("version", 8)
            put("name", "Obsidian Fallback")
            put("sources", JSONObject())
            put("layers", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "background")
                    put("type", "background")
                    put("paint", JSONObject().apply {
                        put("background-color", bgHex)
                    })
                })
            })
        }.toString()
    }

    internal fun shouldUpdateGeoJsonSource(style: Style, sourceId: String, geoJson: String): Boolean {
        synchronized(lastAppliedGeoJsonByStyle) {
            val perSource = lastAppliedGeoJsonByStyle.getOrPut(style) { mutableMapOf() }
            if (perSource[sourceId] == geoJson) return false
            perSource[sourceId] = geoJson
            return true
        }
    }

    internal fun recordGeoJsonSourceApplied(style: Style, sourceId: String, geoJson: String) {
        synchronized(lastAppliedGeoJsonByStyle) {
            val perSource = lastAppliedGeoJsonByStyle.getOrPut(style) { mutableMapOf() }
            perSource[sourceId] = geoJson
        }
    }

    fun isProgrammaticCameraAnimating(mapLibreMap: MapLibreMap?): Boolean {
        if (mapLibreMap == null) return false
        return synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] == true }
    }

    fun hasRenderableHotspots(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent> = emptyList()
    ): Boolean = collectAllMappedPoints(individuals, strikeEvents).isNotEmpty()

    /**
     * Triggers an immediate native MapLibre GL repaint and TextureView invalidation.
     */
    fun forceMapRepaint(mapLibreMap: MapLibreMap?, mapView: MapView? = null) {
        try {
            mapLibreMap?.triggerRepaint()
        } catch (e: Exception) {
            Log.w("MapStyleHelper", "Best-effort map repaint skipped", e)
        }
        mapView?.postInvalidateOnAnimation()
    }

    /**
     * Triggers a calm, zero-motion GL repaint after style/source changes without disturbing
     * camera position or zoom (eliminating camera jitter and flight cancellations).
     */
    fun refreshCameraProjectionAfterStyleReady(
        mapLibreMap: MapLibreMap?,
        mapView: MapView? = null
    ) {
        forceMapRepaint(mapLibreMap, mapView)
    }

    internal data class HeatSpriteSpec(
        val bandIndex: Int,
        val imageId: String,
        val layerId: String,
        val scaleRelativeToBlue: Float
    )

    // Carefully proportioned concentric thermal emission ratios so every spectral hue
    // (Royal Blue -> Sky Cyan -> Emerald -> Solar Gold/Tangerine -> Crimson Core) radiates cleanly
    internal val HEAT_SPRITE_BANDS = listOf(
        HeatSpriteSpec(0, HEAT_SPRITE_BLUE_ID, ROUTINE_HEAT_OUTER_BLUE_LAYER_ID, 1.00f),
        HeatSpriteSpec(1, HEAT_SPRITE_CYAN_ID, ROUTINE_HEAT_CYAN_LAYER_ID, 0.76f),
        HeatSpriteSpec(2, HEAT_SPRITE_GREEN_ID, ROUTINE_HEAT_GREEN_LAYER_ID, 0.56f),
        HeatSpriteSpec(3, HEAT_SPRITE_YELLOW_ID, ROUTINE_HEAT_YELLOW_LAYER_ID, 0.39f),
        HeatSpriteSpec(4, HEAT_SPRITE_RED_ID, ROUTINE_HEAT_RED_LAYER_ID, 0.23f)
    )

    /**
     * Generates a 4x-supersampled (768x768 @ DENSITY_XXXHIGH) C2-continuous Gaussian spectral
     * sprite with sub-quantum dithering and zero hard plateau seams or noise speckles.
     */
    internal fun createHeatBandBitmap(bandIndex: Int, sizePx: Int = HEAT_SPRITE_SIZE_PX): Bitmap {
        val safeSize = sizePx.coerceIn(64, 1024)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888).apply {
            density = DisplayMetrics.DENSITY_XXXHIGH
        }
        val pixels = IntArray(safeSize * safeSize)
        val center = (safeSize - 1) * 0.5
        val invRadius = 1.0 / ((safeSize - 1) * 0.5)

        val lutSize = 4096
        val lutR = FloatArray(lutSize + 1)
        val lutG = FloatArray(lutSize + 1)
        val lutB = FloatArray(lutSize + 1)
        val lutA = FloatArray(lutSize + 1)

        fun smoothEdgeWindow(r: Double, fadeStart: Double): Double {
            if (r <= fadeStart) return 1.0
            if (r >= 1.0) return 0.0
            val t = (r - fadeStart) / (1.0 - fadeStart)
            val quintic = t * t * t * (t * (t * 6.0 - 15.0) + 10.0)
            return 1.0 - quintic
        }

        for (i in 0..lutSize) {
            val r = i.toDouble() / lutSize.toDouble()
            when (bandIndex) {
                0 -> {
                    // Wide luminous Sapphire-Royal Blue atmospheric thermal mist (#2563EB -> #3B82F6)
                    val envelope = exp(-3.15 * r * r) * smoothEdgeWindow(r, 0.68)
                    val mix = r.toFloat()
                    lutR[i] = 59f - 22f * mix
                    lutG[i] = 130f - 31f * mix
                    lutB[i] = 246f - 11f * mix
                    lutA[i] = (0.36 * envelope).toFloat()
                }
                1 -> {
                    // Crystalline Aqua-Cyan corona (#22D3EE -> #38BDF8)
                    val envelope = exp(-2.85 * r * r) * smoothEdgeWindow(r, 0.68)
                    val mix = r.toFloat()
                    lutR[i] = 34f + 22f * mix
                    lutG[i] = 211f - 22f * mix
                    lutB[i] = 238f + 10f * mix
                    lutA[i] = (0.44 * envelope).toFloat()
                }
                2 -> {
                    // Radiant Emerald-Lime thermal halo (#4ADE80 -> #22C55E)
                    val envelope = exp(-2.85 * r * r) * smoothEdgeWindow(r, 0.68)
                    val mix = r.toFloat()
                    lutR[i] = 110f - 76f * mix
                    lutG[i] = 238f - 41f * mix
                    lutB[i] = 100f - 6f * mix
                    lutA[i] = (0.56 * envelope).toFloat()
                }
                3 -> {
                    // Solar Gold center blending smoothly into Tangerine-Amber rim (#FDE047 -> #FB923C)
                    val envelope = exp(-2.75 * r * r) * smoothEdgeWindow(r, 0.70)
                    val mix = (r / 0.85).coerceIn(0.0, 1.0).toFloat()
                    lutR[i] = 253f - 2f * mix
                    lutG[i] = 224f - 78f * mix
                    lutB[i] = 71f - 11f * mix
                    lutA[i] = (0.70 * envelope).toFloat()
                }
                else -> {
                    // Vivid Coral-Crimson core (#FF5A4E -> #EF4444) with C2 Gaussian falloff
                    val envelope = exp(-3.00 * r * r) * smoothEdgeWindow(r, 0.72)
                    val mix = (r / 0.85).coerceIn(0.0, 1.0).toFloat()
                    lutR[i] = 255f - 16f * mix
                    lutG[i] = 90f - 22f * mix
                    lutB[i] = 78f - 10f * mix
                    lutA[i] = (0.84 * envelope).toFloat()
                }
            }
        }

        val invRadiusSq = invRadius * invRadius
        for (y in 0 until safeSize) {
            val dy = y - center
            val dySq = dy * dy
            val rowOffset = y * safeSize
            for (x in 0 until safeSize) {
                val dx = x - center
                val distSq = (dx * dx + dySq) * invRadiusSq
                if (distSq >= 1.0) continue

                val r = sqrt(distSq)
                val exactIdx = (r * lutSize).coerceIn(0.0, (lutSize - 1).toDouble())
                val idx0 = exactIdx.toInt()
                val frac = (exactIdx - idx0).toFloat()
                val idx1 = idx0 + 1

                val alphaF = lutA[idx0] + (lutA[idx1] - lutA[idx0]) * frac
                if (alphaF <= 0.0005f) continue

                val rawAlpha = alphaF * 255.0f
                val dither = if (rawAlpha >= 4.0f) {
                    val h1 = ((x * 374761393) xor (y * 668265263)) * 1274126177
                    val h2 = ((x * 224682251) xor (y * 326648991)) * 668265263
                    val u1 = ((h1 ushr 24) and 0xFF) / 255.0f
                    val u2 = ((h2 ushr 24) and 0xFF) / 255.0f
                    (u1 - u2) * 0.35f
                } else {
                    0.0f
                }

                val a = (rawAlpha + dither).roundToInt().coerceIn(0, 255)
                if (a == 0) continue

                val rC = (lutR[idx0] + (lutR[idx1] - lutR[idx0]) * frac).roundToInt().coerceIn(0, 255)
                val gC = (lutG[idx0] + (lutG[idx1] - lutG[idx0]) * frac).roundToInt().coerceIn(0, 255)
                val bC = (lutB[idx0] + (lutB[idx1] - lutB[idx0]) * frac).roundToInt().coerceIn(0, 255)

                pixels[rowOffset + x] = (a shl 24) or (rC shl 16) or (gC shl 8) or bC
            }
        }

        bitmap.setPixels(pixels, 0, safeSize, 0, 0, safeSize, safeSize)
        return bitmap
    }

    private fun getOrCreateHeatBandBitmap(bandIndex: Int): Bitmap {
        val idx = bandIndex.coerceIn(0, 4)
        cachedHeatSprites[idx]?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val created = createHeatBandBitmap(idx, HEAT_SPRITE_SIZE_PX)
        cachedHeatSprites[idx] = created
        return created
    }

    /**
     * Compact 192x192 @ DENSITY_MEDIUM (160dpi) GPU-atlas-safe copy preserving the exact 192dp
     * screen footprint of the 768x768 @ DENSITY_XXXHIGH (640dpi) sprite while fitting 16x smaller
     * into MapLibre's GL texture atlas on all mobile GPUs.
     */
    internal fun getOrCreateAtlasHeatBandBitmap(bandIndex: Int): Bitmap {
        val idx = bandIndex.coerceIn(0, 4)
        cachedAtlasHeatSprites[idx]?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val full = getOrCreateHeatBandBitmap(idx)
        val scaled = Bitmap.createScaledBitmap(full, 192, 192, true).apply {
            density = DisplayMetrics.DENSITY_MEDIUM
        }
        cachedAtlasHeatSprites[idx] = scaled
        return scaled
    }

    fun pointHeatWeight(person: Individual): Double = pointHeatWeightImpl(person)

    fun eventHeatWeight(event: StrikeEvent, person: Individual?): Double = eventHeatWeightImpl(event, person)

    fun collectAllMappedPoints(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ): List<MappedStrikePoint> = collectAllMappedPointsImpl(individuals, strikeEvents)

    fun ensureMapLibreInitialized(context: Context): Boolean {
        if (isRobolectricRuntime()) return false
        return try {
            MapLibre.getInstance(context.applicationContext)
            true
        } catch (e: Throwable) {
            Log.w("MapStyleHelper", "MapLibre initialization unavailable", e)
            false
        }
    }

    fun createHighPrecisionMapView(context: Context): MapView {
        ensureMapLibreInitialized(context)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .pixelRatio(density)
            .textureMode(true)
        return MapView(context, options)
    }

    fun configureHighPrecisionMap(mapLibreMap: MapLibreMap, context: Context) {
        mapLibreMap.setMaxZoomPreference(21.0)
        mapLibreMap.setMinZoomPreference(1.4)
        mapLibreMap.uiSettings.apply {
            isCompassEnabled = false
            isLogoEnabled = false
            isAttributionEnabled = false
            isRotateGesturesEnabled = true
            isTiltGesturesEnabled = true
            isZoomGesturesEnabled = true
            isScrollGesturesEnabled = true
            isDoubleTapGesturesEnabled = true
            isQuickZoomGesturesEnabled = true
        }
        try {
            OfflineManager.getInstance(context.applicationContext)
                .setMaximumAmbientCacheSize(64L * 1024L * 1024L, object : OfflineManager.FileSourceCallback {
                    override fun onSuccess() = Unit
                    override fun onError(message: String) = Unit
                })
        } catch (e: Exception) {
            Log.w("MapStyleHelper", "Ambient map cache sizing skipped", e)
        }
    }

    fun buildFirstStrikeGeoJson(individuals: List<Individual>): String =
        buildFirstStrikeGeoJson(individuals, emptyList())

    fun buildFirstStrikeGeoJson(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ): String = buildFirstStrikeGeoJsonImpl(individuals, strikeEvents)

    fun buildRoutineStrikeGeoJson(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ): String = buildRoutineStrikeGeoJsonImpl(individuals, strikeEvents)

    fun buildRoutineHotspotClusterGeoJson(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ): String = buildRoutineHotspotClusterGeoJsonImpl(individuals, strikeEvents)

    fun buildUserLocationGeoJson(lat: Double?, lng: Double?): String =
        buildUserLocationGeoJsonImpl(lat, lng)

    fun groupHotspots(
        individuals: List<Individual>,
        thresholdDegrees: Double = 0.018
    ): List<FirstStrikeHotspot> = groupHotspots(individuals, emptyList(), thresholdDegrees)

    fun groupHotspots(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>,
        thresholdDegrees: Double = 0.018
    ): List<FirstStrikeHotspot> = groupHotspotsImpl(individuals, strikeEvents, thresholdDegrees)

    fun findHottestRegion(
        individuals: List<Individual>,
        regionRadiusDegrees: Double = 0.08
    ): HottestRegionTarget? = findHottestRegion(individuals, emptyList(), regionRadiusDegrees)

    fun findHottestRegion(
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>,
        regionRadiusDegrees: Double = 0.08
    ): HottestRegionTarget? = findHottestRegionImpl(individuals, strikeEvents, regionRadiusDegrees)

    fun findNearestHotspot(
        tapLat: Double,
        tapLng: Double,
        hotspots: List<FirstStrikeHotspot>,
        zoomLevel: Double
    ): FirstStrikeHotspot? = findNearestHotspotImpl(tapLat, tapLng, hotspots, zoomLevel)

    fun findNearestStrikePoint(
        tapLat: Double,
        tapLng: Double,
        points: List<MappedStrikePoint>,
        zoomLevel: Double
    ): MappedStrikePoint? = findNearestStrikePointImpl(tapLat, tapLng, points, zoomLevel)

    fun animateCameraTo(
        mapLibreMap: MapLibreMap,
        lat: Double,
        lng: Double,
        zoom: Double = 14.5,
        durationMs: Int = 800,
        callback: MapLibreMap.CancelableCallback? = null
    ) {
        if (!lat.isFinite() || !lng.isFinite()) return
        synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = true }
        mapLibreMap.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), zoom),
            durationMs,
            object : MapLibreMap.CancelableCallback {
                override fun onCancel() {
                    synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = false }
                    callback?.onCancel()
                }

                override fun onFinish() {
                    synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = false }
                    callback?.onFinish()
                }
            }
        )
    }

    fun fitCameraToPoints(
        mapLibreMap: MapLibreMap,
        points: List<MappedStrikePoint>,
        paddingPx: Int = 96,
        singlePointZoom: Double = 13.4,
        durationMs: Int = 550
    ) {
        val valid = points.filter {
            it.lat.isFinite() && it.lng.isFinite() && it.lat in -90.0..90.0 && it.lng in -180.0..180.0
        }
        if (valid.isEmpty()) return

        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLng = Double.MAX_VALUE
        var maxLng = -Double.MAX_VALUE
        for (pt in valid) {
            if (pt.lat < minLat) minLat = pt.lat
            if (pt.lat > maxLat) maxLat = pt.lat
            if (pt.lng < minLng) minLng = pt.lng
            if (pt.lng > maxLng) maxLng = pt.lng
        }

        val flightCallback = object : MapLibreMap.CancelableCallback {
            override fun onCancel() {
                synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = false }
            }

            override fun onFinish() {
                synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = false }
                forceMapRepaint(mapLibreMap, null)
            }
        }
        synchronized(cameraAnimatingMaps) { cameraAnimatingMaps[mapLibreMap] = true }

        val spanLat = maxLat - minLat
        val spanLng = maxLng - minLng
        if (valid.size == 1 || (spanLat < 0.0008 && spanLng < 0.0008)) {
            val center = valid.first()
            mapLibreMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(center.lat, center.lng), singlePointZoom),
                durationMs,
                flightCallback
            )
            return
        }

        val latPad = (spanLat * 0.14).coerceAtLeast(0.0012)
        val lngPad = (spanLng * 0.14).coerceAtLeast(0.0012)
        val bounds = org.maplibre.android.geometry.LatLngBounds.Builder()
            .include(LatLng((minLat - latPad).coerceIn(-85.0, 85.0), (minLng - lngPad).coerceIn(-180.0, 180.0)))
            .include(LatLng((maxLat + latPad).coerceIn(-85.0, 85.0), (maxLng + lngPad).coerceIn(-180.0, 180.0)))
            .build()
        try {
            mapLibreMap.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, paddingPx),
                durationMs,
                flightCallback
            )
        } catch (e: Exception) {
            Log.w("MapStyleHelper", "Falling back to midpoint camera animation", e)
            val midLat = (minLat + maxLat) * 0.5
            val midLng = (minLng + maxLng) * 0.5
            mapLibreMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(midLat, midLng), singlePointZoom),
                durationMs,
                flightCallback
            )
        }
    }

    fun applyGoogleGradeStyling(
        style: Style,
        theme: MapVisualTheme,
        show3dBuildings: Boolean,
        displayMode: HeatmapDisplayMode,
        individuals: List<Individual>,
        userLat: Double? = null,
        userLng: Double? = null,
        strikeEvents: List<StrikeEvent> = emptyList()
    ) {
        restyleBaseLayers(style, theme)
        ensureOrUpdate3dBuildings(style, theme, show3dBuildings)
        ensureOrUpdateRoutineStrikeLayers(style, theme, displayMode, individuals, strikeEvents)
        ensureOrUpdateFirstStrikeLayers(style, theme, displayMode, individuals, strikeEvents)
        ensureOrUpdateUserLocationLayers(style, userLat, userLng)
    }

    fun updateFirstStrikeDataOnly(
        style: Style,
        theme: MapVisualTheme,
        displayMode: HeatmapDisplayMode,
        individuals: List<Individual>,
        userLat: Double?,
        userLng: Double?,
        strikeEvents: List<StrikeEvent> = emptyList()
    ) {
        ensureOrUpdateRoutineStrikeLayers(style, theme, displayMode, individuals, strikeEvents)
        ensureOrUpdateFirstStrikeLayers(style, theme, displayMode, individuals, strikeEvents)
        ensureOrUpdateUserLocationLayers(style, userLat, userLng)
    }

    private fun restyleBaseLayers(style: Style, theme: MapVisualTheme) =
        restyleBaseLayersImpl(style, theme)

    private fun ensureOrUpdate3dBuildings(
        style: Style,
        theme: MapVisualTheme,
        show3dBuildings: Boolean
    ) = ensureOrUpdate3dBuildingsImpl(style, theme, show3dBuildings)

    private fun ensureOrUpdateFirstStrikeLayers(
        style: Style,
        theme: MapVisualTheme,
        displayMode: HeatmapDisplayMode,
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ) = ensureOrUpdateFirstStrikeLayersImpl(style, theme, displayMode, individuals, strikeEvents)

    private fun ensureOrUpdateRoutineStrikeLayers(
        style: Style,
        theme: MapVisualTheme,
        displayMode: HeatmapDisplayMode,
        individuals: List<Individual>,
        strikeEvents: List<StrikeEvent>
    ) = ensureOrUpdateRoutineStrikeLayersImpl(style, theme, displayMode, individuals, strikeEvents)

    private fun ensureOrUpdateUserLocationLayers(
        style: Style,
        userLat: Double?,
        userLng: Double?
    ) = ensureOrUpdateUserLocationLayersImpl(style, userLat, userLng)

    /**
     * Renders all registered strikes for a single person directly onto the Location Picker map
     * strictly as plain red dots without place name labels, halos, borders, or extra badges.
     */
    fun applyPickerPersonLocations(
        style: Style,
        theme: MapVisualTheme,
        personLocations: List<MappedStrikePoint>
    ) = applyPickerPersonLocationsImpl(style, theme, personLocations)

    /**
     * All map hotspots and dots are strictly static across every zoom level (no pulsing/motion).
     */
    fun shouldAnimateHotspotsAtZoom(zoom: Double): Boolean = false

    /**
     * Maps monotonic uptime milliseconds onto a seamless [0f, 1f) phase with a full 30-second period.
     */
    fun computeSmoothAnimationPhase(uptimeMillis: Long): Float = 0f

    /**
     * Locks all map hotspots and dots to a crisp, completely stationary state at every zoom level.
     */
    fun resetHotspotsToStaticState(
        style: Style,
        displayMode: HeatmapDisplayMode
    ) {
        style.getLayerAs<CircleLayer>(FIRST_STRIKE_AURA_LAYER_ID)?.setProperties(
            PropertyFactory.circleOpacity(0.26f)
        )
        style.getLayerAs<CircleLayer>(ROUTINE_LIVE_PULSE_RING_LAYER_ID)?.setProperties(
            PropertyFactory.visibility(Property.NONE),
            PropertyFactory.circleStrokeOpacity(0.0f)
        )
        style.getLayerAs<HeatmapLayer>(ROUTINE_HEATMAP_LAYER_ID)?.setProperties(
            PropertyFactory.heatmapOpacity(buildStaticRoutineHeatmapOpacityExpression(displayMode))
        )
        for (spec in HEAT_SPRITE_BANDS) {
            style.getLayerAs<SymbolLayer>(spec.layerId)?.setProperties(
                PropertyFactory.iconSize(buildHeatSpriteIconSizeExpression(spec.scaleRelativeToBlue, 1.0f))
            )
        }
    }

    /**
     * Enforces purely static, jitter-free thermal hotspots across every zoom level.
     */
    fun updateLiveHotspotPulse(
        style: Style,
        displayMode: HeatmapDisplayMode,
        phase: Float,
        cameraZoom: Double = DEFAULT_ZOOM
    ) {
        resetHotspotsToStaticState(style, displayMode)
    }

    internal fun buildStaticRoutineHeatmapOpacityExpression(displayMode: HeatmapDisplayMode): Expression {
        return when (displayMode) {
            HeatmapDisplayMode.HEATMAP_GLOW -> Expression.interpolate(
                Expression.linear(),
                Expression.zoom(),
                Expression.stop(0.0, 0.90f),
                Expression.stop(10.6, 0.90f),
                Expression.stop(11.6, 0.0f)
            )
            HeatmapDisplayMode.HYBRID -> Expression.interpolate(
                Expression.linear(),
                Expression.zoom(),
                Expression.stop(0.0, 0.87f),
                Expression.stop(10.6, 0.87f),
                Expression.stop(11.6, 0.0f)
            )
            HeatmapDisplayMode.CLUSTER_PINS -> Expression.literal(0f)
        }
    }

    internal fun buildRoutineHeatmapOpacityExpression(
        displayMode: HeatmapDisplayMode,
        breathWave: Float = 0.5f
    ): Expression {
        return buildStaticRoutineHeatmapOpacityExpression(displayMode)
    }

    internal fun buildLivePulseRingRadiusExpression(expandScale: Float): Expression {
        return Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(12, 16.0f * expandScale),
            Expression.stop(14, 21.0f * expandScale),
            Expression.stop(17, 29.0f * expandScale),
            Expression.stop(22, 38.0f * expandScale)
        )
    }

    internal fun buildLivePulseRingOpacityExpression(ringFade: Float): Expression {
        val safeFade = ringFade.coerceIn(0f, 1f)
        return Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(12.0, 0.0f),
            Expression.stop(13.0, 0.24f * safeFade),
            Expression.stop(22.0, 0.24f * safeFade)
        )
    }

    internal fun buildHeatSpriteIconSizeExpression(
        scaleRelativeToBlue: Float,
        pulseMultiplier: Float = 1.0f
    ): Expression {
        val weightMultiplierExpr = Expression.interpolate(
            Expression.linear(),
            Expression.coalesce(Expression.get("weight"), Expression.literal(1.0)),
            Expression.stop(0.8, 0.90f),
            Expression.stop(1.5, 1.00f),
            Expression.stop(3.0, 1.12f),
            Expression.stop(4.0, 1.20f)
        )
        return Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0.0, Expression.product(Expression.literal(0.18f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr)),
            Expression.stop(6.0, Expression.product(Expression.literal(0.32f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr)),
            Expression.stop(10.5, Expression.product(Expression.literal(0.50f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr)),
            Expression.stop(13.0, Expression.product(Expression.literal(0.68f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr)),
            Expression.stop(16.5, Expression.product(Expression.literal(0.92f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr)),
            Expression.stop(22.0, Expression.product(Expression.literal(1.14f * scaleRelativeToBlue * pulseMultiplier), weightMultiplierExpr))
        )
    }
}
