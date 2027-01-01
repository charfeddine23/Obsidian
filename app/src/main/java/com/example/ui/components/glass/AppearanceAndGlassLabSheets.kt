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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LiquidGlassConfigDefaults
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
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

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val activeCyan = palette.inkPrimary
    val activeViolet = palette.sagePillText
    val activeEmerald = palette.verifiedEmerald
    val titleColor = palette.inkPrimary
    val descColor = palette.inkSecondary
    val cardBg = palette.cardBackground
    val cardBorder = palette.cardBorder

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("appearance_settings_sheet")
    ) {
        // Subtle editorial sage ambient orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension < 4f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.sageHeroTop.copy(alpha = if (isDarkTheme) 0.35f else 0.50f),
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
                        palette.sageHeroBottom.copy(alpha = if (isDarkTheme) 0.25f else 0.38f),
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
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cancel),
                            tint = titleColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.appearance_title),
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = stringResource(R.string.appearance_subtitle),
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        color = descColor
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(1.dp, cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = palette.sagePillText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // 1. Theme Mode Selector Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (themeMode) {
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                            },
                            contentDescription = null,
                            tint = titleColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.theme_mode_title),
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = titleColor
                        )
                        Text(
                            text = stringResource(R.string.theme_mode_desc),
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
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
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) palette.ctaBackground
                                    else palette.softSurface
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) palette.ctaBackground else cardBorder,
                                    shape = RoundedCornerShape(50)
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
                                tint = if (isSelected) palette.ctaContent else descColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) palette.ctaContent else descColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Bottom Bar Liquid Glass Mode Toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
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
                                .clip(CircleShape)
                                .background(palette.sagePillBg)
                                .border(1.dp, cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (glassConfig.customGlassEnabled) activeEmerald else titleColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.custom_glass_toggle_title),
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = titleColor
                            )
                            Text(
                                text = stringResource(R.string.custom_glass_toggle_desc),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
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
                            checkedThumbColor = cardBg,
                            checkedTrackColor = activeEmerald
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
                        palette = palette,
                        valueColor = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "التكبير"
                            "fr" -> "Zoom"
                            else -> "Lens"
                        },
                        value = String.format(Locale.US, "%.2fx", glassConfig.lensZoom),
                        palette = palette,
                        valueColor = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "المنحنى"
                            "fr" -> "Courbe"
                            else -> "Curve"
                        },
                        value = String.format(Locale.US, "%.1f", glassConfig.refractionCurve),
                        palette = palette,
                        valueColor = activeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    OpticsMiniChip(
                        label = when (currentLang) {
                            "ar" -> "التشتت"
                            "fr" -> "Prisme"
                            else -> "RGB"
                        },
                        value = "${(glassConfig.dispersion * 100f).roundToInt()}%",
                        palette = palette,
                        valueColor = palette.crimsonAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Liquid Glass Lab (AGSL) Entry Card/Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.sageHeroTop, palette.sageHeroBottom)
                        )
                    )
                    .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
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
                                .clip(CircleShape)
                                .background(palette.cardBackground)
                                .border(1.dp, cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(R.string.liquid_glass_lab_title),
                                tint = titleColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.liquid_glass_lab_title),
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = titleColor
                            )
                            Text(
                                text = stringResource(R.string.liquid_glass_lab_desc),
                                fontSize = 12.sp,
                                fontFamily = PlusJakartaSans,
                                lineHeight = 16.sp,
                                color = descColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.ctaBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = palette.ctaContent,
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
    palette: EditorialProfilePalette,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlayfairDisplay,
            color = valueColor,
            maxLines = 1
        )
    }
}


