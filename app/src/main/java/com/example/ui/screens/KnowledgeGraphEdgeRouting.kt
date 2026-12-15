package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.SwapStrikeLink
import kotlin.math.sqrt

internal fun personLinkEdgeKey(linkId: String): String = "link_$linkId"

internal fun doubleStrikeEdgeKey(doubleStrikeId: String): String = "ds_$doubleStrikeId"

internal fun swapStrikeEdgeKey(swapStrikeId: String): String = "swap_$swapStrikeId"

private data class RoutedEdgeEntry(
    val edgeKey: String,
    val sortCategory: Int,
    val tieBreaker: String,
    val defaultSingleDp: Float
)

/**
 * Computes non-overlapping, symmetrically separated quadratic-Bezier control offsets (in Dp)
 * for every edge connecting any unordered pair of individuals {minId, maxId} across
 * standard Links, Double Strikes (x2), and Mutual Swaps.
 */
internal fun computeGraphPairEdgeLanes(
    links: List<GraphPersonLink>,
    doubleStrikes: List<DoubleStrikeLink>,
    swapStrikes: List<SwapStrikeLink>
): Map<String, Float> {
    val grouped = linkedMapOf<Pair<Long, Long>, MutableList<RoutedEdgeEntry>>()

    links.forEach { link ->
        val pair = minOf(link.strikerId, link.receiverId) to maxOf(link.strikerId, link.receiverId)
        val dirBit = if (link.strikerId <= link.receiverId) 0 else 1
        grouped.getOrPut(pair) { mutableListOf() }.add(
            RoutedEdgeEntry(
                edgeKey = personLinkEdgeKey(link.id),
                sortCategory = 0,
                tieBreaker = "${dirBit}_${link.id}",
                defaultSingleDp = 28f
            )
        )
    }

    doubleStrikes.forEach { ds ->
        val pair = minOf(ds.strikerAId, ds.strikerBId) to maxOf(ds.strikerAId, ds.strikerBId)
        grouped.getOrPut(pair) { mutableListOf() }.add(
            RoutedEdgeEntry(
                edgeKey = doubleStrikeEdgeKey(ds.id),
                sortCategory = 1,
                tieBreaker = "${ds.targetGId ?: 0L}_${ds.id}",
                defaultSingleDp = 32f
            )
        )
    }

    swapStrikes.forEach { sw ->
        val pair = minOf(sw.personAId, sw.personBId) to maxOf(sw.personAId, sw.personBId)
        grouped.getOrPut(pair) { mutableListOf() }.add(
            RoutedEdgeEntry(
                edgeKey = swapStrikeEdgeKey(sw.id),
                sortCategory = 2,
                tieBreaker = sw.id,
                defaultSingleDp = 32f
            )
        )
    }

    val result = linkedMapOf<String, Float>()
    val multiEdgeStepDp = 80f
    grouped.forEach { (pair, entries) ->
        entries.sortWith(compareBy<RoutedEdgeEntry> { it.sortCategory }.thenBy { it.tieBreaker })
        val count = entries.size
        if (count == 1) {
            val baseSign = if (((pair.first * 31L + pair.second) and 1L) == 0L) 1f else -1f
            result[entries[0].edgeKey] = baseSign * entries[0].defaultSingleDp
        } else {
            val center = (count - 1) / 2f
            entries.forEachIndexed { idx, entry ->
                result[entry.edgeKey] = (idx - center) * multiEdgeStepDp
            }
        }
    }
    return result
}

internal fun canonicalPairGeometry(
    posA: Offset,
    posB: Offset,
    idA: Long,
    idB: Long
): Triple<Offset, Offset, Offset> {
    val canonFrom = if (idA <= idB) posA else posB
    val canonTo = if (idA <= idB) posB else posA
    val dx = canonTo.x - canonFrom.x
    val dy = canonTo.y - canonFrom.y
    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val perp = Offset(-dy / dist, dx / dist)
    return Triple(canonFrom, canonTo, perp)
}

internal fun computeCanonicalCurvedMidpoint(
    posA: Offset,
    posB: Offset,
    idA: Long,
    idB: Long,
    signedCurveOffsetPx: Float
): Offset {
    val (canonFrom, canonTo, perp) = canonicalPairGeometry(posA, posB, idA, idB)
    val mid = Offset((canonFrom.x + canonTo.x) * 0.5f, (canonFrom.y + canonTo.y) * 0.5f)
    val control = mid + (perp * signedCurveOffsetPx)
    return Offset(
        x = 0.25f * canonFrom.x + 0.5f * control.x + 0.25f * canonTo.x,
        y = 0.25f * canonFrom.y + 0.5f * control.y + 0.25f * canonTo.y
    )
}

internal fun DrawScope.drawCanonicalDoubleStrikeTwinEdge(
    posA: Offset,
    posB: Offset,
    idA: Long,
    idB: Long,
    signedCurveOffsetPx: Float,
    strandGap: Float,
    color: Color,
    strokeWidth: Float
): Offset {
    val (canonFrom, canonTo, perp) = canonicalPairGeometry(posA, posB, idA, idB)
    val mid = Offset((canonFrom.x + canonTo.x) * 0.5f, (canonFrom.y + canonTo.y) * 0.5f)
    val control = mid + (perp * signedCurveOffsetPx)
    val shift = perp * strandGap

    val strand1 = Path().apply {
        moveTo(canonFrom.x + shift.x, canonFrom.y + shift.y)
        quadraticTo(control.x + shift.x, control.y + shift.y, canonTo.x + shift.x, canonTo.y + shift.y)
    }
    val strand2 = Path().apply {
        moveTo(canonFrom.x - shift.x, canonFrom.y - shift.y)
        quadraticTo(control.x - shift.x, control.y - shift.y, canonTo.x - shift.x, canonTo.y - shift.y)
    }
    drawPath(path = strand1, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    drawPath(path = strand2, color = color.copy(alpha = 0.72f), style = Stroke(width = strokeWidth, cap = StrokeCap.Round))

    return Offset(
        x = 0.25f * canonFrom.x + 0.5f * control.x + 0.25f * canonTo.x,
        y = 0.25f * canonFrom.y + 0.5f * control.y + 0.25f * canonTo.y
    )
}

internal fun DrawScope.drawDashedTargetRay(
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

internal fun DrawScope.drawCanonicalCurvedGraphEdge(
    posA: Offset,
    posB: Offset,
    idA: Long,
    idB: Long,
    signedCurveOffsetPx: Float,
    color: Color,
    strokeWidth: Float,
    dashed: Boolean = false
) {
    val (canonFrom, canonTo, perp) = canonicalPairGeometry(posA, posB, idA, idB)
    val mid = Offset((canonFrom.x + canonTo.x) * 0.5f, (canonFrom.y + canonTo.y) * 0.5f)
    val control = mid + (perp * signedCurveOffsetPx)
    val path = Path().apply {
        moveTo(canonFrom.x, canonFrom.y)
        quadraticTo(control.x, control.y, canonTo.x, canonTo.y)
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
