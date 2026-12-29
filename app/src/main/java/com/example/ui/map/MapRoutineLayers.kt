package com.example.ui.map

import android.graphics.Color as AndroidColor
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource

internal fun MapStyleHelper.ensureOrUpdateRoutineStrikeLayersImpl(
    style: Style,
    theme: MapVisualTheme,
    displayMode: HeatmapDisplayMode,
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
) {
    val highResHeatOptions = GeoJsonOptions()
        .withMaxZoom(16)
        .withBuffer(256)
        .withTolerance(0.0f)

    val geoJson = buildRoutineStrikeGeoJson(individuals, strikeEvents)
    val existingSource = style.getSourceAs<GeoJsonSource>(MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID)
    if (existingSource != null) {
        if (shouldUpdateGeoJsonSource(style, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID, geoJson)) {
            existingSource.setGeoJson(geoJson)
        }
    } else {
        recordGeoJsonSourceApplied(style, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID, geoJson)
        style.addSource(GeoJsonSource(MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID, geoJson, highResHeatOptions))
    }

    val clusterGeoJson = buildRoutineHotspotClusterGeoJson(individuals, strikeEvents)
    val existingClusterSource = style.getSourceAs<GeoJsonSource>(MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID)
    if (existingClusterSource != null) {
        if (shouldUpdateGeoJsonSource(style, MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID, clusterGeoJson)) {
            existingClusterSource.setGeoJson(clusterGeoJson)
        }
    } else {
        recordGeoJsonSourceApplied(style, MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID, clusterGeoJson)
        style.addSource(
            GeoJsonSource(
                MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID,
                clusterGeoJson,
                GeoJsonOptions().withMaxZoom(14).withBuffer(256).withTolerance(0.0f)
            )
        )
    }

    // Macro -> Regional (zoom 0..11.8): smooth, controlled HeatmapLayer FBO blends distant hubs
    // without over-saturation or FBO blockiness, fading cleanly out 10.6 -> 11.6.
    // City -> Building (zoom 10.4..22.0): C2-continuous 768x768 DENSITY_XXXHIGH Gaussian sprites
    // + infinite-DPI GPU vector core fade in cleanly 10.5 -> 11.6 for razor-sharp visual clarity.
    val showHeatmap = displayMode != HeatmapDisplayMode.CLUSTER_PINS
    val heatVisibility = if (showHeatmap) Property.VISIBLE else Property.NONE
    val heatOpacityExpr = buildStaticRoutineHeatmapOpacityExpression(displayMode)
    val heatIntensityExpr = Expression.interpolate(
        Expression.linear(),
        Expression.zoom(),
        Expression.stop(0, 0.78f),
        Expression.stop(5, 1.02f),
        Expression.stop(8, 1.24f),
        Expression.stop(11.5, 1.42f)
    )
    val heatRadiusExpr = Expression.interpolate(
        Expression.linear(),
        Expression.zoom(),
        Expression.stop(0, 14f),
        Expression.stop(5, 20f),
        Expression.stop(8, 28f),
        Expression.stop(11.5, 36f)
    )
    // 14-stop silky perceptual thermal ramp eliminating FBO quantization steps
    val heatColorExpr = Expression.interpolate(
        Expression.linear(),
        Expression.heatmapDensity(),
        Expression.stop(0.00, Expression.rgba(0, 0, 0, 0.0f)),
        Expression.stop(0.06, Expression.rgba(37, 99, 235, 0.14f)),
        Expression.stop(0.14, Expression.rgba(59, 130, 246, 0.36f)),
        Expression.stop(0.22, Expression.rgba(56, 189, 248, 0.50f)),
        Expression.stop(0.30, Expression.rgba(34, 211, 238, 0.62f)),
        Expression.stop(0.38, Expression.rgba(52, 211, 153, 0.70f)),
        Expression.stop(0.46, Expression.rgba(74, 222, 128, 0.76f)),
        Expression.stop(0.54, Expression.rgba(163, 230, 53, 0.80f)),
        Expression.stop(0.62, Expression.rgba(250, 204, 21, 0.84f)),
        Expression.stop(0.70, Expression.rgba(251, 146, 60, 0.87f)),
        Expression.stop(0.78, Expression.rgba(249, 115, 22, 0.89f)),
        Expression.stop(0.86, Expression.rgba(239, 68, 68, 0.91f)),
        Expression.stop(0.94, Expression.rgba(244, 63, 94, 0.92f)),
        Expression.stop(1.00, Expression.rgba(255, 90, 78, 0.94f))
    )

    // Place thermal layers cleanly ABOVE all base fills/buildings/roads (and below top labels or First Strike aura)
    val layersSnapshot = style.layers
    val lastBaseSurfaceIdx = layersSnapshot.indexOfLast { layer ->
        !layer.id.startsWith("obsidian-") && layer !is SymbolLayer
    }
    val topAnchorLayerId = layersSnapshot.drop((lastBaseSurfaceIdx + 1).coerceAtLeast(0))
        .firstOrNull { !it.id.startsWith("obsidian-") && it is SymbolLayer }
        ?.id
        ?: style.getLayer(MapStyleHelper.FIRST_STRIKE_AURA_LAYER_ID)?.id

    val addThermalLayer: (org.maplibre.android.style.layers.Layer) -> Unit = { layer ->
        if (topAnchorLayerId != null && style.getLayer(topAnchorLayerId) != null) {
            style.addLayerBelow(layer, topAnchorLayerId)
        } else {
            style.addLayer(layer)
        }
    }

    val existingHeat = style.getLayerAs<HeatmapLayer>(MapStyleHelper.ROUTINE_HEATMAP_LAYER_ID)
    if (existingHeat == null) {
        val routineHeatmapLayer = HeatmapLayer(MapStyleHelper.ROUTINE_HEATMAP_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
            maxZoom = 12.0f
            setProperties(
                PropertyFactory.heatmapWeight(Expression.get("weight")),
                PropertyFactory.heatmapIntensity(heatIntensityExpr),
                PropertyFactory.heatmapRadius(heatRadiusExpr),
                PropertyFactory.heatmapColor(heatColorExpr),
                PropertyFactory.heatmapOpacity(heatOpacityExpr),
                PropertyFactory.visibility(heatVisibility)
            )
        }
        addThermalLayer(routineHeatmapLayer)
    } else {
        if (existingHeat.maxZoom != 12.0f) {
            existingHeat.maxZoom = 12.0f
        }
        existingHeat.setProperties(
            PropertyFactory.heatmapIntensity(heatIntensityExpr),
            PropertyFactory.heatmapRadius(heatRadiusExpr),
            PropertyFactory.heatmapColor(heatColorExpr),
            PropertyFactory.heatmapOpacity(heatOpacityExpr),
            PropertyFactory.visibility(heatVisibility)
        )
    }

    // Full-zoom 192x192 @ 160dpi Gaussian Spectral Sprite Layers (zoom 0..22.0) backed by 768x768 source palette
    // Active across ALL zoom levels so thermal hot zones glow even at country/city zoom or when FBO HeatmapLayer is unsupported.
    val hdSpriteOpacityExpr = when (displayMode) {
        HeatmapDisplayMode.HEATMAP_GLOW -> Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0.0, 0.58f),
            Expression.stop(7.5, 0.72f),
            Expression.stop(11.2, 0.94f),
            Expression.stop(22.0, 0.94f)
        )
        HeatmapDisplayMode.HYBRID -> Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0.0, 0.54f),
            Expression.stop(7.5, 0.68f),
            Expression.stop(11.2, 0.90f),
            Expression.stop(22.0, 0.90f)
        )
        HeatmapDisplayMode.CLUSTER_PINS -> Expression.literal(0.0f)
    }

    for (spec in HEAT_SPRITE_BANDS) {
        if (style.getImage(spec.imageId) == null) {
            style.addImage(spec.imageId, getOrCreateAtlasHeatBandBitmap(spec.bandIndex))
        }
        val iconSizeExpr = buildHeatSpriteIconSizeExpression(spec.scaleRelativeToBlue)

        val existingRaw = style.getLayer(spec.layerId)
        if (existingRaw != null && existingRaw !is SymbolLayer) {
            style.removeLayer(existingRaw)
        }
        val existingBand = style.getLayerAs<SymbolLayer>(spec.layerId)
        if (existingBand == null) {
            val bandLayer = SymbolLayer(spec.layerId, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
                minZoom = 0.0f
                setProperties(
                    PropertyFactory.iconImage(spec.imageId),
                    PropertyFactory.iconSize(iconSizeExpr),
                    PropertyFactory.iconOpacity(hdSpriteOpacityExpr),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconPadding(0f),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.visibility(heatVisibility)
                )
            }
            addThermalLayer(bandLayer)
        } else {
            if (existingBand.minZoom != 0.0f) {
                existingBand.minZoom = 0.0f
            }
            existingBand.setProperties(
                PropertyFactory.iconImage(spec.imageId),
                PropertyFactory.iconSize(iconSizeExpr),
                PropertyFactory.iconOpacity(hdSpriteOpacityExpr),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconPadding(0f),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.visibility(heatVisibility)
            )
        }
    }

    // Infinite-DPI GPU-fragment-shader luminous singularity inside hotspot core (visible across ALL zooms 0..22)
    val vectorCoreOpacityExpr = when (displayMode) {
        HeatmapDisplayMode.HEATMAP_GLOW -> Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0.0, 0.56f),
            Expression.stop(10.8, 0.50f),
            Expression.stop(13.0, 0.46f),
            Expression.stop(22.0, 0.48f)
        )
        HeatmapDisplayMode.HYBRID -> Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0.0, 0.52f),
            Expression.stop(10.8, 0.46f),
            Expression.stop(13.0, 0.42f),
            Expression.stop(22.0, 0.44f)
        )
        HeatmapDisplayMode.CLUSTER_PINS -> Expression.literal(0.0f)
    }
    val existingVectorCore = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_HEAT_VECTOR_CORE_LAYER_ID)
    if (existingVectorCore == null) {
        val vectorCoreLayer = CircleLayer(MapStyleHelper.ROUTINE_HEAT_VECTOR_CORE_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
            minZoom = 0.0f
            setProperties(
                PropertyFactory.circleRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(0.0, 5.5f),
                        Expression.stop(6.0, 7.0f),
                        Expression.stop(11.0, 8.5f),
                        Expression.stop(14.0, 10.0f),
                        Expression.stop(18.0, 12.0f),
                        Expression.stop(22.0, 14.5f)
                    )
                ),
                PropertyFactory.circleColor(AndroidColor.parseColor("#FF5E52")),
                PropertyFactory.circleBlur(0.85f),
                PropertyFactory.circleOpacity(vectorCoreOpacityExpr),
                PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
                PropertyFactory.visibility(heatVisibility)
            )
        }
        addThermalLayer(vectorCoreLayer)
    } else {
        if (existingVectorCore.minZoom != 0.0f) {
            existingVectorCore.minZoom = 0.0f
        }
        existingVectorCore.setProperties(
            PropertyFactory.circleOpacity(vectorCoreOpacityExpr),
            PropertyFactory.visibility(heatVisibility)
        )
    }

    // Single serene centroid pulse ring per hotspot cluster — strictly active only when zoomed in (>= 12.0)
    // so zoomed-out hotspots / red dots remain 100% calm and stationary.
    val pulseRingColor = AndroidColor.parseColor("#FF7A3D")
    val stalePulseRing = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_LIVE_PULSE_RING_LAYER_ID)
    if (stalePulseRing != null && stalePulseRing.sourceId != MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID) {
        style.removeLayer(stalePulseRing)
    }
    val existingPulseRing = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_LIVE_PULSE_RING_LAYER_ID)
    if (existingPulseRing == null) {
        val pulseRingLayer = CircleLayer(MapStyleHelper.ROUTINE_LIVE_PULSE_RING_LAYER_ID, MapStyleHelper.ROUTINE_HOTSPOT_CLUSTER_SOURCE_ID).apply {
            minZoom = MapStyleHelper.HOTSPOT_ANIMATION_MIN_ZOOM.toFloat()
            setProperties(
                PropertyFactory.circleRadius(buildLivePulseRingRadiusExpression(1.0f)),
                PropertyFactory.circleColor(AndroidColor.TRANSPARENT),
                PropertyFactory.circleOpacity(0f),
                PropertyFactory.circleStrokeWidth(1.8f),
                PropertyFactory.circleStrokeColor(pulseRingColor),
                PropertyFactory.circleStrokeOpacity(buildLivePulseRingOpacityExpression(0.0f)),
                PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
                PropertyFactory.visibility(Property.NONE)
            )
        }
        addThermalLayer(pulseRingLayer)
    } else {
        existingPulseRing.minZoom = MapStyleHelper.HOTSPOT_ANIMATION_MIN_ZOOM.toFloat()
        existingPulseRing.setProperties(
            PropertyFactory.circleStrokeWidth(1.8f),
            PropertyFactory.circleStrokeColor(pulseRingColor),
            PropertyFactory.visibility(Property.NONE)
        )
    }

    // Discrete routine pins strictly in CLUSTER_PINS mode so HYBRID/HEATMAP_GLOW stay pure thermal islands
    val isPinsMode = displayMode == HeatmapDisplayMode.CLUSTER_PINS
    val pinVisibility = if (isPinsMode) Property.VISIBLE else Property.NONE
    val showRoutineLabels = displayMode != HeatmapDisplayMode.HEATMAP_GLOW
    val labelVisibility = if (showRoutineLabels) Property.VISIBLE else Property.NONE
    val auraOpacityExpr = if (isPinsMode) Expression.literal(0.30f) else Expression.literal(0.0f)
    val coreOpacityExpr = if (isPinsMode) Expression.literal(0.95f) else Expression.literal(0.0f)
    val strokeColor = if (theme == MapVisualTheme.OBSIDIAN_DARK) DARK_LABEL_TEXT else LIGHT_LABEL_TEXT

    val existingOuterHalo = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_HALO_LAYER_ID)
    if (existingOuterHalo == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.ROUTINE_HALO_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(4, 14f),
                            Expression.stop(10, 20f),
                            Expression.stop(16, 28f)
                        )
                    ),
                    PropertyFactory.circleColor(AndroidColor.parseColor("#38BDF8")),
                    PropertyFactory.circleBlur(1.0f),
                    PropertyFactory.circleOpacity(auraOpacityExpr),
                    PropertyFactory.visibility(pinVisibility)
                )
            }
        )
    } else {
        existingOuterHalo.setProperties(
            PropertyFactory.circleOpacity(auraOpacityExpr),
            PropertyFactory.visibility(pinVisibility)
        )
    }

    val existingInnerHalo = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_INNER_HALO_LAYER_ID)
    if (existingInnerHalo == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.ROUTINE_INNER_HALO_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(4, 9f),
                            Expression.stop(10, 13f),
                            Expression.stop(16, 18f)
                        )
                    ),
                    PropertyFactory.circleColor(AndroidColor.parseColor("#4ADE80")),
                    PropertyFactory.circleBlur(0.9f),
                    PropertyFactory.circleOpacity(auraOpacityExpr),
                    PropertyFactory.visibility(pinVisibility)
                )
            }
        )
    } else {
        existingInnerHalo.setProperties(
            PropertyFactory.circleOpacity(auraOpacityExpr),
            PropertyFactory.visibility(pinVisibility)
        )
    }

    val existingCircle = style.getLayerAs<CircleLayer>(MapStyleHelper.ROUTINE_CIRCLE_LAYER_ID)
    if (existingCircle == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.ROUTINE_CIRCLE_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(4, 4.5f),
                            Expression.stop(10, 6.5f),
                            Expression.stop(16, 9.5f)
                        )
                    ),
                    PropertyFactory.circleColor(AndroidColor.parseColor("#EF4444")),
                    PropertyFactory.circleBlur(0.0f),
                    PropertyFactory.circleStrokeWidth(1.8f),
                    PropertyFactory.circleStrokeColor(strokeColor),
                    PropertyFactory.circleOpacity(coreOpacityExpr),
                    PropertyFactory.circleStrokeOpacity(coreOpacityExpr),
                    PropertyFactory.visibility(pinVisibility)
                )
            }
        )
    } else {
        existingCircle.setProperties(
            PropertyFactory.circleBlur(0.0f),
            PropertyFactory.circleStrokeWidth(1.8f),
            PropertyFactory.circleStrokeColor(strokeColor),
            PropertyFactory.circleOpacity(coreOpacityExpr),
            PropertyFactory.circleStrokeOpacity(coreOpacityExpr),
            PropertyFactory.visibility(pinVisibility)
        )
    }

    val labelColor = if (theme == MapVisualTheme.OBSIDIAN_DARK) {
        AndroidColor.parseColor("#86EFAC")
    } else {
        AndroidColor.parseColor("#15803D")
    }
    val labelHalo = if (theme == MapVisualTheme.OBSIDIAN_DARK) DARK_LABEL_HALO else LIGHT_LABEL_HALO
    val existingSymbol = style.getLayerAs<SymbolLayer>(MapStyleHelper.ROUTINE_SYMBOL_LAYER_ID)
    if (existingSymbol == null) {
        style.addLayer(
            SymbolLayer(MapStyleHelper.ROUTINE_SYMBOL_LAYER_ID, MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID).apply {
                minZoom = 12f
                setProperties(
                    PropertyFactory.textField(Expression.get("name")),
                    PropertyFactory.textSize(11.5f),
                    PropertyFactory.textOffset(arrayOf(0f, 1.45f)),
                    PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                    PropertyFactory.textColor(labelColor),
                    PropertyFactory.textHaloColor(labelHalo),
                    PropertyFactory.textHaloWidth(1.5f),
                    PropertyFactory.visibility(labelVisibility)
                )
            }
        )
    } else {
        existingSymbol.setProperties(
            PropertyFactory.textColor(labelColor),
            PropertyFactory.textHaloColor(labelHalo),
            PropertyFactory.visibility(labelVisibility)
        )
    }
}

