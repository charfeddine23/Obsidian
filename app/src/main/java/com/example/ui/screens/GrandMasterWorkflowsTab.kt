package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.workflow.WorkflowSummary
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.util.Calendar

private enum class WorkflowFilterPill {
    ALL,
    ACTIVE,
    FROZEN
}

@Composable
internal fun GrandMasterWorkflowsTabContent(
    contentPadding: PaddingValues,
    displayedWorkflows: List<WorkflowSummary>,
    activeWorkflowId: String?,
    isLauncherMode: Boolean,
    isLoading: Boolean,
    isBusy: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    errorBanner: String?,
    infoBanner: String?,
    onCreateWorkflowClick: () -> Unit,
    onCopyCode: (WorkflowSummary) -> Unit,
    onShowQr: (WorkflowSummary) -> Unit,
    onEnterWorkflow: (WorkflowSummary) -> Unit,
    onViewMembers: (WorkflowSummary) -> Unit,
    onToggleFreeze: (WorkflowSummary) -> Unit,
    onRegenerateCode: (WorkflowSummary) -> Unit,
    onDelete: (WorkflowSummary) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf(WorkflowFilterPill.ALL) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAllRecent by rememberSaveable { mutableStateOf(false) }
    var actionMenuWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }

    val timeGreeting = remember(isAr, isFr) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            isAr -> if (hour < 12) "صباح الخير" else "مساء الخير"
            isFr -> when {
                hour < 12 -> "Bonjour"
                hour < 18 -> "Bon après-midi"
                else -> "Bonsoir"
            }
            else -> when {
                hour < 12 -> "Good morning"
                hour < 18 -> "Good afternoon"
                else -> "Good evening"
            }
        }
    }

    val filteredWorkflows = remember(displayedWorkflows, selectedFilter, searchQuery) {
        val trimmed = searchQuery.trim().lowercase()
        displayedWorkflows.filter { wf ->
            val matchesFilter = when (selectedFilter) {
                WorkflowFilterPill.ALL -> true
                WorkflowFilterPill.ACTIVE -> wf.isActive
                WorkflowFilterPill.FROZEN -> !wf.isActive
            }
            val matchesQuery = trimmed.isEmpty() ||
                wf.name.lowercase().contains(trimmed) ||
                wf.description.lowercase().contains(trimmed) ||
                wf.accessCode.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }

    val recentList = remember(filteredWorkflows, showAllRecent) {
        if (showAllRecent) filteredWorkflows else filteredWorkflows.take(5)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_master_workflows_tab"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("workflows_lazy_list"),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Greeting Hero + Search Icon Button (matching reference layout)
            item(key = "wf_greeting_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    isAr -> "مرحباً، Grand G!"
                                    isFr -> "Salut Grand G !"
                                    else -> "Hi Grand G!"
                                },
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = timeGreeting,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Normal,
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                color = palette.inkPrimary.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Rounded square Search toggle button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (searchExpanded) palette.ctaBackground else palette.sagePillBg
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (searchExpanded) {
                                        palette.ctaBackground
                                    } else {
                                        palette.sagePillText.copy(alpha = if (isDarkTheme) 0.28f else 0.18f)
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) searchQuery = ""
                                }
                                .testTag("workflows_search_toggle_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (isAr) "بحث" else "Search",
                                tint = if (searchExpanded) palette.ctaContent else palette.inkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = searchExpanded,
                        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = if (isAr) "ابحث عن مساحة عمل..." else "Search workflows...",
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 13.5.sp,
                                    color = palette.inkMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = palette.sagePillText
                                )
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isAr) "مسح" else "Clear",
                                            tint = palette.inkSecondary
                                        )
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.cardBackground,
                                unfocusedContainerColor = palette.cardBackground,
                                focusedBorderColor = palette.sagePillText,
                                unfocusedBorderColor = palette.cardBorder,
                                focusedTextColor = palette.inkPrimary,
                                unfocusedTextColor = palette.inkPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("workflows_search_input")
                        )
                    }
                }
            }

            // 2. Three Pill Filter Tabs ("All" | "Active" | "Frozen")
            item(key = "wf_filter_pills") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkflowFilterChip(
                        label = when {
                            isAr -> "الكل"
                            isFr -> "Tous"
                            else -> "All"
                        },
                        isSelected = selectedFilter == WorkflowFilterPill.ALL,
                        selectedBg = palette.ctaBackground,
                        selectedText = palette.ctaContent,
                        unselectedBg = palette.sagePillBg,
                        unselectedBorder = palette.sagePillText.copy(alpha = if (isDarkTheme) 0.24f else 0.14f),
                        unselectedText = palette.inkSecondary,
                        testTag = "workflows_filter_all",
                        onClick = { selectedFilter = WorkflowFilterPill.ALL },
                        modifier = Modifier.weight(1f)
                    )
                    WorkflowFilterChip(
                        label = when {
                            isAr -> "نشطة"
                            isFr -> "Actifs"
                            else -> "Active"
                        },
                        isSelected = selectedFilter == WorkflowFilterPill.ACTIVE,
                        selectedBg = palette.verifiedEmerald,
                        selectedText = if (isDarkTheme) Color(0xFF041A13) else Color.White,
                        unselectedBg = palette.verifiedEmerald.copy(alpha = if (isDarkTheme) 0.14f else 0.10f),
                        unselectedBorder = palette.verifiedEmerald.copy(alpha = 0.24f),
                        unselectedText = palette.inkSecondary,
                        testTag = "workflows_filter_active",
                        onClick = { selectedFilter = WorkflowFilterPill.ACTIVE },
                        modifier = Modifier.weight(1.15f)
                    )
                    WorkflowFilterChip(
                        label = when {
                            isAr -> "مجمّدة"
                            isFr -> "Gelés"
                            else -> "Frozen"
                        },
                        isSelected = selectedFilter == WorkflowFilterPill.FROZEN,
                        selectedBg = palette.amberAccent,
                        selectedText = if (isDarkTheme) Color(0xFF1A1204) else Color.White,
                        unselectedBg = palette.amberAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f),
                        unselectedBorder = palette.amberAccent.copy(alpha = 0.24f),
                        unselectedText = palette.inkSecondary,
                        testTag = "workflows_filter_frozen",
                        onClick = { selectedFilter = WorkflowFilterPill.FROZEN },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!errorBanner.isNullOrBlank() || !infoBanner.isNullOrBlank()) {
                item(key = "gm_workflows_banners") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!errorBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.crimsonAccent.copy(alpha = 0.14f))
                                    .border(1.dp, palette.crimsonAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = errorBanner,
                                    color = palette.crimsonAccent,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (!infoBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.verifiedEmerald.copy(alpha = 0.14f))
                                    .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = infoBanner,
                                    color = palette.verifiedEmerald,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item(key = "gm_workflows_loading") {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp)),
                        color = palette.sagePillText,
                        trackColor = palette.cardBorder
                    )
                }
            }

            // 3. Horizontal Carousel of Large Rounded Featured Workflow Cards
            item(key = "wf_featured_carousel") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    itemsIndexed(
                        items = filteredWorkflows,
                        key = { _, wf -> "featured_${wf.workflowId}" }
                    ) { index, wf ->
                        FeaturedWorkflowHeroCard(
                            workflow = wf,
                            variantIndex = index,
                            isCurrentlyActiveSession = activeWorkflowId == wf.workflowId,
                            isAr = isAr,
                            isFr = isFr,
                            isDarkTheme = isDarkTheme,
                            palette = palette,
                            isBusy = isBusy,
                            onClick = { onEnterWorkflow(wf) },
                            onOpenActions = { actionMenuWorkflow = wf }
                        )
                    }

                    // Compact "New Workflow" card at the end of carousel
                    item(key = "wf_carousel_add") {
                        NewWorkflowCarouselCard(
                            isAr = isAr,
                            isDarkTheme = isDarkTheme,
                            palette = palette,
                            isBusy = isBusy,
                            onClick = onCreateWorkflowClick
                        )
                    }
                }
            }

            // 4. "Recent Workflows" Section Header
            item(key = "wf_recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            isAr -> "أحدث المساحات"
                            isFr -> "Workflows récents"
                            else -> "Recent Workflows"
                        },
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = palette.inkPrimary
                    )
                    TextButton(
                        onClick = {
                            if (selectedFilter != WorkflowFilterPill.ALL || searchQuery.isNotBlank()) {
                                selectedFilter = WorkflowFilterPill.ALL
                                searchQuery = ""
                                showAllRecent = true
                            } else {
                                showAllRecent = !showAllRecent
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("workflows_view_all_btn")
                    ) {
                        Text(
                            text = when {
                                showAllRecent && selectedFilter == WorkflowFilterPill.ALL && searchQuery.isBlank() ->
                                    if (isAr) "إظهار أقل" else "Show Less"
                                isAr -> "عرض الكل"
                                isFr -> "Voir tout"
                                else -> "View All"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.sagePillText
                        )
                    }
                }
            }

            // 5. Recent Workflows Editorial Rows
            if (recentList.isEmpty()) {
                item(key = "wf_empty_state") {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "لا توجد مساحات مطابقة"
                                    isFr -> "Aucun workflow trouvé"
                                    else -> "No matching workflows"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = recentList,
                    key = { _, wf -> "recent_${wf.workflowId}" }
                ) { index, wf ->
                    RecentWorkflowRowCard(
                        workflow = wf,
                        variantIndex = index,
                        isCurrentlyActiveSession = activeWorkflowId == wf.workflowId,
                        isLauncherMode = isLauncherMode,
                        isAr = isAr,
                        isDarkTheme = isDarkTheme,
                        palette = palette,
                        goldPrimary = goldPrimary,
                        isBusy = isBusy,
                        onOpen = { onEnterWorkflow(wf) },
                        onOpenActions = { actionMenuWorkflow = wf }
                    )
                }
            }
        }
    }

    // Actions Sheet Dialog (preserves all admin operations cleanly)
    actionMenuWorkflow?.let { wf ->
        WorkflowActionsDialog(
            workflow = wf,
            isAr = isAr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldPrimary = goldPrimary,
            goldSoft = goldSoft,
            onDismiss = { actionMenuWorkflow = null },
            onEnter = {
                actionMenuWorkflow = null
                onEnterWorkflow(wf)
            },
            onCopyCode = {
                actionMenuWorkflow = null
                onCopyCode(wf)
            },
            onShowQr = {
                actionMenuWorkflow = null
                onShowQr(wf)
            },
            onViewMembers = {
                actionMenuWorkflow = null
                onViewMembers(wf)
            },
            onRegenerateCode = {
                actionMenuWorkflow = null
                onRegenerateCode(wf)
            },
            onToggleFreeze = {
                actionMenuWorkflow = null
                onToggleFreeze(wf)
            },
            onDelete = {
                actionMenuWorkflow = null
                onDelete(wf)
            }
        )
    }
}

