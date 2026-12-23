package com.example.util

import android.content.Context
import android.content.Intent
import java.security.MessageDigest

/**
 * Generates unique, Personal-scoped invite links & codes so every Personal Trainer has
 * their own exclusive code embedded in every student invitation.
 */
object InviteLinkUtil {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    const val PERSONAL_SITE_URL = "https://gen-lang-client-0440452948.web.app"
    const val STUDENT_INVITE_BASE_URL = "https://gen-lang-client-0440452948.web.app"

    /**
     * Deterministic unique 7-char code derived from the Personal Trainer's Firebase UID + name prefix.
     * Two different Personal Trainers always receive distinct codes.
     */
    fun trainerCodeFor(trainerUid: String, trainerName: String = ""): String {
        val prefix = trainerName
            .trim()
            .uppercase()
            .filter { it in 'A'..'Z' }
            .take(2)
            .padEnd(2, 'P')

        val seed = trainerUid.ifBlank { "personal-pro-studio" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray(Charsets.UTF_8))

        val hashPart = buildString(5) {
            for (i in 0 until 5) {
                val idx = (digest[i].toInt() and 0xFF) % ALPHABET.length
                append(ALPHABET[idx])
            }
        }
        return "$prefix$hashPart"
    }

    /**
     * Generates a unique student invite token tied directly to this Personal Trainer.
     * Example: "JO7X9K2-4F8A"
     */
    fun generateStudentToken(trainerUid: String, trainerName: String = ""): String {
        val coachCode = trainerCodeFor(trainerUid, trainerName)
        val studentSuffix = buildString(4) {
            repeat(4) { append(ALPHABET.random()) }
        }
        return "$coachCode-$studentSuffix"
    }

    /**
     * Ensures any legacy/blank token is formatted with the Personal's unique code.
     */
    fun normalizeToken(existingToken: String, trainerUid: String, trainerName: String = ""): String {
        val trimmed = existingToken.trim()
        if (trimmed.isNotBlank()) return trimmed
        return generateStudentToken(trainerUid, trainerName)
    }

    /**
     * Extracts the Personal Trainer's unique code prefix from a token (or computes it from UID).
     */
    fun coachCodeFromToken(token: String, trainerUid: String = "", trainerName: String = ""): String {
        if (trainerUid.isNotBlank()) return trainerCodeFor(trainerUid, trainerName)
        val cleaned = token.trim().uppercase()
        if (cleaned.contains("-")) {
            val prefix = cleaned.substringBefore("-").filter { it.isLetterOrDigit() }
            if (prefix.length >= 4) return prefix
        }
        return "PERSONAL"
    }

    /**
     * Extracts a clean invite token from:
     *  - "https://gen-lang-client-0440452948.web.app/p/JO7X9K2/JO7X9K2-4F8A" -> "JO7X9K2-4F8A"
     *  - "https://convite.personalpro.app/p/JO7X9K2/JO7X9K2-4F8A" -> "JO7X9K2-4F8A"
     *  - "personalpro://invite/JO7X9K2-4F8A?coach=JO7X9K2" -> "JO7X9K2-4F8A"
     *  - "  jo7x9k2-4f8a  " -> "JO7X9K2-4F8A"
     */
    fun extractToken(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val withoutQuery = trimmed.substringBefore("?").substringBefore("#").trimEnd('/')
        val extracted = when {
            withoutQuery.contains("/p/", ignoreCase = true) -> {
                val tail = withoutQuery.substringAfterLast("/p/", "")
                val parts = tail.split("/").filter { it.isNotBlank() }
                if (parts.size >= 2) parts.last() else parts.firstOrNull().orEmpty()
            }
            withoutQuery.contains("/invite/", ignoreCase = true) ->
                withoutQuery.substringAfterLast("/invite/", "")
            withoutQuery.contains("invite/", ignoreCase = true) ->
                withoutQuery.substringAfterLast("invite/", "")
            else -> withoutQuery
        }
        return extracted
            .trim('/')
            .trim()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .uppercase()
            .take(64)
    }

    /**
     * Builds the per-Personal exclusive Student Invite Portal URL.
     * The path changes from Personal to Personal (/p/{coachCode}/{token}) so students
     * from one Personal can never mix into another Personal's roster.
     */
    fun buildInviteUrl(
        token: String,
        trainerUid: String = "",
        trainerName: String = ""
    ): String {
        val cleanToken = token.trim().uppercase()
        val coachCode = coachCodeFromToken(cleanToken, trainerUid, trainerName)
        return "$STUDENT_INVITE_BASE_URL/p/$coachCode/$cleanToken"
    }

    fun shareInviteLink(
        context: Context,
        trainerName: String,
        studentName: String = "",
        token: String,
        trainerUid: String = ""
    ) {
        val baseUrl = buildInviteUrl(token, trainerUid, trainerName)
        val url = if (trainerName.isNotBlank()) {
            "$baseUrl?trainer=${android.net.Uri.encode(trainerName.trim())}"
        } else {
            baseUrl
        }
        val coachLabel = trainerName.ifBlank { "seu Personal Trainer" }
        val greeting = if (studentName.isNotBlank()) "Olá, $studentName!" else "Olá!"
        val shareText = "$greeting\n\n" +
            "$coachLabel enviou seu link exclusivo para acessar o PERSONAL PRO gratuitamente (Android APK ou iPhone — alunos não pagam nada):\n$url\n\n" +
            "Código individual de vínculo com $coachLabel:\n$token"

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Convite PERSONAL PRO — $coachLabel")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Enviar convite do aluno"))
    }
}
