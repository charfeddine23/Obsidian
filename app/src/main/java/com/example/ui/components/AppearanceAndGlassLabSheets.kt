package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CosmicDarkBg
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassBg
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LiquidGlassConfigDefaults
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen in-tree Appearance overlay opened from Settings -> Appearance.
 * Contains Theme Mode selection (System/Light/Dark), Custom Liquid Glass Mode switch
 * (making every button & container across the app genuinely glassy), and the entry
 * button into Liquid Glass Lab (AGSL).
 */
@Composable
fun AppearanceSettingsSheet(
    viewModel: IndividualViewModel,
    onDismiss: () -> Unit,
    onOpenLiquidGlassLab: () -> Unit,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler { onDismiss() }

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val glassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()

    val activeCyan = if (isDarkTheme) NeonCyan else DayCyan
    val activeViolet = if (isDarkTheme) NeonViolet else DayPurple
    val activeEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else DayTextPrimary
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
    val cardBg = if (isDarkTheme) Color(0xCC0D182E) else Color(0xEBFFFFFF)
    val cardBorder = if (isDarkTheme) Color(0x4538BDF8) else Color(0xFFCBD5E1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDarkTheme) {
                    CosmicDarkBg.copy(alpha = 0.96f)
                } else {
                    DayGlassBg.copy(alpha = 0.97f)
                }
            )
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("appearance_settings_sheet")
    ) {
        // Subtle ambient orbs behind appearance sheet
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension < 4f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeCyan.copy(alpha = if (isDarkTheme) 0.16f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeViolet.copy(alpha = if (isDarkTheme) 0.14f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.78f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.15f, size.height * 0.78f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("appearance_close_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        shape = CircleShape,
                                        accentColor = activeCyan,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 22.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(activeCyan.copy(alpha = 0.14f))
                                        .border(1.dp, activeCyan.copy(alpha = 0.45f), CircleShape)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cancel),
                            tint = activeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.appearance_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Black,
                        color = titleColor
                    )
                    Text(
                        text = stringResource(R.string.appearance_subtitle),
                        fontSize = 12.sp,
                        color = descColor
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(activeViolet.copy(alpha = 0.16f))
                        .border(1.dp, activeViolet.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = activeViolet,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // 1. Theme Mode Selector Card (Moved from Settings Drawer)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (glassConfig.customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                accentColor = activeCyan,
                                isDarkTheme = isDarkTheme
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(cardBg)
                                .border(1.1.dp, cardBorder, RoundedCornerShape(20.dp))
                        }
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(activeCyan.copy(alpha = 0.15f))
                            .border(1.dp, activeCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (themeMode) {
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                            },
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.theme_mode_title),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = titleColor
                        )
                        Text(
                            text = stringResource(R.string.theme_mode_desc),
                            fontSize = 11.5.sp,
                            color = descColor
                        )
                    }
                }

                val themeOptions = listOf(
                    Triple(
                        AppThemeMode.SYSTEM,
                        stringResource(R.string.theme_system),
                        Icons.Default.BrightnessAuto to "theme_mode_system"
                    ),
                    Triple(
                        AppThemeMode.LIGHT,
                        stringResource(R.string.theme_light),
                        Icons.Default.LightMode to "theme_mode_light"
                    ),
                    Triple(
                        AppThemeMode.DARK,
                        stringResource(R.string.theme_dark),
                        Icons.Default.DarkMode to "theme_mode_dark"
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themeOptions.forEach { (mode, label, iconAndTag) ->
                        val (modeIcon, tag) = iconAndTag
                        val isSelected = themeMode == mode
                        val accent = when (mode) {
                            AppThemeMode.LIGHT -> if (isDarkTheme) NeonAmber else DayOrange
                            AppThemeMode.DARK -> if (isDarkTheme) NeonViolet else DayPurple
                            AppThemeMode.SYSTEM -> activeCyan
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (glassConfig.customGlassEnabled) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accent,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            selected = isSelected,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) accent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                else if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFF1F5F9)
                                            )
                                            .border(
                                                width = if (isSelected) 1.4.dp else 1.dp,
                                                color = if (isSelected) accent else cardBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                    }
                                )
                                .clickable { viewModel.setThemeMode(mode) }
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                                .testTag(tag),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = label,
                                tint = if (isSelected) accent else descColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) accent else descColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Custom Liquid Glass Mode Global Toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (glassConfig.customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                accentColor = activeEmerald,
                                secondaryColor = activeCyan,
                                isDarkTheme = isDarkTheme
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(cardBg)
                                .border(1.1.dp, cardBorder, RoundedCornerShape(20.dp))
                        }
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    (if (glassConfig.customGlassEnabled) activeEmerald else activeCyan)
                                        .copy(alpha = 0.16f)
                                )
                                .border(
                                    1.dp,
                                    if (glassConfig.customGlassEnabled) activeEmerald else activeCyan.copy(alpha = 0.45f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (glassConfig.customGlassEnabled) activeEmerald else activeCyan,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.custom_glass_toggle_title),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = titleColor
                            )
                            Text(
                                text = stringResource(R.string.custom_glass_toggle_desc),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = descColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = glassConfig.customGlassEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setCustomGlassEnabled(enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = activeEmerald,
                            checkedTrackColor = activeEmerald.copy(alpha = 0.42f)
                        ),
                        modifier = Modifier.testTag("custom_glass_enabled_switch")
                    )
                }

                // Live AGSL Optics Summary Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "الحافة"
                            "fr" -> "Bord"
                            else -> "Falloff"
                        },
                        value = "${(glassConfig.edgeFalloff * 100f).roundToInt()}%",
                        accent = activeCyan,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "التكبير"
                            "fr" -> "Zoom"
                            else -> "Lens"
                        },
                        value = String.format(Locale.US, "%.2fx", glassConfig.lensZoom),
                        accent = activeViolet,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "المنحنى"
                            "fr" -> "Courbe"
                            else -> "Curve"
                        },
                        value = String.format(Locale.US, "%.1f", glassConfig.refractionCurve),
                        accent = activeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "التشتت"
                            "fr" -> "Prisme"
                            else -> "RGB"
                        },
                        value = "${(glassConfig.dispersion * 100f).roundToInt()}%",
                        accent = if (isDarkTheme) NeonRose else DayRose,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Liquid Glass Lab (AGSL) Entry Card/Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .liquidGlassSurface(
                        accentColor = activeViolet,
                        secondaryColor = activeCyan,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        configOverride = glassConfig,
                        forceGlass = true
                    )
                    .clickable(onClick = onOpenLiquidGlassLab)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .testTag("open_liquid_glass_lab_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            activeCyan.copy(alpha = 0.28f),
                                            activeViolet.copy(alpha = 0.28f)
                                        )
                                    )
                                )
                                .border(1.2.dp, activeCyan.copy(alpha = 0.78f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(R.string.liquid_glass_lab_title),
                                tint = activeCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.liquid_glass_lab_title),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = titleColor
                            )
                            Text(
                                text = stringResource(R.string.liquid_glass_lab_desc),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = descColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(activeCyan.copy(alpha = 0.18f))
                            .border(1.dp, activeCyan.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpticsMiniChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(0.9.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = accent.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
    }
}

/**
 * Interactive Liquid Glass Lab (AGSL) studio:
 * - Live 60–90 FPS animated backdrop stage with colorful gradient cards scrolling underneath
 *   a draggable AGSL optical refraction glass lens connected directly to RuntimeShader uniforms.
 * - "Optics & Shader Controls" bottom panel with all 6 base parameters + 4 real-time optical
 *   refraction controls (Edge Falloff, Lens Magnification, Refraction Curve, Chromatic Dispersion)
 *   and a Reset button that resets all values to their defaults.
 */
@Composable
fun LiquidGlassLabSheet(
    viewModel: IndividualViewModel,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler { onDismiss() }

    val glassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()

    val activeCyan = if (isDarkTheme) NeonCyan else DayCyan
    val activeViolet = if (isDarkTheme) NeonViolet else DayPurple
    val activeEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val activeAmber = if (isDarkTheme) NeonAmber else DayOrange
    val activeRose = if (isDarkTheme) NeonRose else DayRose
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else DayTextPrimary
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

    var stageScrollActive by remember { mutableStateOf(!isRobolectricTestRuntime()) }
    var scrollPhasePx by remember { mutableFloatStateOf(0f) }
    var lensDragOffset by remember { mutableStateOf(Offset.Zero) }

    // Smooth 60–90 FPS continuous card stream underneath the floating glass lens
    LaunchedEffect(stageScrollActive) {
        if (!stageScrollActive) return@LaunchedEffect
        var lastFrameMs = -1L
        while (stageScrollActive) {
            withFrameMillis { frameMs ->
                if (lastFrameMs >= 0L) {
                    val dtSec = ((frameMs - lastFrameMs).coerceIn(0L, 64L)) / 1000f
                    scrollPhasePx += dtSec * 82f
                }
                lastFrameMs = frameMs
            }
        }
    }

    val stageCards = remember {
        listOf(
            Triple("CYBER AURORA", Color(0xFF06B6D4), Color(0xFF6366F1)),
            Triple("SOLAR FLARE", Color(0xFFF97316), Color(0xFFEF4444)),
            Triple("PRISM ORCHID", Color(0xFFEC4899), Color(0xFF8B5CF6)),
            Triple("EMERALD CORE", Color(0xFF10B981), Color(0xFF0EA5E9)),
            Triple("GOLD MATRIX", Color(0xFFFACC15), Color(0xFFFB7185))
        )
    }

    val density = LocalDensity.current
    val stageBackdropLayer = rememberGraphicsLayer()
    var stageRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDarkTheme) {
                    CosmicDarkBg.copy(alpha = 0.98f)
                } else {
                    DayGlassBg.copy(alpha = 0.98f)
                }
            )
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("liquid_glass_lab_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Lab Header + Synced Custom Glass Enable Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lab_close_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                accentColor = activeCyan,
                                isDarkTheme = isDarkTheme,
                                isButton = true,
                                configOverride = glassConfig,
                                cornerRadiusOverrideDp = 22.dp,
                                forceGlass = true
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cancel),
                            tint = activeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.liquid_glass_lab_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Black,
                        color = titleColor
                    )
                    Text(
                        text = when (currentLang) {
                            "ar" -> "اسحب العدسة الزجاجية فوق البطاقات الملونة لاختبار الانكسار"
                            "fr" -> "Faites glisser la lentille sur les cartes colorées en direct"
                            else -> "Drag glass lens over scrolling cards • 60–90 FPS AGSL"
                        },
                        fontSize = 11.sp,
                        color = descColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = glassConfig.customGlassEnabled,
                    onCheckedChange = { viewModel.setCustomGlassEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = activeEmerald,
                        checkedTrackColor = activeEmerald.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier.testTag("lab_enable_custom_glass_switch")
                )
            }

            // Live Interactive AGSL Refraction Stage (pinned at top so slider edits are always visible)
            var stageSizePx by remember { mutableStateOf(IntSize.Zero) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.2.dp,
                        activeCyan.copy(alpha = 0.42f),
                        RoundedCornerShape(24.dp)
                    )
                    .clipToBounds()
                    .onSizeChanged { stageSizePx = it }
                    .onGloballyPositioned { stageRootCoords = it }
                    .testTag("lab_refraction_stage")
            ) {
                val stageWpx = if (stageSizePx.width > 0) stageSizePx.width.toFloat() else with(density) { 360.dp.toPx() }
                val stageHpx = if (stageSizePx.height > 0) stageSizePx.height.toFloat() else with(density) { 220.dp.toPx() }
                val cardWidthDp = 152.dp
                val cardSpacingDp = 14.dp
                val cardStridePx = with(density) { (cardWidthDp + cardSpacingDp).toPx() }
                val totalTrackPx = cardStridePx * stageCards.size
                val lensWidthPx = with(density) { 236.dp.toPx() }
                val lensHeightPx = with(density) { 126.dp.toPx() }
                val maxDragX = ((stageWpx - lensWidthPx) * 0.45f).coerceAtLeast(16f)
                val maxDragY = ((stageHpx - lensHeightPx) * 0.42f).coerceAtLeast(12f)

                // Recorded Vibrant Backdrop Layer (refractable by AGSL lens)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            if (isAgslDeviceSupported()) {
                                stageBackdropLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(stageBackdropLayer)
                            } else {
                                drawContent()
                            }
                        }
                        .background(
                            Brush.linearGradient(
                                colors = if (isDarkTheme) {
                                    listOf(Color(0xFF070D1D), Color(0xFF101936), Color(0xFF071625))
                                } else {
                                    listOf(Color(0xFFE0F2FE), Color(0xFFF3E8FF), Color(0xFFFFEDD5))
                                }
                            )
                        )
                ) {
                    // Fine calibration grid behind scrolling cards so refraction & lens zoom pop visually
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridStep = 24.dp.toPx()
                        val gridColor = if (isDarkTheme) {
                            Color.White.copy(alpha = 0.08f)
                        } else {
                            Color(0xFF0F172A).copy(alpha = 0.08f)
                        }
                        var x = 0f
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += gridStep
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += gridStep
                        }
                    }

                    // Dual counter-scrolling colorful gradient ribbons
                    val wrappedOffset = scrollPhasePx % totalTrackPx
                    for (copyIdx in 0..stageCards.size * 2) {
                        val item = stageCards[copyIdx % stageCards.size]
                        val xPx = (copyIdx * cardStridePx) - wrappedOffset - cardStridePx * 0.4f
                        if (xPx > -cardStridePx && xPx < stageWpx + cardStridePx) {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = xPx.roundToInt(),
                                            y = if (copyIdx % 2 == 0) 20 else 44
                                        )
                                    }
                                    .size(width = cardWidthDp, height = 162.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(item.second, item.third)
                                        )
                                    )
                                    .border(
                                        1.4.dp,
                                        Color.White.copy(alpha = 0.48f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .padding(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.28f))
                                    )
                                    Column {
                                        Text(
                                            text = item.first,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PlusJakartaSans,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "RGB • PRISM",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Draggable AGSL Optical Glass Preview Card
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset {
                            IntOffset(
                                x = lensDragOffset.x.roundToInt(),
                                y = lensDragOffset.y.roundToInt()
                            )
                        }
                        .size(width = 236.dp, height = 126.dp)
                        .pointerInput(maxDragX, maxDragY) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                lensDragOffset = Offset(
                                    x = (lensDragOffset.x + dragAmount.x).coerceIn(-maxDragX, maxDragX),
                                    y = (lensDragOffset.y + dragAmount.y).coerceIn(-maxDragY, maxDragY)
                                )
                            }
                        }
                        .liquidGlassBackdropRefraction(
                            backdropLayer = if (isAgslDeviceSupported()) stageBackdropLayer else null,
                            backdropCoordsProvider = { stageRootCoords },
                            cornerRadiusDp = glassConfig.cornerRadiusDp.dp,
                            config = glassConfig,
                            accentColor = activeCyan,
                            isDarkTheme = isDarkTheme
                        )
                        .padding(14.dp)
                        .testTag("lab_preview_glass_card"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "AGSL Liquid Glass",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = if (isDarkTheme) Color.White else DayTextPrimary
                        )
                        Text(
                            text = "Zoom ${String.format(Locale.US, "%.2fx", glassConfig.lensZoom)} • Curve ${String.format(Locale.US, "%.1f", glassConfig.refractionCurve)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeCyan
                        )
                        Text(
                            text = "Falloff ${(glassConfig.edgeFalloff * 100f).roundToInt()}% • RGB ${(glassConfig.dispersion * 100f).roundToInt()}%",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextSecondary
                        )
                    }
                }

                // Stage Stream Play/Pause Pill
                IconButton(
                    onClick = { stageScrollActive = !stageScrollActive },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(48.dp)
                        .testTag("lab_stage_scroll_toggle_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDarkTheme) Color(0xB8091224) else Color(0xD8FFFFFF)
                            )
                            .border(1.dp, activeCyan.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (stageScrollActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (stageScrollActive) "Pause cards" else "Play cards",
                            tint = activeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Optics & Shader Controls Bottom Sheet / Panel (independently scrollable below pinned preview)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .liquidGlassSurface(
                        accentColor = activeCyan,
                        secondaryColor = activeViolet,
                        isDarkTheme = isDarkTheme,
                        configOverride = glassConfig,
                        forceGlass = true
                    )
                    .testTag("lab_optics_controls_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.optics_controls_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Black,
                            color = titleColor
                        )
                        Text(
                            text = "RuntimeShader • 10 Uniforms Live",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = activeCyan
                        )
                    }

                    GlassOutlinedButton(
                        onClick = {
                            lensDragOffset = Offset.Zero
                            viewModel.resetLiquidGlassOptics()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lab_reset_optics_btn"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.optics_reset_btn),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeCyan
                        )
                    }
                }

                HorizontalDivider(color = activeCyan.copy(alpha = 0.22f))

                // 6 Base Optical Controls
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_corner_radius),
                    uniformTag = "uCornerRadius",
                    valueText = "${glassConfig.cornerRadiusDp.roundToInt()} dp",
                    value = glassConfig.cornerRadiusDp,
                    valueRange = LiquidGlassConfigDefaults.CORNER_RADIUS_RANGE,
                    accent = activeCyan,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(cornerRadiusDp = v) } },
                    testTag = "lab_slider_corner_radius"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_blur_intensity),
                    uniformTag = "blurRadius",
                    valueText = "${glassConfig.blurIntensityDp.roundToInt()} dp",
                    value = glassConfig.blurIntensityDp,
                    valueRange = LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE,
                    accent = activeCyan,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(blurIntensityDp = v) } },
                    testTag = "lab_slider_blur_intensity"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_refraction),
                    uniformTag = "uRefraction",
                    valueText = "${(glassConfig.refraction * 100f).roundToInt()}%",
                    value = glassConfig.refraction,
                    valueRange = LiquidGlassConfigDefaults.REFRACTION_RANGE,
                    accent = activeViolet,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(refraction = v) } },
                    testTag = "lab_slider_refraction"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_specular_rim),
                    uniformTag = "uSpecularRim",
                    valueText = "${(glassConfig.specularRim * 100f).roundToInt()}%",
                    value = glassConfig.specularRim,
                    valueRange = LiquidGlassConfigDefaults.SPECULAR_RIM_RANGE,
                    accent = activeCyan,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(specularRim = v) } },
                    testTag = "lab_slider_specular_rim"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_tint_scrim),
                    uniformTag = "uTintScrim",
                    valueText = "${(glassConfig.tintScrim * 100f).roundToInt()}%",
                    value = glassConfig.tintScrim,
                    valueRange = LiquidGlassConfigDefaults.TINT_SCRIM_RANGE,
                    accent = activeEmerald,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(tintScrim = v) } },
                    testTag = "lab_slider_tint_scrim"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_accent_glow),
                    uniformTag = "uAccentGlow",
                    valueText = "${(glassConfig.accentGlow * 100f).roundToInt()}%",
                    value = glassConfig.accentGlow,
                    valueRange = LiquidGlassConfigDefaults.ACCENT_GLOW_RANGE,
                    accent = activeViolet,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(accentGlow = v) } },
                    testTag = "lab_slider_accent_glow"
                )

                HorizontalDivider(color = activeViolet.copy(alpha = 0.25f))

                // 4 Real-Time AGSL Optical Refraction Uniform Controls
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_edge_falloff),
                    uniformTag = "uEdgeFalloff",
                    valueText = "${(glassConfig.edgeFalloff * 100f).roundToInt()}%",
                    value = glassConfig.edgeFalloff,
                    valueRange = LiquidGlassConfigDefaults.EDGE_FALLOFF_RANGE,
                    accent = activeEmerald,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(edgeFalloff = v) } },
                    testTag = "lab_slider_edge_falloff"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_lens_zoom),
                    uniformTag = "uLensZoom",
                    valueText = String.format(Locale.US, "%.2fx", glassConfig.lensZoom),
                    value = glassConfig.lensZoom,
                    valueRange = LiquidGlassConfigDefaults.LENS_ZOOM_RANGE,
                    accent = activeAmber,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(lensZoom = v) } },
                    testTag = "lab_slider_lens_zoom"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_refraction_curve),
                    uniformTag = "uRefractionCurve",
                    valueText = String.format(Locale.US, "%.1f", glassConfig.refractionCurve),
                    value = glassConfig.refractionCurve,
                    valueRange = LiquidGlassConfigDefaults.REFRACTION_CURVE_RANGE,
                    accent = activeViolet,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(refractionCurve = v) } },
                    testTag = "lab_slider_refraction_curve"
                )
                OpticsControlSliderRow(
                    title = stringResource(R.string.optics_dispersion),
                    uniformTag = "uDispersion",
                    valueText = "${(glassConfig.dispersion * 100f).roundToInt()}%",
                    value = glassConfig.dispersion,
                    valueRange = LiquidGlassConfigDefaults.DISPERSION_RANGE,
                    accent = activeRose,
                    onValueChange = { v -> viewModel.updateLiquidGlassConfig { it.copy(dispersion = v) } },
                    testTag = "lab_slider_dispersion"
                )
                }
            }
        }
    }
}

@Composable
private fun OpticsControlSliderRow(
    title: String,
    uniformTag: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val titleColor = if (isDarkTheme) Color(0xFFF1F5F9) else DayTextPrimary
    val subColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uniformTag,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = subColor
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.8.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = valueText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = accent
                )
            }
        }

        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