@Composable
private fun WorkflowFilterChip(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedText: Color,
    unselectedBg: Color,
    unselectedBorder: Color,
    unselectedText: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        if (isSelected) selectedBg else unselectedBg,
        tween(180),
        label = "wf_chip_bg"
    )
    val contentColor by animateColorAsState(
        if (isSelected) selectedText else unselectedText,
        tween(180),
        label = "wf_chip_text"
    )
    val borderColor by animateColorAsState(
        if (isSelected) Color.Transparent else unselectedBorder,
        tween(180),
        label = "wf_chip_border"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.5.sp,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeaturedWorkflowHeroCard(
    workflow: WorkflowSummary,
    variantIndex: Int,
    isCurrentlyActiveSession: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    isBusy: Boolean,
    onClick: () -> Unit,
    onOpenActions: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val (gradientColors, rimColor, pillBg, pillText) = remember(workflow.isMaster, workflow.isActive, variantIndex, isDarkTheme) {
        if (isDarkTheme) {
            when {
                workflow.isMaster -> Quad(
                    listOf(Color(0xFF10373E), Color(0xFF0A2026)),
                    palette.sagePillText.copy(alpha = 0.50f),
                    palette.sagePillText,
                    Color(0xFF05181A)
                )
                !workflow.isActive -> Quad(
                    listOf(Color(0xFF332615), Color(0xFF1C150C)),
                    palette.amberAccent.copy(alpha = 0.45f),
                    palette.amberAccent,
                    Color(0xFF1A1204)
                )
                variantIndex % 2 == 1 -> Quad(
                    listOf(Color(0xFF0E322B), Color(0xFF091D1A)),
                    palette.verifiedEmerald.copy(alpha = 0.46f),
                    palette.verifiedEmerald,
                    Color(0xFF041A13)
                )
                else -> Quad(
                    listOf(Color(0xFF182430), Color(0xFF0E151D)),
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.16f),
                    Color(0xFFF8FAFC)
                )
            }
        } else {
            when {
                workflow.isMaster -> Quad(
                    listOf(Color(0xFF0D9488), Color(0xFF0A736A)),
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.24f),
                    Color.White
                )
                !workflow.isActive -> Quad(
                    listOf(Color(0xFFC68B2C), Color(0xFFA67220)),
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.26f),
                    Color.White
                )
                variantIndex % 2 == 1 -> Quad(
                    listOf(Color(0xFF0E9B75), Color(0xFF0B7B5C)),
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.24f),
                    Color.White
                )
                else -> Quad(
                    listOf(Color(0xFF0F172A), Color(0xFF1E293B)),
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.18f),
                    Color.White
                )
            }
        }
    }

    val badgeLabel = when {
        workflow.isMaster -> if (isAr) "رئيسية" else "MASTER"
        !workflow.isActive -> if (isAr) "مجمّدة" else "FROZEN"
        isCurrentlyActiveSession -> if (isAr) "الحالية" else "CURRENT"
        else -> if (isAr) "نشطة" else "ACTIVE"
    }

    Box(
        modifier = Modifier
            .width(220.dp)
            .height(200.dp)
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, rimColor, shape)
            .clickable(enabled = !isBusy, onClick = onClick)
            .padding(18.dp)
            .testTag("grand_g_workflow_card_${workflow.workflowId}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Badge Pill + Outward Arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillBg)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = pillText,
                        maxLines = 1
                    )
                }

                Icon(
                    imageVector = Icons.Default.ArrowOutward,
                    contentDescription = if (isAr) "فتح المساحة" else "Open Workflow",
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Middle: Prominent Workflow Title + Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = workflow.name.ifBlank { workflow.workflowId },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    lineHeight = 27.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = workflow.description.ifBlank {
                        when {
                            workflow.isMaster -> if (isAr) "المساحة الرئيسية للمشرف" else "Super Admin Workspace"
                            isAr -> "مساحة عمل معزولة"
                            isFr -> "Espace isolé"
                            else -> "Isolated workspace"
                        }
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom Row: Overlapping Member/Role Avatars + Status Capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(56.dp).height(26.dp)) {
                        val avatarColors = listOf(
                            Color(0xFF2DD4BF),
                            Color(0xFFE8B86B),
                            Color(0xFF14B88A)
                        )
                        val avatarIcons = listOf(
                            Icons.Default.Shield,
                            Icons.Default.Person,
                            Icons.Default.Hub
                        )
                        repeat(3) { i ->
                            Box(
                                modifier = Modifier
                                    .offset(x = (i * 15).dp)
                                    .size(25.dp)
                                    .clip(CircleShape)
                                    .background(avatarColors[i])
                                    .border(1.5.dp, gradientColors.last(), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = avatarIcons[i],
                                    contentDescription = null,
                                    tint = Color(0xFF061315),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (workflow.isMaster) "GM" else if (workflow.accessCode.length >= 4) "#${workflow.accessCode.take(4)}" else "WF",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                // Capsule bar echoing reference screenshot
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable(onClick = onOpenActions)
                )
            }
        }
    }
}

