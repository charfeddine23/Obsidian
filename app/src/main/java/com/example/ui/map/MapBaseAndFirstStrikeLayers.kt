package com.example.ui.map

import android.graphics.Color as AndroidColor
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HeatmapLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource

internal fun MapStyleHelper.restyleBaseLayersImpl(style: Style, theme: MapVisualTheme) {
    val isDark = theme == MapVisualTheme.OBSIDIAN_DARK
    val landPrimary = if (isDark) DARK_LAND_PRIMARY else LIGHT_LAND
    val landSecondary = if (isDark) DARK_LAND_SECONDARY else LIGHT_LAND
    val waterColor = if (isDark) DARK_WATER else LIGHT_WATER
    val parkColor = if (isDark) DARK_PARK else LIGHT_PARK
    val highwayFill = if (isDark) DARK_HIGHWAY_FILL else LIGHT_HIGHWAY_FILL
    val highwayCasingMajor = if (isDark) DARK_HIGHWAY_CASING_MAJOR else LIGHT_HIGHWAY_CASING
    val highwayCasingMinor = if (isDark) DARK_HIGHWAY_CASING_SECONDARY else LIGHT_HIGHWAY_CASING
    val localRoad = if (isDark) DARK_LOCAL_ROAD else LIGHT_LOCAL_ROAD
    val buildingFlat = if (isDark) DARK_BUILDING_FLAT else LIGHT_BUILDING_FLAT
    val labelColor = if (isDark) DARK_LABEL_TEXT else LIGHT_LABEL_TEXT
    val labelHalo = if (isDark) DARK_LABEL_HALO else LIGHT_LABEL_HALO

    for (layer in style.layers) {
        val id = layer.id.lowercase()
        if (id.startsWith("obsidian-")) continue

        when (layer) {
            is BackgroundLayer -> {
                layer.setProperties(PropertyFactory.backgroundColor(landPrimary))
            }
            is FillLayer -> {
                when {
                    id.contains("water") || id.contains("ocean") || id.contains("lake") || id.contains("river") -> {
                        layer.setProperties(PropertyFactory.fillColor(waterColor))
                    }
                    id.contains("park") || id.contains("grass") || id.contains("wood") ||
                        id.contains("forest") || id.contains("green") || id.contains("garden") ||
                        id.contains("cemetery") || id.contains("pitch") -> {
                        layer.setProperties(PropertyFactory.fillColor(parkColor))
                    }
                    id.contains("building") -> {
                        layer.setProperties(
                            PropertyFactory.fillColor(buildingFlat),
                            PropertyFactory.fillOpacity(if (isDark) 0.72f else 0.85f)
                        )
                    }
                    id.contains("land") || id.contains("residential") || id.contains("urban") ||
                        id.contains("aeroway") -> {
                        layer.setProperties(PropertyFactory.fillColor(landSecondary))
                    }
                }
            }
            is LineLayer -> {
                val isCasing = id.contains("casing") || id.contains("outline")
                when {
                    id.contains("water") || id.contains("river") || id.contains("stream") -> {
                        layer.setProperties(PropertyFactory.lineColor(waterColor))
                    }
                    id.contains("motorway") || id.contains("trunk") || id.contains("highway") -> {
                        layer.setProperties(
                            PropertyFactory.lineColor(if (isCasing) highwayCasingMajor else highwayFill)
                        )
                    }
                    id.contains("primary") || id.contains("secondary") -> {
                        layer.setProperties(
                            PropertyFactory.lineColor(if (isCasing) highwayCasingMinor else highwayFill)
                        )
                    }
                    id.contains("road") || id.contains("street") || id.contains("minor") ||
                        id.contains("service") || id.contains("tertiary") || id.contains("track") ||
                        id.contains("path") || id.contains("bridge") || id.contains("tunnel") -> {
                        layer.setProperties(PropertyFactory.lineColor(localRoad))
                    }
                    id.contains("boundary") || id.contains("border") -> {
                        layer.setProperties(
                            PropertyFactory.lineColor(
                                if (isDark) AndroidColor.parseColor("#334155") else AndroidColor.parseColor("#CBD5E1")
                            )
                        )
                    }
                }
            }
            is SymbolLayer -> {
                layer.setProperties(
                    PropertyFactory.textColor(labelColor),
                    PropertyFactory.textHaloColor(labelHalo),
                    PropertyFactory.textHaloWidth(1.4f)
                )
            }
        }
    }
}