internal fun MapStyleHelper.ensureOrUpdateUserLocationLayersImpl(
    style: Style,
    userLat: Double?,
    userLng: Double?
) {
    val geoJson = buildUserLocationGeoJson(userLat, userLng)
    val existingSource = style.getSourceAs<GeoJsonSource>(MapStyleHelper.USER_LOCATION_SOURCE_ID)
    if (existingSource != null) {
        if (shouldUpdateGeoJsonSource(style, MapStyleHelper.USER_LOCATION_SOURCE_ID, geoJson)) {
            existingSource.setGeoJson(geoJson)
        }
    } else {
        recordGeoJsonSourceApplied(style, MapStyleHelper.USER_LOCATION_SOURCE_ID, geoJson)
        style.addSource(GeoJsonSource(MapStyleHelper.USER_LOCATION_SOURCE_ID, geoJson))
    }

    if (style.getLayer(MapStyleHelper.USER_LOCATION_HALO_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.USER_LOCATION_HALO_LAYER_ID, MapStyleHelper.USER_LOCATION_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(18f),
                    PropertyFactory.circleColor(AndroidColor.parseColor("#38BDF8")),
                    PropertyFactory.circleOpacity(0.28f),
                    PropertyFactory.circleStrokeWidth(1.2f),
                    PropertyFactory.circleStrokeColor(AndroidColor.parseColor("#22D3EE")),
                    PropertyFactory.circleStrokeOpacity(0.55f)
                )
            }
        )
    }
    if (style.getLayer(MapStyleHelper.USER_LOCATION_CORE_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.USER_LOCATION_CORE_LAYER_ID, MapStyleHelper.USER_LOCATION_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(6.5f),
                    PropertyFactory.circleColor(AndroidColor.parseColor("#22D3EE")),
                    PropertyFactory.circleStrokeWidth(2.4f),
                    PropertyFactory.circleStrokeColor(AndroidColor.WHITE)
                )
            }
        )
    }
}

