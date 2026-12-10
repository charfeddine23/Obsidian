package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Individual
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlin.math.roundToInt

/**
 * Shared luxury Obsidian/Day Liquid Glass confirmation/information dialog replacing stock AlertDialogs.
 */
@Composable
fun LuxuryGlassConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String? = null,
    secondaryActionLabel: String? = null,
    icon: ImageVector = Icons.Default.Warning,
    accentColor: Color? = null,
    isDestructive: Boolean = false,
    isDarkTheme: Boolean = true,
    useDialogWindow: Boolean = false,
    dialogTestTag: String = "luxury_confirm_dialog",
    confirmTestTag: String = "luxury_confirm_btn",
    cancelTestTag: String = "luxury_cancel_btn",
    secondaryActionTestTag: String = "luxury_secondary_btn",
    onSecondaryAction: (() -> Unit)? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val content: @Composable () -> Unit = {
        BackHandler(onBack = onDismiss)

        val resolvedAccent = accentColor ?: when {
            isDestructive -> if (isDarkTheme) NeonRose else DayRose
            else -> if (isDarkTheme) NeonCyan else DayCyan
        }
        val secondaryAccent = if (isDarkTheme) NeonViolet else DayPurple
        val destructiveAccent = if (isDarkTheme) NeonRose else DayRose
        val panelBg = if (isDarkTheme) Color(0xFA091121) else Color(0xFFFBFCFE)
        val confirmContentColor = if (!isDestructive && isDarkTheme) Color(0xFF04141F) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.68f else 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val useCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .then(
                    if (useCustomGlass) {
                        Modifier.liquidGlassSurface(
                            accentColor = resolvedAccent,
                            secondaryColor = secondaryAccent,
                            isDarkTheme = isDarkTheme
                        )
                    } else {
                        Modifier
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = resolvedAccent.copy(alpha = 0.28f),
                                spotColor = resolvedAccent.copy(alpha = 0.24f)
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .background(panelBg)
                            .drawBehind {
                                val r = size.width * 0.85f
                                if (size.minDimension >= 2f && r >= 1f) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                resolvedAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.09f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.2f, 0f),
                                            radius = r
                                        ),
                                        center = Offset(size.width * 0.2f, 0f),
                                        radius = r
                                    )
                                }
                            }
                            .border(
                                width = 1.2.dp,
                                brush = Brush.linearGradient(listOf(resolvedAccent.copy(alpha = 0.8f), secondaryAccent.copy(alpha = 0.45f))),
                                shape = RoundedCornerShape(24.dp)
                            )
                    }
                )
                .padding(20.dp)
                .testTag(dialogTestTag)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        accentColor = resolvedAccent,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(resolvedAccent.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                                        .border(1.1.dp, resolvedAccent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = resolvedAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            shape = CircleShape,
                                            accentColor = resolvedAccent,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            isInnerPanel = true
                                        )
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = message,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!cancelLabel.isNullOrBlank()) {
                        GlassOutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(cancelTestTag)
                        ) {
                            Text(
                                text = cancelLabel,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                        GlassOutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, destructiveAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(secondaryActionTestTag)
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                fontWeight = FontWeight.Bold,
                                color = destructiveAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    GlassButton(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = resolvedAccent,
                            contentColor = confirmContentColor
                        ),
                        modifier = Modifier
                            .weight(if (cancelLabel.isNullOrBlank() && secondaryActionLabel.isNullOrBlank()) 1f else 1.25f)
                            .height(48.dp)
                            .testTag(confirmTestTag)
                    ) {
                        Text(
                            text = confirmLabel,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }

    if (useDialogWindow) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            content()
        }
    } else {
        content()
    }
}

/**
 * Quick inline sheet to adjust Length & Width on StrikerDetailScreen with live Size & BOOST preview.
 */
