package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Individual
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Immutable
internal data class EditorialProfilePalette(
    val pageBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val sageHeroTop: Color,
    val sageHeroBottom: Color,
    val sagePillBg: Color,
    val sagePillText: Color,
    val dividerColor: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    val verifiedEmerald: Color,
    val softSurface: Color
)

@Composable
internal fun rememberEditorialProfilePalette(isDarkTheme: Boolean): EditorialProfilePalette =
    remember(isDarkTheme) {
        if (isDarkTheme) {
            EditorialProfilePalette(
                pageBackground = Color(0xFF0D1114),
                cardBackground = Color(0xFF151B20),
                cardBorder = Color(0xFF263038),
                sageHeroTop = Color(0xFF232E28),
                sageHeroBottom = Color(0xFF1A221E),
                sagePillBg = Color(0xFF25322C),
                sagePillText = Color(0xFFC8D7CE),
                dividerColor = Color(0xFF263038),
                inkPrimary = Color(0xFFF5F7F6),
                inkSecondary = Color(0xFFC2CBC5),
                inkMuted = Color(0xFF8C9690),
                ctaBackground = Color(0xFFF3F5F4),
                ctaContent = Color(0xFF15181A),
                verifiedEmerald = Color(0xFF10B981),
                softSurface = Color(0xFF1B2228)
            )
        } else {
            EditorialProfilePalette(
                pageBackground = Color(0xFFF3F5F4),
                cardBackground = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE4EAE6),
                sageHeroTop = Color(0xFFDDE4DF),
                sageHeroBottom = Color(0xFFCDD6CF),
                sagePillBg = Color(0xFFE3EAE5),
                sagePillText = Color(0xFF3A463F),
                dividerColor = Color(0xFFEDF1EE),
                inkPrimary = Color(0xFF181A1C),
                inkSecondary = Color(0xFF555E59),
                inkMuted = Color(0xFF7D8680),
                ctaBackground = Color(0xFF1E1F21),
                ctaContent = Color(0xFFFFFFFF),
                verifiedEmerald = Color(0xFF10B981),
                softSurface = Color(0xFFF6F8F7)
            )
        }
    }

