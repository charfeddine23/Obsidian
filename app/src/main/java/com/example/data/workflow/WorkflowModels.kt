package com.example.data.workflow

import androidx.annotation.Keep
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

object GrandGConstants {
    const val SUPER_ADMIN_EMAIL = "charfeddine23aa@gmail.com"
    const val MASTER_WORKFLOW_ID = "grand_g_master"
    const val MASTER_WORKFLOW_NAME = "Grand G Master"
    const val CODE_GROUP_COUNT = 5
    const val CODE_GROUP_LENGTH = 4
    const val CODE_RAW_LENGTH = CODE_GROUP_COUNT * CODE_GROUP_LENGTH
    const val MAX_FAILED_GATE_ATTEMPTS = 5
    const val GATE_LOCKOUT_DURATION_MS = 60_000L
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val ID_HEX_ALPHABET = "0123456789abcdef"
    private val secureRandom = SecureRandom()

    fun isGrandGEmail(email: String?): Boolean =
        email?.trim()?.lowercase(Locale.ROOT) == SUPER_ADMIN_EMAIL

    /**
     * Generates a cryptographically strong access code in format:
     * XXXX-XXXX-XXXX-XXXX-XXXX (excluding visually ambiguous 0, O, 1, I).
     */
    fun generateAccessCode(): String {
        val groups = ArrayList<String>(CODE_GROUP_COUNT)
        repeat(CODE_GROUP_COUNT) {
            val sb = StringBuilder(CODE_GROUP_LENGTH)
            repeat(CODE_GROUP_LENGTH) {
                sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
            }
            groups.add(sb.toString())
        }
        return groups.joinToString("-")
    }

    /**
     * Generates an immutable unique workflow document identifier.
     */
    fun generateWorkflowId(): String {
        val sb = StringBuilder("wf_")
        repeat(16) {
            sb.append(ID_HEX_ALPHABET[secureRandom.nextInt(ID_HEX_ALPHABET.length)])
        }
        return sb.toString()
    }

    /**
     * Normalizes any raw code or scanned QR payload into canonical XXXX-XXXX-XXXX-XXXX-XXXX format.
     * Supports plain codes and optional prefix formats like "obsidian://wf/CODE" or "WF:CODE".
     */
    fun normalizeAccessCode(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.contains("/")) {
            cleaned = cleaned.substringAfterLast("/")
        }
        if (cleaned.contains(":")) {
            cleaned = cleaned.substringAfterLast(":")
        }
        val alnum = cleaned
            .uppercase(Locale.ROOT)
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .take(CODE_RAW_LENGTH)
        if (alnum.isEmpty()) return ""
        return alnum.chunked(CODE_GROUP_LENGTH).joinToString("-")
    }

    fun isValidCodeFormat(raw: String): Boolean {
        val normalized = normalizeAccessCode(raw)
        val regex = Regex("^[A-Z0-9]{4}(-[A-Z0-9]{4}){4}$")
        return regex.matches(normalized)
    }

    fun hashAccessCode(raw: String): String {
        val normalized = normalizeAccessCode(raw)
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

@Keep
data class WorkflowSummary(
    val workflowId: String = "",
    val name: String = "",
    val description: String = "",
    val accessCode: String = "",
    val codeHash: String = "",
    val isActive: Boolean = true,
    val isMaster: Boolean = false,
    val createdByUid: String = "",
    val memberCount: Int = 0,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val lastSyncAtMillis: Long = 0L,
    val linkedUid: String = "",
    val linkedEmail: String = ""
)

@Keep
data class WorkflowMemberSummary(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "member",
    val joinedAtMillis: Long = 0L
)

data class WorkflowLinkInfo(
    val claimedByUid: String = "",
    val claimedByEmail: String = "",
    val claimedDisplayName: String = "",
    val claimedAtMillis: Long = 0L
) {
    val isLinked: Boolean
        get() = claimedByUid.isNotBlank() || claimedByEmail.isNotBlank()
}

data class LegacyMigrationReport(
    val individualsCopied: Int,
    val strikeEventsCopied: Int,
    val statesCopied: Int,
    val skippedAlreadyPopulated: Boolean = false
)

sealed class WorkflowJoinResult {
    data class Success(
        val workflowId: String,
        val workflowName: String,
        val isGrandG: Boolean
    ) : WorkflowJoinResult()

    data class Denied(val reason: String) : WorkflowJoinResult()
}
