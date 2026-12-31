package com.example.data.remote

import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import org.json.JSONArray
import org.json.JSONObject

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data class Syncing(val message: String = "") : CloudSyncStatus
    data class Synced(
        val syncedAtMillis: Long,
        val individualsCount: Int = 0,
        val strikeEventsCount: Int = 0,
        val message: String = ""
    ) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

object CloudModelMapper {

    private const val MAX_CLOUD_ARRAY_ITEMS = 1200
    private const val MAX_CLOUD_STATE_BYTES = 850_000

    private fun safeDouble(value: Double, fallback: Double = 0.0): Double =
        if (value.isFinite() && value >= 0.0) value else fallback

    private fun safeCoord(value: Double?, min: Double, max: Double): Double? =
        value?.takeIf { it.isFinite() && it in min..max }

    fun individualDocId(localId: Long): String = "ind_${localId.coerceAtLeast(0L)}"

    fun strikeEventDocId(localId: Long): String = "evt_${localId.coerceAtLeast(0L)}"

    fun individualToMap(item: Individual, includeCreatedAt: Boolean): Map<String, Any> {
        val validLat = safeCoord(item.firstStrikeLat, -90.0, 90.0)
        val validLng = safeCoord(item.firstStrikeLng, -180.0, 180.0)
        val hasCoords = validLat != null && validLng != null
        val map = linkedMapOf<String, Any>(
            "localId" to item.id.coerceAtLeast(0L),
            "fullName" to item.fullName.trim().ifBlank { "Unnamed" }.take(200),
            "type" to (item.type.takeIf { it in Individual.VALID_TYPES } ?: "M"),
            "length" to safeDouble(item.length),
            "width" to safeDouble(item.width),
            "size" to safeDouble(item.size),
            "sScore" to safeDouble(item.sScore),
            "fScore" to safeDouble(item.fScore),
            "cScore" to safeDouble(item.cScore),
            "boost" to safeDouble(item.boost),
            "strikeCount" to item.strikeCount.coerceAtLeast(0),
            "phoneNumber" to item.phoneNumber.take(64),
            "clientUpdatedAt" to item.updatedAt.coerceAtLeast(0L),
            "firstStrikePlaceName" to if (hasCoords) item.firstStrikePlaceName.take(250) else "",
            "sTags" to item.sTags.take(200),
            "cTags" to item.cTags.take(200),
            "fTags" to item.fTags.take(200),
            "dType" to item.dType.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (validLat != null && validLng != null) {
            map["firstStrikeLat"] = validLat
            map["firstStrikeLng"] = validLng
        } else if (!includeCreatedAt) {
            map["firstStrikeLat"] = FieldValue.delete()
            map["firstStrikeLng"] = FieldValue.delete()
        }
        if (includeCreatedAt) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }

    fun mapToIndividual(data: Map<String, Any?>): Individual? {
        val localId = (data["localId"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: return null
        val fullName = (data["fullName"] as? String)?.trim().orEmpty().ifBlank { "Unnamed" }.take(200)
        val typeRaw = (data["type"] as? String).orEmpty()
        val type = if (typeRaw in Individual.VALID_TYPES) typeRaw else "M"
        val length = safeDouble((data["length"] as? Number)?.toDouble() ?: 0.0)
        val width = safeDouble((data["width"] as? Number)?.toDouble() ?: 0.0)
        val size = safeDouble((data["size"] as? Number)?.toDouble() ?: Individual.calculateSize(length, width))
        val sScore = safeDouble((data["sScore"] as? Number)?.toDouble() ?: 0.0)
        val fScore = safeDouble((data["fScore"] as? Number)?.toDouble() ?: 0.0)
        val cScore = safeDouble((data["cScore"] as? Number)?.toDouble() ?: 0.0)
        val boost = safeDouble(
            (data["boost"] as? Number)?.toDouble() ?: Individual.calculateBoost(sScore, fScore, cScore, size)
        )
        val strikeCount = (data["strikeCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val phone = (data["phoneNumber"] as? String).orEmpty().take(64)
        val updatedAt = (data["clientUpdatedAt"] as? Number)?.toLong()?.coerceAtLeast(0L)
            ?: System.currentTimeMillis()
        val lat = safeCoord((data["firstStrikeLat"] as? Number)?.toDouble(), -90.0, 90.0)
        val lng = safeCoord((data["firstStrikeLng"] as? Number)?.toDouble(), -180.0, 180.0)
        val hasCoords = lat != null && lng != null
        val placeName = if (hasCoords) (data["firstStrikePlaceName"] as? String).orEmpty().take(250) else ""

        return Individual(
            id = localId,
            fullName = fullName,
            type = type,
            length = length,
            width = width,
            size = size,
            sScore = sScore,
            fScore = fScore,
            cScore = cScore,
            boost = boost,
            strikeCount = strikeCount,
            phoneNumber = phone,
            updatedAt = updatedAt,
            firstStrikeLat = if (hasCoords) lat else null,
            firstStrikeLng = if (hasCoords) lng else null,
            firstStrikePlaceName = placeName,
            sTags = (data["sTags"] as? String).orEmpty().take(200),
            cTags = (data["cTags"] as? String).orEmpty().take(200),
            fTags = (data["fTags"] as? String).orEmpty().take(200),
            dType = (data["dType"] as? String).orEmpty().trim().take(80)
        )
    }

    fun strikeEventToMap(event: StrikeEvent, includeCreatedAt: Boolean): Map<String, Any> {
        val validLat = safeCoord(event.lat, -90.0, 90.0)
        val validLng = safeCoord(event.lng, -180.0, 180.0)
        val hasCoords = validLat != null && validLng != null
        val map = linkedMapOf<String, Any>(
            "localId" to event.id.coerceAtLeast(0L),
            "individualLocalId" to event.individualId.coerceAtLeast(0L),
            "individualName" to event.individualName.take(200),
            "year" to event.year.coerceIn(1950, 2100),
            "date" to event.date.ifBlank { StrikeEvent.currentDateString() }.take(32),
            "time" to event.time.take(32),
            "count" to event.count.coerceAtLeast(1),
            "strikeType" to event.strikeType.ifBlank { "Automatic" }.take(64),
            "performanceValue" to safeDouble(event.performanceValue),
            "notes" to event.notes.take(1000),
            "clientTimestamp" to event.timestamp.coerceAtLeast(0L),
            "placeName" to if (hasCoords) event.placeName.take(250) else "",
            "regionName" to if (hasCoords) event.regionName.trim().take(120) else "",
            "firstStrike" to event.isFirstStrike,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (validLat != null && validLng != null) {
            map["lat"] = validLat
            map["lng"] = validLng
        } else if (!includeCreatedAt) {
            map["lat"] = FieldValue.delete()
            map["lng"] = FieldValue.delete()
        }
        if (includeCreatedAt) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }

    fun mapToStrikeEvent(data: Map<String, Any?>): StrikeEvent? {
        val localId = (data["localId"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: return null
        val indLocalId = (data["individualLocalId"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: return null
        val lat = safeCoord((data["lat"] as? Number)?.toDouble(), -90.0, 90.0)
        val lng = safeCoord((data["lng"] as? Number)?.toDouble(), -180.0, 180.0)
        val hasCoords = lat != null && lng != null

        return StrikeEvent(
            id = localId,
            individualId = indLocalId,
            individualName = (data["individualName"] as? String).orEmpty().take(200),
            year = ((data["year"] as? Number)?.toInt() ?: 2026).coerceIn(1950, 2100),
            date = (data["date"] as? String).orEmpty().ifBlank { StrikeEvent.currentDateString() }.take(32),
            time = (data["time"] as? String).orEmpty().ifBlank { "12:00:00" }.take(32),
            count = ((data["count"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            strikeType = (data["strikeType"] as? String).orEmpty().ifBlank { "Automatic" }.take(64),
            performanceValue = safeDouble((data["performanceValue"] as? Number)?.toDouble() ?: 0.0),
            notes = (data["notes"] as? String).orEmpty().take(1000),
            timestamp = ((data["clientTimestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()).coerceAtLeast(0L),
            lat = if (hasCoords) lat else null,
            lng = if (hasCoords) lng else null,
            placeName = if (hasCoords) (data["placeName"] as? String).orEmpty().take(250) else "",
            isFirstStrike = (data["firstStrike"] as? Boolean) ?: false,
            regionName = if (hasCoords) (data["regionName"] as? String).orEmpty().trim().take(120) else ""
        )
    }

    fun cloudStateToMap(
        stateType: String,
        payloadJson: JSONObject,
        includeCreatedAt: Boolean,
        schemaVersion: Int = 1
    ): Map<String, Any> {
        val safePayload = enforceCloudStateSizeBudget(stateType, payloadJson)
        val map = linkedMapOf<String, Any>(
            "stateType" to stateType,
            "schemaVersion" to schemaVersion.coerceIn(1, 100),
            "clientUpdatedAt" to System.currentTimeMillis(),
            "payload" to jsonObjectToFirestoreMap(safePayload),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }

    private fun enforceCloudStateSizeBudget(stateType: String, original: JSONObject): JSONObject {
        val copy = try {
            JSONObject(original.toString())
        } catch (_: Exception) {
            return original
        }
        val trimKey = when (stateType) {
            FirestoreCloudRepository.STATE_FLAME -> "logs"
            FirestoreCloudRepository.STATE_ROADMAP -> "xpHistory"
            else -> return copy
        }
        val arr = copy.optJSONArray(trimKey) ?: return copy
        if (arr.length() == 0) return copy

        var encodedBytes = copy.toString().toByteArray(Charsets.UTF_8).size
        if (encodedBytes <= MAX_CLOUD_STATE_BYTES) return copy

        val descending = isArrayNewestFirst(arr)
        var working = arr
        while (encodedBytes > MAX_CLOUD_STATE_BYTES && working.length() > 0) {
            val targetLen = (working.length() * 3) / 4
            if (targetLen <= 0) {
                working = JSONArray()
            } else {
                val trimmed = JSONArray()
                val startIdx = if (descending) 0 else (working.length() - targetLen)
                val endIdx = if (descending) targetLen else working.length()
                for (i in startIdx until endIdx) {
                    val elem = working.opt(i) ?: continue
                    trimmed.put(elem)
                }
                working = trimmed
            }
            copy.put(trimKey, working)
            encodedBytes = copy.toString().toByteArray(Charsets.UTF_8).size
        }
        return copy
    }

    private fun isArrayNewestFirst(raw: JSONArray): Boolean {
        if (raw.length() < 2) return true
        val firstObj = raw.optJSONObject(0) ?: return false
        val lastObj = raw.optJSONObject(raw.length() - 1) ?: return false
        if (!firstObj.has("timestamp") || !lastObj.has("timestamp")) return false
        val firstTs = firstObj.optLong("timestamp", Long.MIN_VALUE)
        val lastTs = lastObj.optLong("timestamp", Long.MIN_VALUE)
        if (firstTs == Long.MIN_VALUE || lastTs == Long.MIN_VALUE) return false
        return firstTs >= lastTs
    }

    fun jsonObjectToFirestoreMap(json: JSONObject): Map<String, Any> {
        val result = linkedMapOf<String, Any>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val raw = json.opt(key) ?: continue
            if (raw === JSONObject.NULL) continue
            convertJsonValue(raw)?.let { converted ->
                result[key] = converted
            }
        }
        return result
    }

    private fun convertJsonValue(raw: Any): Any? {
        return when (raw) {
            JSONObject.NULL -> null
            is JSONObject -> jsonObjectToFirestoreMap(raw)
            is JSONArray -> {
                val count = minOf(raw.length(), MAX_CLOUD_ARRAY_ITEMS)
                val list = ArrayList<Any>(count)
                val keepHead = raw.length() > MAX_CLOUD_ARRAY_ITEMS && isArrayNewestFirst(raw)
                val startIdx = if (keepHead) 0 else (raw.length() - MAX_CLOUD_ARRAY_ITEMS).coerceAtLeast(0)
                val endIdx = if (keepHead) count else raw.length()
                for (i in startIdx until endIdx) {
                    val elem = raw.opt(i) ?: continue
                    if (elem === JSONObject.NULL) continue
                    convertJsonValue(elem)?.let { list.add(it) }
                }
                list
            }
            is Boolean, is String, is Int, is Long -> raw
            is Float -> if (raw.isFinite()) raw.toDouble() else 0.0
            is Double -> if (raw.isFinite()) raw else 0.0
            is Number -> raw.toDouble().let { if (it.isFinite()) it else 0.0 }
            else -> raw.toString()
        }
    }

    fun firestoreMapToJsonObject(map: Map<*, *>): JSONObject {
        val json = JSONObject()
        for ((k, v) in map) {
            val key = k as? String ?: continue
            if (v == null) continue
            json.put(key, convertFirestoreValueToJson(v))
        }
        return json
    }

    private fun convertFirestoreValueToJson(value: Any?): Any {
        return when (value) {
            null -> JSONObject.NULL
            is Map<*, *> -> firestoreMapToJsonObject(value)
            is List<*> -> JSONArray().apply {
                for (item in value) {
                    if (item != null) put(convertFirestoreValueToJson(item))
                }
            }
            is Timestamp -> value.toDate().time
            is Boolean, is Int, is Long, is Double, is String -> value
            is Float -> if (value.isFinite()) value.toDouble() else 0.0
            is Number -> value.toDouble().let { if (it.isFinite()) it else 0.0 }
            else -> value.toString()
        }
    }
}
