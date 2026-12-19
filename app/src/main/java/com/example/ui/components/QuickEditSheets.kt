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
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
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
    confirmEnabled: Boolean = true,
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

        val palette = rememberEditorialProfilePalette(isDarkTheme)
        val resolvedAccent = accentColor ?: if (isDestructive) palette.crimsonAccent else palette.sagePillText
        val destructiveAccent = palette.crimsonAccent
        val confirmBg = if (isDestructive) destructiveAccent else palette.ctaBackground
        val confirmContentColor = if (isDestructive) Color.White else palette.ctaContent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.66f else 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = Color(0x18000000),
                    spotColor = Color(0x22000000)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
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
                            .clip(CircleShape)
                            .background(if (isDestructive) destructiveAccent.copy(alpha = 0.12f) else palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = resolvedAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = message,
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    lineHeight = 20.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!cancelLabel.isNullOrBlank()) {
                        GlassOutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(cancelTestTag)
                        ) {
                            Text(
                                text = cancelLabel,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                        GlassOutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, destructiveAccent.copy(alpha = 0.50f)),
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
                        enabled = confirmEnabled,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = confirmBg,
                            contentColor = confirmContentColor,
                            disabledContainerColor = confirmBg.copy(alpha = 0.38f),
                            disabledContentColor = confirmContentColor.copy(alpha = 0.60f)
                        ),
                        modifier = Modifier
                            .weight(if (cancelLabel.isNullOrBlank() && secondaryActionLabel.isNullOrBlank()) 1f else 1.25f)
                            .height(48.dp)
                            .testTag(confirmTestTag)
                    ) {
                        Text(
                            text = confirmLabel,
                            fontWeight = FontWeight.Bold,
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = palette.sagePillText
    val accentViolet = palette.inkSecondary
    val accentEmerald = palette.verifiedEmerald
    val accentRose = palette.crimsonAccent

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
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.66f else 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 450.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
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
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = accentEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "تعديل الأبعاد السريع"
                                isFr -> "Ajustement rapide des dimensions"
                                else -> "Quick Dimensions Edit"
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = individual.fullName,
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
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
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = palette.inkPrimary,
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
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) palette.ctaBackground else palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .clickable { dTypeText = if (isSelected) "" else preset }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) palette.ctaContent else palette.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Live Size + BOOST Formula Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.size),
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                        Text(
                            text = Individual.formatNumber(previewSize),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "BOOST",
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                        Text(
                            text = Individual.formatNumber(previewBoost),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = accentEmerald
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
                        shape = RoundedCornerShape(50),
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
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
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
                            fontWeight = FontWeight.Bold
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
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
                .clip(CircleShape)
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, CircleShape)
        ) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = "-0.5", tint = palette.inkPrimary)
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
                .clip(CircleShape)
                .background(palette.sagePillBg)
                .border(1.dp, palette.cardBorder, CircleShape)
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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = palette.sagePillText
    val accentAmber = palette.amberAccent

    var phoneText by remember(individual.id) { mutableStateOf(individual.phoneNumber) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.66f else 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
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
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "رقم الهاتف والإجراءات السريعة"
                                isFr -> "Téléphone & actions rapides"
                                else -> "Phone & Quick Actions"
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = individual.fullName,
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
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
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = palette.inkPrimary,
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
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(16.dp))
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
                            shape = RoundedCornerShape(50),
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
                                color = palette.inkPrimary,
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
                        shape = RoundedCornerShape(50),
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
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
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
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