internal fun MapStyleHelper.applyPickerPersonLocationsImpl(
    style: Style,
    theme: MapVisualTheme,
    personLocations: List<MappedStrikePoint>
) {
    val geoJson = buildGeoJsonFromPointsImpl(personLocations)
    val existingSource = style.getSourceAs<GeoJsonSource>(MapStyleHelper.PICKER_PERSON_SOURCE_ID)
    if (existingSource != null) {
        if (shouldUpdateGeoJsonSource(style, MapStyleHelper.PICKER_PERSON_SOURCE_ID, geoJson)) {
            existingSource.setGeoJson(geoJson)
        }
    } else {
        recordGeoJsonSourceApplied(style, MapStyleHelper.PICKER_PERSON_SOURCE_ID, geoJson)
        style.addSource(
            GeoJsonSource(
                MapStyleHelper.PICKER_PERSON_SOURCE_ID,
                geoJson,
                GeoJsonOptions().withMaxZoom(21).withBuffer(256).withTolerance(0.0f)
            )
        )
    }

    val visibility = if (personLocations.isNotEmpty()) Property.VISIBLE else Property.NONE
    val pureRedColor = AndroidColor.parseColor("#EF4444")

    fun ensureTopCircleLayer(layerId: String, initBlock: CircleLayer.() -> Unit, updateBlock: CircleLayer.() -> Unit) {
        val existing = style.getLayerAs<CircleLayer>(layerId)
        if (existing == null) {
            style.addLayer(CircleLayer(layerId, MapStyleHelper.PICKER_PERSON_SOURCE_ID).apply(initBlock))
        } else {
            existing.updateBlock()
        }
    }

    // Hide aura, spark, and place-name label layers so only plain red dots appear
    style.getLayerAs<CircleLayer>(MapStyleHelper.PICKER_PERSON_AURA_LAYER_ID)?.setProperties(
        PropertyFactory.visibility(Property.NONE)
    )
    style.getLayerAs<CircleLayer>(MapStyleHelper.PICKER_PERSON_SPARK_LAYER_ID)?.setProperties(
        PropertyFactory.visibility(Property.NONE)
    )
    style.getLayerAs<SymbolLayer>(MapStyleHelper.PICKER_PERSON_LABEL_LAYER_ID)?.setProperties(
        PropertyFactory.visibility(Property.NONE)
    )

    ensureTopCircleLayer(
        layerId = MapStyleHelper.PICKER_PERSON_ROUTINE_LAYER_ID,
        initBlock = {
            setFilter(Expression.eq(Expression.get("isFirstStrike"), Expression.literal(false)))
            setProperties(
                PropertyFactory.circleRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(4, 5.0f),
                        Expression.stop(10, 6.5f),
                        Expression.stop(16, 8.5f)
                    )
                ),
                PropertyFactory.circleColor(pureRedColor),
                PropertyFactory.circleStrokeWidth(0f),
                PropertyFactory.circleOpacity(1.0f),
                PropertyFactory.visibility(visibility)
            )
        },
        updateBlock = {
            setProperties(
                PropertyFactory.circleColor(pureRedColor),
                PropertyFactory.circleStrokeWidth(0f),
                PropertyFactory.circleOpacity(1.0f),
                PropertyFactory.visibility(visibility)
            )
        }
    )

    ensureTopCircleLayer(
        layerId = MapStyleHelper.PICKER_PERSON_FIRST_LAYER_ID,
        initBlock = {
            setFilter(Expression.eq(Expression.get("isFirstStrike"), Expression.literal(true)))
            setProperties(
                PropertyFactory.circleRadius(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(4, 5.0f),
                        Expression.stop(10, 6.5f),
                        Expression.stop(16, 8.5f)
                    )
                ),
                PropertyFactory.circleColor(pureRedColor),
                PropertyFactory.circleStrokeWidth(0f),
                PropertyFactory.circleOpacity(1.0f),
                PropertyFactory.visibility(visibility)
            )
        },
        updateBlock = {
            setProperties(
                PropertyFactory.circleColor(pureRedColor),
                PropertyFactory.circleStrokeWidth(0f),
                PropertyFactory.circleOpacity(1.0f),
                PropertyFactory.visibility(visibility)
            )
        }
    )
}