@Composable
private fun NewWorkflowCarouselCard(
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    isBusy: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .width(138.dp)
            .height(200.dp)
            .clip(shape)
            .background(palette.cardBackground.copy(alpha = if (isDarkTheme) 0.72f else 0.92f))
            .border(1.2.dp, palette.sagePillText.copy(alpha = 0.34f), shape)
            .clickable(enabled = !isBusy, onClick = onClick)
            .padding(16.dp)
            .testTag("grand_g_workflows_create_btn"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.sagePillText.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isAr) "إنشاء مساحة عمل جديدة" else "Create New Workflow",
                    tint = palette.sagePillText,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = if (isAr) "مساحة\nجديدة" else "New\nWorkflow",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RecentWorkflowRowCard(
    workflow: WorkflowSummary,
    variantIndex: Int,
    isCurrentlyActiveSession: Boolean,
    isLauncherMode: Boolean,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    isBusy: Boolean,
    onOpen: () -> Unit,
    onOpenActions: () -> Unit
) {
    val (tileBg, tileTint, tileIcon) = when {
        workflow.isMaster -> Triple(
            goldPrimary.copy(alpha = if (isDarkTheme) 0.18f else 0.14f),
            goldPrimary,
            Icons.Default.WorkspacePremium
        )
        !workflow.isActive -> Triple(
            palette.amberAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f),
            palette.amberAccent,
            Icons.Default.Block
        )
        variantIndex % 3 == 1 -> Triple(
            palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f),
            palette.crimsonAccent,
            Icons.Default.Hub
        )
        else -> Triple(
            palette.sagePillBg,
            palette.sagePillText,
            Icons.Default.Hub
        )
    }

    val statusText = when {
        !isLauncherMode && isCurrentlyActiveSession -> if (isAr) "مفتوحة الآن" else "Open Now"
        workflow.isMaster -> if (isAr) "المساحة الرئيسية" else "Master Workspace"
        workflow.isActive -> if (isAr) "نشطة" else "Active"
        else -> if (isAr) "مجمّدة" else "Frozen"
    }

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isBusy, onClick = onOpen),
        cornerRadius = 22.dp,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tileIcon,
                    contentDescription = null,
                    tint = tileTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = workflow.name.ifBlank { workflow.workflowId },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (workflow.description.isNotBlank()) {
                        "${workflow.description} • $statusText"
                    } else {
                        statusText
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!workflow.isMaster) {
                IconButton(
                    onClick = onOpenActions,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("grand_g_actions_${workflow.workflowId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = if (isAr) "خيارات المساحة" else "Workflow Options",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.padding(end = 6.dp).size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun WorkflowActionsDialog(
    workflow: WorkflowSummary,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    onDismiss: () -> Unit,
    onEnter: () -> Unit,
    onCopyCode: () -> Unit,
    onShowQr: () -> Unit,
    onViewMembers: () -> Unit,
    onRegenerateCode: () -> Unit,
    onToggleFreeze: () -> Unit,
    onDelete: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 380.dp)
                .testTag("grand_g_workflow_actions_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF0F151B) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = workflow.name.ifBlank { workflow.workflowId },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (workflow.accessCode.isNotBlank()) {
                            Text(
                                text = workflow.accessCode,
                                fontFamily = PlusJakartaSans,
                                fontSize = 11.5.sp,
                                color = goldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.inkSecondary)
                    }
                }

                HorizontalDivider(color = palette.dividerColor)

                ActionMenuItemRow(
                    icon = Icons.AutoMirrored.Filled.Login,
                    label = if (isAr) "فتح المساحة" else "Open Workflow",
                    tint = palette.sagePillText,
                    textColor = palette.inkPrimary,
                    onClick = onEnter
                )
                if (!workflow.isMaster && workflow.accessCode.isNotBlank()) {
                    ActionMenuItemRow(
                        icon = Icons.Default.ContentCopy,
                        label = if (isAr) "نسخ الكود" else "Copy Access Code",
                        tint = goldPrimary,
                        textColor = palette.inkPrimary,
                        onClick = onCopyCode
                    )
                    ActionMenuItemRow(
                        icon = Icons.Default.QrCode2,
                        label = if (isAr) "عرض رمز QR" else "Show QR Code",
                        tint = goldSoft,
                        textColor = palette.inkPrimary,
                        onClick = onShowQr
                    )
                }
                ActionMenuItemRow(
                    icon = Icons.Default.Group,
                    label = if (isAr) "إدارة الأعضاء" else "Manage Members",
                    tint = palette.inkPrimary,
                    textColor = palette.inkPrimary,
                    onClick = onViewMembers
                )
                if (!workflow.isMaster) {
                    ActionMenuItemRow(
                        icon = Icons.Default.Autorenew,
                        label = if (isAr) "إعادة توليد الكود" else "Regenerate Code",
                        tint = palette.inkPrimary,
                        textColor = palette.inkPrimary,
                        onClick = onRegenerateCode
                    )
                    ActionMenuItemRow(
                        icon = if (workflow.isActive) Icons.Default.Block else Icons.Default.PlayArrow,
                        label = if (workflow.isActive) {
                            if (isAr) "تجميد المساحة" else "Freeze Workflow"
                        } else {
                            if (isAr) "استئناف المساحة" else "Resume Workflow"
                        },
                        tint = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald,
                        textColor = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald,
                        onClick = onToggleFreeze
                    )
                    ActionMenuItemRow(
                        icon = Icons.Default.Delete,
                        label = if (isAr) "حذف نهائي" else "Delete Workflow",
                        tint = palette.crimsonAccent,
                        textColor = palette.crimsonAccent,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionMenuItemRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = textColor
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
