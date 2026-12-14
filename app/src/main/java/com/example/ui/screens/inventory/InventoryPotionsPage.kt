package com.example.ui.screens.inventory

import android.view.SoundEffectConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.PotionType
import com.example.data.profile.ProfileManager
import com.example.ui.theme.DayCyan
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper
import kotlin.math.cos
import kotlin.math.sin

private enum class PotionGridKind {
    PULSE,
    SHADOW,
    GABRIEL,
    CRYO,
    ETERNAL
}

@Composable
fun PotionsSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    pulseElixirCount: Int,
    pulseUsesLeft: Int,
    shadowSerumCount: Int,
    isShadowActive: Boolean,
    gabrielDropletCount: Int,
    isGabrielActive: Boolean,
    cryoInfusionCount: Int,
    hasCryoArmed: Boolean,
    eternalRebirthCount: Int,
    hasRebirthImmunity: Boolean,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    val showPulse = pulseElixirCount > 0 || pulseUsesLeft > 0
    val showShadow = shadowSerumCount > 0 || isShadowActive
    val showGabriel = gabrielDropletCount > 0 || isGabrielActive
    val showCryo = cryoInfusionCount > 0 || hasCryoArmed
    val showEternal = eternalRebirthCount > 0 || hasRebirthImmunity

    val visiblePotions = remember(showPulse, showShadow, showGabriel, showCryo, showEternal) {
        buildList {
            if (showPulse) add(PotionGridKind.PULSE)
            if (showShadow) add(PotionGridKind.SHADOW)
            if (showGabriel) add(PotionGridKind.GABRIEL)
            if (showCryo) add(PotionGridKind.CRYO)
            if (showEternal) add(PotionGridKind.ETERNAL)
        }
    }
    val ownedTotal = pulseElixirCount + shadowSerumCount + gabrielDropletCount + cryoInfusionCount + eternalRebirthCount
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_potions"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubPageTopBar(
                title = locText(currentLang, "العقاقير", "Potions", "Potions"),
                subtitle = locText(
                    currentLang,
                    "العقاقير المتوفرة: $ownedTotal",
                    "Potions disponibles : $ownedTotal",
                    "Owned Potions: $ownedTotal"
                ),
                accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                icon = Icons.Default.Science,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        if (visiblePotions.isEmpty()) {
            item {
                EmptyInventoryCategoryCard(
                    icon = Icons.Default.Science,
                    title = locText(
                        currentLang,
                        "لا توجد عقاقير في مخزونك حالياً",
                        "Aucune potion dans votre inventaire",
                        "No Potions in Your Inventory Yet"
                    ),
                    subtitle = locText(
                        currentLang,
                        "افتح المحطات في خارطة الطريق لكسب العقاقير والجرعات السيبرانية.",
                        "Débloquez des stations dans la Feuille de route pour gagner des potions.",
                        "Unlock Roadmap stations to earn cybernetic potions and activate them here."
                    ),
                    accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_potions_empty_state"
                )
            }
        } else {
            items(
                items = visiblePotions.chunked(2),
                key = { row -> row.joinToString("_") { it.name } }
            ) { rowPotions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPotions.forEach { kind ->
                        when (kind) {
                            PotionGridKind.PULSE -> InventoryPotionCard(
                                title = PotionType.PULSE_ELIXIR.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الأولى", "Niveau 1", "Tier 1"),
                                rarity = locText(currentLang, "شائع", "COMMON", "COMMON"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = pulseElixirCount,
                                statusBadge = if (pulseUsesLeft > 0) {
                                    locText(
                                        currentLang,
                                        "نشط ($pulseUsesLeft استخدامات)",
                                        "Actif ($pulseUsesLeft util.)",
                                        "Active ($pulseUsesLeft uses)"
                                    )
                                } else null,
                                accentColor = PotionType.PULSE_ELIXIR.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.Bolt,
                                canActivate = pulseElixirCount > 0,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.usePulseElixir(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.PULSE_ELIXIR, currentLang))
                                },
                                cardTag = "inv_potion_pulse",
                                activateBtnTag = "inv_activate_potion_pulse",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.SHADOW -> InventoryPotionCard(
                                title = PotionType.SHADOW_GRIP_SERUM.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الثانية", "Niveau 2", "Tier 2"),
                                rarity = locText(currentLang, "غير شائع", "UNCOMMON", "UNCOMMON"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = shadowSerumCount,
                                statusBadge = if (isShadowActive) {
                                    locText(
                                        currentLang,
                                        "نشط (تبطيء 50%)",
                                        "Actif (-50 %)",
                                        "Active (50% Slow)"
                                    )
                                } else null,
                                accentColor = PotionType.SHADOW_GRIP_SERUM.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.Science,
                                canActivate = shadowSerumCount > 0 && !isShadowActive,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useShadowSerum(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.SHADOW_GRIP_SERUM, currentLang))
                                },
                                cardTag = "inv_potion_shadow",
                                activateBtnTag = "inv_activate_potion_shadow",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.GABRIEL -> InventoryPotionCard(
                                title = PotionType.GABRIEL_PURITY_DROPLET.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الثالثة", "Niveau 3", "Tier 3"),
                                rarity = locText(currentLang, "نادر", "RARE", "RARE"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = gabrielDropletCount,
                                statusBadge = if (isGabrielActive) {
                                    locText(
                                        currentLang,
                                        "نشط تلقائياً (+50%)",
                                        "Actif Auto (+50 %)",
                                        "Auto-Active (+50%)"
                                    )
                                } else null,
                                accentColor = PotionType.GABRIEL_PURITY_DROPLET.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.WaterDrop,
                                canActivate = false,
                                onActivate = {},
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.GABRIEL_PURITY_DROPLET, currentLang))
                                },
                                cardTag = "inv_potion_gabriel",
                                activateBtnTag = "inv_activate_potion_gabriel",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.CRYO -> InventoryPotionCard(
                                title = PotionType.ABSOLUTE_CRYO_INFUSION.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الرابعة", "Niveau 4", "Tier 4"),
                                rarity = locText(currentLang, "ملحمي", "EPIC", "EPIC"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = cryoInfusionCount,
                                statusBadge = if (hasCryoArmed) {
                                    locText(
                                        currentLang,
                                        "مسلّح (+100)",
                                        "Armé (+100)",
                                        "Armed (+100)"
                                    )
                                } else null,
                                accentColor = PotionType.ABSOLUTE_CRYO_INFUSION.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.AcUnit,
                                canActivate = cryoInfusionCount > 0 && !hasCryoArmed,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useCryoInfusion(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.ABSOLUTE_CRYO_INFUSION, currentLang))
                                },
                                cardTag = "inv_potion_cryo",
                                activateBtnTag = "inv_activate_potion_cryo",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.ETERNAL -> EternalResurgenceLegendaryCard(
                                currentLang = currentLang,
                                count = eternalRebirthCount,
                                isActiveImmunity = hasRebirthImmunity,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useEternalRebirth(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.ETERNAL_REBIRTH_ELIXIR, currentLang))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                    if (rowPotions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun InventoryPotionCard(
    title: String,
    subtitle: String,
    rarity: String,
    currentLang: String,
    isDarkTheme: Boolean,
    count: Int,
    statusBadge: String?,
    accentColor: Color,
    icon: ImageVector,
    canActivate: Boolean,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    cardTag: String,
    activateBtnTag: String,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
    val hasActiveStatus = !statusBadge.isNullOrBlank()
    val cardShape = RoundedCornerShape(22.dp)

    LongPressTooltipContainer(onLongPress1s = onLongPress1s, modifier = modifier) { isHolding, progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 186.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardShape)
                .background(palette.cardBackground)
                .border(
                    width = if (hasActiveStatus) 1.6.dp else 1.dp,
                    color = if (hasActiveStatus) activeEmerald else palette.cardBorder,
                    shape = cardShape
                )
                .testTag(cardTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = displayAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    EditorialPillBadge(
                        text = "$count / 3",
                        palette = palette,
                        backgroundColor = palette.sagePillBg,
                        textColor = palette.sagePillText,
                        borderColor = palette.cardBorder
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 14.5.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$subtitle • $rarity",
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasActiveStatus) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = statusBadge!!,
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = activeEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (canActivate) {
                    Button(
                        onClick = onActivate,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag(activateBtnTag)
                    ) {
                        Text(
                            locText(currentLang, "تفعيل", "Activer", "Activate"),
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (hasActiveStatus) activeEmerald.copy(alpha = 0.14f)
                                else palette.softSurface
                            )
                            .border(
                                1.dp,
                                if (hasActiveStatus) activeEmerald.copy(alpha = 0.5f)
                                else palette.cardBorder,
                                RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = statusBadge ?: locText(currentLang, "جاهز", "Prêt", "Ready"),
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = if (hasActiveStatus) activeEmerald else palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isHolding) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(palette.ctaBackground)
                )
            }
        }
    }
}

@Composable
private fun EternalResurgenceLegendaryCard(
    currentLang: String,
    count: Int,
    isActiveImmunity: Boolean,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eternal_potion_anim")
    val animAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    val pulseWave by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_wave"
    )
    val champagneGold = Color(0xFFD9B65C)
    val roseAmber = Color(0xFFE5989B)

    val rad = Math.toRadians(animAngle.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()

    val ultraLuxuryBrush = Brush.linearGradient(
        colors = listOf(champagneGold, roseAmber, champagneGold),
        start = Offset(220f * (1f - dx), 120f * (1f - dy)),
        end = Offset(220f * (1f + dx), 120f * (1f + dy))
    )

    val effectiveShape = RoundedCornerShape(22.dp)
    LongPressTooltipContainer(onLongPress1s = onLongPress1s, modifier = modifier) { isHolding, progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 186.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = effectiveShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(effectiveShape)
                .drawBehind {
                    val r = size.width * 0.72f
                    if (size.minDimension >= 2f && r >= 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    champagneGold.copy(alpha = 0.16f * pulseWave),
                                    roseAmber.copy(alpha = 0.10f * pulseWave),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = r
                            ),
                            radius = r
                        )
                    }
                }
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF211A1E),
                            Color(0xFF171416)
                        )
                    )
                )
                .border(1.5.dp, ultraLuxuryBrush, effectiveShape)
                .testTag("inv_potion_eternal_resurgence")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .scale(0.97f + pulseWave * 0.03f)
                            .clip(CircleShape)
                            .background(Color(0xFF2C2328))
                            .border(1.4.dp, ultraLuxuryBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = PotionType.ETERNAL_REBIRTH_ELIXIR.getLocalizedName(currentLang),
                            tint = champagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2C2328))
                            .border(1.dp, champagneGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isActiveImmunity) {
                                locText(currentLang, "أبدي ✓", "Éternel ✓", "Eternal ✓")
                            } else "$count / 3",
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = champagneGold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column {
                    Text(
                        text = PotionType.ETERNAL_REBIRTH_ELIXIR.getLocalizedName(currentLang),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = Color(0xFFF5F3EC),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = locText(currentLang, "أسطوري • الفئة 5", "LÉGENDAIRE 5", "LEGENDARY TIER 5"),
                        fontSize = 9.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = champagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = PotionType.ETERNAL_REBIRTH_ELIXIR.getLocalizedDescription(currentLang),
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = Color(0xFFD6CEC8),
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (count > 0 && !isActiveImmunity) {
                    Button(
                        onClick = onActivate,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("inv_activate_potion_eternal"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = champagneGold,
                            contentColor = Color(0xFF181A1C)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            locText(currentLang, "تفعيل الأبدي", "Activer Éternel", "Activate"),
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2C2328))
                            .border(1.dp, champagneGold.copy(alpha = 0.6f), RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isActiveImmunity) {
                                locText(currentLang, "أبدي مفعّل ✓", "Éternel Actif ✓", "Eternal Active ✓")
                            } else {
                                locText(currentLang, "مناعة أبدية", "Immunité", "Immunity")
                            },
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = champagneGold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isHolding) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(champagneGold)
                )
            }
        }
    }
}
