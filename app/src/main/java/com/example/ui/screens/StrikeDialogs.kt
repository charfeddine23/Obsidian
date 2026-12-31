package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.theme.DayCyan
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.BiometricAvailability
import com.example.util.FingerprintAuthHelper
import com.example.util.SmartSearchMatcher
import com.example.util.rememberFragmentActivity

@Composable
internal fun StrikeTargetPickerDialog(
    individuals: List<Individual>,
    frequentIndividuals: List<Individual>,
    getStatus: (Individual) -> StrikerStatus,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onConfirmStrike: (chosen: Individual, quantity: Int, pinLocationNow: Boolean) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentAmber = palette.amberAccent

    var selectedId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf(1) }
    var pinLocationNow by remember { mutableStateOf(true) }

    val filteredIndividuals = remember(individuals, searchQuery) {
        if (searchQuery.isBlank()) individuals
        else SmartSearchMatcher.filterAndRank(individuals, searchQuery).map { it.individual }
    }
    val selectedCandidate = remember(selectedId, individuals) {
        individuals.firstOrNull { it.id == selectedId }
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkTheme) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .pointerInput(Unit) { detectTapGestures { } }
                .shadow(22.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                .padding(18.dp)
                .testTag("strike_target_picker_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = palette.sagePillText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "اختر الفرد لتسجيل سترايك"
                                isFr -> "Sélectionner l'individu"
                                else -> "Select Individual for Strike"
                            },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                isAr -> "اختر الهدف والكمية ثم أكّد"
                                isFr -> "Choisissez la cible et la quantité"
                                else -> "Pick target, quantity, and confirm"
                            },
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (frequentIndividuals.isNotEmpty()) {
                    Text(
                        text = when {
                            isAr -> "الأكثر تكراراً مؤخراً"
                            isFr -> "Récents & fréquents"
                            else -> "Recent / Frequent"
                        },
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = accentAmber
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        lazyRowItems(frequentIndividuals, key = { "freq_${it.id}" }) { person ->
                            val isFreqSelected = selectedId == person.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isFreqSelected) palette.ctaBackground else palette.softSurface)
                                    .border(
                                        1.dp,
                                        if (isFreqSelected) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { selectedId = person.id }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${person.fullName} (${person.strikeCount})",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isFreqSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isFreqSelected) palette.ctaContent else palette.inkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (individuals.size > 3) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = accentCyan, modifier = Modifier.size(18.dp))
                        },
                        placeholder = {
                            Text(
                                text = when {
                                    isAr -> "بحث سريع بالاسم…"
                                    isFr -> "Recherche rapide…"
                                    else -> "Quick search…"
                                },
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("strike_picker_search_input")
                    )
                }

                if (individuals.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isAr -> "لا يوجد أفراد مسجلون حالياً. أضف فرداً من صفحة السجلات أولاً."
                                isFr -> "Aucun individu enregistré. Ajoutez-en un d'abord."
                                else -> "No individuals registered yet. Add one in Records first."
                            },
                            fontSize = 13.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .testTag("strike_target_picker_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredIndividuals, key = { "pick_${it.id}" }) { person ->
                            val isSelected = selectedId == person.id
                            val status = getStatus(person)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) palette.sagePillBg else palette.softSurface)
                                    .border(
                                        if (isSelected) 1.4.dp else 1.dp,
                                        if (isSelected) palette.verifiedEmerald else palette.cardBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedId = person.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("strike_picker_item_${person.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassTypeBadge(type = person.type, darkTheme = isDarkTheme)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = person.fullName,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                                    }
                                    Text(
                                        text = when {
                                            isAr -> "${person.strikeCount} ضربة • تعزيز ${person.boost}"
                                            isFr -> "${person.strikeCount} strikes • BOOST ${person.boost}"
                                            else -> "${person.strikeCount} strikes • BOOST ${person.boost}"
                                        },
                                        fontSize = 11.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = if (isSelected) accentAmber else palette.inkMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) palette.verifiedEmerald else palette.inkMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "الكمية"
                                isFr -> "Qté"
                                else -> "Qty"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                        IconButton(
                            onClick = { if (quantity > 1) quantity -= 1 },
                            enabled = quantity > 1,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardBackground)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "-",
                                    tint = if (quantity > 1) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "${quantity}×",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accentAmber
                        )
                        IconButton(
                            onClick = { if (quantity < 20) quantity += 1 },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardBackground)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "+",
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "تحديد الموقع"
                                isFr -> "Localiser"
                                else -> "Pin Map"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (pinLocationNow) palette.verifiedEmerald else palette.inkMuted
                        )
                        Switch(
                            checked = pinLocationNow,
                            onCheckedChange = { pinLocationNow = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.ctaContent,
                                checkedTrackColor = palette.ctaBackground
                            ),
                            modifier = Modifier.testTag("strike_picker_pin_location_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialOutlinedCapsuleButton(
                        text = when {
                            isAr -> "إلغاء"
                            isFr -> "Annuler"
                            else -> "Cancel"
                        },
                        onClick = onDismiss,
                        palette = palette,
                        testTag = "btn_cancel_strike_target",
                        modifier = Modifier.weight(1f)
                    )

                    EditorialCapsuleButton(
                        text = if (quantity > 1) {
                            when {
                                isAr -> "تأكيد +$quantity"
                                isFr -> "Confirmer +$quantity"
                                else -> "Confirm +$quantity"
                            }
                        } else {
                            when {
                                isAr -> "تأكيد السترايك"
                                isFr -> "Confirmer"
                                else -> "Confirm Strike"
                            }
                        },
                        onClick = {
                            selectedCandidate?.let { onConfirmStrike(it, quantity, pinLocationNow) }
                        },
                        enabled = selectedCandidate != null,
                        icon = Icons.Default.Check,
                        palette = palette,
                        testTag = "btn_confirm_strike_target",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun BiometricDeleteStrikeDialog(
    event: StrikeEvent,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: (StrikeEvent) -> Unit,
    onAuthenticateDelete: ((
        title: String,
        subtitle: String,
        cancelText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancel: () -> Unit
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentRose = palette.crimsonAccent
    val accentAmber = palette.amberAccent

    var biometricAvailability by remember {
        mutableStateOf(FingerprintAuthHelper.checkAvailability(hostActivity ?: context))
    }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val promptTitle = when {
        isAr -> "تأكيد حذف السترايك"
        isFr -> "Confirmer la suppression"
        else -> "Confirm Strike Deletion"
    }
    val promptSubtitle = when {
        isAr -> "تحقق بالبصمة لحذف ضربة ${event.individualName} (${event.date})"
        isFr -> "Authentifiez-vous pour supprimer (${event.individualName})"
        else -> "Verify fingerprint to delete ${event.individualName}'s strike (${event.date})"
    }
    val cancelLabel = when {
        isAr -> "إلغاء"
        isFr -> "Annuler"
        else -> "Cancel"
    }
    val notEnrolledMessage = when {
        isAr -> "لم يتم تسجيل بصمة أو قفل شاشة على الجهاز. فعّل البصمة من الإعدادات لإتمام الحذف."
        isFr -> "Aucune empreinte enregistrée sur cet appareil. Activez la biométrie dans les paramètres."
        else -> "No fingerprint or screen lock enrolled. Enable biometrics in device settings to delete."
    }
    val unavailableMessage = when {
        isAr -> "مستشعر البصمة غير متاح على هذا الجهاز."
        isFr -> "Authentification biométrique indisponible sur cet appareil."
        else -> "Biometric authentication is unavailable on this device."
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkTheme) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 430.dp)
                .pointerInput(Unit) { detectTapGestures { } }
                .shadow(22.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardBackground)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("delete_strike_biometric_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentRose.copy(alpha = 0.14f))
                            .border(1.dp, accentRose.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = accentRose,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when {
                                isAr -> "تأكيد الحذف بالبصمة"
                                isFr -> "Suppression par empreinte"
                                else -> "Fingerprint Delete Confirmation"
                            },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "${event.individualName} • +${event.count} (${event.date})",
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = accentAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        isAr -> "لحماية السجل، يتطلب حذف هذا السترايك التحقق ببصمة الإصبع أو قفل الأمان."
                        isFr -> "Pour protéger l'historique, la suppression requiert une vérification par empreinte."
                        else -> "To protect your strike history, deleting this record requires fingerprint verification."
                    },
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    lineHeight = 19.sp
                )

                val currentAuthError = authErrorMessage
                if (!currentAuthError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_delete_error_msg")
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentRose.copy(alpha = 0.12f))
                            .border(1.dp, accentRose.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = currentAuthError,
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = accentRose,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (onAuthenticateDelete == null && biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                    Spacer(modifier = Modifier.height(10.dp))
                    EditorialOutlinedCapsuleButton(
                        text = when {
                            isAr -> "فتح إعدادات البصمة"
                            isFr -> "Paramètres biométriques"
                            else -> "Open Biometric Settings"
                        },
                        onClick = { FingerprintAuthHelper.openSecuritySettings(context) },
                        icon = Icons.Default.Settings,
                        palette = palette,
                        testTag = "biometric_delete_open_settings",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialOutlinedCapsuleButton(
                        text = cancelLabel,
                        onClick = onDismiss,
                        palette = palette,
                        testTag = "btn_cancel_delete_strike",
                        modifier = Modifier.weight(1f)
                    )

                    EditorialCapsuleButton(
                        text = when {
                            isAr -> "تحقق واحذف"
                            isFr -> "Vérifier & Supprimer"
                            else -> "Verify & Delete"
                        },
                        onClick = {
                            authErrorMessage = null
                            if (onAuthenticateDelete != null) {
                                onAuthenticateDelete(
                                    promptTitle,
                                    promptSubtitle,
                                    cancelLabel,
                                    { onConfirmDelete(event) },
                                    { err -> authErrorMessage = err.ifBlank { unavailableMessage } },
                                    { }
                                )
                            } else {
                                val checkContext = hostActivity ?: context
                                val latest = FingerprintAuthHelper.checkAvailability(checkContext)
                                biometricAvailability = latest
                                when (latest) {
                                    BiometricAvailability.AVAILABLE -> {
                                        if (hostActivity != null) {
                                            FingerprintAuthHelper.showFingerprintPrompt(
                                                activity = hostActivity,
                                                title = promptTitle,
                                                subtitle = promptSubtitle,
                                                cancelButtonText = cancelLabel,
                                                onSuccess = { onConfirmDelete(event) },
                                                onError = { err ->
                                                    authErrorMessage = err.ifBlank { unavailableMessage }
                                                },
                                                onCancel = { }
                                            )
                                        } else {
                                            authErrorMessage = unavailableMessage
                                        }
                                    }
                                    BiometricAvailability.NONE_ENROLLED -> {
                                        authErrorMessage = notEnrolledMessage
                                    }
                                    BiometricAvailability.UNAVAILABLE -> {
                                        authErrorMessage = unavailableMessage
                                    }
                                }
                            }
                        },
                        icon = Icons.Default.Fingerprint,
                        containerColor = accentRose,
                        contentColor = Color.White,
                        palette = palette,
                        testTag = "btn_verify_fingerprint_delete",
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        }
    }
}
