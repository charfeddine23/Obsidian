package com.example.ui.screens.inventory

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun Luxury7DayAutoShieldCard(
    currentLang: String,
    isActiveNow: Boolean,
    remainingText: String?,
    totalTriggeredCount: Int,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "luxury_7d_shield_anim")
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
    val sageTint = Color(0xFFA9C3B4)
    val emerald = Color(0xFF10B981)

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
                                    sageTint.copy(alpha = 0.08f * pulseWave),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.8f, size.height * 0.2f),
                                radius = r
                            ),
                            center = Offset(size.width * 0.8f, size.height * 0.2f),
                            radius = r
                        )
                    }
                }
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1D2220),
                            Color(0xFF161918)
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    val rad = Math.toRadians(animAngleState.value.toDouble())
                    val dx = cos(rad).toFloat()
                    val dy = sin(rad).toFloat()
                    val brush = Brush.linearGradient(
                        colors = listOf(champagneGold, sageTint, champagneGold),
                        start = Offset(size.width * 0.5f * (1f - dx), size.height * 0.5f * (1f - dy)),
                        end = Offset(size.width * 0.5f * (1f + dx), size.height * 0.5f * (1f + dy))
                    )
                    val strokePx = 1.4.dp.toPx()
                    val corner = 22.dp.toPx()
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = strokePx)
                    )
                }
                .testTag("inv_shield_7day_luxury")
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
                            .background(Color(0xFF282E2B))
                            .border(1.2.dp, champagneGold.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = locText(currentLang, "درع الـ 7 أيام التلقائي", "Bouclier Auto 7j", "7-Day Auto Shield"),
                            tint = champagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF282E2B))
                            .border(1.dp, champagneGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "×$totalTriggeredCount",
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
                        text = locText(currentLang, "درع الـ 7 أيام التلقائي", "Bouclier Auto 7j", "7-Day Auto Shield"),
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
                        text = locText(
                            currentLang,
                            "نخبوي تلقائي • 3–5/يوم",
                            "ÉLITE AUTO • 3–5/Jour",
                            "LUXURY AUTO • 3–5/Day"
                        ),
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = champagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isActiveNow && remainingText != null) {
                            locText(
                                currentLang,
                                "متبقي: $remainingText",
                                "Reste : $remainingText",
                                "Left: $remainingText"
                            )
                        } else {
                            locText(
                                currentLang,
                                "تفعيل تلقائي عند 3–5 سترايكات",
                                "Auto dès 3–5 strikes/jour",
                                "Triggers on 3–5 daily strikes"
                            )
                        },
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = if (isActiveNow) emerald else Color(0xFFC2CBC5),
                        fontWeight = if (isActiveNow) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isActiveNow) emerald.copy(alpha = 0.2f)
                            else Color(0xFF282E2B)
                        )
                        .border(
                            1.dp,
                            if (isActiveNow) emerald else champagneGold.copy(alpha = 0.6f),
                            RoundedCornerShape(50)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isActiveNow) {
                            locText(currentLang, "مفعّل الآن", "Actif", "Active Now")
                        } else {
                            locText(currentLang, "تفعيل تلقائي", "Déclenchement Auto", "Auto Trigger")
                        },
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = if (isActiveNow) emerald else champagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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

@Composable
internal fun InventoryShieldCard(
    title: String,
    rarity: String,
    currentLang: String,
    isDarkTheme: Boolean,
    count: Int,
    isCurrentlyActive: Boolean,
    accentColor: Color,
    icon: ImageVector,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    cardTag: String,
    activateBtnTag: String,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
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
                    width = if (isCurrentlyActive) 1.6.dp else 1.dp,
                    color = if (isCurrentlyActive) activeEmerald else palette.cardBorder,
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
                        text = "×$count",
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = rarity,
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCurrentlyActive) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = locText(currentLang, "• نشط الآن", "• Actif", "• Active Now"),
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = activeEmerald,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onActivate,
                    enabled = count > 0,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    border = if (count > 0) null else BorderStroke(1.dp, palette.cardBorder),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ctaBackground,
                        contentColor = palette.ctaContent,
                        disabledContainerColor = palette.softSurface,
                        disabledContentColor = palette.inkMuted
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
internal fun InventoryKeyCard(
    title: String,
    rarity: String,
    usesLabel: String,
    count: Int,
    accentColor: Color,
    isDarkTheme: Boolean,
    onLongPress1s: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val displayAccent = readableInventoryAccent(accentColor, isDarkTheme)
    val cardShape = RoundedCornerShape(22.dp)

    LongPressTooltipContainer(onLongPress1s = onLongPress1s, modifier = modifier) { isHolding, progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 152.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardShape)
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, cardShape)
                .testTag(testTag)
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
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = title,
                            tint = displayAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    EditorialPillBadge(
                        text = "$count / 30",
                        palette = palette,
                        backgroundColor = palette.sagePillBg,
                        textColor = palette.sagePillText,
                        borderColor = palette.cardBorder
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = rarity,
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        color = displayAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = usesLabel,
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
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
