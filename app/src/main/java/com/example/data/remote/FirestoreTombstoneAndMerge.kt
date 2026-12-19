package com.example.data.remote

import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import org.json.JSONObject

/**
 * Thread-safe bounded tombstone tracker for deleted cloud individuals and strike events.
 * Prevents deleted records from resurrecting during bidirectional cross-device merges.
 */
class FirestoreTombstoneStore(private val maxEntries: Int = 500) {
    private val lock = Any()
    private val deletedIndividualDocIds = LinkedHashMap<String, Long>()
    private val deletedEventDocIds = LinkedHashMap<String, Long>()

    fun recordDeletedIndividual(docId: String, timestamp: Long = System.currentTimeMillis()) {
        if (docId.isBlank()) return
        synchronized(lock) {
            deletedIndividualDocIds[docId] = timestamp
            pruneLocked(deletedIndividualDocIds)
        }
    }

    fun recordDeletedEvent(docId: String, timestamp: Long = System.currentTimeMillis()) {
        if (docId.isBlank()) return
        synchronized(lock) {
            deletedEventDocIds[docId] = timestamp
            pruneLocked(deletedEventDocIds)
        }
    }

    fun toJsonObject(): JSONObject = synchronized(lock) {
        val inds = JSONObject()
        deletedIndividualDocIds.forEach { (k, v) -> inds.put(k, v) }
        val evts = JSONObject()
        deletedEventDocIds.forEach { (k, v) -> evts.put(k, v) }
        JSONObject().apply {
            put("individuals", inds)
            put("events", evts)
        }
    }

    fun mergeFromJson(remote: JSONObject?) {
        synchronized(lock) {
            remote?.optJSONObject("individuals")?.let { inds ->
                inds.keys().forEach { key ->
                    val ts = inds.optLong(key, 0L)
                    if (ts > (deletedIndividualDocIds[key] ?: 0L)) {
                        deletedIndividualDocIds[key] = ts
                    }
                }
            }
            remote?.optJSONObject("events")?.let { evts ->
                evts.keys().forEach { key ->
                    val ts = evts.optLong(key, 0L)
                    if (ts > (deletedEventDocIds[key] ?: 0L)) {
                        deletedEventDocIds[key] = ts
                    }
                }
            }
            pruneLocked(deletedIndividualDocIds)
            pruneLocked(deletedEventDocIds)
        }
    }

    fun snapshot(): Pair<Map<String, Long>, Map<String, Long>> = synchronized(lock) {
        LinkedHashMap(deletedIndividualDocIds) to LinkedHashMap(deletedEventDocIds)
    }

    fun clear() {
        synchronized(lock) {
            deletedIndividualDocIds.clear()
            deletedEventDocIds.clear()
        }
    }

    private fun pruneLocked(map: LinkedHashMap<String, Long>) {
        if (map.size <= maxEntries) return
        val keysToDrop = map.entries
            .sortedBy { it.value }
            .take(map.size - maxEntries)
            .map { it.key }
        keysToDrop.forEach { map.remove(it) }
    }
}

data class FirestoreMergeOutcome(
    val mergedIndividuals: List<Individual>,
    val mergedEvents: List<StrikeEvent>,
    val individualsToUpload: List<Individual>,
    val eventsToUpload: List<StrikeEvent>,
    val localChangedFromCloud: Boolean
)

/**
 * Pure, tombstone-aware bidirectional merger matching records by stable `syncId`
 * (falling back to numeric local ID for legacy records) and remapping strike event ownership.
 */
object FirestoreSyncMerger {

    private fun indMergeKey(item: Individual): String =
        item.syncId.takeIf { it.isNotBlank() }?.let { "s:$it" } ?: "id:${item.id}"

    private fun evtMergeKey(item: StrikeEvent): String =
        item.syncId.takeIf { it.isNotBlank() }?.let { "s:$it" } ?: "id:${item.id}"

