package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

/**
 * Interactive gallery modal showing every dynamic dossier background (both unlocked and locked),
 * live progress bars toward each milestone, and one-tap activation for unlocked themes.
 */
@Composable
fun StrikerDossierBackgroundsDialog(
    progressItems: List<StrikerDossierBackgroundProgress>,
    activeBackground: StrikerDossierBackground?,
    palette: EditorialProfilePalette,
    isAr: Boolean,
    isFr: Boolean,
    onSelectBackground: (StrikerDossierBackground) -> Unit,
    onDismiss: () -> Unit
) {
    val unlockedCount = remember(progressItems) { progressItems.count { it.unlocked } }
    val orderedItems = remember(progressItems) {
        progressItems.sortedWith(
            compareByDescending<StrikerDossierBackgroundProgress> { it.unlocked }
                .thenByDescending { if (it.unlocked) it.background.prestige.toFloat() else it.progressFraction }
                .thenByDescending { it.background.prestige }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(28.dp))
                .testTag("dossier_bg_gallery_dialog")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = palette.verifiedEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isAr -> "خلفيات الإنجازات"
                            isFr -> "Arrière-plans de succès"
                            else -> "Achievement Backgrounds"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isAr -> "المفتوحة $unlockedCount من ${progressItems.size}"
                            isFr -> "$unlockedCount sur ${progressItems.size} débloqués"
                            else -> "$unlockedCount of ${progressItems.size} unlocked"
                        },
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dossier_bg_gallery_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = when {
                            isAr -> "إغلاق"
                            isFr -> "Fermer"
                            else -> "Close"
                        },
                        tint = palette.inkMuted
                    )
                }
            }

            // Overall progress bar
            val totalRatio = if (progressItems.isEmpty()) 0f
            else unlockedCount.toFloat() / progressItems.size.toFloat()
            LinearProgressIndicator(
                progress = { totalRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = palette.verifiedEmerald,
                trackColor = palette.softSurface,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Background cards
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = orderedItems,
                    key = { it.background.name }
                ) { item ->
                    val bg = item.background
                    val isActive = item.unlocked && bg == activeBackground
                    DossierBackgroundGalleryCard(
                        item = item,
                        isActive = isActive,
                        palette = palette,
                        isAr = isAr,
                        isFr = isFr,
                        onSelect = {
                            if (item.unlocked) {
                                onSelectBackground(bg)
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DossierBackgroundGalleryCard(
    item: StrikerDossierBackgroundProgress,
    isActive: Boolean,
    palette: EditorialProfilePalette,
    isAr: Boolean,
    isFr: Boolean,
    onSelect: () -> Unit
) {
    val bg = item.background
    val pal = bg.palette
    val cardShape = RoundedCornerShape(18.dp)
    val borderColor = when {
        isActive -> pal.accentGlow
        item.unlocked -> pal.borderColor.copy(alpha = 0.65f)
        else -> palette.cardBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .clip(cardShape)
            .background(
                if (item.unlocked) pal.deepBase.copy(alpha = 0.90f)
                else palette.softSurface
            )
            .border(width = if (isActive) 1.6.dp else 1.dp, color = borderColor, shape = cardShape)
            .let { mod ->
                if (item.unlocked) {
                    mod
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onSelect)
                } else {
                    mod
                }
            }
            .padding(12.dp)
            .testTag("gallery_bg_item_${bg.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Preview swatch
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(pal.deepBase, pal.midTone, pal.highlight.copy(alpha = if (item.unlocked) 0.9f else 0.45f))
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (item.unlocked) pal.accentGlow.copy(alpha = 0.7f) else palette.cardBorder,
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (item.unlocked) {
                StrikerDossierHeroDynamicCanvas(
                    background = bg,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Icon(
                imageVector = bg.icon,
                contentDescription = bg.localizedTitle(isAr, isFr),
                tint = if (item.unlocked) Color.White else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }

        // Info + Progress
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = bg.localizedTitle(isAr, isFr),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = if (item.unlocked) Color.White else palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.highlight.copy(alpha = if (item.unlocked) 0.35f else 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = bg.shortBadgeText(isAr, isFr),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = if (item.unlocked) pal.accentGlow else palette.inkSecondary,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = bg.localizedCondition(isAr, isFr),
                fontSize = 11.5.sp,
                fontFamily = PlusJakartaSans,
                color = if (item.unlocked) Color.White.copy(alpha = 0.80f) else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!item.unlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = pal.borderColor,
                        trackColor = palette.cardBackground,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = item.counterLabel(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
            }
        }

        // Trailing status icon
        Spacer(modifier = Modifier.width(2.dp))
        when {
            isActive -> Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = when {
                    isAr -> "مفعّلة"
                    isFr -> "Activée"
                    else -> "Active"
                },
                tint = pal.accentGlow,
                modifier = Modifier.size(22.dp)
            )
            item.unlocked -> Text(
                text = when {
                    isAr -> "تفعيل"
                    isFr -> "Activer"
                    else -> "Use"
                },
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = pal.accentGlow
            )
            else -> Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = when {
                    isAr -> "مغلقة"
                    isFr -> "Verrouillée"
                    else -> "Locked"
                },
                tint = palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