internal fun MapStyleHelper.ensureOrUpdate3dBuildingsImpl(
    style: Style,
    theme: MapVisualTheme,
    show3dBuildings: Boolean
) {
    val color = if (theme == MapVisualTheme.OBSIDIAN_DARK) DARK_BUILDING_3D else LIGHT_BUILDING_3D
    val visibility = if (show3dBuildings) Property.VISIBLE else Property.NONE

    val existing = style.getLayerAs<FillExtrusionLayer>(MapStyleHelper.BUILDINGS_3D_LAYER_ID)
    if (existing != null) {
        existing.setProperties(
            PropertyFactory.fillExtrusionColor(color),
            PropertyFactory.fillExtrusionOpacity(0.75f),
            PropertyFactory.visibility(visibility)
        )
        return
    }

    val vectorSourceId = style.sources
        .filterIsInstance<VectorSource>()
        .firstOrNull()
        ?.id ?: "openmaptiles"

    val extrusionLayer = FillExtrusionLayer(MapStyleHelper.BUILDINGS_3D_LAYER_ID, vectorSourceId).apply {
        sourceLayer = "building"
        minZoom = 15f
        setProperties(
            PropertyFactory.fillExtrusionColor(color),
            PropertyFactory.fillExtrusionHeight(Expression.get("render_height")),
            PropertyFactory.fillExtrusionBase(Expression.get("render_min_height")),
            PropertyFactory.fillExtrusionOpacity(0.75f),
            PropertyFactory.visibility(visibility)
        )
    }

    val labelLayer = style.layers.firstOrNull { it is SymbolLayer && !it.id.startsWith("obsidian-") }
    if (labelLayer != null) {
        style.addLayerBelow(extrusionLayer, labelLayer.id)
    } else {
        style.addLayer(extrusionLayer)
    }
}

