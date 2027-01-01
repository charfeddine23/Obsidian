package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    isBusy: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    errorBanner: String?,
    infoBanner: String?,
    greetingName: String = "Grand G",
    onCreateWorkflowClick: () -> Unit,
    onCopyCode: (WorkflowSummary) -> Unit,
    onShowQr: (WorkflowSummary) -> Unit,
    onEnterWorkflow: (WorkflowSummary) -> Unit,
    onOpenWorkflowDetails: (WorkflowSummary) -> Unit,
    onRenameWorkflow: (WorkflowSummary) -> Unit,
    onViewMembers: (WorkflowSummary) -> Unit,
    onToggleFreeze: (WorkflowSummary) -> Unit,
    onRegenerateCode: (WorkflowSummary) -> Unit,
    onDelete: (WorkflowSummary) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf(WorkflowFilterPill.ALL) }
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
            // 1. Greeting Hero + Always-Visible Search Input
            item(key = "wf_greeting_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "مرحباً، $greetingName!"
                                isFr -> "Salut $greetingName !"
                                else -> "Hi $greetingName!"
                            },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            lineHeight = 32.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("workflows_greeting_title")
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
                            onClick = {
                                if (wf.isMaster) onEnterWorkflow(wf) else onOpenWorkflowDetails(wf)
                            },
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
                        onOpen = {
                            if (wf.isMaster) onEnterWorkflow(wf) else onOpenWorkflowDetails(wf)
                        },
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
                if (wf.isMaster) onEnterWorkflow(wf) else onOpenWorkflowDetails(wf)
            },
            onRename = {
                actionMenuWorkflow = null
                onRenameWorkflow(wf)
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