@Composable
internal fun EditorialSectionCard(
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(shape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
internal fun EditorialInnerPanel(
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Editorial Profile Hero Card faithfully crafted after the minimalist studio card reference:
 * - Soft sage-mist framed upper canvas with stacked editorial tagline & centered oval portrait crest
 * - Floating circular quick-action & status pill
 * - Signature slanted/curved white sheet overlapping the bottom of the portrait frame
 * - Bold Playfair Display serif name + Emerald verified checkmark badge + tracked uppercase subtitle
 * - Tappable phone / bio line + 3-column minimalist KPI strip + dark charcoal capsule CTA button
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StrikerEditorialHeroCard(
    individual: Individual,
    status: StrikerStatus,
    formattedUpdatedAt: String,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    onPhoneClick: () -> Unit,
    onStrikeClick: () -> Unit,
    onEditClick: () -> Unit,
    onCompareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val outerShape = RoundedCornerShape(30.dp)

    // Asymmetric diagonal-curved top edge mirroring the reference card's white body overlap
    val overlapCurveShape = remember(density, layoutDirection) {
        val cornerPx = with(density) { 28.dp.toPx() }
        val dropPx = with(density) { 22.dp.toPx() }
        GenericShape { size, dir ->
            val w = size.width
            val h = size.height
            val startY = if (dir == LayoutDirection.Ltr) 0f else dropPx
            val endY = if (dir == LayoutDirection.Ltr) dropPx else 0f
            val path = Path().apply {
                moveTo(0f, startY + cornerPx)
                quadraticTo(0f, startY, cornerPx, startY + (endY - startY) * (cornerPx / w.coerceAtLeast(1f)))
                lineTo(w - cornerPx, endY - (endY - startY) * (cornerPx / w.coerceAtLeast(1f)))
                quadraticTo(w, endY, w, endY + cornerPx)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            addPath(path)
        }
    }

    val statusDotColor = when (status) {
        StrikerStatus.ACTIVE -> Color(0xFF10B981)
        StrikerStatus.STAND_BY -> Color(0xFFF59E0B)
        StrikerStatus.RETIRED -> Color(0xFFEF4444)
    }
    val statusShortText = when (status) {
        StrikerStatus.ACTIVE -> when {
            isAr -> "نشط • جاهز"
            isFr -> "Actif • Disponible"
            else -> "Active • Ready"
        }
        StrikerStatus.STAND_BY -> when {
            isAr -> "في الانتظار"
            isFr -> "En attente"
            else -> "Stand By"
        }
        StrikerStatus.RETIRED -> when {
            isAr -> "متقاعد"
            isFr -> "Inactif"
            else -> "Retired"
        }
    }
    val trackedRoleSubtitle = remember(individual.type, individual.dType, isAr, isFr) {
        val typeWord = when (individual.type.uppercase()) {
            "M" -> if (isAr) "الفئة M" else "CATEGORY M"
            "G" -> if (isAr) "الفئة G" else "CATEGORY G"
            "TS" -> if (isAr) "الفئة TS" else "CATEGORY TS"
            "FG" -> if (isAr) "الفئة FG" else "CATEGORY FG"
            else -> individual.type.uppercase()
        }
        val dTypePart = individual.dType.ifBlank {
            when {
                isAr -> "ملف شخصي متكامل"
                isFr -> "PROFIL TACTIQUE"
                else -> "STRIKER PROFILE"
            }
        }
        "$typeWord  •  ${dTypePart.uppercase()}"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = outerShape,
                ambientColor = Color(0x18000000),
                spotColor = Color(0x22000000)
            )
            .clip(outerShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, outerShape)
            .testTag("striker_detail_hero_card")
    ) {
        // 1. Upper Sage-Mist Framed Portrait Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(174.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.linearGradient(
                        colors = listOf(palette.sageHeroTop, palette.sageHeroBottom),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 700f)
                    )
                )
        ) {
            // Centered Editorial Arch / Oval Portrait Backdrop & Minimalist Bust Crest
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 138.dp, height = 148.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                EditorialPortraitArtwork(
                    fullName = individual.fullName,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top-Start Stacked Editorial Micro-Tagline (matches "Good / Design / Brighter / People")
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 18.dp, top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                val lines = remember(individual.type, individual.strikeCount, isAr, isFr) {
                    when {
                        isAr -> listOf("ملف", "الضارب", "الفئة ${individual.type}", "${individual.strikeCount} ضربة")
                        isFr -> listOf("Profil", "Tactique", "Type ${individual.type}", "Vérifié")
                        else -> listOf("Tactical", "Profile", "Class ${individual.type}", "Dossier")
                    }
                }
                lines.forEach { line ->
                    Text(
                        text = line,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontFamily = PlayfairDisplay,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkPrimary.copy(alpha = 0.72f)
                    )
                }
            }

            // Top-End Status Pill + Floating Edit Circle (matches "Available for Work" + circular heart button)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isDarkTheme) Color(0x9918201D) else Color(0xE6FFFFFF)
                        )
                        .border(
                            0.8.dp,
                            if (isDarkTheme) Color(0x33FFFFFF) else Color(0xFFDCE3DF),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = statusShortText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditClick)
                        .testTag("record_edit_btn_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDarkTheme) Color(0xAA18201D) else Color(0xEBFFFFFF)
                            )
                            .border(
                                1.dp,
                                if (isDarkTheme) Color(0x40FFFFFF) else Color(0xFFD5DDD8),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.update_record),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom-Start Soft Sage Floating Badge (nod to right card's "PEOPLE / IDEAS / IMPACT" circle)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 34.dp)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDarkTheme) Color(0xE625322C) else Color(0xEBDEE6E0)
                    )
                    .border(
                        1.dp,
                        if (isDarkTheme) Color(0x33FFFFFF) else Color(0xFFFFFFFF),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = individual.type.uppercase(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText
                    )
                    Text(
                        text = "${individual.length.toInt()}×${individual.width.toInt()}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 2. Overlapping White Lower Body (with diagonal-curved top overlap matching the mockup)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 146.dp)
                .clip(overlapCurveShape)
                .background(palette.cardBackground)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Name + Emerald Verified Badge + Tracked Uppercase Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = individual.fullName,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Emerald Verified Checkmark Seal (matching green check beside "Luna Reyes")
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.verifiedEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    text = trackedRoleSubtitle,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Editorial Summary + Tappable Phone Line + Status/Type Badges
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when {
                        isAr -> "تقييم إجمالي ${Individual.formatNumber(individual.totalScore)} نقطة • آخر تحديث $formattedUpdatedAt"
                        isFr -> "Score total ${Individual.formatNumber(individual.totalScore)} pts • Mis à jour $formattedUpdatedAt"
                        else -> "Tactical rating ${Individual.formatNumber(individual.totalScore)} pts • Updated $formattedUpdatedAt"
                    },
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )

                // Clean Minimalist Phone Row (preserves testTag striker_detail_phone_row & >=48dp touch target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onPhoneClick)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("striker_detail_phone_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = stringResource(R.string.phone_number),
                            tint = if (individual.phoneNumber.isNotBlank()) palette.verifiedEmerald else palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (individual.phoneNumber.isNotBlank()) {
                                individual.phoneNumber
                            } else when {
                                isAr -> "لا يوجد رقم هاتف — اضغط لإضافته"
                                isFr -> "Aucun numéro — appuyez pour ajouter"
                                else -> "No phone linked — tap to add"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = if (individual.phoneNumber.isNotBlank()) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = PlusJakartaSans,
                            color = if (individual.phoneNumber.isNotBlank()) palette.inkPrimary else palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (individual.phoneNumber.isNotBlank()) Icons.Default.ContentCopy else Icons.Default.Edit,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                    GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                }
            }

            HorizontalDivider(color = palette.dividerColor, thickness = 1.dp)

            // 3. 3-Column Minimalist Stat Strip (matches "18K Followers | 320 Projects | ★ 4.9 Rating")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorialStatColumn(
                    icon = Icons.Default.Speed,
                    value = Individual.formatNumber(individual.boost),
                    label = "Boost",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                EditorialStatColumn(
                    icon = Icons.Default.Whatshot,
                    value = "${individual.strikeCount}",
                    label = when {
                        isAr -> "الضربات"
                        isFr -> "Strikes"
                        else -> "Strikes"
                    },
                    palette = palette,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("record_strike_count_${individual.id}")
                )
                EditorialStatColumn(
                    icon = Icons.Default.Star,
                    value = Individual.formatNumber(individual.totalScore),
                    label = when {
                        isAr -> "النتيجة"
                        isFr -> "Score"
                        else -> "Score"
                    },
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Primary Dark Charcoal Capsule CTA ("Follow ───>" style) + Utility Action Circles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(50.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.ctaBackground)
                        .clickable(onClick = onStrikeClick)
                        .padding(horizontal = 18.dp)
                        .testTag("striker_detail_strike_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = palette.ctaContent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = stringResource(R.string.nav_strike),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.ctaContent,
                            maxLines = 1
                        )
                        EditorialLongArrow(
                            color = palette.ctaContent,
                            isRtl = layoutDirection == LayoutDirection.Rtl
                        )
                    }
                }

                // Compare Circular Pill
                EditorialActionIconButton(
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = stringResource(R.string.nav_compare),
                    tint = palette.inkPrimary,
                    palette = palette,
                    testTag = "striker_detail_compare_btn",
                    onClick = onCompareClick
                )

                // Delete Circular Pill
                EditorialActionIconButton(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = Color(0xFFDC2626),
                    palette = palette,
                    testTag = "striker_detail_delete_btn",
                    onClick = onDeleteClick
                )
            }
        }
    }
}

