package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Individual
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import java.util.Locale

@Composable
internal fun DataEntryIdentitySection(
    name: String,
    phoneNumber: String,
    type: String,
    error: String?,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    accentCyan: Color,
    palette: EditorialProfilePalette,
    fieldColors: TextFieldColors,
    onOpenContacts: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onTypeChange: (String) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DataEntrySectionHeader(
                icon = Icons.Default.Person,
                title = when {
                    isAr -> "البيانات الأساسية"
                    isFr -> "Identité & Profil"
                    else -> "Basic Information"
                },
                subtitle = when {
                    isAr -> "الاسم، رقم الهاتف، وتصنيف الفرد"
                    isFr -> "Nom, téléphone et catégorie"
                    else -> "Full name, phone number, and category"
                },
                accent = accentCyan,
                isDarkTheme = isDarkTheme
            )

            GlassOutlinedButton(
                onClick = onOpenContacts,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                border = BorderStroke(1.dp, palette.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.sagePillBg,
                    contentColor = palette.inkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_import_from_contacts")
            ) {
                Icon(
                    imageVector = Icons.Default.Contacts,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.import_from_contacts),
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_fullname"),
                label = { Text(stringResource(R.string.full_name)) },
                placeholder = { Text(stringResource(R.string.full_name_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = if (name.isNotEmpty()) {
                    {
                        IconButton(onClick = { onNameChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = onPhoneChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_phone_number"),
                label = { Text(stringResource(R.string.phone_number)) },
                placeholder = { Text(stringResource(R.string.phone_number_hint)) },
                supportingText = {
                    Text(
                        text = stringResource(R.string.phone_number_desc),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (phoneNumber.isNotEmpty()) {
                    {
                        IconButton(onClick = { onPhoneChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.type),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Individual.VALID_TYPES.forEach { t ->
                        val isSelected = type == t
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) palette.ctaBackground
                                    else Color.Transparent
                                )
                                .clickable { onTypeChange(t) }
                                .padding(vertical = 11.dp)
                                .testTag("type_chip_$t"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) palette.ctaContent else palette.inkSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DataEntryDimensionsSection(
    length: String,
    width: String,
    dType: String,
    calculatedSize: Double,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    accentCyan: Color,
    borderSubtle: Color,
    palette: EditorialProfilePalette,
    fieldColors: TextFieldColors,
    onLengthChange: (String) -> Unit,
    onWidthChange: (String) -> Unit,
    onDTypeChange: (String) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DataEntrySectionHeader(
                icon = Icons.Default.Calculate,
                title = when {
                    isAr -> "الأبعاد الفيزيائية"
                    isFr -> "Dimensions physiques"
                    else -> "Physical Dimensions"
                },
                subtitle = stringResource(R.string.formula_size),
                accent = accentCyan,
                isDarkTheme = isDarkTheme
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = length,
                    onValueChange = onLengthChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_length"),
                    label = { Text(stringResource(R.string.length)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = width,
                    onValueChange = onWidthChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_width"),
                    label = { Text(stringResource(R.string.width)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isAr -> "الحجم المحسوب (الطول × العرض)"
                        isFr -> "Taille calculée (L × l)"
                        else -> "Calculated Size (L × W)"
                    },
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "$calculatedSize",
                    fontSize = 20.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    modifier = Modifier.testTag("preview_live_size")
                )
            }

            OutlinedTextField(
                value = dType,
                onValueChange = { onDTypeChange(it.take(80)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_dtype"),
                label = { Text(stringResource(R.string.dtype)) },
                placeholder = { Text(stringResource(R.string.dtype_hint)) },
                trailingIcon = if (dType.isNotEmpty()) {
                    {
                        IconButton(onClick = { onDTypeChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Individual.DTYPE_PRESETS.forEach { preset ->
                    val isSelected = dType.equals(preset, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) palette.ctaBackground
                                else palette.softSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) palette.ctaBackground else borderSubtle,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                onDTypeChange(if (isSelected) "" else preset)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("dtype_preset_${preset.lowercase(Locale.US).replace(' ', '_')}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) palette.ctaContent else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DataEntryScoresSection(
    sScore: String,
    cScore: String,
    fScore: String,
    selectedSButtons: Set<String>,
    selectedCButtons: Set<String>,
    selectedFButtons: Set<String>,
    isSLegacyManual: Boolean,
    isCLegacyManual: Boolean,
    isFLegacyManual: Boolean,
    calculatedSize: Double,
    calculatedBoost: Double,
    currentLang: String,
    isAr: Boolean,
    isDarkTheme: Boolean,
    accentCyan: Color,
    accentEmerald: Color,
    accentAmber: Color,
    accentViolet: Color,
    palette: EditorialProfilePalette,
    onOpenCategory: (ScoreCategoryType) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DataEntrySectionHeader(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.scores_breakdown),
                subtitle = stringResource(R.string.formula_boost),
                accent = accentEmerald,
                isDarkTheme = isDarkTheme
            )

            val sDisplayVal = Individual.formatNumber(
                IndividualViewModel.parseLocalizedDouble(sScore) ?: 0.0
            )
            val cDisplayVal = Individual.formatNumber(
                IndividualViewModel.parseLocalizedDouble(cScore) ?: 0.0
            )
            val fDisplayVal = Individual.formatNumber(
                IndividualViewModel.parseLocalizedDouble(fScore) ?: 0.0
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScoreCategoryTriggerButton(
                    categoryKey = "S",
                    valueText = sDisplayVal,
                    selectedCount = selectedSButtons.size,
                    maxCount = Individual.S_SCORE_BUTTONS.size,
                    isLegacyManual = isSLegacyManual,
                    accent = accentCyan,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onClick = { onOpenCategory(ScoreCategoryType.S) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("score_category_btn_s")
                )
                ScoreCategoryTriggerButton(
                    categoryKey = "C",
                    valueText = cDisplayVal,
                    selectedCount = selectedCButtons.size,
                    maxCount = Individual.C_SCORE_BUTTONS.size,
                    isLegacyManual = isCLegacyManual,
                    accent = accentAmber,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onClick = { onOpenCategory(ScoreCategoryType.C) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("score_category_btn_c")
                )
                ScoreCategoryTriggerButton(
                    categoryKey = "F",
                    valueText = fDisplayVal,
                    selectedCount = selectedFButtons.size,
                    maxCount = Individual.F_SCORE_BUTTONS.size,
                    isLegacyManual = isFLegacyManual,
                    accent = accentViolet,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onClick = { onOpenCategory(ScoreCategoryType.F) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("score_category_btn_f")
                )
            }

            Text(
                text = when (currentLang) {
                    "ar" -> "اضغط على S أو C أو F لفتح نافذة إضافة النقاط (+1 لكل زر)"
                    "fr" -> "Appuyez sur S, C ou F pour ouvrir la fenêtre d'ajout de points"
                    else -> "Tap S, C, or F to open the points selector popup"
                },
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val s = IndividualViewModel.parseLocalizedDouble(sScore) ?: 0.0
            val f = IndividualViewModel.parseLocalizedDouble(fScore) ?: 0.0
            val c = IndividualViewModel.parseLocalizedDouble(cScore) ?: 0.0
            val sumScores = ((s + f + c) * 100.0).toLong() / 100.0
            val sizeBonus = ((calculatedSize / 100.0) * 100.0).toLong() / 100.0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = accentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isAr) "التعزيز الديناميكي" else "DYNAMIC BOOST",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = if (isAr) {
                            "($sumScores المجموع) + ($sizeBonus الحجم/100)"
                        } else {
                            "($sumScores sum) + ($sizeBonus size/100)"
                        },
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }

                Text(
                    text = "$calculatedBoost",
                    fontSize = 24.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = accentEmerald,
                    maxLines = 1,
                    modifier = Modifier.testTag("preview_live_boost")
                )
            }
        }
    }
}