@Composable
fun QuickDimensionsEditSheet(
    individual: Individual,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (length: Double, width: Double, dType: String) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentRose = if (isDarkTheme) NeonRose else DayRose
    val panelBg = if (isDarkTheme) Color(0xFA091121) else Color(0xFFFBFCFE)

    var lengthText by remember(individual.id) { mutableStateOf(Individual.formatNumber(individual.length)) }
    var widthText by remember(individual.id) { mutableStateOf(Individual.formatNumber(individual.width)) }
    var dTypeText by remember(individual.id) { mutableStateOf(individual.dType) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedLength = IndividualViewModel.parseLocalizedDouble(lengthText)
    val parsedWidth = IndividualViewModel.parseLocalizedDouble(widthText)
    val previewSize = if (parsedLength != null && parsedLength > 0 && parsedWidth != null && parsedWidth > 0) {
        Individual.calculateSize(parsedLength, parsedWidth)
    } else {
        individual.size
    }
    val previewBoost = Individual.calculateBoost(
        individual.sScore,
        individual.fScore,
        individual.cScore,
        previewSize
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.68f else 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        val useCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 450.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .then(
                    if (useCustomGlass) {
                        Modifier.liquidGlassSurface(
                            accentColor = accentEmerald,
                            secondaryColor = accentCyan,
                            isDarkTheme = isDarkTheme
                        )
                    } else {
                        Modifier
                            .shadow(24.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(panelBg)
                            .border(
                                1.2.dp,
                                Brush.linearGradient(listOf(accentEmerald, accentCyan)),
                                RoundedCornerShape(24.dp)
                            )
                    }
                )
                .padding(18.dp)
                .testTag("quick_dimensions_sheet")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        shape = RoundedCornerShape(13.dp),
                                        accentColor = accentEmerald,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 13.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(accentEmerald.copy(alpha = 0.16f))
                                        .border(1.dp, accentEmerald.copy(alpha = 0.65f), RoundedCornerShape(13.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = accentEmerald,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "تعديل الأبعاد السريع"
                                isFr -> "Ajustement rapide des dimensions"
                                else -> "Quick Dimensions Edit"
                            },
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = individual.fullName,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            shape = CircleShape,
                                            accentColor = accentCyan,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            isInnerPanel = true
                                        )
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Length Stepper + Field
                DimensionQuickRow(
                    label = stringResource(R.string.length),
                    text = lengthText,
                    accent = accentCyan,
                    isDarkTheme = isDarkTheme,
                    fieldTag = "quick_dim_length_input",
                    onTextChange = {
                        lengthText = it
                        errorMsg = null
                    },
                    onStep = { delta ->
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        val cur = IndividualViewModel.parseLocalizedDouble(lengthText) ?: individual.length
                        val next = ((cur + delta).coerceAtLeast(0.5) * 10.0).roundToInt() / 10.0
                        lengthText = Individual.formatNumber(next)
                        errorMsg = null
                    }
                )

                // Width Stepper + Field
                DimensionQuickRow(
                    label = stringResource(R.string.width),
                    text = widthText,
                    accent = accentViolet,
                    isDarkTheme = isDarkTheme,
                    fieldTag = "quick_dim_width_input",
                    onTextChange = {
                        widthText = it
                        errorMsg = null
                    },
                    onStep = { delta ->
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        val cur = IndividualViewModel.parseLocalizedDouble(widthText) ?: individual.width
                        val next = ((cur + delta).coerceAtLeast(0.5) * 10.0).roundToInt() / 10.0
                        widthText = Individual.formatNumber(next)
                        errorMsg = null
                    }
                )

                // Dtype Field + Preset Chips
                OutlinedTextField(
                    value = dTypeText,
                    onValueChange = { dTypeText = it.take(80) },
                    label = { Text(stringResource(R.string.dtype)) },
                    placeholder = { Text(stringResource(R.string.dtype_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_dim_dtype_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Individual.DTYPE_PRESETS.forEach { preset ->
                        val isSelected = dTypeText.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) accentViolet.copy(alpha = if (isDarkTheme) 0.26f else 0.16f)
                                    else if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0)
                                )
                                .border(
                                    width = if (isSelected) 1.1.dp else 0.8.dp,
                                    color = if (isSelected) accentViolet else accentViolet.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { dTypeText = if (isSelected) "" else preset }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) accentViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Live Size + BOOST Formula Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (useCustomGlass) {
                                Modifier.liquidGlassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    accentColor = accentEmerald,
                                    isDarkTheme = isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 14.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accentEmerald.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
                                    .border(1.dp, accentEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.size),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Individual.formatNumber(previewSize),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = accentEmerald
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "BOOST",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Individual.formatNumber(previewBoost),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = accentCyan
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentRose
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.cancel), fontWeight = FontWeight.SemiBold)
                    }
                    GlassButton(
                        onClick = {
                            val l = IndividualViewModel.parseLocalizedDouble(lengthText)
                            val w = IndividualViewModel.parseLocalizedDouble(widthText)
                            if (l != null && l > 0.0 && l.isFinite() && w != null && w > 0.0 && w.isFinite()) {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onSave(l, w, dTypeText.trim().take(80))
                            } else {
                                errorMsg = when {
                                    isAr -> "يرجى إدخال طول وعرض موجبين"
                                    isFr -> "Entrez des valeurs positives valides"
                                    else -> "Enter valid positive dimensions"
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentEmerald,
                            contentColor = Color(0xFF04141F)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("btn_save_quick_dimensions")
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "حفظ"
                                isFr -> "Enregistrer"
                                else -> "Save"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionQuickRow(
    label: String,
    text: String,
    accent: Color,
    isDarkTheme: Boolean,
    fieldTag: String,
    onTextChange: (String) -> Unit,
    onStep: (Double) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = { onStep(-0.5) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        ) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = "-0.5", tint = accent)
        }
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag(fieldTag)
        )
        IconButton(
            onClick = { onStep(0.5) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "+0.5", tint = accent)
        }
    }
}

/**
 * Quick inline sheet to Copy, Call, or Edit the linked Phone Number on StrikerDetailScreen.
 */
@Composable
fun QuickPhoneEditSheet(
    individual: Individual,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val panelBg = if (isDarkTheme) Color(0xFA091121) else Color(0xFFFBFCFE)

    var phoneText by remember(individual.id) { mutableStateOf(individual.phoneNumber) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.68f else 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        val useCustomGlass = com.example.ui.theme.LocalLiquidGlassConfig.current.customGlassEnabled
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .then(
                    if (useCustomGlass) {
                        Modifier.liquidGlassSurface(
                            accentColor = accentCyan,
                            secondaryColor = accentEmerald,
                            isDarkTheme = isDarkTheme
                        )
                    } else {
                        Modifier
                            .shadow(24.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(panelBg)
                            .border(
                                1.2.dp,
                                Brush.linearGradient(listOf(accentCyan, accentEmerald)),
                                RoundedCornerShape(24.dp)
                            )
                    }
                )
                .padding(18.dp)
                .testTag("quick_phone_sheet")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        shape = RoundedCornerShape(13.dp),
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 13.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(accentCyan.copy(alpha = 0.16f))
                                        .border(1.dp, accentCyan.copy(alpha = 0.65f), RoundedCornerShape(13.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "رقم الهاتف والإجراءات السريعة"
                                isFr -> "Téléphone & actions rapides"
                                else -> "Phone & Quick Actions"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = individual.fullName,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            shape = CircleShape,
                                            accentColor = accentCyan,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            isInnerPanel = true
                                        )
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (phoneText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassOutlinedButton(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                clipboard.setText(AnnotatedString(phoneText.trim()))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = accentCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "نسخ"
                                    isFr -> "Copier"
                                    else -> "Copy"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                        GlassOutlinedButton(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneText.trim())}"))
                                runCatching { context.startActivity(dialIntent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = accentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "اتصال"
                                    isFr -> "Appeler"
                                    else -> "Call"
                                },
                                color = accentAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phoneText,
                    onValueChange = { phoneText = it },
                    label = { Text(stringResource(R.string.phone_number)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_phone_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.cancel), fontWeight = FontWeight.SemiBold)
                    }
                    GlassButton(
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onSave(phoneText)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentCyan,
                            contentColor = Color(0xFF04141F)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("btn_save_quick_phone")
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "حفظ"
                                isFr -> "Enregistrer"
                                else -> "Save"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