    fun mergeRecords(
        localInds: List<Individual>,
        cloudInds: List<Individual>,
        localEvts: List<StrikeEvent>,
        cloudEvts: List<StrikeEvent>,
        indTombstones: Map<String, Long>,
        evtTombstones: Map<String, Long>
    ): FirestoreMergeOutcome {
        val localIndByKey = localInds.associateBy { indMergeKey(it) }
        val cloudIndByKey = cloudInds.associateBy { indMergeKey(it) }
        val allIndKeys = (localIndByKey.keys + cloudIndByKey.keys).sorted()

        val mergedInds = ArrayList<Individual>(allIndKeys.size)
        val indsToUpload = ArrayList<Individual>()
        var localChangedFromCloud = false
        var usedLocalId = maxOf(
            localInds.maxOfOrNull { it.id } ?: 0L,
            cloudInds.maxOfOrNull { it.id } ?: 0L
        )
        val syncIdToLocalId = LinkedHashMap<String, Long>()
        val oldCloudIndIdToMergedId = LinkedHashMap<Long, Long>()

        for (key in allIndKeys) {
            val loc = localIndByKey[key]
            val cld = cloudIndByKey[key]
            val probe = loc ?: cld ?: continue
            val docId = CloudModelMapper.individualDocId(probe)
            val tombTs = indTombstones[docId] ?: 0L
            val latestTs = maxOf(loc?.updatedAt ?: 0L, cld?.updatedAt ?: 0L)
            if (tombTs > 0L && tombTs >= latestTs) {
                if (loc != null) localChangedFromCloud = true
                continue
            }
            when {
                loc != null && cld == null -> {
                    mergedInds.add(loc)
                    indsToUpload.add(loc)
                    if (loc.syncId.isNotBlank()) syncIdToLocalId[loc.syncId] = loc.id
                    oldCloudIndIdToMergedId[loc.id] = loc.id
                }
                loc == null && cld != null -> {
                    val resolvedId = if (localInds.any { it.id == cld.id }) ++usedLocalId else cld.id
                    val adapted = if (resolvedId != cld.id) cld.copy(id = resolvedId) else cld
                    mergedInds.add(adapted)
                    if (adapted.syncId.isNotBlank()) syncIdToLocalId[adapted.syncId] = adapted.id
                    oldCloudIndIdToMergedId[cld.id] = adapted.id
                    localChangedFromCloud = true
                }
                loc != null && cld != null -> {
                    val winner = if (cld.updatedAt > loc.updatedAt) {
                        if (cld != loc) localChangedFromCloud = true
                        cld.copy(id = loc.id)
                    } else if (loc.updatedAt > cld.updatedAt) {
                        indsToUpload.add(loc)
                        loc
                    } else {
                        if (cld.strikeCount > loc.strikeCount) {
                            localChangedFromCloud = true
                            cld.copy(id = loc.id)
                        } else {
                            if (loc != cld) indsToUpload.add(loc)
                            loc
                        }
                    }
                    mergedInds.add(winner)
                    if (winner.syncId.isNotBlank()) syncIdToLocalId[winner.syncId] = winner.id
                    oldCloudIndIdToMergedId[cld.id] = winner.id
                }
            }
        }

        val localEvtByKey = localEvts.associateBy { evtMergeKey(it) }
        val cloudEvtByKey = cloudEvts.associateBy { evtMergeKey(it) }
        val allEvtKeys = (localEvtByKey.keys + cloudEvtByKey.keys).sorted()

        val mergedEvts = ArrayList<StrikeEvent>(allEvtKeys.size)
        val evtsToUpload = ArrayList<StrikeEvent>()
        var usedEvtId = maxOf(
            localEvts.maxOfOrNull { it.id } ?: 0L,
            cloudEvts.maxOfOrNull { it.id } ?: 0L
        )

        fun remapCloudEventParent(ev: StrikeEvent): StrikeEvent {
            val mappedOwner = ev.individualSyncId.takeIf { it.isNotBlank() }?.let { syncIdToLocalId[it] }
                ?: oldCloudIndIdToMergedId[ev.individualId]
                ?: ev.individualId
            return if (mappedOwner != ev.individualId) ev.copy(individualId = mappedOwner) else ev
        }

        for (key in allEvtKeys) {
            val loc = localEvtByKey[key]
            val cld = cloudEvtByKey[key]?.let { remapCloudEventParent(it) }
            val probe = loc ?: cld ?: continue
            val docId = CloudModelMapper.strikeEventDocId(probe)
            val tombTs = evtTombstones[docId] ?: 0L
            val latestTs = maxOf(loc?.timestamp ?: 0L, cld?.timestamp ?: 0L)
            if (tombTs > 0L && tombTs >= latestTs) {
                if (loc != null) localChangedFromCloud = true
                continue
            }
            when {
                loc != null && cld == null -> {
                    mergedEvts.add(loc)
                    evtsToUpload.add(loc)
                }
                loc == null && cld != null -> {
                    val resolvedId = if (localEvts.any { it.id == cld.id }) ++usedEvtId else cld.id
                    mergedEvts.add(if (resolvedId != cld.id) cld.copy(id = resolvedId) else cld)
                    localChangedFromCloud = true
                }
                loc != null && cld != null -> {
                    if (cld.timestamp > loc.timestamp) {
                        val adapted = cld.copy(id = loc.id)
                        mergedEvts.add(adapted)
                        if (adapted != loc) localChangedFromCloud = true
                    } else if (loc.timestamp > cld.timestamp) {
                        mergedEvts.add(loc)
                        evtsToUpload.add(loc)
                    } else {
                        if (cld != loc && (cld.hasLocation && !loc.hasLocation || cld.regionName != loc.regionName)) {
                            mergedEvts.add(cld.copy(id = loc.id))
                            localChangedFromCloud = true
                        } else {
                            mergedEvts.add(loc)
                            if (loc != cld) evtsToUpload.add(loc)
                        }
                    }
                }
            }
        }

        return FirestoreMergeOutcome(
            mergedIndividuals = mergedInds,
            mergedEvents = mergedEvts,
            individualsToUpload = indsToUpload,
            eventsToUpload = evtsToUpload,
            localChangedFromCloud = localChangedFromCloud
        )
    }
}