internal fun MapStyleHelper.ensureOrUpdateFirstStrikeLayersImpl(
    style: Style,
    theme: MapVisualTheme,
    displayMode: HeatmapDisplayMode,
    individuals: List<Individual>,
    strikeEvents: List<StrikeEvent>
) {
    val geoJson = buildFirstStrikeGeoJson(individuals, strikeEvents)
    val existingSource = style.getSourceAs<GeoJsonSource>(MapStyleHelper.FIRST_STRIKE_SOURCE_ID)
    if (existingSource != null) {
        if (shouldUpdateGeoJsonSource(style, MapStyleHelper.FIRST_STRIKE_SOURCE_ID, geoJson)) {
            existingSource.setGeoJson(geoJson)
        }
    } else {
        val highPrecisionOptions = GeoJsonOptions()
            .withMaxZoom(15)
            .withBuffer(512)
            .withTolerance(0.0f)
        recordGeoJsonSourceApplied(style, MapStyleHelper.FIRST_STRIKE_SOURCE_ID, geoJson)
        style.addSource(GeoJsonSource(MapStyleHelper.FIRST_STRIKE_SOURCE_ID, geoJson, highPrecisionOptions))
    }

    // First Strike renders strictly as a luxurious multi-layered Obsidian-Gold jewel dot (never a sprawling heatmap)
    style.getLayerAs<HeatmapLayer>(MapStyleHelper.HEATMAP_LAYER_ID)?.setProperties(
        PropertyFactory.heatmapOpacity(0f),
        PropertyFactory.visibility(Property.NONE)
    )

    val isDark = theme == MapVisualTheme.OBSIDIAN_DARK
    val auraColor = AndroidColor.parseColor("#F59E0B")
    val coreFill = if (isDark) AndroidColor.parseColor("#0B1221") else AndroidColor.parseColor("#0F172A")
    val luxuryGoldRim = if (isDark) AndroidColor.parseColor("#FBBF24") else AndroidColor.parseColor("#D97706")
    val coreSparkColor = AndroidColor.parseColor("#FFFBEB")

    val existingAura = style.getLayerAs<CircleLayer>(MapStyleHelper.FIRST_STRIKE_AURA_LAYER_ID)
    if (existingAura == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.FIRST_STRIKE_AURA_LAYER_ID, MapStyleHelper.FIRST_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(0, 9.5f),
                            Expression.stop(6, 12.5f),
                            Expression.stop(11, 16.5f),
                            Expression.stop(16, 20.5f),
                            Expression.stop(22, 24.5f)
                        )
                    ),
                    PropertyFactory.circleColor(auraColor),
                    PropertyFactory.circleBlur(0.9f),
                    PropertyFactory.circleOpacity(0.38f),
                    PropertyFactory.visibility(Property.VISIBLE)
                )
            }
        )
    } else {
        existingAura.setProperties(
            PropertyFactory.circleColor(auraColor),
            PropertyFactory.circleOpacity(0.38f),
            PropertyFactory.visibility(Property.VISIBLE)
        )
    }

    val existingCircle = style.getLayerAs<CircleLayer>(MapStyleHelper.CIRCLE_LAYER_ID)
    if (existingCircle == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.CIRCLE_LAYER_ID, MapStyleHelper.FIRST_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(0, 5.2f),
                            Expression.stop(6, 6.8f),
                            Expression.stop(11, 8.8f),
                            Expression.stop(16, 11.4f),
                            Expression.stop(22, 13.8f)
                        )
                    ),
                    PropertyFactory.circleColor(coreFill),
                    PropertyFactory.circleStrokeWidth(2.6f),
                    PropertyFactory.circleStrokeColor(luxuryGoldRim),
                    PropertyFactory.circleOpacity(0.99f),
                    PropertyFactory.circleStrokeOpacity(0.99f),
                    PropertyFactory.visibility(Property.VISIBLE)
                )
            }
        )
    } else {
        existingCircle.setProperties(
            PropertyFactory.circleColor(coreFill),
            PropertyFactory.circleStrokeColor(luxuryGoldRim),
            PropertyFactory.circleStrokeWidth(2.6f),
            PropertyFactory.circleOpacity(0.99f),
            PropertyFactory.circleStrokeOpacity(0.99f),
            PropertyFactory.visibility(Property.VISIBLE)
        )
    }

    val existingSpark = style.getLayerAs<CircleLayer>(MapStyleHelper.FIRST_STRIKE_CORE_SPARK_LAYER_ID)
    if (existingSpark == null) {
        style.addLayer(
            CircleLayer(MapStyleHelper.FIRST_STRIKE_CORE_SPARK_LAYER_ID, MapStyleHelper.FIRST_STRIKE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(0, 2.0f),
                            Expression.stop(6, 2.5f),
                            Expression.stop(11, 3.2f),
                            Expression.stop(16, 4.0f),
                            Expression.stop(22, 4.8f)
                        )
                    ),
                    PropertyFactory.circleColor(coreSparkColor),
                    PropertyFactory.circleOpacity(0.98f),
                    PropertyFactory.visibility(Property.VISIBLE)
                )
            }
        )
    } else {
        existingSpark.setProperties(
            PropertyFactory.circleColor(coreSparkColor),
            PropertyFactory.circleOpacity(0.98f),
            PropertyFactory.visibility(Property.VISIBLE)
        )
    }

    val showLabels = displayMode != HeatmapDisplayMode.HEATMAP_GLOW
    val labelVisibility = if (showLabels) Property.VISIBLE else Property.NONE
    val labelColor = if (isDark) DARK_LABEL_TEXT else LIGHT_LABEL_TEXT
    val labelHalo = if (isDark) DARK_LABEL_HALO else LIGHT_LABEL_HALO
    val existingSymbol = style.getLayerAs<SymbolLayer>(MapStyleHelper.SYMBOL_LAYER_ID)
    if (existingSymbol == null) {
        val symbolLayer = SymbolLayer(MapStyleHelper.SYMBOL_LAYER_ID, MapStyleHelper.FIRST_STRIKE_SOURCE_ID).apply {
            minZoom = 11f
            setProperties(
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textSize(12f),
                PropertyFactory.textOffset(arrayOf(0f, 1.35f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textColor(labelColor),
                PropertyFactory.textHaloColor(labelHalo),
                PropertyFactory.textHaloWidth(1.5f),
                PropertyFactory.visibility(labelVisibility)
            )
        }
        style.addLayer(symbolLayer)
    } else {
        existingSymbol.setProperties(
            PropertyFactory.textColor(labelColor),
            PropertyFactory.textHaloColor(labelHalo),
            PropertyFactory.visibility(labelVisibility)
        )
    }
}
