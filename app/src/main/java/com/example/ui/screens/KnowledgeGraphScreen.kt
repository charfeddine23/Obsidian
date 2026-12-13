package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.model.Individual
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private enum class KnowledgeGraphFilter {
    ALL,
    LINKED,
    STRIKERS,
    G_RECEIVERS,
    DOUBLE_STRIKE
}

@Composable
fun KnowledgeGraphScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onOpenStrikerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val individuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val graphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(KnowledgeGraphFilter.ALL) }
    var selectedNodeKey by remember { mutableStateOf<String?>(null) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var showSourceGDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkDialogInitialStrikerId by remember { mutableStateOf<Long?>(null) }
    var linkDialogInitialReceiverId by remember { mutableStateOf<Long?>(null) }
    var showDoubleStrikeDialog by remember { mutableStateOf(false) }
    var doubleStrikeInitialStrikerAId by remember { mutableStateOf<Long?>(null) }
    var doubleStrikeInitialTargetGId by remember { mutableStateOf<Long?>(null) }

    var isInteractiveLinkMode by remember { mutableStateOf(false) }
    var pendingCanvasStrikerId by remember { mutableStateOf<Long?>(null) }
    var pendingCanvasReceiverId by remember { mutableStateOf<Long?>(null) }

    var isDoubleStrikeCanvasMode by remember { mutableStateOf(false) }
    var pendingDoubleStrikerAId by remember { mutableStateOf<Long?>(null) }

    val transientDragOffsets = remember { mutableStateMapOf<String, Offset>() }

    val strikers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isStrikerCategory(it.type) }
    }
    val gReceivers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isReceiverCategoryG(it.type) }
    }
    val validIds = remember(individuals) { individuals.map { it.id }.toSet() }
    val validLinks = remember(graphState.links, validIds) {
        graphState.links.filter { it.strikerId in validIds && it.receiverId in validIds }
    }
    val validDoubleStrikes = remember(graphState.doubleStrikes, validIds) {
        graphState.doubleStrikes.filter {
            it.strikerAId in validIds &&
                it.strikerBId in validIds &&
                (it.targetGId == null || it.targetGId in validIds)
        }
    }
    val doubleStrikeParticipantIds = remember(validDoubleStrikes) {
        validDoubleStrikes.flatMap { listOfNotNull(it.strikerAId, it.strikerBId, it.targetGId) }.toSet()
    }
    val linkedPersonIds = remember(validLinks, doubleStrikeParticipantIds) {
        validLinks.flatMap { listOf(it.strikerId, it.receiverId) }.toSet() + doubleStrikeParticipantIds
    }

    val queryTrimmed = searchQuery.trim()
    val sourceGDisplay = graphState.sourceG.displayName(isAr)
    val showSourceGNode = remember(activeFilter, queryTrimmed, sourceGDisplay, validDoubleStrikes) {
        val filterAllows = when (activeFilter) {
            KnowledgeGraphFilter.ALL,
            KnowledgeGraphFilter.LINKED,
            KnowledgeGraphFilter.G_RECEIVERS -> true
            KnowledgeGraphFilter.DOUBLE_STRIKE -> validDoubleStrikes.any { it.targetGId == null }
            KnowledgeGraphFilter.STRIKERS -> false
        }
        if (!filterAllows) false
        else if (queryTrimmed.isBlank()) true
        else sourceGDisplay.contains(queryTrimmed, ignoreCase = true) ||
            "source g".contains(queryTrimmed, ignoreCase = true) ||
            "g المصدر".contains(queryTrimmed, ignoreCase = true) ||
            graphState.sourceG.notes.contains(queryTrimmed, ignoreCase = true)
    }

    val visibleIndividuals = remember(individuals, activeFilter, queryTrimmed, linkedPersonIds, doubleStrikeParticipantIds) {
        individuals.filter { ind ->
            val filterMatch = when (activeFilter) {
                KnowledgeGraphFilter.ALL -> true
                KnowledgeGraphFilter.LINKED -> ind.id in linkedPersonIds
                KnowledgeGraphFilter.STRIKERS -> KnowledgeGraphManager.isStrikerCategory(ind.type)
                KnowledgeGraphFilter.G_RECEIVERS -> KnowledgeGraphManager.isReceiverCategoryG(ind.type)
                KnowledgeGraphFilter.DOUBLE_STRIKE -> ind.id in doubleStrikeParticipantIds
            }
            if (!filterMatch) return@filter false
            if (queryTrimmed.isBlank()) return@filter true
            ind.fullName.contains(queryTrimmed, ignoreCase = true) ||
                ind.type.contains(queryTrimmed, ignoreCase = true) ||
                ind.dType.contains(queryTrimmed, ignoreCase = true)
        }
    }

    val visibleIds = remember(visibleIndividuals) { visibleIndividuals.map { it.id }.toSet() }
    val visibleCustomLinks = remember(validLinks, visibleIds) {
        validLinks.filter { it.strikerId in visibleIds && it.receiverId in visibleIds }
    }
    val visibleDoubleStrikes = remember(validDoubleStrikes, visibleIds) {
        validDoubleStrikes.filter {
            it.strikerAId in visibleIds &&
                it.strikerBId in visibleIds &&
                (it.targetGId == null || it.targetGId in visibleIds)
        }
    }
    val totalVisibleNodes = visibleIndividuals.size + if (showSourceGNode) 1 else 0
    val totalVisibleEdges = visibleCustomLinks.size +
        visibleDoubleStrikes.size +
        if (showSourceGNode) visibleIndividuals.size else 0

    // Colors matching Obsidian reference screenshot in dark mode + refined Atelier in light mode
    val pageBg = if (isDarkTheme) Color(0xFF06080C) else Color(0xFFF6F5F1)
    val cardBg = if (isDarkTheme) Color(0xFF0D1119) else Color(0xFFFFFFFF)
    val softChipBg = if (isDarkTheme) Color(0xFF131924) else Color(0xFFF2F0EA)
    val borderCol = if (isDarkTheme) Color(0xFF212A3A) else Color(0xFFE3E0D6)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8B95A8) else Color(0xFF6B736E)
    val amberGold = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldG = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)
    val lavenderEdge = if (isDarkTheme) Color(0xFF8F7FF7) else Color(0xFF6D5BD0)
    val doubleCoral = if (isDarkTheme) Color(0xFFFF5A6E) else Color(0xFFD63B52)
    val canvasCenterGlow = if (isDarkTheme) Color(0xFF0F192B) else Color(0xFFFCFBF8)
    val canvasEdgeBg = if (isDarkTheme) Color(0xFF070A10) else Color(0xFFF1EFE8)
    val dotGridColor = if (isDarkTheme) Color(0xFF212B3D) else Color(0xFFD6D3C9)

    val density = LocalDensity.current
    val baseWorldOffsets = remember(individuals, validLinks, density) {
        computeKnowledgeGraphWorldLayout(
            individuals = individuals,
            links = validLinks,
            densityScale = density.density
        )
    }

    fun getNodeWorldPx(nodeKey: String): Offset {
        transientDragOffsets[nodeKey]?.let { return it }
        graphState.nodePositions[nodeKey]?.let { return Offset(it.x, it.y) }
        return baseWorldOffsets[nodeKey] ?: Offset.Zero
    }

    val selectedIndividual = remember(selectedNodeKey, individuals) {
        val key = selectedNodeKey ?: return@remember null
        if (!key.startsWith("ind_")) return@remember null
        val id = key.removePrefix("ind_").toLongOrNull() ?: return@remember null
        individuals.find { it.id == id }
    }
    val isSourceGSelected = selectedNodeKey == KnowledgeGraphManager.SOURCE_G_NODE_KEY

    fun focusOnNode(nodeKey: String) {
        val world = getNodeWorldPx(nodeKey)
        panOffset = Offset(-world.x * zoom, -world.y * zoom)
        selectedNodeKey = nodeKey
    }

    fun resetViewportAndPositions(clearCustomPositions: Boolean) {
        zoom = 1f
        panOffset = Offset.Zero
        transientDragOffsets.clear()
        if (clearCustomPositions) {
            viewModel.resetKnowledgeGraphPositions()
        }
    }

    fun handleNodeTap(nodeKey: String, tappedPerson: Individual?) {
        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
        if (isDoubleStrikeCanvasMode) {
            if (tappedPerson == null) {
                showSourceGDialog = true
                return
            }
            if (KnowledgeGraphManager.isStrikerCategory(tappedPerson.type)) {
                val firstId = pendingDoubleStrikerAId
                if (firstId == null || firstId == tappedPerson.id) {
                    pendingDoubleStrikerAId = tappedPerson.id
                    selectedNodeKey = nodeKey
                } else {
                    val strikerA = individuals.find { it.id == firstId }
                    if (strikerA != null) {
                        viewModel.addKnowledgeGraphDoubleStrike(strikerA, tappedPerson, targetG = null)
                    }
                    pendingDoubleStrikerAId = null
                    isDoubleStrikeCanvasMode = false
                    selectedNodeKey = nodeKey
                }
            } else {
                // Tapped a G node while in Double Strike mode -> open dialog targeting that G
                doubleStrikeInitialStrikerAId = pendingDoubleStrikerAId
                doubleStrikeInitialTargetGId = tappedPerson.id
                isDoubleStrikeCanvasMode = false
                pendingDoubleStrikerAId = null
                showDoubleStrikeDialog = true
            }
            return
        }

        if (!isInteractiveLinkMode) {
            if (nodeKey == KnowledgeGraphManager.SOURCE_G_NODE_KEY &&
                selectedNodeKey == KnowledgeGraphManager.SOURCE_G_NODE_KEY
            ) {
                showSourceGDialog = true
            } else {
                selectedNodeKey = nodeKey
            }
            return
        }

        if (tappedPerson == null) {
            // Tapped Source G while in link mode -> edit Source G info
            showSourceGDialog = true
            return
        }

        if (KnowledgeGraphManager.isStrikerCategory(tappedPerson.type)) {
            val waitingReceiverId = pendingCanvasReceiverId
            if (waitingReceiverId != null) {
                val receiver = individuals.find { it.id == waitingReceiverId }
                if (receiver != null) {
                    viewModel.addKnowledgeGraphLink(tappedPerson, receiver)
                    pendingCanvasReceiverId = null
                    pendingCanvasStrikerId = null
                    isInteractiveLinkMode = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(receiver.id)
                }
            } else {
                pendingCanvasStrikerId = tappedPerson.id
                selectedNodeKey = nodeKey
            }
        } else {
            // Category G receiver tapped
            val waitingStrikerId = pendingCanvasStrikerId
            if (waitingStrikerId != null) {
                val striker = individuals.find { it.id == waitingStrikerId }
                if (striker != null) {
                    viewModel.addKnowledgeGraphLink(striker, tappedPerson)
                    pendingCanvasStrikerId = null
                    pendingCanvasReceiverId = null
                    isInteractiveLinkMode = false
                    selectedNodeKey = nodeKey
                }
            } else {
                pendingCanvasReceiverId = tappedPerson.id
                selectedNodeKey = nodeKey
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("knowledge_graph_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(amberGold.copy(alpha = 0.14f))
                            .border(1.dp, amberGold.copy(alpha = 0.42f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "Knowledge Graph",
                            tint = amberGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Knowledge Graph",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAr) {
                                "$totalVisibleNodes عقدة • $totalVisibleEdges رابط"
                            } else {
                                "$totalVisibleNodes nodes • $totalVisibleEdges links"
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted,
                            modifier = Modifier.testTag("kg_header_counts")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            val key = selectedNodeKey
                            if (key != null) focusOnNode(key) else resetViewportAndPositions(false)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(softChipBg)
                            .border(1.dp, borderCol, CircleShape)
                            .testTag("kg_reset_focus_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = if (isAr) "تركيز الخريطة" else "Center Graph",
                            tint = amberGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(softChipBg)
                            .border(1.dp, borderCol, CircleShape)
                            .testTag("kg_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. SEARCH PILL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = inkMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = when {
                                isAr -> "ابحث عن شخص أو G..."
                                isFr -> "Rechercher une personne ou G..."
                                else -> "Search person or G..."
                            },
                            fontSize = 13.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = inkPrimary,
                            fontSize = 13.5.sp,
                            fontFamily = PlusJakartaSans
                        ),
                        cursorBrush = SolidColor(amberGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kg_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "مسح" else "Clear",
                            tint = inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3. FILTER CHIPS ROW (All / Linked / Strikers / G)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    KgFilterPill(
                        label = if (isAr) "الكل (${individuals.size + 1})" else "All (${individuals.size + 1})",
                        selected = activeFilter == KnowledgeGraphFilter.ALL,
                        activeColor = amberGold,
                        inactiveBg = softChipBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        onClick = { activeFilter = KnowledgeGraphFilter.ALL },
                        modifier = Modifier.testTag("kg_filter_all")
                    )
                }
                item {
                    KgFilterPill(
                        label = if (isAr) "المرتبطون (${linkedPersonIds.size})" else "Linked (${linkedPersonIds.size})",
                        selected = activeFilter == KnowledgeGraphFilter.LINKED,
                        activeColor = amberGold,
                        inactiveBg = softChipBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        onClick = { activeFilter = KnowledgeGraphFilter.LINKED },
                        modifier = Modifier.testTag("kg_filter_linked")
                    )
                }
                item {
                    KgFilterPill(
                        label = if (isAr) "الضاربون (${strikers.size})" else "Strikers (${strikers.size})",
                        selected = activeFilter == KnowledgeGraphFilter.STRIKERS,
                        activeColor = amberGold,
                        inactiveBg = softChipBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        onClick = { activeFilter = KnowledgeGraphFilter.STRIKERS },
                        modifier = Modifier.testTag("kg_filter_strikers")
                    )
                }
                item {
                    KgFilterPill(
                        label = "G (${gReceivers.size})",
                        selected = activeFilter == KnowledgeGraphFilter.G_RECEIVERS,
                        activeColor = emeraldG,
                        inactiveBg = softChipBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        onClick = { activeFilter = KnowledgeGraphFilter.G_RECEIVERS },
                        modifier = Modifier.testTag("kg_filter_g")
                    )
                }
                item {
                    KgFilterPill(
                        label = if (isAr) "مزدوج (${validDoubleStrikes.size})" else "2× Double (${validDoubleStrikes.size})",
                        selected = activeFilter == KnowledgeGraphFilter.DOUBLE_STRIKE,
                        activeColor = doubleCoral,
                        inactiveBg = softChipBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        onClick = { activeFilter = KnowledgeGraphFilter.DOUBLE_STRIKE },
                        modifier = Modifier.testTag("kg_filter_double")
                    )
                }
            }

            // 4. INTERACTIVE GRAPH CANVAS
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(canvasCenterGlow, canvasEdgeBg)
                        )
                    )
                    .border(1.dp, borderCol, RoundedCornerShape(26.dp))
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.45f, 2.3f)
                            panOffset += pan
                        }
                    }
                    .testTag("kg_graph_canvas")
            ) {
                val viewportW = constraints.maxWidth.toFloat()
                val viewportH = constraints.maxHeight.toFloat()
                val centerPx = Offset(viewportW / 2f, viewportH / 2f) + panOffset

                val sourceGWorld = getNodeWorldPx(KnowledgeGraphManager.SOURCE_G_NODE_KEY)
                val sourceGScreen = centerPx + (sourceGWorld * zoom)

                // Dotted grid + curved edges layer
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridSpacing = (22.dp.toPx() * zoom).coerceIn(14f, 64f)
                    val dotRadius = 1.35.dp.toPx()
                    val offsetX = ((centerPx.x % gridSpacing) + gridSpacing) % gridSpacing
                    val offsetY = ((centerPx.y % gridSpacing) + gridSpacing) % gridSpacing
                    var gx = offsetX
                    while (gx < size.width) {
                        var gy = offsetY
                        while (gy < size.height) {
                            drawCircle(
                                color = dotGridColor,
                                radius = dotRadius,
                                center = Offset(gx, gy)
                            )
                            gy += gridSpacing
                        }
                        gx += gridSpacing
                    }

                    // 1) Central Hub Edges: Everyone in the list -> Source G
                    if (showSourceGNode) {
                        visibleIndividuals.forEachIndexed { idx, ind ->
                            val nodeKey = KnowledgeGraphManager.individualNodeKey(ind.id)
                            val indScreen = centerPx + (getNodeWorldPx(nodeKey) * zoom)
                            val isHighlighted = selectedNodeKey == KnowledgeGraphManager.SOURCE_G_NODE_KEY ||
                                selectedNodeKey == nodeKey
                            val edgeColor = if (isHighlighted) {
                                sourceGColor.copy(alpha = 0.85f)
                            } else {
                                lavenderEdge.copy(alpha = if (isDarkTheme) 0.28f else 0.22f)
                            }
                            drawCurvedGraphEdge(
                                from = indScreen,
                                to = sourceGScreen,
                                curveSign = if (idx % 2 == 0) 1f else -1f,
                                curveMagnitude = 16.dp.toPx() * zoom,
                                color = edgeColor,
                                strokeWidth = if (isHighlighted) 2.dp.toPx() else 1.2.dp.toPx()
                            )
                        }
                    }

                    // 2) Person-to-Person Links: Striker -> G Receiver
                    visibleCustomLinks.forEachIndexed { idx, link ->
                        val strikerKey = KnowledgeGraphManager.individualNodeKey(link.strikerId)
                        val receiverKey = KnowledgeGraphManager.individualNodeKey(link.receiverId)
                        val fromScreen = centerPx + (getNodeWorldPx(strikerKey) * zoom)
                        val toScreen = centerPx + (getNodeWorldPx(receiverKey) * zoom)
                        val isHighlighted = selectedNodeKey == strikerKey || selectedNodeKey == receiverKey
                        val edgeColor = if (isHighlighted) {
                            amberGold.copy(alpha = 0.95f)
                        } else {
                            lavenderEdge.copy(alpha = 0.82f)
                        }
                        drawCurvedGraphEdge(
                            from = fromScreen,
                            to = toScreen,
                            curveSign = if (idx % 2 == 0) 1f else -1f,
                            curveMagnitude = 28.dp.toPx() * zoom,
                            color = edgeColor,
                            strokeWidth = if (isHighlighted) 2.6.dp.toPx() else 1.9.dp.toPx()
                        )
                    }

                    // 3) Double Strike Links: Striker A <-> Striker B (+ dashed vector toward G target)
                    visibleDoubleStrikes.forEachIndexed { idx, ds ->
                        val aKey = KnowledgeGraphManager.individualNodeKey(ds.strikerAId)
                        val bKey = KnowledgeGraphManager.individualNodeKey(ds.strikerBId)
                        val targetKey = ds.targetGId?.let { KnowledgeGraphManager.individualNodeKey(it) }
                            ?: KnowledgeGraphManager.SOURCE_G_NODE_KEY
                        val aScreen = centerPx + (getNodeWorldPx(aKey) * zoom)
                        val bScreen = centerPx + (getNodeWorldPx(bKey) * zoom)
                        val isHighlighted = selectedNodeKey == aKey ||
                            selectedNodeKey == bKey ||
                            selectedNodeKey == targetKey
                        val curveApex = drawDoubleStrikeTwinEdge(
                            from = aScreen,
                            to = bScreen,
                            curveSign = if (idx % 2 == 0) -1f else 1f,
                            curveMagnitude = 32.dp.toPx() * zoom,
                            strandGap = 3.2.dp.toPx(),
                            color = if (isHighlighted) doubleCoral else doubleCoral.copy(alpha = 0.86f),
                            strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.6.dp.toPx()
                        )
                        if (isHighlighted && (ds.targetGId != null || showSourceGNode)) {
                            val targetScreen = centerPx + (getNodeWorldPx(targetKey) * zoom)
                            drawDashedTargetRay(
                                from = curveApex,
                                to = targetScreen,
                                color = doubleCoral.copy(alpha = 0.65f),
                                strokeWidth = 1.6.dp.toPx()
                            )
                        }
                    }
                }

                // Midpoint 2× badges for Double Strike links
                visibleDoubleStrikes.forEachIndexed { idx, ds ->
                    val aScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(ds.strikerAId)) * zoom)
                    val bScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(ds.strikerBId)) * zoom)
                    val apex = computeCurvedMidpoint(
                        from = aScreen,
                        to = bScreen,
                        curveSign = if (idx % 2 == 0) -1f else 1f,
                        curveMagnitude = with(density) { 32.dp.toPx() * zoom }
                    )
                    val halfBadgePx = with(density) { 14.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (apex.x - halfBadgePx).roundToInt(),
                                    y = (apex.y - halfBadgePx).roundToInt()
                                )
                            }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(cardBg.copy(alpha = 0.94f))
                            .border(1.4.dp, doubleCoral, CircleShape)
                            .clickable {
                                selectedNodeKey = KnowledgeGraphManager.individualNodeKey(ds.strikerAId)
                            }
                            .testTag("kg_ds_badge_${ds.strikerAId}_${ds.strikerBId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "2×",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = PlusJakartaSans,
                            color = doubleCoral
                        )
                    }
                }

                // Node overlays (Source G + Visible Individuals)
                if (showSourceGNode) {
                    GraphNodeChip(
                        nodeKey = KnowledgeGraphManager.SOURCE_G_NODE_KEY,
                        screenPos = sourceGScreen,
                        label = sourceGDisplay,
                        badgeLabel = if (isAr) "G المصدر" else "Source G",
                        dotColor = sourceGColor,
                        isCenterHub = true,
                        isSelected = isSourceGSelected,
                        isPendingLink = false,
                        zoom = zoom,
                        isDarkTheme = isDarkTheme,
                        inkPrimary = inkPrimary,
                        onTap = { handleNodeTap(KnowledgeGraphManager.SOURCE_G_NODE_KEY, null) },
                        onDragDelta = { dragDeltaScreen ->
                            val current = getNodeWorldPx(KnowledgeGraphManager.SOURCE_G_NODE_KEY)
                            transientDragOffsets[KnowledgeGraphManager.SOURCE_G_NODE_KEY] =
                                current + (dragDeltaScreen / zoom)
                        },
                        onDragEnd = {
                            transientDragOffsets[KnowledgeGraphManager.SOURCE_G_NODE_KEY]?.let { finalPos ->
                                viewModel.saveKnowledgeGraphNodePosition(
                                    KnowledgeGraphManager.SOURCE_G_NODE_KEY,
                                    finalPos.x,
                                    finalPos.y
                                )
                            }
                        },
                        modifier = Modifier.testTag("kg_node_source_g")
                    )
                }

                visibleIndividuals.forEach { ind ->
                    val nodeKey = KnowledgeGraphManager.individualNodeKey(ind.id)
                    val screenPos = centerPx + (getNodeWorldPx(nodeKey) * zoom)
                    val isG = KnowledgeGraphManager.isReceiverCategoryG(ind.type)
                    val isPending = pendingCanvasStrikerId == ind.id ||
                        pendingCanvasReceiverId == ind.id ||
                        pendingDoubleStrikerAId == ind.id
                    GraphNodeChip(
                        nodeKey = nodeKey,
                        screenPos = screenPos,
                        label = ind.fullName,
                        badgeLabel = ind.type,
                        dotColor = if (isG) emeraldG else amberGold,
                        isCenterHub = false,
                        isSelected = selectedNodeKey == nodeKey,
                        isPendingLink = isPending,
                        zoom = zoom,
                        isDarkTheme = isDarkTheme,
                        inkPrimary = inkPrimary,
                        onTap = { handleNodeTap(nodeKey, ind) },
                        onDragDelta = { dragDeltaScreen ->
                            val current = getNodeWorldPx(nodeKey)
                            transientDragOffsets[nodeKey] = current + (dragDeltaScreen / zoom)
                        },
                        onDragEnd = {
                            transientDragOffsets[nodeKey]?.let { finalPos ->
                                viewModel.saveKnowledgeGraphNodePosition(nodeKey, finalPos.x, finalPos.y)
                            }
                        },
                        modifier = Modifier.testTag("kg_node_${ind.id}")
                    )
                }

                // Top-left Legend Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(cardBg.copy(alpha = 0.90f))
                        .border(1.dp, borderCol, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    LegendDotItem(color = amberGold, label = if (isAr) "ضارب" else "Striker", inkPrimary = inkPrimary)
                    LegendDotItem(color = emeraldG, label = "G", inkPrimary = inkPrimary)
                    LegendDotItem(color = sourceGColor, label = if (isAr) "G المصدر" else "Source G", inkPrimary = inkPrimary)
                    LegendDotItem(color = doubleCoral, label = "2×", inkPrimary = inkPrimary)
                }

                // Top-right Zoom Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(cardBg.copy(alpha = 0.90f))
                        .border(1.dp, borderCol, RoundedCornerShape(50))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { zoom = (zoom - 0.15f).coerceIn(0.45f, 2.3f) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("kg_zoom_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = if (isAr) "تصغير" else "Zoom Out",
                            tint = inkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${(zoom * 100).roundToInt()}%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = amberGold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { zoom = (zoom + 0.15f).coerceIn(0.45f, 2.3f) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("kg_zoom_in_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isAr) "تكبير" else "Zoom In",
                            tint = inkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Interactive Link / Double Strike Mode Floating Helper
                androidx.compose.animation.AnimatedVisibility(
                    visible = isInteractiveLinkMode || isDoubleStrikeCanvasMode,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    val activeAccent = if (isDoubleStrikeCanvasMode) doubleCoral else amberGold
                    val promptText = when {
                        isDoubleStrikeCanvasMode -> {
                            val name = pendingDoubleStrikerAId?.let { id ->
                                individuals.find { it.id == id }?.fullName
                            }
                            if (name != null) {
                                if (isAr) "الضربة المزدوجة: اختر الضارب الثاني للشراكة مع $name"
                                else "Double Strike: Tap 2nd Striker to pair with $name"
                            } else {
                                if (isAr) "الضربة المزدوجة: اختر ضاربين من الخريطة"
                                else "Double Strike: Tap two Strikers on the map"
                            }
                        }
                        pendingCanvasStrikerId != null -> {
                            val name = individuals.find { it.id == pendingCanvasStrikerId }?.fullName.orEmpty()
                            if (isAr) "الآن اختر شخصاً من فئة G للربط مع $name"
                            else "Now tap a G node to link with $name"
                        }
                        pendingCanvasReceiverId != null -> {
                            val name = individuals.find { it.id == pendingCanvasReceiverId }?.fullName.orEmpty()
                            if (isAr) "الآن اختر ضارباً للربط مع $name (G)"
                            else "Now tap a Striker (M/TS/FG) to link with $name (G)"
                        }
                        else -> {
                            if (isAr) "وضع الربط: اضغط ضارباً ثم اضغط شخصاً من فئة G"
                            else "Link Mode: Tap a Striker, then tap a G node"
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(cardBg.copy(alpha = 0.96f))
                            .border(1.dp, activeAccent, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = promptText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = activeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = if (isAr) "إلغاء" else "Cancel",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    isInteractiveLinkMode = false
                                    pendingCanvasStrikerId = null
                                    pendingCanvasReceiverId = null
                                    isDoubleStrikeCanvasMode = false
                                    pendingDoubleStrikerAId = null
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 5. BOTTOM QUICK-INSPECTOR PANEL
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(1.dp, borderCol, RoundedCornerShape(24.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) {
                            "الضاربون: ${strikers.size} • G: ${gReceivers.size} • روابط: ${validLinks.size} • 2×: ${validDoubleStrikes.size}"
                        } else {
                            "Strikers: ${strikers.size} • G: ${gReceivers.size} • Links: ${validLinks.size} • 2×: ${validDoubleStrikes.size}"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = inkPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        CompactActionPill(
                            icon = Icons.Default.Bolt,
                            label = if (isAr) "مزدوجة" else "2×",
                            accent = doubleCoral,
                            filled = isDoubleStrikeCanvasMode,
                            onClick = {
                                doubleStrikeInitialStrikerAId = selectedIndividual?.takeIf {
                                    KnowledgeGraphManager.isStrikerCategory(it.type)
                                }?.id
                                doubleStrikeInitialTargetGId = selectedIndividual?.takeIf {
                                    KnowledgeGraphManager.isReceiverCategoryG(it.type)
                                }?.id
                                showDoubleStrikeDialog = true
                            },
                            modifier = Modifier.testTag("kg_open_double_strike_btn")
                        )
                        CompactActionPill(
                            icon = Icons.Default.AddLink,
                            label = if (isAr) "ربط" else "Link",
                            accent = if (isInteractiveLinkMode) amberGold else lavenderEdge,
                            filled = isInteractiveLinkMode,
                            onClick = {
                                linkDialogInitialStrikerId = selectedIndividual?.takeIf {
                                    KnowledgeGraphManager.isStrikerCategory(it.type)
                                }?.id
                                linkDialogInitialReceiverId = selectedIndividual?.takeIf {
                                    KnowledgeGraphManager.isReceiverCategoryG(it.type)
                                }?.id
                                showLinkDialog = true
                            },
                            modifier = Modifier.testTag("kg_open_link_dialog_btn")
                        )
                        CompactActionPill(
                            icon = Icons.Default.Edit,
                            label = if (isAr) "G المصدر" else "Source G",
                            accent = sourceGColor,
                            filled = isSourceGSelected,
                            onClick = { showSourceGDialog = true },
                            modifier = Modifier.testTag("kg_open_source_g_btn")
                        )
                    }
                }

                // Context Details / Selected Node Panel
                when {
                    isSourceGSelected -> {
                        val sg = graphState.sourceG
                        val sourceDoubleStrikes = validDoubleStrikes.filter { it.targetGId == null }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(softChipBg)
                                .border(1.dp, sourceGColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sg.displayName(isAr),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlayfairDisplay,
                                        color = sourceGColor
                                    )
                                    Text(
                                        text = buildString {
                                            append(if (isAr) "ضربه جميع القائمة (${individuals.size})" else "Struck by all ${individuals.size} people")
                                            if (sg.boost > 0.0) append(" • BOOST ${Individual.formatNumber(sg.boost)}")
                                            if (sg.phoneNumber.isNotBlank()) append(" • ${sg.phoneNumber}")
                                        },
                                        fontSize = 11.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = inkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (sg.notes.isNotBlank()) {
                                        Text(
                                            text = sg.notes,
                                            fontSize = 11.sp,
                                            fontFamily = PlusJakartaSans,
                                            color = inkPrimary.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                CompactActionPill(
                                    icon = Icons.Default.Edit,
                                    label = if (isAr) "تعديل" else "Edit",
                                    accent = amberGold,
                                    filled = true,
                                    onClick = { showSourceGDialog = true }
                                )
                            }
                            if (sourceDoubleStrikes.isNotEmpty()) {
                                DoubleStrikeChipsRow(
                                    doubleStrikes = sourceDoubleStrikes,
                                    selectedPersonId = null,
                                    individuals = individuals,
                                    sourceGDisplay = sourceGDisplay,
                                    doubleCoral = doubleCoral,
                                    cardBg = cardBg,
                                    borderCol = borderCol,
                                    inkPrimary = inkPrimary,
                                    isAr = isAr,
                                    onRemove = { viewModel.removeKnowledgeGraphDoubleStrike(it) }
                                )
                            }
                        }
                    }

                    selectedIndividual != null -> {
                        val sel = selectedIndividual
                        val isSelG = KnowledgeGraphManager.isReceiverCategoryG(sel.type)
                        val personLinks = validLinks.filter { it.strikerId == sel.id || it.receiverId == sel.id }
                        val personDoubleStrikes = validDoubleStrikes.filter {
                            it.strikerAId == sel.id || it.strikerBId == sel.id || it.targetGId == sel.id
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(softChipBg)
                                .border(1.dp, (if (isSelG) emeraldG else amberGold).copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sel.fullName} (${sel.type})",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlayfairDisplay,
                                        color = if (isSelG) emeraldG else amberGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isAr) {
                                            "ضرب G المصدر • BOOST ${Individual.formatNumber(sel.boost)} • ${sel.strikeCount} ضربة"
                                        } else {
                                            "Struck Source G • BOOST ${Individual.formatNumber(sel.boost)} • ${sel.strikeCount} strikes"
                                        },
                                        fontSize = 11.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (!isSelG) {
                                        CompactActionPill(
                                            icon = Icons.Default.Bolt,
                                            label = if (isAr) "2× خريطة" else "2× Map",
                                            accent = doubleCoral,
                                            filled = false,
                                            onClick = {
                                                isInteractiveLinkMode = false
                                                isDoubleStrikeCanvasMode = true
                                                pendingDoubleStrikerAId = sel.id
                                            }
                                        )
                                    }
                                    CompactActionPill(
                                        icon = Icons.Default.AddLink,
                                        label = if (isAr) "ربط" else "Map Link",
                                        accent = lavenderEdge,
                                        filled = false,
                                        onClick = {
                                            isDoubleStrikeCanvasMode = false
                                            isInteractiveLinkMode = true
                                            if (isSelG) {
                                                pendingCanvasReceiverId = sel.id
                                                pendingCanvasStrikerId = null
                                            } else {
                                                pendingCanvasStrikerId = sel.id
                                                pendingCanvasReceiverId = null
                                            }
                                        }
                                    )
                                }
                            }

                            if (personLinks.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(personLinks, key = { it.id }) { link ->
                                        val otherId = if (link.strikerId == sel.id) link.receiverId else link.strikerId
                                        val other = individuals.find { it.id == otherId }
                                        if (other != null) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(cardBg)
                                                    .border(1.dp, borderCol, RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${other.fullName} (${other.type}) ×${link.strikeWeight}",
                                                    fontSize = 11.sp,
                                                    fontFamily = PlusJakartaSans,
                                                    color = inkPrimary
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.LinkOff,
                                                    contentDescription = if (isAr) "فك الربط" else "Unlink",
                                                    tint = Color(0xFFF05252),
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable {
                                                            viewModel.removeKnowledgeGraphLink(link.id)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (personDoubleStrikes.isNotEmpty()) {
                                DoubleStrikeChipsRow(
                                    doubleStrikes = personDoubleStrikes,
                                    selectedPersonId = sel.id,
                                    individuals = individuals,
                                    sourceGDisplay = sourceGDisplay,
                                    doubleCoral = doubleCoral,
                                    cardBg = cardBg,
                                    borderCol = borderCol,
                                    inkPrimary = inkPrimary,
                                    isAr = isAr,
                                    onRemove = { viewModel.removeKnowledgeGraphDoubleStrike(it) }
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = when {
                                isAr -> "اضغط على أي عقدة في الخريطة أو اختر شخصاً سريعاً بالأسفل:"
                                isFr -> "Appuyez sur un nœud ou sélectionnez rapidement ci-dessous :"
                                else -> "Tap any node on the map or pick a quick node below:"
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted
                        )
                    }
                }

                // Quick Node Pills Horizontal Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kg_quick_nodes_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "quick_source_g") {
                        QuickNodeCapsule(
                            label = sourceGDisplay,
                            selected = isSourceGSelected,
                            accent = sourceGColor,
                            cardBg = cardBg,
                            inkPrimary = inkPrimary,
                            onClick = { focusOnNode(KnowledgeGraphManager.SOURCE_G_NODE_KEY) },
                            modifier = Modifier.testTag("kg_quick_source_g")
                        )
                    }
                    items(individuals, key = { it.id }) { ind ->
                        val nodeKey = KnowledgeGraphManager.individualNodeKey(ind.id)
                        val isG = KnowledgeGraphManager.isReceiverCategoryG(ind.type)
                        QuickNodeCapsule(
                            label = "${ind.fullName} (${ind.type})",
                            selected = selectedNodeKey == nodeKey,
                            accent = if (isG) emeraldG else amberGold,
                            cardBg = cardBg,
                            inkPrimary = inkPrimary,
                            onClick = { focusOnNode(nodeKey) },
                            modifier = Modifier.testTag("kg_quick_${ind.id}")
                        )
                    }
                }

                // Bottom 2-Button Bar matching screenshot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            selectedNodeKey = null
                            isInteractiveLinkMode = false
                            pendingCanvasStrikerId = null
                            pendingCanvasReceiverId = null
                            isDoubleStrikeCanvasMode = false
                            pendingDoubleStrikerAId = null
                            resetViewportAndPositions(clearCustomPositions = true)
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, borderCol),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_reset_view_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            tint = amberGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAr -> "إعادة ضبط"
                                isFr -> "Réinitialiser"
                                else -> "Reset View"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val primaryCtaLabel = when {
                        isSourceGSelected -> if (isAr) "تعديل G المصدر" else "Edit Source G"
                        selectedIndividual != null -> if (isAr) "ملف الفرد" else "Open Dossier"
                        else -> if (isAr) "فحص الأعلى" else "Inspect Top"
                    }
                    Button(
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            when {
                                isSourceGSelected -> showSourceGDialog = true
                                selectedIndividual != null -> onOpenStrikerDetail(selectedIndividual.id)
                                else -> {
                                    val topInd = individuals.maxByOrNull { it.totalScore }
                                    if (topInd != null) {
                                        focusOnNode(KnowledgeGraphManager.individualNodeKey(topInd.id))
                                    } else {
                                        focusOnNode(KnowledgeGraphManager.SOURCE_G_NODE_KEY)
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = amberGold,
                            contentColor = Color(0xFF14110B)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_primary_action_btn")
                    ) {
                        Icon(
                            imageVector = if (selectedIndividual != null) {
                                Icons.AutoMirrored.Filled.OpenInNew
                            } else {
                                Icons.Default.Hub
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = primaryCtaLabel,
                            fontSize = 13.5.sp,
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

    if (showSourceGDialog) {
        SourceGEditorDialog(
            initialProfile = graphState.sourceG,
            totalIndividualsCount = individuals.size,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = { showSourceGDialog = false },
            onSave = { updated ->
                viewModel.updateSourceGProfile(updated)
                showSourceGDialog = false
            }
        )
    }

    if (showLinkDialog) {
        LinkPersonToGDialog(
            individuals = individuals,
            initialStrikerId = linkDialogInitialStrikerId,
            initialReceiverId = linkDialogInitialReceiverId,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = { showLinkDialog = false },
            onConfirmLink = { striker, receiver, label, weight ->
                if (viewModel.addKnowledgeGraphLink(striker, receiver, label, weight)) {
                    showLinkDialog = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(receiver.id)
                }
            }
        )
    }

    if (showDoubleStrikeDialog) {
        DoubleStrikeLinkDialog(
            individuals = individuals,
            sourceGDisplayName = sourceGDisplay,
            initialStrikerAId = doubleStrikeInitialStrikerAId,
            initialTargetGId = doubleStrikeInitialTargetGId,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = { showDoubleStrikeDialog = false },
            onConfirmDoubleStrike = { strikerA, strikerB, targetG, label, strikeCount ->
                if (viewModel.addKnowledgeGraphDoubleStrike(strikerA, strikerB, targetG, label, strikeCount)) {
                    showDoubleStrikeDialog = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(strikerA.id)
                }
            }
        )
    }
}

@Composable
private fun DoubleStrikeChipsRow(
    doubleStrikes: List<DoubleStrikeLink>,
    selectedPersonId: Long?,
    individuals: List<Individual>,
    sourceGDisplay: String,
    doubleCoral: Color,
    cardBg: Color,
    borderCol: Color,
    inkPrimary: Color,
    isAr: Boolean,
    onRemove: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(doubleStrikes, key = { it.id }) { ds ->
            val a = individuals.find { it.id == ds.strikerAId }
            val b = individuals.find { it.id == ds.strikerBId }
            val targetName = ds.targetGId?.let { id -> individuals.find { it.id == id }?.fullName } ?: sourceGDisplay
            if (a != null && b != null) {
                val chipLabel = when (selectedPersonId) {
                    a.id -> "⚡ ${b.fullName} → $targetName (2×${ds.strikeCount})"
                    b.id -> "⚡ ${a.fullName} → $targetName (2×${ds.strikeCount})"
                    else -> "⚡ ${a.fullName} + ${b.fullName} (2×${ds.strikeCount})"
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cardBg)
                        .border(1.dp, doubleCoral.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = chipLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = inkPrimary
                    )
                    Icon(
                        imageVector = Icons.Default.LinkOff,
                        contentDescription = if (isAr) "إزالة الضربة المزدوجة" else "Remove Double Strike",
                        tint = doubleCoral,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onRemove(ds.id) }
                    )
                }
            }
        }
    }
}

private fun computeCurvedMidpoint(
    from: Offset,
    to: Offset,
    curveSign: Float,
    curveMagnitude: Float
): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val mid = Offset((from.x + to.x) * 0.5f, (from.y + to.y) * 0.5f)
    val perp = Offset(-dy / dist, dx / dist)
    val control = mid + (perp * curveSign * curveMagnitude)
    // Quadratic Bezier point at t = 0.5: 0.25*P0 + 0.5*C + 0.25*P1
    return Offset(
        x = 0.25f * from.x + 0.5f * control.x + 0.25f * to.x,
        y = 0.25f * from.y + 0.5f * control.y + 0.25f * to.y
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDoubleStrikeTwinEdge(
    from: Offset,
    to: Offset,
    curveSign: Float,
    curveMagnitude: Float,
    strandGap: Float,
    color: Color,
    strokeWidth: Float
): Offset {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val mid = Offset((from.x + to.x) * 0.5f, (from.y + to.y) * 0.5f)
    val perp = Offset(-dy / dist, dx / dist)
    val control = mid + (perp * curveSign * curveMagnitude)
    val shift = perp * strandGap

    val strand1 = Path().apply {
        moveTo(from.x + shift.x, from.y + shift.y)
        quadraticTo(control.x + shift.x, control.y + shift.y, to.x + shift.x, to.y + shift.y)
    }
    val strand2 = Path().apply {
        moveTo(from.x - shift.x, from.y - shift.y)
        quadraticTo(control.x - shift.x, control.y - shift.y, to.x - shift.x, to.y - shift.y)
    }
    drawPath(path = strand1, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    drawPath(path = strand2, color = color.copy(alpha = 0.72f), style = Stroke(width = strokeWidth, cap = StrokeCap.Round))

    return Offset(
        x = 0.25f * from.x + 0.5f * control.x + 0.25f * to.x,
        y = 0.25f * from.y + 0.5f * control.y + 0.25f * to.y
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDashedTargetRay(
    from: Offset,
    to: Offset,
    color: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(from.x, from.y)
        lineTo(to.x, to.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        )
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCurvedGraphEdge(
    from: Offset,
    to: Offset,
    curveSign: Float,
    curveMagnitude: Float,
    color: Color,
    strokeWidth: Float
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val mid = Offset((from.x + to.x) * 0.5f, (from.y + to.y) * 0.5f)
    val perp = Offset(-dy / dist, dx / dist)
    val control = mid + (perp * curveSign * curveMagnitude)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(control.x, control.y, to.x, to.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

private fun computeKnowledgeGraphWorldLayout(
    individuals: List<Individual>,
    links: List<GraphPersonLink>,
    densityScale: Float
): Map<String, Offset> {
    val result = linkedMapOf<String, Offset>()
    result[KnowledgeGraphManager.SOURCE_G_NODE_KEY] = Offset.Zero
    if (individuals.isEmpty()) return result

    val gNodes = individuals.filter { KnowledgeGraphManager.isReceiverCategoryG(it.type) }
    val strikerNodes = individuals.filter { KnowledgeGraphManager.isStrikerCategory(it.type) }

    val innerRadius = 112f * densityScale
    gNodes.forEachIndexed { idx, ind ->
        val angle = (-PI / 2.0) + (2.0 * PI * idx / gNodes.size.coerceAtLeast(1))
        val radialJitter = if (idx % 2 == 0) 1f else 1.15f
        val x = (cos(angle) * innerRadius * radialJitter).toFloat()
        val y = (sin(angle) * innerRadius * radialJitter).toFloat()
        result[KnowledgeGraphManager.individualNodeKey(ind.id)] = Offset(x, y)
    }

    val baseOuterRadius = if (gNodes.isEmpty()) 148f * densityScale else 210f * densityScale
    strikerNodes.forEachIndexed { idx, ind ->
        val linkedReceiverId = links.firstOrNull { it.strikerId == ind.id }?.receiverId
        val receiverOffset = linkedReceiverId?.let { result[KnowledgeGraphManager.individualNodeKey(it)] }
        val angle = if (receiverOffset != null && receiverOffset != Offset.Zero) {
            val baseAngle = kotlin.math.atan2(receiverOffset.y.toDouble(), receiverOffset.x.toDouble())
            baseAngle + ((idx % 3 - 1) * 0.35)
        } else {
            (-PI / 2.0) + (2.0 * PI * idx / strikerNodes.size.coerceAtLeast(1)) + 0.25
        }
        val ringBoost = 1f + ((idx / 8) * 0.28f) + if (idx % 2 == 1) 0.10f else 0f
        val x = (cos(angle) * baseOuterRadius * ringBoost).toFloat()
        val y = (sin(angle) * baseOuterRadius * ringBoost).toFloat()
        result[KnowledgeGraphManager.individualNodeKey(ind.id)] = Offset(x, y)
    }
    return result
}

@Composable
private fun GraphNodeChip(
    nodeKey: String,
    screenPos: Offset,
    label: String,
    badgeLabel: String,
    dotColor: Color,
    isCenterHub: Boolean,
    isSelected: Boolean,
    isPendingLink: Boolean,
    zoom: Float,
    isDarkTheme: Boolean,
    inkPrimary: Color,
    onTap: () -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haloSize = if (isCenterHub) 42.dp else 32.dp
    val coreSize = if (isCenterHub) 22.dp else 17.dp
    val pillBg = if (isDarkTheme) Color(0xE6111724) else Color(0xF5FFFFFF)
    val pillBorder = when {
        isPendingLink || isSelected -> dotColor
        isDarkTheme -> Color(0xFF283347)
        else -> Color(0xFFDAD6CA)
    }
    val halfWidthPx = with(density) { 58.dp.toPx() }
    val coreCenterOffsetPx = with(density) { (haloSize / 2).toPx() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(116.dp)
            .offset {
                IntOffset(
                    x = (screenPos.x - halfWidthPx).roundToInt(),
                    y = (screenPos.y - coreCenterOffsetPx).roundToInt()
                )
            }
            .semantics { contentDescription = "$label ($badgeLabel)" }
            .pointerInput(nodeKey) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = { onDragEnd() }
                )
            }
            .clickable(onClick = onTap)
    ) {
        Box(
            modifier = Modifier
                .size(haloSize)
                .clip(CircleShape)
                .background(
                    dotColor.copy(
                        alpha = when {
                            isSelected || isPendingLink -> 0.34f
                            isCenterHub -> 0.24f
                            else -> 0.18f
                        }
                    )
                )
                .then(
                    if (isSelected || isPendingLink || isCenterHub) {
                        Modifier.border(
                            width = if (isSelected || isPendingLink) 2.dp else 1.2.dp,
                            color = dotColor.copy(alpha = if (isSelected || isPendingLink) 1f else 0.6f),
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(coreSize)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(pillBg)
                .border(1.dp, pillBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = (10.5f * zoom.coerceIn(0.85f, 1.15f)).sp,
                fontWeight = if (isCenterHub || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (!isCenterHub) {
                Text(
                    text = badgeLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = dotColor
                )
            }
        }
    }
}

@Composable
private fun KgFilterPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    inactiveBg: Color,
    borderCol: Color,
    inkPrimary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(if (selected) activeColor.copy(alpha = 0.16f) else inactiveBg)
            .border(
                width = 1.dp,
                color = if (selected) activeColor else borderCol,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (selected) activeColor else inkPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickNodeCapsule(
    label: String,
    selected: Boolean,
    accent: Color,
    cardBg: Color,
    inkPrimary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.08f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else accent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (selected) accent else inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) accent else accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) Color(0xFF14110B) else accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = if (filled) Color(0xFF14110B) else accent,
            maxLines = 1
        )
    }
}

@Composable
private fun LegendDotItem(
    color: Color,
    label: String,
    inkPrimary: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = inkPrimary,
            maxLines = 1
        )
    }
}
