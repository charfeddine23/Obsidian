package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.ContactsPickerHelper
import com.example.util.ImportedContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * Full-screen Luxury Glass Data Entry & Edit Sheet.
 * Designed for zero overlapping, balanced spacing across Arabic (RTL), French, and English,
 * and effortless one-handed data entry or editing from the Records screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DataEntryDialog(
    viewModel: IndividualViewModel,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val name by viewModel.formName.collectAsStateWithLifecycle()
    val phoneNumber by viewModel.formPhoneNumber.collectAsStateWithLifecycle()
    val type by viewModel.formType.collectAsStateWithLifecycle()
    val length by viewModel.formLength.collectAsStateWithLifecycle()
    val width by viewModel.formWidth.collectAsStateWithLifecycle()
    val dType by viewModel.formDType.collectAsStateWithLifecycle()
    val sScore by viewModel.formSScore.collectAsStateWithLifecycle()
    val fScore by viewModel.formFScore.collectAsStateWithLifecycle()
    val cScore by viewModel.formCScore.collectAsStateWithLifecycle()
    val selectedSButtons by viewModel.formSelectedSButtons.collectAsStateWithLifecycle()
    val selectedCButtons by viewModel.formSelectedCButtons.collectAsStateWithLifecycle()
    val selectedFButtons by viewModel.formSelectedFButtons.collectAsStateWithLifecycle()
    val isSLegacyManual by viewModel.isSLegacyManual.collectAsStateWithLifecycle()
    val isCLegacyManual by viewModel.isCLegacyManual.collectAsStateWithLifecycle()
    val isFLegacyManual by viewModel.isFLegacyManual.collectAsStateWithLifecycle()
    val error by viewModel.formError.collectAsStateWithLifecycle()
    val historicalEntries by viewModel.formHistoricalEntries.collectAsStateWithLifecycle()
    val firstStrikeLat by viewModel.formFirstStrikeLat.collectAsStateWithLifecycle()
    val firstStrikeLng by viewModel.formFirstStrikeLng.collectAsStateWithLifecycle()
    val firstStrikePlaceName by viewModel.formFirstStrikePlaceName.collectAsStateWithLifecycle()

    val calculatedSize by viewModel.liveCalculatedSize.collectAsStateWithLifecycle()
    val calculatedBoost by viewModel.liveCalculatedBoost.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSavingForm.collectAsStateWithLifecycle()

    val isEditing = viewModel.editingId != null
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val coroutineScope = rememberCoroutineScope()
    var showInAppContactsPicker by remember { mutableStateOf(false) }
    var inAppContactsList by remember { mutableStateOf<List<ImportedContact>>(emptyList()) }
    var showContactsPermissionDialog by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var activeScoreCategoryDialog by remember { mutableStateOf<ScoreCategoryType?>(null) }

    fun applyImportedContact(imported: ImportedContact) {
        if (imported.name.isNotBlank()) {
            viewModel.formName.value = imported.name
        }
        if (imported.phone.isNotBlank()) {
            viewModel.formPhoneNumber.value = imported.phone
        }
        viewModel.formError.value = null
        viewModel.notifyContactImported(imported.name, imported.phone)
    }

    val contactActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val contactUri: Uri? = result.data?.data
            if (contactUri != null) {
                coroutineScope.launch {
                    val imported = try {
                        withContext(Dispatchers.IO) {
                            ContactsPickerHelper.extractContactFromUri(context, contactUri)
                        }
                    } catch (t: Throwable) {
                        Log.w("DataEntryDialog", "Failed reading picked contact URI", t)
                        null
                    }
                    if (imported != null) {
                        applyImportedContact(imported)
                    } else if (!ContactsPickerHelper.hasReadContactsPermission(context)) {
                        showContactsPermissionDialog = true
                    } else {
                        viewModel.formError.value = when (currentLang) {
                            "ar" -> "تعذر قراءة بيانات جهة الاتصال المختارة"
                            "fr" -> "Impossible de lire le contact sélectionné"
                            else -> "Could not read selected contact details"
                        }
                    }
                }
            }
        }
    }

    fun launchContactsFlow(hasPermission: Boolean) {
        val launched = ContactsPickerHelper.tryLaunchExternalPicker(
            context = context,
            launcher = contactActivityLauncher,
            hasPermission = hasPermission
        )
        if (!launched) {
            if (hasPermission) {
                coroutineScope.launch {
                    val loaded = try {
                        withContext(Dispatchers.IO) {
                            ContactsPickerHelper.loadDeviceContacts(context)
                        }
                    } catch (t: Throwable) {
                        Log.w("DataEntryDialog", "Failed loading device contacts", t)
                        emptyList()
                    }
                    inAppContactsList = loaded
                    showInAppContactsPicker = true
                }
            } else {
                showContactsPermissionDialog = true
            }
        }
    }

    val readContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        launchContactsFlow(hasPermission = isGranted)
    }

    fun onOpenContacts() {
        val hasPerm = try {
            ContactsPickerHelper.hasReadContactsPermission(context)
        } catch (t: Throwable) {
            Log.w("DataEntryDialog", "Failed checking READ_CONTACTS permission", t)
            false
        }
        if (hasPerm) {
            launchContactsFlow(hasPermission = true)
        } else {
            try {
                readContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            } catch (t: Throwable) {
                Log.w("DataEntryDialog", "Failed launching contacts permission request", t)
                launchContactsFlow(hasPermission = false)
            }
        }
    }

    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    var inputYear by remember { mutableStateOf((currentYear - 1).toString()) }
    var inputStrikeCount by remember { mutableStateOf("15") }
    var hasPendingHistoricalDraft by remember { mutableStateOf(false) }
    var inlineEditingYear by remember { mutableStateOf<Int?>(null) }
    var inlineEditYearText by remember { mutableStateOf("") }
    var inlineEditCountText by remember { mutableStateOf("") }
    val totalHistoricalStrikes = historicalEntries.sumOf { it.second }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val modalBg = palette.pageBackground
    val accentCyan = palette.inkPrimary
    val accentEmerald = palette.verifiedEmerald
    val accentAmber = palette.amberAccent
    val accentViolet = palette.sagePillText
    val accentRose = palette.crimsonAccent
    val headerSurface = palette.cardBackground
    val borderSubtle = palette.cardBorder

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.inkPrimary,
        unfocusedBorderColor = borderSubtle,
        focusedContainerColor = palette.softSurface,
        unfocusedContainerColor = palette.softSurface,
        focusedLabelColor = palette.inkPrimary,
        unfocusedLabelColor = palette.inkMuted,
        focusedTextColor = palette.inkPrimary,
        unfocusedTextColor = palette.inkPrimary
    )

    val scrollState = rememberScrollState()
    val historicalBringIntoViewRequester = remember { BringIntoViewRequester() }
    var isHistoricalYearFocused by remember { mutableStateOf(false) }
    var isHistoricalCountFocused by remember { mutableStateOf(false) }
    val isHistoricalFocused = isHistoricalYearFocused || isHistoricalCountFocused
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isHistoricalFocused, imeBottomPx) {
        if (isHistoricalFocused && imeBottomPx > 0) {
            delay(80)
            scrollState.animateScrollTo(scrollState.maxValue)
            historicalBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(error) {
        if (error != null) {
            scrollState.animateScrollTo(0)
        }
    }

    BackHandler(
        enabled = !showInAppContactsPicker &&
            !showContactsPermissionDialog &&
            !showLocationPicker &&
            activeScoreCategoryDialog == null
    ) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(modalBg)
            .testTag("data_entry_overlay")
    ) {
        // Non-interfering backdrop blocker so clicks never leak through to underlying screens
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        )

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = modalBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(modalBg)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Editorial Studio Top Modal Header Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .testTag("close_data_entry_dialog_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isEditing) stringResource(R.string.update_record) else stringResource(R.string.nav_entry),
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEditing && name.isNotBlank()) {
                                    name
                                } else {
                                    stringResource(R.string.auto_calculated)
                                },
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Medium,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val modeBadgeBg = if (isEditing) palette.amberAccent.copy(alpha = 0.14f) else palette.sagePillBg
                        val modeBadgeFg = if (isEditing) palette.amberAccent else palette.verifiedEmerald
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(modeBadgeBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = when {
                                    isEditing && isAr -> "تعديل"
                                    isEditing && isFr -> "Édition"
                                    isEditing -> "EDIT"
                                    isAr -> "جديد"
                                    isFr -> "Nouveau"
                                    else -> "NEW"
                                },
                                color = modeBadgeFg,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.dividerColor
                    )
                }

                // Main Scrollable Form Content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .verticalScroll(scrollState)
                        .testTag("data_entry_scroll_container"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Single clear Validation Error Banner
                        if (error != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accentRose.copy(alpha = if (isDarkTheme) 0.16f else 0.08f))
                                    .border(1.dp, accentRose.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = accentRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = error ?: "",
                                    color = accentRose,
                                    fontSize = 13.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                            DataEntryIdentitySection(
                                name = name,
                                phoneNumber = phoneNumber,
                                type = type,
                                error = error,
                                isAr = isAr,
                                isFr = isFr,
                                isDarkTheme = isDarkTheme,
                                accentCyan = accentCyan,
                                palette = palette,
                                fieldColors = fieldColors,
                                onOpenContacts = { onOpenContacts() },
                                onNameChange = {
                                    viewModel.formName.value = it
                                    if (error != null) viewModel.formError.value = null
                                },
                                onPhoneChange = { viewModel.formPhoneNumber.value = it },
                                onTypeChange = { viewModel.formType.value = it }
                            )

                            DataEntryDimensionsSection(
                                length = length,
                                width = width,
                                dType = dType,
                                calculatedSize = calculatedSize,
                                isAr = isAr,
                                isFr = isFr,
                                isDarkTheme = isDarkTheme,
                                accentCyan = accentCyan,
                                borderSubtle = borderSubtle,
                                palette = palette,
                                fieldColors = fieldColors,
                                onLengthChange = { viewModel.formLength.value = it },
                                onWidthChange = { viewModel.formWidth.value = it },
                                onDTypeChange = { viewModel.formDType.value = it }
                            )

                            DataEntryScoresSection(
                                sScore = sScore,
                                cScore = cScore,
                                fScore = fScore,
                                selectedSButtons = selectedSButtons,
                                selectedCButtons = selectedCButtons,
                                selectedFButtons = selectedFButtons,
                                isSLegacyManual = isSLegacyManual,
                                isCLegacyManual = isCLegacyManual,
                                isFLegacyManual = isFLegacyManual,
                                calculatedSize = calculatedSize,
                                calculatedBoost = calculatedBoost,
                                currentLang = currentLang,
                                isAr = isAr,
                                isDarkTheme = isDarkTheme,
                                accentCyan = accentCyan,
                                accentEmerald = accentEmerald,
                                accentAmber = accentAmber,
                                accentViolet = accentViolet,
                                palette = palette,
                                onOpenCategory = { activeScoreCategoryDialog = it }
                            )

                            DataEntryLocationSection(
                                firstStrikeLat = firstStrikeLat,
                                firstStrikeLng = firstStrikeLng,
                                firstStrikePlaceName = firstStrikePlaceName,
                                currentLang = currentLang,
                                isAr = isAr,
                                isFr = isFr,
                                isDarkTheme = isDarkTheme,
                                accentCyan = accentCyan,
                                accentRose = accentRose,
                                palette = palette,
                                onClearLocation = {
                                    viewModel.formFirstStrikeLat.value = null
                                    viewModel.formFirstStrikeLng.value = null
                                    viewModel.formFirstStrikePlaceName.value = ""
                                },
                                onPickLocation = { showLocationPicker = true }
                            )

                            DataEntryHistoricalSection(
                                viewModel = viewModel,
                                historicalEntries = historicalEntries,
                                totalHistoricalStrikes = totalHistoricalStrikes,
                                currentYear = currentYear,
                                inputYear = inputYear,
                                inputStrikeCount = inputStrikeCount,
                                inlineEditingYear = inlineEditingYear,
                                inlineEditYearText = inlineEditYearText,
                                inlineEditCountText = inlineEditCountText,
                                error = error,
                                currentLang = currentLang,
                                isAr = isAr,
                                isDarkTheme = isDarkTheme,
                                accentCyan = accentCyan,
                                accentEmerald = accentEmerald,
                                accentAmber = accentAmber,
                                borderSubtle = borderSubtle,
                                palette = palette,
                                fieldColors = fieldColors,
                                historicalBringIntoViewRequester = historicalBringIntoViewRequester,
                                onInputYearChange = { inputYear = it },
                                onInputStrikeCountChange = { inputStrikeCount = it },
                                onYearFocusChange = { isHistoricalYearFocused = it },
                                onCountFocusChange = { isHistoricalCountFocused = it },
                                onPendingDraftChange = { hasPendingHistoricalDraft = it },
                                onInlineEditingYearChange = { inlineEditingYear = it },
                                onInlineEditYearTextChange = { inlineEditYearText = it },
                                onInlineEditCountTextChange = { inlineEditCountText = it }
                            )


                            DataEntryFooterBar(
                                viewModel = viewModel,
                                isSaving = isSaving,
                                isEditing = isEditing,
                                currentLang = currentLang,
                                inlineEditingYear = inlineEditingYear,
                                inlineEditYearText = inlineEditYearText,
                                inlineEditCountText = inlineEditCountText,
                                hasPendingHistoricalDraft = hasPendingHistoricalDraft,
                                inputYear = inputYear,
                                inputStrikeCount = inputStrikeCount,
                                palette = palette,
                                onDismiss = onDismiss,
                                onInlineEditingYearChange = { inlineEditingYear = it },
                                onPendingDraftChange = { hasPendingHistoricalDraft = it }
                            )
                        }
                    }
                }
        }

        if (showInAppContactsPicker) {
            InAppContactsPickerDialog(
                contacts = inAppContactsList,
                currentLang = currentLang,
                onSelectContact = { imported ->
                    applyImportedContact(imported)
                    showInAppContactsPicker = false
                },
                onDismiss = { showInAppContactsPicker = false },
                isDarkTheme = isDarkTheme,
                useDialogWindow = false
            )
        }

        if (showContactsPermissionDialog) {
            ContactsPermissionRequiredDialog(
                currentLang = currentLang,
                onOpenSettings = {
                    showContactsPermissionDialog = false
                    ContactsPickerHelper.openAppSettings(context)
                },
                onDismiss = { showContactsPermissionDialog = false },
                isDarkTheme = isDarkTheme,
                useDialogWindow = false
            )
        }

        if (showLocationPicker) {
            val editingId = viewModel.editingId
            val allIndividualsList by viewModel.allIndividuals.collectAsStateWithLifecycle()
            val allEventsList by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
            val existingPersonLocations = remember(editingId, allIndividualsList, allEventsList) {
                if (editingId == null) {
                    emptyList()
                } else {
                    val ind = allIndividualsList.firstOrNull { it.id == editingId }
                    MapStyleHelper.collectAllMappedPoints(
                        listOfNotNull(ind),
                        allEventsList.filter { it.individualId == editingId }
                    )
                }
            }
            FirstStrikeLocationPickerDialog(
                initialLat = firstStrikeLat,
                initialLng = firstStrikeLng,
                initialPlaceName = firstStrikePlaceName,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                personName = name.takeIf { it.isNotBlank() },
                existingPersonLocations = existingPersonLocations,
                onConfirm = { lat, lng, place ->
                    viewModel.formFirstStrikeLat.value = lat
                    viewModel.formFirstStrikeLng.value = lng
                    viewModel.formFirstStrikePlaceName.value = place
                    showLocationPicker = false
                },
                onClear = {
                    viewModel.formFirstStrikeLat.value = null
                    viewModel.formFirstStrikeLng.value = null
                    viewModel.formFirstStrikePlaceName.value = ""
                    showLocationPicker = false
                },
                onDismiss = { showLocationPicker = false }
            )
        }

        activeScoreCategoryDialog?.let { activeCat ->
            val buttons = when (activeCat) {
                ScoreCategoryType.S -> Individual.S_SCORE_BUTTONS
                ScoreCategoryType.C -> Individual.C_SCORE_BUTTONS
                ScoreCategoryType.F -> Individual.F_SCORE_BUTTONS
            }
            val selectedSet = when (activeCat) {
                ScoreCategoryType.S -> selectedSButtons
                ScoreCategoryType.C -> selectedCButtons
                ScoreCategoryType.F -> selectedFButtons
            }
            val rawScoreStr = when (activeCat) {
                ScoreCategoryType.S -> sScore
                ScoreCategoryType.C -> cScore
                ScoreCategoryType.F -> fScore
            }
            val isLegacy = when (activeCat) {
                ScoreCategoryType.S -> isSLegacyManual
                ScoreCategoryType.C -> isCLegacyManual
                ScoreCategoryType.F -> isFLegacyManual
            }
            val catAccent = when (activeCat) {
                ScoreCategoryType.S -> accentCyan
                ScoreCategoryType.C -> accentAmber
                ScoreCategoryType.F -> accentViolet
            }
            ScoreCategorySelectorPopup(
                categoryKey = activeCat.name,
                buttons = buttons,
                selectedButtons = selectedSet,
                scoreDisplayText = Individual.formatNumber(
                    IndividualViewModel.parseLocalizedDouble(rawScoreStr) ?: 0.0
                ),
                isLegacyManual = isLegacy,
                accent = catAccent,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                onToggleButton = { label ->
                    when (activeCat) {
                        ScoreCategoryType.S -> viewModel.toggleSButton(label)
                        ScoreCategoryType.C -> viewModel.toggleCButton(label)
                        ScoreCategoryType.F -> viewModel.toggleFButton(label)
                    }
                },
                onDismiss = { activeScoreCategoryDialog = null }
            )
        }
    }
}
