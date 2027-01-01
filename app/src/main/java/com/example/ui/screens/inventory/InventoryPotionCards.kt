package com.example.ui.screens.inventory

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.PotionType
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun InventoryPotionCard(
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
                        statusBadge?.let { activeBadge ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeBadge,
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = activeEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
internal fun EternalResurgenceLegendaryCard(
    currentLang: String,
    count: Int,
    isActiveImmunity: Boolean,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eternal_potion_anim")
    val animAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    val pulseWaveState = infiniteTransition.animateFloat(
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
                    val pulseWave = pulseWaveState.value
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
                .drawWithContent {
                    drawContent()
                    val rad = Math.toRadians(animAngleState.value.toDouble())
                    val dx = cos(rad).toFloat()
                    val dy = sin(rad).toFloat()
                    val brush = Brush.linearGradient(
                        colors = listOf(champagneGold, roseAmber, champagneGold),
                        start = Offset(size.width * 0.5f * (1f - dx), size.height * 0.5f * (1f - dy)),
                        end = Offset(size.width * 0.5f * (1f + dx), size.height * 0.5f * (1f + dy))
                    )
                    val strokePx = 1.5.dp.toPx()
                    val corner = 22.dp.toPx()
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = strokePx)
                    )
                }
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
                            .graphicsLayer {
                                val s = 0.97f + pulseWaveState.value * 0.03f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF2C2328))
                            .drawWithContent {
                                drawContent()
                                val rad = Math.toRadians(animAngleState.value.toDouble())
                                val dx = cos(rad).toFloat()
                                val dy = sin(rad).toFloat()
                                val brush = Brush.linearGradient(
                                    colors = listOf(champagneGold, roseAmber, champagneGold),
                                    start = Offset(size.width * 0.5f * (1f - dx), size.height * 0.5f * (1f - dy)),
                                    end = Offset(size.width * 0.5f * (1f + dx), size.height * 0.5f * (1f + dy))
                                )
                                val strokePx = 1.4.dp.toPx()
                                drawCircle(
                                    brush = brush,
                                    radius = (size.minDimension - strokePx) / 2f,
                                    style = Stroke(width = strokePx)
                                )
                            },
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