@Composable
private fun EditorialStatColumn(
    icon: ImageVector,
    value: String,
    label: String,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun EditorialActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    palette: EditorialProfilePalette,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EditorialLongArrow(
    color: Color,
    isRtl: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 24.dp, height = 12.dp)) {
        val stroke = 1.6.dp.toPx()
        val cy = size.height / 2f
        val startX = if (isRtl) size.width else 0f
        val endX = if (isRtl) 0f else size.width
        val tipDir = if (isRtl) 1f else -1f
        val headLen = 4.5.dp.toPx()

        drawLine(
            color = color,
            start = Offset(startX, cy),
            end = Offset(endX, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(endX, cy),
            end = Offset(endX + tipDir * headLen, cy - headLen * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(endX, cy),
            end = Offset(endX + tipDir * headLen, cy + headLen * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Editorial arched portrait bust illustration matching the soft ivory-and-sage
 * aesthetic of the reference design without relying on unbundled stock photos.
 */
@Composable
private fun EditorialPortraitArtwork(
    fullName: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val initial = remember(fullName) {
        fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }
    val archFill = if (isDarkTheme) Color(0xFF28352F) else Color(0xFFE7EDE9)
    val archRing = if (isDarkTheme) Color(0x45FFFFFF) else Color(0x88FFFFFF)
    val knitMain = if (isDarkTheme) Color(0xFFDFD7CC) else Color(0xFFEAE3D8)
    val knitShadow = if (isDarkTheme) Color(0xFFC5BCB0) else Color(0xFFD6CEC2)
    val skinTone = if (isDarkTheme) Color(0xFFDCC3B3) else Color(0xFFEBD6C8)
    val silhouetteHair = if (isDarkTheme) Color(0xFF161312) else Color(0xFF2F2825)
    val hairlineInk = if (isDarkTheme) Color(0x55FFFFFF) else Color(0x28181A1C)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            // Soft Oval Portrait Halo Frame (matches the right card's sage oval portrait cut)
            val ovalPadX = w * 0.08f
            val ovalPadTop = h * 0.06f
            val ovalW = w - ovalPadX * 2f
            val ovalH = h * 0.90f
            drawOval(
                color = archFill,
                topLeft = Offset(ovalPadX, ovalPadTop),
                size = Size(ovalW, ovalH)
            )
            drawOval(
                color = archRing,
                topLeft = Offset(ovalPadX, ovalPadTop),
                size = Size(ovalW, ovalH),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Minimalist Editorial Portrait Bust inside the soft oval
            val headCy = h * 0.42f
            val headR = w * 0.165f

            // Back hair volume
            drawCircle(
                color = silhouetteHair,
                radius = headR * 1.24f,
                center = Offset(cx, headCy - headR * 0.08f)
            )

            // Ribbed Knit Turtleneck Shoulders
            val shoulderPath = Path().apply {
                moveTo(cx - w * 0.34f, h * 0.98f)
                cubicTo(
                    cx - w * 0.30f, h * 0.71f,
                    cx - w * 0.16f, h * 0.65f,
                    cx, h * 0.65f
                )
                cubicTo(
                    cx + w * 0.16f, h * 0.65f,
                    cx + w * 0.30f, h * 0.71f,
                    cx + w * 0.34f, h * 0.98f
                )
                close()
            }
            drawPath(shoulderPath, color = knitMain)

            // Subtle vertical knit texture lines
            for (i in -3..3) {
                val xOff = cx + i * (w * 0.065f)
                drawLine(
                    color = knitShadow,
                    start = Offset(xOff, h * 0.71f),
                    end = Offset(xOff * 1.01f - cx * 0.01f, h * 0.96f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Neck + High Turtleneck Collar
            drawRoundRect(
                color = skinTone,
                topLeft = Offset(cx - headR * 0.40f, headCy + headR * 0.65f),
                size = Size(headR * 0.80f, headR * 0.75f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = knitMain,
                topLeft = Offset(cx - headR * 0.56f, headCy + headR * 1.02f),
                size = Size(headR * 1.12f, headR * 0.78f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = knitShadow,
                topLeft = Offset(cx - headR * 0.56f, headCy + headR * 1.02f),
                size = Size(headR * 1.12f, headR * 0.78f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f),
                style = Stroke(width = 1.dp.toPx())
            )

            // Sculpted Head Oval
            drawOval(
                color = skinTone,
                topLeft = Offset(cx - headR * 0.86f, headCy - headR),
                size = Size(headR * 1.72f, headR * 2.02f)
            )

            // Editorial Hair Sweep over top forehead
            val hairSweep = Path().apply {
                moveTo(cx - headR * 0.96f, headCy - headR * 0.1f)
                cubicTo(
                    cx - headR * 0.98f, headCy - headR * 1.18f,
                    cx + headR * 0.98f, headCy - headR * 1.18f,
                    cx + headR * 0.96f, headCy - headR * 0.05f
                )
                cubicTo(
                    cx + headR * 0.55f, headCy - headR * 0.58f,
                    cx - headR * 0.28f, headCy - headR * 0.62f,
                    cx - headR * 0.96f, headCy - headR * 0.1f
                )
                close()
            }
            drawPath(hairSweep, color = silhouetteHair)

            // Fine geometric arc accent
            drawArc(
                color = hairlineInk,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Rect(
                    left = cx - headR * 1.48f,
                    top = headCy - headR * 1.48f,
                    right = cx + headR * 1.48f,
                    bottom = headCy + headR * 1.48f
                ).topLeft,
                size = Size(headR * 2.96f, headR * 2.96f),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Subtle monogram water-stamp at upper corner of oval frame
        Text(
            text = initial,
            fontSize = 11.sp,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            color = if (isDarkTheme) Color(0x66FFFFFF) else Color(0x44181A1C),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 22.dp)
        )
    }
}
