package com.example.data.graph

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.model.Individual
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class SourceGProfile(
    val name: String = "",
    val phoneNumber: String = "",
    val length: Double = 0.0,
    val width: Double = 0.0,
    val sScore: Double = 0.0,
    val fScore: Double = 0.0,
    val cScore: Double = 0.0,
    val notes: String = "",
    val updatedAtMillis: Long = 0L
) {
    val size: Double
        get() = Individual.calculateSize(length.coerceAtLeast(0.0), width.coerceAtLeast(0.0))

    val boost: Double
        get() = Individual.calculateBoost(
            sScore.coerceAtLeast(0.0),
            fScore.coerceAtLeast(0.0),
            cScore.coerceAtLeast(0.0),
            size
        )

    fun displayName(isAr: Boolean): String =
        name.trim().ifBlank { if (isAr) "G المصدر" else "Source G" }
}

@Immutable
data class GraphPersonLink(
    val id: String,
    val strikerId: Long,
    val receiverId: Long,
    val label: String = "",
    val strikeWeight: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class GraphNodeOffset(
    val x: Float,
    val y: Float
)

@Immutable
data class KnowledgeGraphState(
    val sourceG: SourceGProfile = SourceGProfile(),
    val links: List<GraphPersonLink> = emptyList(),
    val nodePositions: Map<String, GraphNodeOffset> = emptyMap()
)

object KnowledgeGraphManager {
    private const val PREFS_NAME = "strikepulse_knowledge_graph_prefs"
    private const val KEY_STATE_JSON = "knowledge_graph_state_v1"

    const val SOURCE_G_NODE_KEY = "source_g"

    fun individualNodeKey(id: Long): String = "ind_$id"

    fun isReceiverCategoryG(type: String): Boolean = type.trim().equals("G", ignoreCase = true)

    fun isStrikerCategory(type: String): Boolean = !isReceiverCategoryG(type)

    private val stateLock = Any()
    @Volatile
    private var initialized = false

    private val _state = MutableStateFlow(KnowledgeGraphState())
    val state: StateFlow<KnowledgeGraphState> = _state.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(stateLock) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_STATE_JSON, null)
            _state.value = if (!raw.isNullOrBlank()) {
                runCatching { parseJson(JSONObject(raw)) }.getOrDefault(KnowledgeGraphState())
            } else {
                KnowledgeGraphState()
            }
            initialized = true
        }
    }

    private fun persistLocked(context: Context, newState: KnowledgeGraphState) {
        _state.value = newState
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STATE_JSON, toJson(newState).toString()).apply()
    }

    fun updateSourceG(context: Context, profile: SourceGProfile): SourceGProfile {
        ensureInitialized(context)
        synchronized(stateLock) {
            val clean = profile.copy(
                name = profile.name.trim(),
                phoneNumber = profile.phoneNumber.trim(),
                length = profile.length.coerceAtLeast(0.0),
                width = profile.width.coerceAtLeast(0.0),
                sScore = profile.sScore.coerceAtLeast(0.0),
                fScore = profile.fScore.coerceAtLeast(0.0),
                cScore = profile.cScore.coerceAtLeast(0.0),
                notes = profile.notes.trim(),
                updatedAtMillis = System.currentTimeMillis()
            )
            persistLocked(context, _state.value.copy(sourceG = clean))
            return clean
        }
    }

    /**
     * Links a striker (any category other than "G") to a receiver (category "G").
     * Returns null if category constraints are violated or IDs match.
     */
    fun addOrUpdateLink(
        context: Context,
        striker: Individual,
        receiver: Individual,
        label: String = "",
        strikeWeight: Int = 1
    ): GraphPersonLink? {
        if (striker.id <= 0L || receiver.id <= 0L || striker.id == receiver.id) return null
        if (!isStrikerCategory(striker.type) || !isReceiverCategoryG(receiver.type)) return null

        ensureInitialized(context)
        synchronized(stateLock) {
            val current = _state.value
            val cleanWeight = strikeWeight.coerceIn(1, 999)
            val cleanLabel = label.trim()
            val existingIndex = current.links.indexOfFirst {
                it.strikerId == striker.id && it.receiverId == receiver.id
            }
            val resultingLink = if (existingIndex >= 0) {
                current.links[existingIndex].copy(
                    label = cleanLabel,
                    strikeWeight = cleanWeight
                )
            } else {
                GraphPersonLink(
                    id = UUID.randomUUID().toString(),
                    strikerId = striker.id,
                    receiverId = receiver.id,
                    label = cleanLabel,
                    strikeWeight = cleanWeight,
                    createdAtMillis = System.currentTimeMillis()
                )
            }
            val updatedLinks = current.links.toMutableList()
            if (existingIndex >= 0) {
                updatedLinks[existingIndex] = resultingLink
            } else {
                updatedLinks.add(0, resultingLink)
            }
            persistLocked(context, current.copy(links = updatedLinks))
            return resultingLink
        }
    }

    fun removeLink(context: Context, linkId: String) {
        ensureInitialized(context)
        synchronized(stateLock) {
            val current = _state.value
            val updated = current.links.filterNot { it.id == linkId }
            if (updated.size != current.links.size) {
                persistLocked(context, current.copy(links = updated))
            }
        }
    }

    fun removeLinkBetween(context: Context, strikerId: Long, receiverId: Long) {
        ensureInitialized(context)
        synchronized(stateLock) {
            val current = _state.value
            val updated = current.links.filterNot {
                it.strikerId == strikerId && it.receiverId == receiverId
            }
            if (updated.size != current.links.size) {
                persistLocked(context, current.copy(links = updated))
            }
        }
    }

    fun saveNodePosition(context: Context, nodeKey: String, x: Float, y: Float) {
        if (!x.isFinite() || !y.isFinite()) return
        ensureInitialized(context)
        synchronized(stateLock) {
            val current = _state.value
            val updated = current.nodePositions.toMutableMap()
            updated[nodeKey] = GraphNodeOffset(x = x, y = y)
            persistLocked(context, current.copy(nodePositions = updated))
        }
    }

    fun clearNodePositions(context: Context) {
        ensureInitialized(context)
        synchronized(stateLock) {
            val current = _state.value
            if (current.nodePositions.isNotEmpty()) {
                persistLocked(context, current.copy(nodePositions = emptyMap()))
            }
        }
    }

    fun exportSnapshot(context: Context): JSONObject {
        ensureInitialized(context)
        return synchronized(stateLock) { toJson(_state.value) }
    }

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean = true) {
        ensureInitialized(context)
        synchronized(stateLock) {
            val incoming = parseJson(json)
            if (replaceExisting) {
                persistLocked(context, incoming)
            } else {
                val cur = _state.value
                val mergedLinks = (cur.links + incoming.links).distinctBy { it.strikerId to it.receiverId }
                val mergedPositions = incoming.nodePositions + cur.nodePositions
                val mergedSourceG = if (cur.sourceG.updatedAtMillis >= incoming.sourceG.updatedAtMillis) {
                    cur.sourceG
                } else {
                    incoming.sourceG
                }
                persistLocked(
                    context,
                    KnowledgeGraphState(
                        sourceG = mergedSourceG,
                        links = mergedLinks,
                        nodePositions = mergedPositions
                    )
                )
            }
        }
    }

    fun resetForTesting(context: Context) {
        synchronized(stateLock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
            _state.value = KnowledgeGraphState()
            initialized = false
        }
    }

    private fun toJson(state: KnowledgeGraphState): JSONObject {
        val root = JSONObject()
        val sg = JSONObject().apply {
            put("name", state.sourceG.name)
            put("phoneNumber", state.sourceG.phoneNumber)
            put("length", state.sourceG.length)
            put("width", state.sourceG.width)
            put("sScore", state.sourceG.sScore)
            put("fScore", state.sourceG.fScore)
            put("cScore", state.sourceG.cScore)
            put("notes", state.sourceG.notes)
            put("updatedAtMillis", state.sourceG.updatedAtMillis)
        }
        root.put("sourceG", sg)

        val linksArr = JSONArray()
        state.links.forEach { link ->
            linksArr.put(
                JSONObject().apply {
                    put("id", link.id)
                    put("strikerId", link.strikerId)
                    put("receiverId", link.receiverId)
                    put("label", link.label)
                    put("strikeWeight", link.strikeWeight)
                    put("createdAtMillis", link.createdAtMillis)
                }
            )
        }
        root.put("links", linksArr)

        val posObj = JSONObject()
        state.nodePositions.forEach { (key, offset) ->
            posObj.put(
                key,
                JSONObject().apply {
                    put("x", offset.x.toDouble())
                    put("y", offset.y.toDouble())
                }
            )
        }
        root.put("nodePositions", posObj)
        return root
    }

    private fun parseJson(json: JSONObject): KnowledgeGraphState {
        val sgObj = json.optJSONObject("sourceG")
        val sourceG = if (sgObj != null) {
            SourceGProfile(
                name = sgObj.optString("name", ""),
                phoneNumber = sgObj.optString("phoneNumber", ""),
                length = sgObj.optDouble("length", 0.0).takeIf { it.isFinite() } ?: 0.0,
                width = sgObj.optDouble("width", 0.0).takeIf { it.isFinite() } ?: 0.0,
                sScore = sgObj.optDouble("sScore", 0.0).takeIf { it.isFinite() } ?: 0.0,
                fScore = sgObj.optDouble("fScore", 0.0).takeIf { it.isFinite() } ?: 0.0,
                cScore = sgObj.optDouble("cScore", 0.0).takeIf { it.isFinite() } ?: 0.0,
                notes = sgObj.optString("notes", ""),
                updatedAtMillis = sgObj.optLong("updatedAtMillis", 0L)
            )
        } else {
            SourceGProfile()
        }

        val links = mutableListOf<GraphPersonLink>()
        val linksArr = json.optJSONArray("links")
        if (linksArr != null) {
            for (i in 0 until linksArr.length()) {
                val item = linksArr.optJSONObject(i) ?: continue
                val strikerId = item.optLong("strikerId", -1L)
                val receiverId = item.optLong("receiverId", -1L)
                if (strikerId <= 0L || receiverId <= 0L || strikerId == receiverId) continue
                links.add(
                    GraphPersonLink(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        strikerId = strikerId,
                        receiverId = receiverId,
                        label = item.optString("label", ""),
                        strikeWeight = item.optInt("strikeWeight", 1).coerceIn(1, 999),
                        createdAtMillis = item.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val positions = linkedMapOf<String, GraphNodeOffset>()
        val posObj = json.optJSONObject("nodePositions")
        if (posObj != null) {
            val keys = posObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val p = posObj.optJSONObject(key) ?: continue
                val x = p.optDouble("x", Double.NaN).toFloat()
                val y = p.optDouble("y", Double.NaN).toFloat()
                if (x.isFinite() && y.isFinite()) {
                    positions[key] = GraphNodeOffset(x = x, y = y)
                }
            }
        }

        return KnowledgeGraphState(
            sourceG = sourceG,
            links = links,
            nodePositions = positions
        )
    }
}
