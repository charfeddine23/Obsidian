package com.example.data.workflow

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.remote.FirestoreErrorHandler
import com.example.data.remote.OperationType
import com.example.data.remote.awaitFirestoreTask
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Firestore repository managing Grand G workflows, SHA-256 invite codes,
 * member verification, and safe non-destructive legacy migration from /users/{uid}.
 */
class WorkflowCloudService(private val appContext: Context) {

    companion object {
        private const val TAG = "WorkflowCloudService"
        private const val COL_WORKFLOWS = "workflows"
        private const val COL_WORKFLOW_CODES = "workflow_codes"
        private const val COL_MEMBERS = "members"
        private const val COL_INDIVIDUALS = "individuals"
        private const val COL_STRIKE_EVENTS = "strike_events"
        private const val COL_CLOUD_STATES = "cloud_states"
        private const val COL_ADMIN_SECRETS = "admin_secrets"
        private const val DOC_ACCESS_SECRET = "access"
        private const val BATCH_CHUNK_LIMIT = 400
    }

    private val databaseId: String by lazy {
        appContext.getString(R.string.firestore_database_id)
    }

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId).apply {
            runCatching {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
            }
        }
    }

    private fun workflowDoc(workflowId: String) =
        db.collection(COL_WORKFLOWS).document(workflowId)

    private fun codeDoc(codeHash: String) =
        db.collection(COL_WORKFLOW_CODES).document(codeHash)

    private fun memberDoc(workflowId: String, uid: String) =
        workflowDoc(workflowId).collection(COL_MEMBERS).document(uid)

    private fun adminSecretDoc(workflowId: String) =
        workflowDoc(workflowId).collection(COL_ADMIN_SECRETS).document(DOC_ACCESS_SECRET)

    suspend fun ensureGrandGMasterWorkflow(user: FirebaseUser): Result<WorkflowSummary> = withContext(Dispatchers.IO) {
        val path = "$COL_WORKFLOWS/${GrandGConstants.MASTER_WORKFLOW_ID}"
        try {
            if (!GrandGConstants.isGrandGEmail(user.email)) {
                return@withContext Result.failure(SecurityException("Not Grand G"))
            }
            val ref = workflowDoc(GrandGConstants.MASTER_WORKFLOW_ID)
            val snap = awaitFirestoreTask(ref.get(Source.SERVER))
            if (!snap.exists()) {
                val batch = db.batch()
                val masterMap = linkedMapOf<String, Any>(
                    "workflowId" to GrandGConstants.MASTER_WORKFLOW_ID,
                    "name" to GrandGConstants.MASTER_WORKFLOW_NAME,
                    "description" to "Super Admin Master Workspace",
                    "accessCode" to "",
                    "codeHash" to "",
                    "isActive" to true,
                    "isMaster" to true,
                    "createdByUid" to user.uid,
                    "memberCount" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, masterMap)
                val memberMap = buildMemberMap(
                    user = user,
                    role = "grand_g",
                    joinedViaCodeHash = "",
                    includeJoinedAt = true
                )
                batch.set(memberDoc(GrandGConstants.MASTER_WORKFLOW_ID, user.uid), memberMap)
                awaitFirestoreTask(batch.commit())
            } else {
                val mRef = memberDoc(GrandGConstants.MASTER_WORKFLOW_ID, user.uid)
                val mSnap = awaitFirestoreTask(mRef.get(Source.SERVER))
                if (!mSnap.exists()) {
                    awaitFirestoreTask(
                        mRef.set(
                            buildMemberMap(
                                user = user,
                                role = "grand_g",
                                joinedViaCodeHash = "",
                                includeJoinedAt = true
                            )
                        )
                    )
                }
            }
            val refreshed = awaitFirestoreTask(ref.get(Source.SERVER))
            Result.success(refreshed.toWorkflowSummary() ?: WorkflowSummary(
                workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                name = GrandGConstants.MASTER_WORKFLOW_NAME,
                isActive = true,
                isMaster = true,
                createdByUid = user.uid,
                memberCount = 1
            ))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Safely COPIES all legacy /users/{uid} data into /workflows/grand_g_master.
     * NEVER deletes /users/{uid} so the original data remains intact as a backup.
     */
    suspend fun migrateLegacyUserDataToGrandG(uid: String, force: Boolean = false): Result<LegacyMigrationReport> =
        withContext(Dispatchers.IO) {
            val targetWfId = GrandGConstants.MASTER_WORKFLOW_ID
            try {
                if (uid.isBlank()) return@withContext Result.failure(IllegalArgumentException("Blank UID"))

                val targetIndCol = workflowDoc(targetWfId).collection(COL_INDIVIDUALS)
                val targetEvtCol = workflowDoc(targetWfId).collection(COL_STRIKE_EVENTS)
                val targetStateCol = workflowDoc(targetWfId).collection(COL_CLOUD_STATES)

                if (!force) {
                    val existingInd = awaitFirestoreTask(targetIndCol.get(Source.SERVER))
                    val existingEvt = awaitFirestoreTask(targetEvtCol.get(Source.SERVER))
                    val existingStates = awaitFirestoreTask(targetStateCol.get(Source.SERVER))
                    if (existingInd.documents.isNotEmpty() || existingEvt.documents.isNotEmpty() || existingStates.documents.isNotEmpty()) {
                        return@withContext Result.success(
                            LegacyMigrationReport(
                                individualsCopied = 0,
                                strikeEventsCopied = 0,
                                statesCopied = 0,
                                skippedAlreadyPopulated = true
                            )
                        )
                    }
                }

                val legacyRoot = db.collection("users").document(uid)
                val legacyIndSnap = awaitFirestoreTask(legacyRoot.collection(COL_INDIVIDUALS).get(Source.SERVER))
                val legacyEvtSnap = awaitFirestoreTask(legacyRoot.collection(COL_STRIKE_EVENTS).get(Source.SERVER))
                val legacyStateSnap = awaitFirestoreTask(legacyRoot.collection(COL_CLOUD_STATES).get(Source.SERVER))

                val writes = ArrayList<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

                for (doc in legacyIndSnap.documents) {
                    val raw = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                    val copy = sanitizeCopiedDoc(raw)
                    writes.add(targetIndCol.document(doc.id) to copy)
                }
                for (doc in legacyEvtSnap.documents) {
                    val raw = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                    val copy = sanitizeCopiedDoc(raw)
                    writes.add(targetEvtCol.document(doc.id) to copy)
                }
                for (doc in legacyStateSnap.documents) {
                    val raw = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                    val copy = sanitizeCopiedDoc(raw)
                    writes.add(targetStateCol.document(doc.id) to copy)
                }

                writes.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { (ref, data) -> batch.set(ref, data) }
                    awaitFirestoreTask(batch.commit())
                }

                if (writes.isNotEmpty()) {
                    awaitFirestoreTask(
                        workflowDoc(targetWfId).update(
                            mapOf(
                                "lastSyncAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                }

                Result.success(
                    LegacyMigrationReport(
                        individualsCopied = legacyIndSnap.documents.size,
                        strikeEventsCopied = legacyEvtSnap.documents.size,
                        statesCopied = legacyStateSnap.documents.size,
                        skippedAlreadyPopulated = false
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "$COL_WORKFLOWS/$targetWfId")
                Result.failure(e)
            }
        }

    suspend fun listWorkflows(): Result<List<WorkflowSummary>> = withContext(Dispatchers.IO) {
        try {
            val snap = awaitFirestoreTask(db.collection(COL_WORKFLOWS).get(Source.SERVER))
            val rawList = snap.documents
                .mapNotNull { it.toWorkflowSummary() }
                .sortedWith(
                    compareByDescending<WorkflowSummary> { it.isMaster }
                        .thenByDescending { it.createdAtMillis }
                )
            val hydrated = coroutineScope {
                rawList.map { wf ->
                    async {
                        if (wf.isMaster || wf.workflowId == GrandGConstants.MASTER_WORKFLOW_ID) {
                            wf
                        } else {
                            val link = runCatching { fetchWorkflowLinkInfo(wf) }.getOrNull()
                            val secretSnap = runCatching {
                                awaitFirestoreTask(adminSecretDoc(wf.workflowId).get(Source.SERVER))
                            }.getOrNull()
                            val secretCode = secretSnap?.takeIf { it.exists() }?.getString("accessCode").orEmpty()
                            val resolvedCode = if (secretCode.isNotBlank()) {
                                secretCode
                            } else if (wf.accessCode.isNotBlank()) {
                                // One-time lazy migration from legacy plaintext workflow field to admin-only subdocument
                                runCatching {
                                    val migrateBatch = db.batch()
                                    migrateBatch.set(
                                        adminSecretDoc(wf.workflowId),
                                        mapOf(
                                            "accessCode" to wf.accessCode,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    migrateBatch.update(
                                        workflowDoc(wf.workflowId),
                                        mapOf(
                                            "accessCode" to "",
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    awaitFirestoreTask(migrateBatch.commit())
                                }
                                wf.accessCode
                            } else {
                                ""
                            }
                            wf.copy(
                                accessCode = resolvedCode,
                                linkedUid = link?.claimedByUid?.takeIf { it.isNotBlank() } ?: wf.linkedUid,
                                linkedEmail = link?.claimedByEmail?.takeIf { it.isNotBlank() } ?: wf.linkedEmail
                            )
                        }
                    }
                }.awaitAll()
            }
            Result.success(hydrated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.LIST, COL_WORKFLOWS)
            Result.failure(e)
        }
    }

    suspend fun createWorkflow(
        name: String,
        description: String,
        creatorUid: String
    ): Result<WorkflowSummary> = withContext(Dispatchers.IO) {
        val cleanName = name.trim().take(120)
        val cleanDesc = description.trim().take(500)
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Workflow name required"))
        }
        val wfId = GrandGConstants.generateWorkflowId()
        val accessCode = GrandGConstants.generateAccessCode()
        val codeHash = GrandGConstants.hashAccessCode(accessCode)
        val path = "$COL_WORKFLOWS/$wfId"
        try {
            val batch = db.batch()
            val wfData = linkedMapOf<String, Any>(
                "workflowId" to wfId,
                "name" to cleanName,
                "description" to cleanDesc,
                "accessCode" to "",
                "codeHash" to codeHash,
                "isActive" to true,
                "isMaster" to false,
                "createdByUid" to creatorUid,
                "memberCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val adminSecretData = linkedMapOf<String, Any>(
                "accessCode" to accessCode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val codeData = linkedMapOf<String, Any>(
                "codeHash" to codeHash,
                "workflowId" to wfId,
                "isActive" to true,
                "claimedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(workflowDoc(wfId), wfData)
            batch.set(adminSecretDoc(wfId), adminSecretData)
            batch.set(codeDoc(codeHash), codeData)
            awaitFirestoreTask(batch.commit())

            Result.success(
                WorkflowSummary(
                    workflowId = wfId,
                    name = cleanName,
                    description = cleanDesc,
                    accessCode = accessCode,
                    codeHash = codeHash,
                    isActive = true,
                    isMaster = false,
                    createdByUid = creatorUid,
                    memberCount = 0,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun regenerateWorkflowCode(
        workflow: WorkflowSummary,
        unlinkExistingMembers: Boolean = true
    ): Result<WorkflowSummary> =
        withContext(Dispatchers.IO) {
            if (workflow.isMaster) {
                return@withContext Result.failure(IllegalArgumentException("Master workflow has no invite code"))
            }
            val newCode = GrandGConstants.generateAccessCode()
            val newHash = GrandGConstants.hashAccessCode(newCode)
            val path = "$COL_WORKFLOWS/${workflow.workflowId}"
            try {
                val batch = db.batch()
                if (unlinkExistingMembers) {
                    val memberSnap = awaitFirestoreTask(
                        workflowDoc(workflow.workflowId).collection(COL_MEMBERS).get(Source.SERVER)
                    )
                    memberSnap.documents.forEach { batch.delete(it.reference) }
                }
                if (workflow.codeHash.length == 64) {
                    batch.update(
                        codeDoc(workflow.codeHash),
                        mapOf(
                            "isActive" to false,
                            "claimedByUid" to "",
                            "claimedByEmail" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    codeDoc(newHash),
                    linkedMapOf<String, Any>(
                        "codeHash" to newHash,
                        "workflowId" to workflow.workflowId,
                        "isActive" to workflow.isActive,
                        "claimedByUid" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val workflowUpdates = linkedMapOf<String, Any>(
                    "accessCode" to "",
                    "codeHash" to newHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (unlinkExistingMembers) {
                    workflowUpdates["memberCount"] = 0
                }
                batch.update(workflowDoc(workflow.workflowId), workflowUpdates)
                batch.set(
                    adminSecretDoc(workflow.workflowId),
                    mapOf(
                        "accessCode" to newCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                awaitFirestoreTask(batch.commit())
                Result.success(
                    workflow.copy(
                        accessCode = newCode,
                        codeHash = newHash,
                        linkedUid = if (unlinkExistingMembers) "" else workflow.linkedUid,
                        linkedEmail = if (unlinkExistingMembers) "" else workflow.linkedEmail,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            }
        }

    suspend fun getWorkflowLinkInfo(workflow: WorkflowSummary): Result<WorkflowLinkInfo> =
        withContext(Dispatchers.IO) {
            val path = "$COL_WORKFLOWS/${workflow.workflowId}/$COL_MEMBERS"
            try {
                Result.success(fetchWorkflowLinkInfo(workflow))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.GET, path)
                Result.failure(e)
            }
        }

    private suspend fun fetchWorkflowLinkInfo(workflow: WorkflowSummary): WorkflowLinkInfo {
        var claimedUid = ""
        var legacyClaimedEmail = ""
        var claimedAtMillis = 0L
        if (workflow.codeHash.length == 64) {
            val cSnap = runCatching {
                awaitFirestoreTask(codeDoc(workflow.codeHash).get(Source.SERVER))
            }.getOrNull()
            if (cSnap != null && cSnap.exists()) {
                claimedUid = cSnap.getString("claimedByUid").orEmpty()
                legacyClaimedEmail = cSnap.getString("claimedByEmail").orEmpty()
                claimedAtMillis = cSnap.getTimestamp("claimedAt")?.toDate()?.time ?: 0L
            }
        }
        val memberSnap = awaitFirestoreTask(
            workflowDoc(workflow.workflowId).collection(COL_MEMBERS).get(Source.SERVER)
        )
        val primaryMember = memberSnap.documents
            .mapNotNull { doc ->
                val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                WorkflowMemberSummary(
                    userId = (d["userId"] as? String).orEmpty(),
                    displayName = (d["displayName"] as? String).orEmpty(),
                    email = (d["email"] as? String).orEmpty(),
                    photoUrl = (d["photoUrl"] as? String).orEmpty(),
                    role = (d["role"] as? String) ?: "member",
                    joinedAtMillis = (d["joinedAt"] as? Timestamp)?.toDate()?.time ?: 0L
                )
            }
            .firstOrNull { it.userId == claimedUid || claimedUid.isBlank() }

        return WorkflowLinkInfo(
            claimedByUid = primaryMember?.userId?.ifBlank { claimedUid } ?: claimedUid,
            claimedByEmail = primaryMember?.email?.ifBlank { legacyClaimedEmail } ?: legacyClaimedEmail,
            claimedDisplayName = primaryMember?.displayName.orEmpty(),
            claimedAtMillis = primaryMember?.joinedAtMillis?.takeIf { it > 0L } ?: claimedAtMillis
        )
    }

    suspend fun setWorkflowActive(workflow: WorkflowSummary, isActive: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (workflow.isMaster && !isActive) {
                return@withContext Result.failure(IllegalArgumentException("Cannot freeze master workflow"))
            }
            val path = "$COL_WORKFLOWS/${workflow.workflowId}"
            try {
                val batch = db.batch()
                batch.update(
                    workflowDoc(workflow.workflowId),
                    mapOf(
                        "isActive" to isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (workflow.codeHash.length == 64) {
                    batch.update(
                        codeDoc(workflow.codeHash),
                        mapOf(
                            "isActive" to isActive,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                awaitFirestoreTask(batch.commit())
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            }
        }

    suspend fun renameWorkflow(workflow: WorkflowSummary, newName: String): Result<WorkflowSummary> =
        withContext(Dispatchers.IO) {
            val cleanName = newName.trim().take(120)
            if (cleanName.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Workflow name required"))
            }
            val path = "$COL_WORKFLOWS/${workflow.workflowId}"
            try {
                awaitFirestoreTask(
                    workflowDoc(workflow.workflowId).update(
                        mapOf(
                            "name" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
                Result.success(
                    workflow.copy(
                        name = cleanName,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            }
        }

    suspend fun deleteWorkflow(workflow: WorkflowSummary): Result<Unit> = withContext(Dispatchers.IO) {
        if (workflow.isMaster || workflow.workflowId == GrandGConstants.MASTER_WORKFLOW_ID) {
            return@withContext Result.failure(IllegalArgumentException("Cannot delete Grand G master workflow"))
        }
        val wfRef = workflowDoc(workflow.workflowId)
        try {
            val refsToDelete = ArrayList<com.google.firebase.firestore.DocumentReference>()
            listOf(COL_MEMBERS, COL_INDIVIDUALS, COL_STRIKE_EVENTS, COL_CLOUD_STATES, COL_ADMIN_SECRETS).forEach { sub ->
                val subSnap = awaitFirestoreTask(wfRef.collection(sub).get(Source.SERVER))
                subSnap.documents.forEach { refsToDelete.add(it.reference) }
            }
            if (workflow.codeHash.length == 64) {
                refsToDelete.add(codeDoc(workflow.codeHash))
            }
            refsToDelete.add(wfRef)
            refsToDelete.chunked(BATCH_CHUNK_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                awaitFirestoreTask(batch.commit())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, "$COL_WORKFLOWS/${workflow.workflowId}")
            Result.failure(e)
        }
    }

    suspend fun listWorkflowMembers(workflowId: String): Result<List<WorkflowMemberSummary>> =
        withContext(Dispatchers.IO) {
            val path = "$COL_WORKFLOWS/$workflowId/$COL_MEMBERS"
            try {
                val snap = awaitFirestoreTask(workflowDoc(workflowId).collection(COL_MEMBERS).get(Source.SERVER))
                val list = snap.documents.mapNotNull { doc ->
                    val d = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@mapNotNull null
                    WorkflowMemberSummary(
                        userId = (d["userId"] as? String).orEmpty(),
                        displayName = (d["displayName"] as? String).orEmpty(),
                        email = (d["email"] as? String).orEmpty(),
                        photoUrl = (d["photoUrl"] as? String).orEmpty(),
                        role = (d["role"] as? String) ?: "member",
                        joinedAtMillis = (d["joinedAt"] as? Timestamp)?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.joinedAtMillis }
                Result.success(list)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.LIST, path)
                Result.failure(e)
            }
        }

    suspend fun removeWorkflowMember(workflowId: String, memberUid: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val path = "$COL_WORKFLOWS/$workflowId/$COL_MEMBERS/$memberUid"
            try {
                awaitFirestoreTask(memberDoc(workflowId, memberUid).delete())
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
                Result.failure(e)
            }
        }

    /**
     * Server-side verification & join using an invite code hash.
     * Enforced directly by Firestore security rules.
     */
    suspend fun verifyAndJoinWorkflowWithCode(
        user: FirebaseUser,
        rawCode: String,
        lang: String
    ): WorkflowJoinResult = withContext(Dispatchers.IO) {
        val normalized = GrandGConstants.normalizeAccessCode(rawCode)
        if (!GrandGConstants.isValidCodeFormat(normalized)) {
            return@withContext WorkflowJoinResult.Denied(invalidCodeMsg(lang))
        }
        val codeHash = GrandGConstants.hashAccessCode(normalized)
        try {
            val lookupSnap = try {
                awaitFirestoreTask(codeDoc(codeHash).get(Source.SERVER))
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    return@withContext WorkflowJoinResult.Denied(alreadyClaimedMsg(lang))
                }
                throw e
            }
            if (!lookupSnap.exists()) {
                return@withContext WorkflowJoinResult.Denied(invalidCodeMsg(lang))
            }
            val codeActive = lookupSnap.getBoolean("isActive") == true
            val workflowId = lookupSnap.getString("workflowId").orEmpty()
            if (!codeActive || workflowId.isBlank()) {
                return@withContext WorkflowJoinResult.Denied(frozenOrRevokedMsg(lang))
            }
            val claimedByUid = lookupSnap.getString("claimedByUid").orEmpty()
            if (claimedByUid.isNotBlank() && claimedByUid != user.uid) {
                return@withContext WorkflowJoinResult.Denied(alreadyClaimedMsg(lang))
            }

            val mRef = memberDoc(workflowId, user.uid)
            val mSnap = awaitFirestoreTask(mRef.get(Source.SERVER))
            val wfSnap = if (!mSnap.exists()) {
                val batch = db.batch()
                if (claimedByUid.isBlank()) {
                    val claimUpdate = linkedMapOf<String, Any>(
                        "claimedByUid" to user.uid,
                        "claimedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.update(codeDoc(codeHash), claimUpdate)
                }
                batch.set(
                    mRef,
                    buildMemberMap(
                        user = user,
                        role = "member",
                        joinedViaCodeHash = codeHash,
                        includeJoinedAt = true
                    )
                )
                awaitFirestoreTask(batch.commit())
                awaitFirestoreTask(workflowDoc(workflowId).get(Source.SERVER))
            } else {
                val existingWfSnap = awaitFirestoreTask(workflowDoc(workflowId).get(Source.SERVER))
                if (!existingWfSnap.exists() || existingWfSnap.getBoolean("isActive") != true) {
                    return@withContext WorkflowJoinResult.Denied(frozenOrRevokedMsg(lang))
                }
                awaitFirestoreTask(
                    mRef.update(
                        buildMemberMap(
                            user = user,
                            role = (mSnap.getString("role") ?: "member"),
                            joinedViaCodeHash = (mSnap.getString("joinedViaCodeHash") ?: codeHash),
                            includeJoinedAt = false
                        )
                    )
                )
                existingWfSnap
            }

            if (!wfSnap.exists() || wfSnap.getBoolean("isActive") != true) {
                return@withContext WorkflowJoinResult.Denied(frozenOrRevokedMsg(lang))
            }
            val wfName = wfSnap.getString("name").orEmpty().ifBlank { "Workflow" }
            WorkflowJoinResult.Success(
                workflowId = workflowId,
                workflowName = wfName,
                isGrandG = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "verifyAndJoinWorkflowWithCode failed", e)
            WorkflowJoinResult.Denied(frozenOrRevokedMsg(lang))
        }
    }

    private fun buildMemberMap(
        user: FirebaseUser,
        role: String,
        joinedViaCodeHash: String,
        includeJoinedAt: Boolean
    ): LinkedHashMap<String, Any> {
        val safeName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Member").take(200)
        return linkedMapOf<String, Any>(
            "userId" to user.uid,
            "displayName" to safeName,
            "role" to role,
            "joinedViaCodeHash" to joinedViaCodeHash,
            "updatedAt" to FieldValue.serverTimestamp()
        ).apply {
            user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(320)) }
            user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.take(500)) }
            if (includeJoinedAt) {
                put("joinedAt", FieldValue.serverTimestamp())
            }
        }
    }

    private fun sanitizeCopiedDoc(raw: Map<String, Any?>): Map<String, Any> {
        val out = linkedMapOf<String, Any>()
        raw.forEach { (k, v) ->
            when {
                k == "createdAt" || k == "updatedAt" -> out[k] = FieldValue.serverTimestamp()
                v != null -> out[k] = v
            }
        }
        if (!out.containsKey("createdAt")) out["createdAt"] = FieldValue.serverTimestamp()
        if (!out.containsKey("updatedAt")) out["updatedAt"] = FieldValue.serverTimestamp()
        return out
    }

    private fun DocumentSnapshot.toWorkflowSummary(): WorkflowSummary? {
        val d = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val wfId = (d["workflowId"] as? String)?.takeIf { it.isNotBlank() } ?: id
        return WorkflowSummary(
            workflowId = wfId,
            name = (d["name"] as? String).orEmpty(),
            description = (d["description"] as? String).orEmpty(),
            accessCode = (d["accessCode"] as? String).orEmpty(),
            codeHash = (d["codeHash"] as? String).orEmpty(),
            isActive = (d["isActive"] as? Boolean) ?: true,
            isMaster = (d["isMaster"] as? Boolean) ?: false,
            createdByUid = (d["createdByUid"] as? String).orEmpty(),
            memberCount = (d["memberCount"] as? Number)?.toInt() ?: 0,
            createdAtMillis = (d["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            updatedAtMillis = (d["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            lastSyncAtMillis = (d["lastSyncAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun invalidCodeMsg(lang: String): String = when (lang) {
        "ar" -> "كود مساحة العمل غير صحيح. تأكد من المسح أو الكتابة بشكل سليم."
        "fr" -> "Code de workflow invalide."
        else -> "Invalid workflow code."
    }

    private fun frozenOrRevokedMsg(lang: String): String = when (lang) {
        "ar" -> "هذا الكود غير نشط أو تم تجميد مساحة العمل من قِبل الإدارة."
        "fr" -> "Ce code a été révoqué ou ce workflow est suspendu."
        else -> "This code has been revoked or the workflow is currently frozen."
    }

    private fun alreadyClaimedMsg(lang: String): String = when (lang) {
        "ar" -> "هذا الكود مرتبط بالفعل بحساب Google آخر ولا يمكن استخدامه لإنشاء حساب جديد."
        "fr" -> "Ce code est déjà lié à un autre compte Google."
        else -> "This code is already linked to another Google account and cannot be reused."
    }
}
