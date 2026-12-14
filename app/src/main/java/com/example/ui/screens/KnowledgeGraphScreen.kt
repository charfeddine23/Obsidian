package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.model.Individual
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val KG_MIN_ZOOM = 0.10f
private const val KG_MAX_ZOOM = 3.00f

@Composable
fun KnowledgeGraphScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onOpenStrikerDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val context = LocalContext.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"

    val individuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val graphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()

    var selectedNodeKey by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val currentZoom by rememberUpdatedState(zoom)
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var showSourceGDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showDoubleStrikeDialog by remember { mutableStateOf(false) }
    var doubleStrikeInitialStrikerAId by remember { mutableStateOf<Long?>(null) }
    var doubleStrikeInitialStrikerBId by remember { mutableStateOf<Long?>(null) }
    var doubleStrikeInitialTargetGId by remember { mutableStateOf<Long?>(null) }
    var showSwapDialog by remember { mutableStateOf(false) }
    var swapInitialPersonAId by remember { mutableStateOf<Long?>(null) }
    var swapInitialPersonBId by remember { mutableStateOf<Long?>(null) }

    val transientDragOffsets = remember { mutableStateMapOf<String, Offset>() }

    val individualsById = remember(individuals) { individuals.associateBy { it.id } }
    val validIds = remember(individualsById) { individualsById.keys }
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
    val validSwapStrikes = remember(graphState.swapStrikes, validIds) {
        graphState.swapStrikes.filter { it.personAId in validIds && it.personBId in validIds }
    }

    val sourceGDisplay = graphState.sourceG.displayName(isAr)

    // Refined Obsidian & Atelier palette
    val cardBg = if (isDarkTheme) Color(0xFF0D1119) else Color(0xFFFFFFFF)
    val borderCol = if (isDarkTheme) Color(0xFF212A3A) else Color(0xFFE3E0D6)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val amberGold = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldG = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)
    val strikerPurple = if (isDarkTheme) Color(0xFFA855F7) else Color(0xFF7E22CE)
    val doubleRed = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)
    val swapGreen = if (isDarkTheme) Color(0xFF22C55E) else Color(0xFF16A34A)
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

    val selectedIndividual = remember(selectedNodeKey, individualsById) {
        val key = selectedNodeKey ?: return@remember null
        if (!key.startsWith("ind_")) return@remember null
        val id = key.removePrefix("ind_").toLongOrNull() ?: return@remember null
        individualsById[id]
    }
    val isSourceGSelected = selectedNodeKey == KnowledgeGraphManager.SOURCE_G_NODE_KEY

    // Full-screen edge-to-edge Knowledge Graph display container
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(canvasCenterGlow, canvasEdgeBg)
                )
            )
            .clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(KG_MIN_ZOOM, KG_MAX_ZOOM)
                    panOffset += pan
                }
            }
            .testTag("knowledge_graph_screen")
    ) {
        val viewportW = constraints.maxWidth.toFloat()
        val viewportH = constraints.maxHeight.toFloat()
        val centerPx = Offset(viewportW / 2f, viewportH / 2f) + panOffset
        val outerLayoutDirection = LocalLayoutDirection.current

        val sourceGWorld = getNodeWorldPx(KnowledgeGraphManager.SOURCE_G_NODE_KEY)
        val sourceGScreen = centerPx + (sourceGWorld * zoom)

        // World-space graph layer pinned to physical LTR top-left origin so Canvas, badges, nodes, and pointer gestures always align 1:1
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Dotted grid + edges layer
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("kg_graph_canvas")
                ) {
            val minGridPx = 10.dp.toPx().coerceAtLeast(12f)
            val maxGridPx = 64.dp.toPx().coerceAtLeast(minGridPx + 1f)
            val gridSpacing = (22.dp.toPx() * zoom).coerceIn(minGridPx, maxGridPx)
            val dotRadius = (1.35.dp.toPx() * zoom.coerceIn(0.45f, 1.2f))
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

            // 1) Central Hub Edges: Everyone in list -> Source G (ultra-thin hairline purple so vision stays clear)
            individuals.forEachIndexed { idx, ind ->
                val nodeKey = KnowledgeGraphManager.individualNodeKey(ind.id)
                val indScreen = centerPx + (getNodeWorldPx(nodeKey) * zoom)
                val isHighlighted = isSourceGSelected || selectedNodeKey == nodeKey
                val edgeColor = strikerPurple.copy(
                    alpha = when {
                        isHighlighted -> 0.48f
                        isDarkTheme -> 0.14f
                        else -> 0.10f
                    }
                )
                drawCurvedGraphEdge(
                    from = indScreen,
                    to = sourceGScreen,
                    curveSign = if (idx % 2 == 0) 1f else -1f,
                    curveMagnitude = 16.dp.toPx() * zoom,
                    color = edgeColor,
                    strokeWidth = if (isHighlighted) 1.05.dp.toPx() else 0.5.dp.toPx().coerceAtLeast(1f)
                )
            }

            // 2) Person-to-Person Links: All Striker links are purple regardless of category
            validLinks.forEachIndexed { idx, link ->
                val first = individualsById[link.strikerId]
                val second = individualsById[link.receiverId]
                val isSameCat = first != null && second != null &&
                    KnowledgeGraphManager.isSameCategory(first.type, second.type)
                val strikerKey = KnowledgeGraphManager.individualNodeKey(link.strikerId)
                val receiverKey = KnowledgeGraphManager.individualNodeKey(link.receiverId)
                val fromScreen = centerPx + (getNodeWorldPx(strikerKey) * zoom)
                val toScreen = centerPx + (getNodeWorldPx(receiverKey) * zoom)
                val isHighlighted = selectedNodeKey == strikerKey || selectedNodeKey == receiverKey
                val edgeColor = if (isHighlighted) strikerPurple else strikerPurple.copy(alpha = 0.88f)
                drawCurvedGraphEdge(
                    from = fromScreen,
                    to = toScreen,
                    curveSign = if (idx % 2 == 0) 1f else -1f,
                    curveMagnitude = 28.dp.toPx() * zoom,
                    color = edgeColor,
                    strokeWidth = if (isHighlighted) 2.6.dp.toPx() else 1.9.dp.toPx(),
                    dashed = isSameCat
                )
            }

            // 3) Double Strike Links (x2): Red twin curved strands (+ dashed ray toward G target)
            validDoubleStrikes.forEachIndexed { idx, ds ->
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
                    strandGap = 3.2.dp.toPx() * zoom.coerceIn(0.45f, 1.2f),
                    color = if (isHighlighted) doubleRed else doubleRed.copy(alpha = 0.88f),
                    strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.6.dp.toPx()
                )
                val targetScreen = centerPx + (getNodeWorldPx(targetKey) * zoom)
                drawDashedTargetRay(
                    from = curveApex,
                    to = targetScreen,
                    color = doubleRed.copy(alpha = if (isHighlighted) 0.72f else 0.30f),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // 4) Mutual Swap Links: Same twin curved style as x2, in Green
            validSwapStrikes.forEachIndexed { idx, sw ->
                val aKey = KnowledgeGraphManager.individualNodeKey(sw.personAId)
                val bKey = KnowledgeGraphManager.individualNodeKey(sw.personBId)
                val aScreen = centerPx + (getNodeWorldPx(aKey) * zoom)
                val bScreen = centerPx + (getNodeWorldPx(bKey) * zoom)
                val isHighlighted = selectedNodeKey == aKey || selectedNodeKey == bKey
                drawDoubleStrikeTwinEdge(
                    from = aScreen,
                    to = bScreen,
                    curveSign = if (idx % 2 == 0) 1f else -1f,
                    curveMagnitude = 32.dp.toPx() * zoom,
                    strandGap = 3.2.dp.toPx() * zoom.coerceIn(0.45f, 1.2f),
                    color = if (isHighlighted) swapGreen else swapGreen.copy(alpha = 0.88f),
                    strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.6.dp.toPx()
                )
            }
        }

        // Midpoint ⇄ badges for Mutual Swap links (same curved apex style as x2, in green)
        validSwapStrikes.forEachIndexed { idx, sw ->
            val aScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(sw.personAId)) * zoom)
            val bScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(sw.personBId)) * zoom)
            val apex = computeCurvedMidpoint(
                from = aScreen,
                to = bScreen,
                curveSign = if (idx % 2 == 0) 1f else -1f,
                curveMagnitude = with(density) { 32.dp.toPx() * zoom }
            )
            val halfBadgePx = with(density) { 14.dp.toPx() }
            val badgeScale = zoom.coerceIn(0.35f, 1.25f)
            Box(
                modifier = Modifier
                    .absoluteOffset {
                        IntOffset(
                            x = (apex.x - halfBadgePx).roundToInt(),
                            y = (apex.y - halfBadgePx).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(cardBg.copy(alpha = 0.94f))
                    .border(1.4.dp, swapGreen, CircleShape)
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        swapInitialPersonAId = sw.personAId
                        swapInitialPersonBId = sw.personBId
                        showSwapDialog = true
                    }
                    .testTag("kg_swap_badge_${sw.personAId}_${sw.personBId}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⇄",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = swapGreen
                )
            }
        }

        // Midpoint 2× badges for Double Strike links
        validDoubleStrikes.forEachIndexed { idx, ds ->
            val aScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(ds.strikerAId)) * zoom)
            val bScreen = centerPx + (getNodeWorldPx(KnowledgeGraphManager.individualNodeKey(ds.strikerBId)) * zoom)
            val apex = computeCurvedMidpoint(
                from = aScreen,
                to = bScreen,
                curveSign = if (idx % 2 == 0) -1f else 1f,
                curveMagnitude = with(density) { 32.dp.toPx() * zoom }
            )
            val halfBadgePx = with(density) { 14.dp.toPx() }
            val badgeScale = zoom.coerceIn(0.35f, 1.25f)
            Box(
                modifier = Modifier
                    .absoluteOffset {
                        IntOffset(
                            x = (apex.x - halfBadgePx).roundToInt(),
                            y = (apex.y - halfBadgePx).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(cardBg.copy(alpha = 0.94f))
                    .border(1.4.dp, doubleRed, CircleShape)
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        doubleStrikeInitialStrikerAId = ds.strikerAId
                        doubleStrikeInitialStrikerBId = ds.strikerBId
                        doubleStrikeInitialTargetGId = ds.targetGId
                        showDoubleStrikeDialog = true
                    }
                    .testTag("kg_ds_badge_${ds.strikerAId}_${ds.strikerBId}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "2×",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = doubleRed
                )
            }
        }

        // Source G Central Hub Node
        GraphNodeChip(
            nodeKey = KnowledgeGraphManager.SOURCE_G_NODE_KEY,
            screenPos = sourceGScreen,
            label = sourceGDisplay,
            badgeLabel = if (isAr) "G المصدر" else "Source G",
            dotColor = sourceGColor,
            isCenterHub = true,
            isSelected = isSourceGSelected,
            zoom = zoom,
            isDarkTheme = isDarkTheme,
            inkPrimary = inkPrimary,
            innerLayoutDirection = outerLayoutDirection,
            onTap = {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                selectedNodeKey = KnowledgeGraphManager.SOURCE_G_NODE_KEY
                showSourceGDialog = true
            },
            onDragDelta = { dragDeltaScreen ->
                val activeZoom = currentZoom.coerceAtLeast(KG_MIN_ZOOM)
                val current = getNodeWorldPx(KnowledgeGraphManager.SOURCE_G_NODE_KEY)
                transientDragOffsets[KnowledgeGraphManager.SOURCE_G_NODE_KEY] =
                    current + (dragDeltaScreen / activeZoom)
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

        // All Individual Nodes
        individuals.forEach { ind ->
            val nodeKey = KnowledgeGraphManager.individualNodeKey(ind.id)
            val screenPos = centerPx + (getNodeWorldPx(nodeKey) * zoom)
            val isG = KnowledgeGraphManager.isReceiverCategoryG(ind.type)
            GraphNodeChip(
                nodeKey = nodeKey,
                screenPos = screenPos,
                label = ind.fullName,
                badgeLabel = ind.type,
                dotColor = if (isG) emeraldG else amberGold,
                isCenterHub = false,
                isSelected = selectedNodeKey == nodeKey,
                zoom = zoom,
                isDarkTheme = isDarkTheme,
                inkPrimary = inkPrimary,
                innerLayoutDirection = outerLayoutDirection,
                onTap = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    if (selectedNodeKey == nodeKey) {
                        onOpenStrikerDetail(ind.id)
                    } else {
                        selectedNodeKey = nodeKey
                    }
                },
                onDragDelta = { dragDeltaScreen ->
                    val activeZoom = currentZoom.coerceAtLeast(KG_MIN_ZOOM)
                    val current = getNodeWorldPx(nodeKey)
                    transientDragOffsets[nodeKey] = current + (dragDeltaScreen / activeZoom)
                },
                onDragEnd = {
                    transientDragOffsets[nodeKey]?.let { finalPos ->
                        viewModel.saveKnowledgeGraphNodePosition(nodeKey, finalPos.x, finalPos.y)
                    }
                },
                modifier = Modifier.testTag("kg_node_${ind.id}")
            )
        }
            }
        }

        // Link, x2, and Swap buttons inside the bottom of the Knowledge Graph container
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(cardBg.copy(alpha = 0.92f))
                .border(1.dp, borderCol, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    showLinkDialog = true
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = strikerPurple,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kg_open_link_dialog_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AddLink,
                    contentDescription = "Link",
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Link",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1
                )
            }

            Button(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    doubleStrikeInitialStrikerAId = null
                    doubleStrikeInitialStrikerBId = null
                    doubleStrikeInitialTargetGId = null
                    showDoubleStrikeDialog = true
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = doubleRed,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, doubleRed.copy(alpha = 0.55f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kg_open_double_strike_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "x2",
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "x2",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1
                )
            }

            Button(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    swapInitialPersonAId = null
                    swapInitialPersonBId = null
                    showSwapDialog = true
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = swapGreen,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, swapGreen.copy(alpha = 0.55f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kg_open_swap_dialog_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Swap",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Swap",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1
                )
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
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            existingLinks = validLinks,
            onRemoveLink = { linkId -> viewModel.removeKnowledgeGraphLink(linkId) },
            onDismiss = { showLinkDialog = false },
            onConfirmLink = { first, second, label, weight ->
                if (viewModel.addKnowledgeGraphLink(first, second, label, weight)) {
                    showLinkDialog = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(second.id)
                }
            }
        )
    }

    if (showDoubleStrikeDialog) {
        DoubleStrikeLinkDialog(
            individuals = individuals,
            sourceGDisplayName = sourceGDisplay,
            initialStrikerAId = doubleStrikeInitialStrikerAId,
            initialStrikerBId = doubleStrikeInitialStrikerBId,
            initialTargetGId = doubleStrikeInitialTargetGId,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            existingDoubleStrikes = validDoubleStrikes,
            onRemoveDoubleStrike = { dsId -> viewModel.removeKnowledgeGraphDoubleStrike(dsId) },
            onDismiss = { showDoubleStrikeDialog = false },
            onConfirmDoubleStrike = { strikerA, strikerB, targetG, label, strikeCount ->
                if (viewModel.addKnowledgeGraphDoubleStrike(strikerA, strikerB, targetG, label, strikeCount)) {
                    showDoubleStrikeDialog = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(strikerA.id)
                }
            }
        )
    }

    if (showSwapDialog) {
        SwapStrikeLinkDialog(
            individuals = individuals,
            initialPersonAId = swapInitialPersonAId,
            initialPersonBId = swapInitialPersonBId,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            existingSwapStrikes = validSwapStrikes,
            onRemoveSwapStrike = { swapId -> viewModel.removeKnowledgeGraphSwapStrike(swapId) },
            onDismiss = { showSwapDialog = false },
            onConfirmSwapStrike = { personA, personB, label, strikeCount ->
                if (viewModel.addKnowledgeGraphSwapStrike(personA, personB, label, strikeCount)) {
                    showSwapDialog = false
                    selectedNodeKey = KnowledgeGraphManager.individualNodeKey(personA.id)
                }
            }
        )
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
    strokeWidth: Float,
    dashed: Boolean = false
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
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
        )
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
    zoom: Float,
    isDarkTheme: Boolean,
    inkPrimary: Color,
    innerLayoutDirection: LayoutDirection,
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
        isSelected -> dotColor
        isDarkTheme -> Color(0xFF283347)
        else -> Color(0xFFDAD6CA)
    }
    val halfWidthPx = with(density) { 58.dp.toPx() }
    val coreCenterOffsetPx = with(density) { (haloSize / 2).toPx() }
    val chipScale = zoom.coerceIn(0.22f, 1.35f)
    val currentChipScale by rememberUpdatedState(chipScale)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(116.dp)
            .absoluteOffset {
                IntOffset(
                    x = (screenPos.x - halfWidthPx).roundToInt(),
                    y = (screenPos.y - coreCenterOffsetPx).roundToInt()
                )
            }
            .graphicsLayer {
                val pivotY = (coreCenterOffsetPx / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                scaleX = chipScale
                scaleY = chipScale
                transformOrigin = TransformOrigin(0.5f, pivotY)
            }
            .semantics { contentDescription = "$label ($badgeLabel)" }
            .pointerInput(nodeKey) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDragDelta(dragAmount * currentChipScale)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() }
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
                            isSelected -> 0.34f
                            isCenterHub -> 0.24f
                            else -> 0.18f
                        }
                    )
                )
                .then(
                    if (isSelected || isCenterHub) {
                        Modifier.border(
                            width = if (isSelected) 2.dp else 1.2.dp,
                            color = dotColor.copy(alpha = if (isSelected) 1f else 0.6f),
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

        CompositionLocalProvider(LocalLayoutDirection provides innerLayoutDirection) {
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
                    fontSize = 10.5.sp,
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
}
