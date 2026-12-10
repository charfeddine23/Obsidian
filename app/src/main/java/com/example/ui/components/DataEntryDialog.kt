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
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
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

    val modalBg = if (isDarkTheme) Color(0xFF070B14) else Color(0xFFF1F5F9)
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentRose = if (isDarkTheme) NeonRose else DayRose
    val glassConfig = LocalLiquidGlassConfig.current
    val customGlassEnabled = glassConfig.customGlassEnabled
    val headerSurface = if (isDarkTheme) Color(0xCC0A1120) else Color(0xF2FFFFFF)
    val borderSubtle = if (isDarkTheme) Color(0x2A38BDF8) else Color(0x380284C7)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentCyan,
        unfocusedBorderColor = borderSubtle,
        focusedContainerColor = if (isDarkTheme) Color(0x160F172A) else Color(0xFFF8FAFC),
        unfocusedContainerColor = if (isDarkTheme) Color(0x100F172A) else Color(0xFFF8FAFC)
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
            LiquidGlassBackground(darkTheme = isDarkTheme) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    // Clean Top Modal Header Bar (single crisp close action + title + mode chip)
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
                                    .then(
                                        if (customGlassEnabled) {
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
                                                .background(if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFE2E8F0))
                                                .border(1.dp, accentCyan.copy(alpha = 0.42f), CircleShape)
                                        }
                                    )
                                    .testTag("close_data_entry_dialog_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    tint = accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isEditing) stringResource(R.string.update_record) else stringResource(R.string.nav_entry),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isEditing && name.isNotBlank()) {
                                        name
                                    } else {
                                        stringResource(R.string.auto_calculated)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accentCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val modeBadgeColor = if (isEditing) accentAmber else accentEmerald
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (customGlassEnabled) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = modeBadgeColor,
                                                isDarkTheme = isDarkTheme,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(modeBadgeColor.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                                .border(1.dp, modeBadgeColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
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
                                    color = modeBadgeColor,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = if (isDarkTheme) Color(0x2238BDF8) else Color(0x220284C7)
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
                                        .then(
                                            if (customGlassEnabled) {
                                                Modifier.liquidGlassSurface(
                                                    accentColor = accentRose,
                                                    isDarkTheme = isDarkTheme,
                                                    isInnerPanel = true,
                                                    cornerRadiusOverrideDp = 14.dp
                                                )
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(accentRose.copy(alpha = if (isDarkTheme) 0.16f else 0.10f))
                                                    .border(1.dp, accentRose.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                                            }
                                        )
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
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // ─── SECTION 1: IDENTITY & CLASSIFICATION ────────────────────────────────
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

                                    // Single clean full-width Import from Contacts action (no duplicate field icons)
                                    GlassOutlinedButton(
                                        onClick = { onOpenContacts() },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = accentCyan.copy(alpha = if (isDarkTheme) 0.10f else 0.06f),
                                            contentColor = accentCyan
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_import_from_contacts")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Contacts,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.import_from_contacts),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Full Name
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = {
                                            viewModel.formName.value = it
                                            if (error != null) viewModel.formError.value = null
                                        },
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
                                                IconButton(onClick = { viewModel.formName.value = "" }) {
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

                                    // Phone Number (supportingText prevents any header collision!)
                                    OutlinedTextField(
                                        value = phoneNumber,
                                        onValueChange = { viewModel.formPhoneNumber.value = it },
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
                                                IconButton(onClick = { viewModel.formPhoneNumber.value = "" }) {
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

                                    // Classification Type Segmented Selector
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
                                                .then(
                                                    if (customGlassEnabled) {
                                                        Modifier.liquidGlassSurface(
                                                            accentColor = accentCyan,
                                                            isDarkTheme = isDarkTheme,
                                                            isInnerPanel = true,
                                                            cornerRadiusOverrideDp = 16.dp
                                                        )
                                                    } else {
                                                        Modifier
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .background(if (isDarkTheme) Color(0xFF0B1322) else Color(0xFFE2E8F0))
                                                            .border(
                                                                1.dp,
                                                                if (isDarkTheme) Color(0x20FFFFFF) else Color(0xFFCBD5E1),
                                                                RoundedCornerShape(16.dp)
                                                            )
                                                    }
                                                )
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Individual.VALID_TYPES.forEach { t ->
                                                val isSelected = type == t
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .then(
                                                            if (customGlassEnabled) {
                                                                Modifier.liquidGlassSurface(
                                                                    accentColor = accentCyan,
                                                                    isDarkTheme = isDarkTheme,
                                                                    isButton = true,
                                                                    selected = isSelected,
                                                                    isInnerPanel = true,
                                                                    cornerRadiusOverrideDp = 12.dp
                                                                )
                                                            } else {
                                                                Modifier
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .background(
                                                                        if (isSelected) accentCyan.copy(alpha = if (isDarkTheme) 0.24f else 0.18f)
                                                                        else Color.Transparent
                                                                    )
                                                                    .border(
                                                                        width = if (isSelected) 1.3.dp else 0.dp,
                                                                        color = if (isSelected) accentCyan else Color.Transparent,
                                                                        shape = RoundedCornerShape(12.dp)
                                                                    )
                                                            }
                                                        )
                                                        .clickable { viewModel.formType.value = t }
                                                        .padding(vertical = 11.dp)
                                                        .testTag("type_chip_$t"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = t,
                                                        fontFamily = PlusJakartaSans,
                                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        color = if (isSelected) accentCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // ─── SECTION 2: PHYSICAL DIMENSIONS & LIVE SIZE ──────────────────────────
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
                                            onValueChange = { viewModel.formLength.value = it },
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
                                            onValueChange = { viewModel.formWidth.value = it },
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
                                            .then(
                                                if (customGlassEnabled) {
                                                    Modifier.liquidGlassSurface(
                                                        accentColor = accentCyan,
                                                        isDarkTheme = isDarkTheme,
                                                        isInnerPanel = true,
                                                        cornerRadiusOverrideDp = 14.dp
                                                    )
                                                } else {
                                                    Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(accentCyan.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                                        .border(1.dp, accentCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                }
                                            )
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
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Text(
                                            text = "$calculatedSize",
                                            fontSize = 19.sp,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Black,
                                            color = accentCyan,
                                            maxLines = 1,
                                            modifier = Modifier.testTag("preview_live_size")
                                        )
                                    }

                                    // Dtype field + quick preset chips
                                    OutlinedTextField(
                                        value = dType,
                                        onValueChange = { viewModel.formDType.value = it.take(80) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_dtype"),
                                        label = { Text(stringResource(R.string.dtype)) },
                                        placeholder = { Text(stringResource(R.string.dtype_hint)) },
                                        trailingIcon = if (dType.isNotEmpty()) {
                                            {
                                                IconButton(onClick = { viewModel.formDType.value = "" }) {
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
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(
                                                        if (isSelected) accentViolet.copy(alpha = if (isDarkTheme) 0.26f else 0.18f)
                                                        else if (isDarkTheme) Color(0x160F172A) else Color(0xFFE2E8F0)
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.2.dp else 0.8.dp,
                                                        color = if (isSelected) accentViolet else borderSubtle,
                                                        shape = RoundedCornerShape(11.dp)
                                                    )
                                                    .clickable {
                                                        viewModel.formDType.value = if (isSelected) "" else preset
                                                    }
                                                    .padding(horizontal = 11.dp, vertical = 8.dp)
                                                    .testTag("dtype_preset_${preset.lowercase(Locale.US).replace(' ', '_')}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = preset,
                                                    fontSize = 11.5.sp,
                                                    fontFamily = PlusJakartaSans,
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (isSelected) accentViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ─── SECTION 3: SCORES BREAKDOWN & DYNAMIC BOOST ─────────────────────────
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
                                            onClick = { activeScoreCategoryDialog = ScoreCategoryType.S },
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
                                            onClick = { activeScoreCategoryDialog = ScoreCategoryType.C },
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
                                            onClick = { activeScoreCategoryDialog = ScoreCategoryType.F },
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
                                            .then(
                                                if (customGlassEnabled) {
                                                    Modifier.liquidGlassSurface(
                                                        accentColor = accentEmerald,
                                                        isDarkTheme = isDarkTheme,
                                                        isInnerPanel = true,
                                                        cornerRadiusOverrideDp = 16.dp
                                                    )
                                                } else {
                                                    Modifier
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(
                                                                    accentEmerald.copy(alpha = if (isDarkTheme) 0.20f else 0.14f),
                                                                    accentCyan.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
                                                                )
                                                            )
                                                        )
                                                        .border(1.dp, accentEmerald.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                                }
                                            )
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(accentEmerald.copy(alpha = if (isDarkTheme) 0.22f else 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Speed,
                                                contentDescription = null,
                                                tint = accentEmerald,
                                                modifier = Modifier.size(22.dp)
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
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isAr) {
                                                    "($sumScores المجموع) + ($sizeBonus الحجم/100)"
                                                } else {
                                                    "($sumScores sum) + ($sizeBonus size/100)"
                                                },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = "$calculatedBoost",
                                            fontSize = 23.sp,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Black,
                                            color = accentEmerald,
                                            maxLines = 1,
                                            modifier = Modifier.testTag("preview_live_boost")
                                        )
                                    }
                                }
                            }

                            // ─── SECTION 4: FIRST-STRIKE LOCATION ────────────────────────────────────
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("data_entry_location_card"),
                                shape = RoundedCornerShape(22.dp),
                                darkTheme = isDarkTheme
                            ) {
                                val hasCoords = firstStrikeLat != null && firstStrikeLng != null

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DataEntrySectionHeader(
                                        icon = Icons.Default.LocationOn,
                                        title = when (currentLang) {
                                            "ar" -> "موقع الضربة الأولى"
                                            "fr" -> "Lieu du premier strike"
                                            else -> "First-Strike Location"
                                        },
                                        subtitle = if (hasCoords) {
                                            val coords = String.format(Locale.US, "%.4f, %.4f", firstStrikeLat, firstStrikeLng)
                                            if (firstStrikePlaceName.isNotBlank()) "$firstStrikePlaceName ($coords)" else coords
                                        } else {
                                            when (currentLang) {
                                                "ar" -> "اختياري — حدّد الموقع على الخريطة الحرارية"
                                                "fr" -> "Optionnel — choisissez un point sur la carte"
                                                else -> "Optional — pin coordinates on the heatmap"
                                            }
                                        },
                                        accent = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        trailing = if (hasCoords) {
                                            {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.formFirstStrikeLat.value = null
                                                        viewModel.formFirstStrikeLng.value = null
                                                        viewModel.formFirstStrikePlaceName.value = ""
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(accentRose.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                                        .testTag("btn_clear_first_strike_location")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = if (isAr) "مسح الموقع" else "Clear Location",
                                                        tint = accentRose,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            null
                                        }
                                    )

                                    GlassOutlinedButton(
                                        onClick = { showLocationPicker = true },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.1.dp, accentCyan.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = accentCyan.copy(alpha = if (isDarkTheme) 0.08f else 0.05f),
                                            contentColor = accentCyan
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .testTag("btn_pick_first_strike_location")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = accentCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                hasCoords && isAr -> "تغيير الموقع على الخريطة"
                                                hasCoords && isFr -> "Modifier sur la carte"
                                                hasCoords -> "Change Location on Map"
                                                isAr -> "تحديد على الخريطة"
                                                isFr -> "Choisir sur la carte"
                                                else -> "Pick on Map"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = accentCyan,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // ─── SECTION 5: HISTORICAL STRIKES PER YEAR ──────────────────────────────
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(historicalBringIntoViewRequester)
                                    .testTag("historical_strikes_section"),
                                shape = RoundedCornerShape(22.dp),
                                darkTheme = isDarkTheme
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DataEntrySectionHeader(
                                        icon = Icons.Default.History,
                                        title = stringResource(R.string.historical_strikes_title),
                                        subtitle = stringResource(R.string.historical_strikes_desc),
                                        accent = accentAmber,
                                        isDarkTheme = isDarkTheme,
                                        trailing = if (totalHistoricalStrikes > 0) {
                                            {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(accentAmber.copy(alpha = if (isDarkTheme) 0.18f else 0.14f))
                                                        .border(1.dp, accentAmber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = if (isAr) "المجموع: $totalHistoricalStrikes" else "Total: $totalHistoricalStrikes",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = accentAmber,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        } else {
                                            null
                                        }
                                    )

                                    // Clean 2-Column Input Row (no button cramping inputs!)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = inputYear,
                                            onValueChange = { newValue ->
                                                inputYear = newValue
                                                hasPendingHistoricalDraft = true
                                                if (error != null) viewModel.formError.value = null
                                            },
                                            label = { Text(stringResource(R.string.year)) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .onFocusChanged { focusState ->
                                                    isHistoricalYearFocused = focusState.isFocused
                                                }
                                                .testTag("input_historical_year"),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = fieldColors
                                        )

                                        OutlinedTextField(
                                            value = inputStrikeCount,
                                            onValueChange = { newValue ->
                                                inputStrikeCount = newValue
                                                hasPendingHistoricalDraft = true
                                                if (error != null) viewModel.formError.value = null
                                            },
                                            label = { Text(stringResource(R.string.strikes_amount)) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .onFocusChanged { focusState ->
                                                    isHistoricalCountFocused = focusState.isFocused
                                                }
                                                .testTag("input_historical_count"),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accentEmerald,
                                                unfocusedBorderColor = accentEmerald.copy(alpha = 0.35f),
                                                focusedContainerColor = if (isDarkTheme) Color(0x160F172A) else Color(0xFFF8FAFC),
                                                unfocusedContainerColor = if (isDarkTheme) Color(0x100F172A) else Color(0xFFF8FAFC)
                                            )
                                        )
                                    }

                                    // Equal-width quick year preset chips
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(currentYear, currentYear - 1, currentYear - 2, currentYear - 3).forEach { yr ->
                                            val selectedYr = inputYear.trim() == yr.toString()
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .then(
                                                        if (customGlassEnabled) {
                                                            Modifier.liquidGlassSurface(
                                                                accentColor = accentCyan,
                                                                isDarkTheme = isDarkTheme,
                                                                isButton = true,
                                                                selected = selectedYr,
                                                                isInnerPanel = true,
                                                                cornerRadiusOverrideDp = 10.dp
                                                            )
                                                        } else {
                                                            Modifier
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(
                                                                    if (selectedYr) accentCyan.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                                                                    else if (isDarkTheme) Color(0x12FFFFFF) else Color(0xFFE2E8F0)
                                                                )
                                                                .border(
                                                                    width = if (selectedYr) 1.2.dp else 1.dp,
                                                                    color = if (selectedYr) accentCyan else if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFCBD5E1),
                                                                    shape = RoundedCornerShape(10.dp)
                                                                )
                                                        }
                                                    )
                                                    .clickable {
                                                        inputYear = yr.toString()
                                                        hasPendingHistoricalDraft = true
                                                        if (error != null) viewModel.formError.value = null
                                                    }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "$yr",
                                                    fontSize = 12.sp,
                                                    fontFamily = PlusJakartaSans,
                                                    color = if (selectedYr) accentCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (selectedYr) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    // Prominent, full-width Add Year button
                                    GlassButton(
                                        onClick = {
                                            val y = IndividualViewModel.parseLocalizedInt(inputYear)
                                            val c = IndividualViewModel.parseLocalizedInt(inputStrikeCount)
                                            if (y != null && y in 1950..2100 && c != null && c in 1..100_000) {
                                                viewModel.addHistoricalYearEntry(y, c)
                                                hasPendingHistoricalDraft = false
                                                viewModel.formError.value = null
                                                inputYear = (y - 1).coerceIn(1950, 2100).toString()
                                                inputStrikeCount = "10"
                                            } else {
                                                viewModel.formError.value = when (currentLang) {
                                                    "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                                                    "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                                                    else -> "Please enter a valid year (1950-2100) and strike count"
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("add_historical_entry_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accentCyan,
                                            contentColor = if (isDarkTheme) Color(0xFF021B26) else Color.White
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.add_year_entry),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1
                                        )
                                    }

                                    // Saved Historical Year Entries
                                    if (historicalEntries.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            historicalEntries.forEachIndexed { index, (yr, cnt) ->
                                                val isRowEditing = inlineEditingYear == yr
                                                HistoricalStrikeEntryCard(
                                                    year = yr,
                                                    count = cnt,
                                                    isRowEditing = isRowEditing,
                                                    inlineEditYearText = inlineEditYearText,
                                                    inlineEditCountText = inlineEditCountText,
                                                    accentCyan = accentCyan,
                                                    accentEmerald = accentEmerald,
                                                    isDarkTheme = isDarkTheme,
                                                    isAr = isAr,
                                                    currentLang = currentLang,
                                                    onDecrement = {
                                                        if (cnt > 1) {
                                                            viewModel.setHistoricalYearEntry(yr, cnt - 1)
                                                        }
                                                    },
                                                    onIncrement = {
                                                        viewModel.setHistoricalYearEntry(yr, (cnt + 1).coerceAtMost(100_000))
                                                    },
                                                    onToggleEdit = {
                                                        if (isRowEditing) {
                                                            inlineEditingYear = null
                                                        } else {
                                                            inlineEditingYear = yr
                                                            inlineEditYearText = yr.toString()
                                                            inlineEditCountText = cnt.toString()
                                                        }
                                                    },
                                                    onRemove = {
                                                        if (isRowEditing) inlineEditingYear = null
                                                        viewModel.removeHistoricalYearEntry(index)
                                                    },
                                                    onEditYearChange = { inlineEditYearText = it },
                                                    onEditCountChange = { inlineEditCountText = it },
                                                    onApplyEdit = {
                                                        val parsedYear = IndividualViewModel.parseLocalizedInt(inlineEditYearText)
                                                        val parsedCount = IndividualViewModel.parseLocalizedInt(inlineEditCountText)
                                                        if (parsedYear != null && parsedYear in 1950..2100 && parsedCount != null && parsedCount in 1..100_000) {
                                                            viewModel.updateHistoricalYearEntry(yr, parsedYear, parsedCount)
                                                            inlineEditingYear = null
                                                            viewModel.formError.value = null
                                                        } else {
                                                            viewModel.formError.value = when (currentLang) {
                                                                "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                                                                "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                                                                else -> "Please enter a valid year (1950-2100) and strike count"
                                                            }
                                                        }
                                                    },
                                                    onCancelEdit = { inlineEditingYear = null }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ─── FOOTER ACTION BAR (kept in scroll column so tests' performScrollTo() works) ──
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlassOutlinedButton(
                                    onClick = onDismiss,
                                    enabled = !isSaving,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDarkTheme) Color(0x33FFFFFF) else Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("cancel_btn"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.cancel),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                GlassButton(
                                    onClick = {
                                        val editingYr = inlineEditingYear
                                        if (editingYr != null) {
                                            val parsedYear = IndividualViewModel.parseLocalizedInt(inlineEditYearText)
                                            val parsedCount = IndividualViewModel.parseLocalizedInt(inlineEditCountText)
                                            if (parsedYear != null && parsedYear in 1950..2100 && parsedCount != null && parsedCount in 1..100_000) {
                                                viewModel.updateHistoricalYearEntry(editingYr, parsedYear, parsedCount)
                                                inlineEditingYear = null
                                                viewModel.formError.value = null
                                            } else {
                                                viewModel.formError.value = when (currentLang) {
                                                    "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                                                    "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                                                    else -> "Please enter a valid year (1950-2100) and strike count"
                                                }
                                                return@GlassButton
                                            }
                                        }
                                        if (hasPendingHistoricalDraft && (inputYear.isNotBlank() || inputStrikeCount.isNotBlank())) {
                                            val pendingY = IndividualViewModel.parseLocalizedInt(inputYear)
                                            val pendingC = IndividualViewModel.parseLocalizedInt(inputStrikeCount)
                                            if (pendingY != null && pendingY in 1950..2100 && pendingC != null && pendingC in 1..100_000) {
                                                viewModel.addHistoricalYearEntry(pendingY, pendingC)
                                                hasPendingHistoricalDraft = false
                                                viewModel.formError.value = null
                                            } else {
                                                viewModel.formError.value = when (currentLang) {
                                                    "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                                                    "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                                                    else -> "Please enter a valid year (1950-2100) and strike count"
                                                }
                                                return@GlassButton
                                            }
                                        }
                                        viewModel.saveCurrentForm {
                                            onDismiss()
                                        }
                                    },
                                    enabled = !isSaving,
                                    modifier = Modifier
                                        .weight(1.85f)
                                        .height(52.dp)
                                        .testTag("save_record_btn"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentCyan,
                                        contentColor = if (isDarkTheme) Color(0xFF021B26) else Color.White
                                    )
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = LocalContentColor.current
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEditing) stringResource(R.string.update_record) else stringResource(R.string.save_record),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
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
