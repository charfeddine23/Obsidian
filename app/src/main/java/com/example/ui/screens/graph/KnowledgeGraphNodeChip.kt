package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.model.Individual
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.ui.theme.GlassDarkBorder

internal fun computeKnowledgeGraphWorldLayout(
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
internal fun GraphNodeChip(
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
    val pillBg = if (isDarkTheme) Color(0xE8141B22) else Color(0xF8FFFFFF)
    val pillBorder = when {
        isSelected -> dotColor
        isDarkTheme -> GlassDarkBorder
        else -> Color(0xFFE2E8F0)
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
