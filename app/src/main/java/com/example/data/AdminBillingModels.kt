package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.ceil

object AdminConfig {
    const val SUPER_ADMIN_EMAIL = "fpsdog166@gmail.com"
    const val FUNCTIONS_BASE_URL = "https://us-central1-gen-lang-client-0440452948.cloudfunctions.net"
    const val ASAAS_CHECKOUT_URL = "$FUNCTIONS_BASE_URL/createAsaasCheckout"
    const val ASAAS_WEBHOOK_URL = "$FUNCTIONS_BASE_URL/asaasWebhook"
    const val ADMIN_PURGE_AUTH_URL = "$FUNCTIONS_BASE_URL/adminPurgeAuthUsers"

    fun isSuperAdminEmail(email: String?): Boolean {
        return email?.trim()?.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) == true
    }
}

@Keep
@IgnoreExtraProperties
data class BillingConfig(
    val billingEnabled: Boolean = false,
    val monthlyPriceCents: Long = 4990L,
    val trialDays: Int = 7,
    val asaasEnvironment: String = "SANDBOX",
    val updatedByEmail: String = "",
    val updatedAt: Timestamp? = null
)

data class TrainerAccessStatus(
    val hasFullAccess: Boolean,
    val isBillingRequiredNow: Boolean,
    val badgeLabel: String,
    val summaryText: String,
    val trialDaysRemaining: Int = 0
)

data class AsaasCheckoutResult(
    val invoiceUrl: String,
    val subscriptionId: String,
    val environment: String,
    val amountCents: Long
)

data class WipeSummary(
    val deletedAccountsCount: Int,
    val deletedDocsCount: Int,
    val deletedAuthUsersCount: Int
)

fun evaluateTrainerAccess(
    profile: TrainerProfile?,
    billingConfig: BillingConfig,
    userEmail: String?
): TrainerAccessStatus {
    if (AdminConfig.isSuperAdminEmail(userEmail)) {
        return TrainerAccessStatus(
            hasFullAccess = true,
            isBillingRequiredNow = false,
            badgeLabel = "ADMIN MASTER",
            summaryText = "Conta administradora com acesso ilimitado e controle total de planos."
        )
    }

    if (profile?.freeAccessGranted == true || profile?.subscriptionStatus == SubscriptionStatus.FREE_VIP.name) {
        val note = profile?.freeAccessNote?.trim().orEmpty()
        return TrainerAccessStatus(
            hasFullAccess = true,
            isBillingRequiredNow = false,
            badgeLabel = "CORTESIA VIP",
            summaryText = if (note.isNotBlank()) {
                "Acesso gratuito liberado pelo Administrador ($note)."
            } else {
                "Acesso gratuito liberado pelo Administrador sem necessidade de plano."
            }
        )
    }

    if (profile?.subscriptionStatus == SubscriptionStatus.ACTIVE_PRO.name) {
        return TrainerAccessStatus(
            hasFullAccess = true,
            isBillingRequiredNow = false,
            badgeLabel = "PRO ASAAS ATIVO",
            summaryText = "Assinatura mensal automática ativa via Asaas."
        )
    }

    if (!billingConfig.billingEnabled) {
        return TrainerAccessStatus(
            hasFullAccess = true,
            isBillingRequiredNow = false,
            badgeLabel = "GRATUITO (TESTES)",
            summaryText = "Modo gratuito de lançamento ativo — todos os recursos liberados sem cobrança."
        )
    }

    if (profile?.subscriptionStatus == SubscriptionStatus.PAST_DUE.name) {
        return TrainerAccessStatus(
            hasFullAccess = false,
            isBillingRequiredNow = true,
            badgeLabel = "PAGAMENTO PENDENTE",
            summaryText = "Sua mensalidade no Asaas está em aberto. Regularize para reativar seu Studio."
        )
    }

    if (profile?.subscriptionStatus == SubscriptionStatus.EXPIRED.name) {
        return TrainerAccessStatus(
            hasFullAccess = false,
            isBillingRequiredNow = true,
            badgeLabel = "PLANO EXPIRADO",
            summaryText = "Ative sua assinatura mensal via Asaas (Pix ou Cartão) para continuar."
        )
    }

    val trialDays = billingConfig.trialDays.coerceIn(0, 90)
    val createdMs = profile?.createdAt?.toDate()?.time
    if (createdMs != null && trialDays > 0) {
        val trialEndMs = createdMs + trialDays * 24L * 60L * 60L * 1000L
        val remainingMs = trialEndMs - System.currentTimeMillis()
        if (remainingMs > 0L) {
            val daysLeft = ceil(remainingMs / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
            return TrainerAccessStatus(
                hasFullAccess = true,
                isBillingRequiredNow = false,
                badgeLabel = "TESTE GRÁTIS (${daysLeft}D)",
                summaryText = "Você tem $daysLeft dia(s) restante(s) de teste grátis antes da assinatura mensal Asaas.",
                trialDaysRemaining = daysLeft
            )
        }
    }

    return TrainerAccessStatus(
        hasFullAccess = false,
        isBillingRequiredNow = true,
        badgeLabel = "ASSINATURA NECESSÁRIA",
        summaryText = "Seu período de avaliação terminou. Assine via Asaas (Pix ou Cartão) com liberação automática."
    )
}

class AdminBillingRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    private fun requireSuperAdmin(): String {
        val user = auth.currentUser ?: throw IllegalStateException("Usuário não autenticado.")
        if (!AdminConfig.isSuperAdminEmail(user.email)) {
            throw SecurityException("Acesso restrito ao Administrador.")
        }
        return user.uid
    }

    fun observeBillingConfig(expectedAuthUid: String): Flow<BillingConfig> {
        val docRef = db.collection("appMeta").document("billingConfig")
        return docRef.snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    BillingConfig()
                } else {
                    val data = snap.data.orEmpty()
                    BillingConfig(
                        billingEnabled = data["billingEnabled"] as? Boolean ?: false,
                        monthlyPriceCents = (data["monthlyPriceCents"] as? Number)?.toLong() ?: 4990L,
                        trialDays = (data["trialDays"] as? Number)?.toInt() ?: 7,
                        asaasEnvironment = (data["asaasEnvironment"] as? String)?.uppercase()
                            ?.takeIf { it == "PRODUCTION" || it == "SANDBOX" }
                            ?: "SANDBOX",
                        updatedByEmail = (data["updatedByEmail"] as? String).orEmpty(),
                        updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
            }
            .catch { err ->
                val firestoreError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                if (auth.currentUser?.uid == expectedAuthUid) {
                    Log.w("AdminBillingRepo", "Fallback to default BillingConfig", err)
                }
                emit(BillingConfig())
            }
    }

    fun observeAllTrainers(expectedAuthUid: String): Flow<List<TrainerProfile>> {
        val ref = db.collection("users")
        return ref.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(TrainerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }.sortedWith(
                    compareByDescending<TrainerProfile> { AdminConfig.isSuperAdminEmail(it.email) }
                        .thenByDescending { it.freeAccessGranted || it.subscriptionStatus == SubscriptionStatus.FREE_VIP.name }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .catch { err ->
                val firestoreError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                if (auth.currentUser?.uid == expectedAuthUid) {
                    handleFirestoreError(firestoreError ?: Exception(err), OperationType.LIST, "users")
                }
                throw err
            }
    }

    suspend fun saveBillingConfig(
        billingEnabled: Boolean,
        monthlyPriceCents: Long,
        trialDays: Int,
        asaasEnvironment: String
    ): Result<Unit> {
        val path = "appMeta/billingConfig"
        return try {
            requireSuperAdmin()
            val cleanEnv = if (asaasEnvironment.equals("PRODUCTION", ignoreCase = true)) "PRODUCTION" else "SANDBOX"
            val payload = mapOf(
                "billingEnabled" to billingEnabled,
                "monthlyPriceCents" to monthlyPriceCents.coerceIn(0L, 10_000_000L),
                "trialDays" to trialDays.coerceIn(0, 90),
                "asaasEnvironment" to cleanEnv,
                "updatedByEmail" to AdminConfig.SUPER_ADMIN_EMAIL,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appMeta").document("billingConfig")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setTrainerFreeAccess(
        targetUid: String,
        granted: Boolean,
        note: String = ""
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "users/$cleanUid"
        return try {
            requireSuperAdmin()
            require(cleanUid.isNotBlank()) { "Conta inválida." }
            val nextStatus = if (granted) SubscriptionStatus.FREE_VIP.name else SubscriptionStatus.TRIAL_7D.name
            db.collection("users").document(cleanUid).update(
                mapOf(
                    "freeAccessGranted" to granted,
                    "freeAccessNote" to note.trim().take(160),
                    "subscriptionStatus" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountFirestoreData(targetUid: String): Result<Int> {
        val cleanUid = targetUid.trim()
        val path = "users/$cleanUid"
        return try {
            val adminUid = requireSuperAdmin()
            require(cleanUid.isNotBlank()) { "UID inválido." }
            val deleted = deleteUserSubcollections(cleanUid)
            var totalDeleted = deleted

            // Clean invites owned by this trainer
            val invitesSnap = db.collection("invites").get().await()
            for (doc in invitesSnap.documents) {
                val trainerUid = doc.getString("trainerUid").orEmpty()
                val claimedBy = doc.getString("claimedByUid").orEmpty()
                if (trainerUid == cleanUid || claimedBy == cleanUid) {
                    doc.reference.delete().await()
                    totalDeleted++
                }
            }

            // Clean studentLinks tied to this user as trainer or student
            val linksSnap = db.collection("studentLinks").get().await()
            for (doc in linksSnap.documents) {
                val trainerUid = doc.getString("trainerUid").orEmpty()
                if (doc.id == cleanUid || trainerUid == cleanUid) {
                    doc.reference.delete().await()
                    totalDeleted++
                }
            }

            if (cleanUid != adminUid) {
                db.collection("users").document(cleanUid).delete().await()
                totalDeleted++
                // Best-effort Firebase Auth deletion if Cloud Functions are deployed
                tryPurgeAuthUsers(listOf(cleanUid))
            }

            Result.success(totalDeleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun wipeAllTestAccounts(alsoCleanAdminTestData: Boolean): Result<WipeSummary> {
        return try {
            val adminUid = requireSuperAdmin()
            var deletedAccounts = 0
            var deletedDocs = 0
            val authUidsToPurge = mutableListOf<String>()

            // 1. Delete all top-level invites
            val invitesSnap = db.collection("invites").get().await()
            for (doc in invitesSnap.documents) {
                doc.reference.delete().await()
                deletedDocs++
            }

            // 2. Delete all top-level studentLinks
            val linksSnap = db.collection("studentLinks").get().await()
            for (doc in linksSnap.documents) {
                if (doc.id != adminUid) authUidsToPurge.add(doc.id)
                doc.reference.delete().await()
                deletedDocs++
            }

            // 3. Delete all user profiles & subcollections (preserving admin root profile)
            val usersSnap = db.collection("users").get().await()
            for (userDoc in usersSnap.documents) {
                val uid = userDoc.id
                if (uid == adminUid) {
                    if (alsoCleanAdminTestData) {
                        deletedDocs += deleteUserSubcollections(uid, keepFcmTokens = true)
                    }
                    continue
                }
                deletedDocs += deleteUserSubcollections(uid, keepFcmTokens = false)
                userDoc.reference.delete().await()
                deletedDocs++
                deletedAccounts++
                authUidsToPurge.add(uid)
            }

            val purgedAuth = tryPurgeAuthUsers(authUidsToPurge.distinct())
            Result.success(
                WipeSummary(
                    deletedAccountsCount = deletedAccounts,
                    deletedDocsCount = deletedDocs,
                    deletedAuthUsersCount = purgedAuth
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users")
            Result.failure(e)
        }
    }

    private suspend fun deleteUserSubcollections(uid: String, keepFcmTokens: Boolean = false): Int {
        var count = 0
        val userRef = db.collection("users").document(uid)

        // Delete nested exerciseVideos/*/chunks first
        val videosSnap = runCatching { userRef.collection("exerciseVideos").get().await() }.getOrNull()
        if (videosSnap != null) {
            for (vid in videosSnap.documents) {
                val chunksSnap = runCatching { vid.reference.collection("chunks").get().await() }.getOrNull()
                if (chunksSnap != null) {
                    for (chunk in chunksSnap.documents) {
                        chunk.reference.delete().await()
                        count++
                    }
                }
                vid.reference.delete().await()
                count++
            }
        }

        val subcollections = buildList {
            add("students")
            add("workouts")
            add("workoutLogs")
            add("sessions")
            add("assessments")
            add("payments")
            add("notifications")
            add("habits")
            add("chatMessages")
            add("mealPlans")
            if (!keepFcmTokens) add("fcmTokens")
        }

        for (sub in subcollections) {
            val snap = runCatching { userRef.collection(sub).get().await() }.getOrNull() ?: continue
            for (doc in snap.documents) {
                doc.reference.delete().await()
                count++
            }
        }
        return count
    }

    private suspend fun tryPurgeAuthUsers(uids: List<String>): Int {
        if (uids.isEmpty()) return 0
        return withContext(Dispatchers.IO) {
            runCatching {
                val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: return@runCatching 0
                val conn = (URL(AdminConfig.ADMIN_PURGE_AUTH_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                val payload = JSONObject().put("targetUids", JSONArray(uids.take(100)))
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val body = readStreamSafe(if (code in 200..299) conn.inputStream else conn.errorStream)
                conn.disconnect()
                if (code in 200..299) {
                    JSONObject(body).optInt("deletedCount", 0)
                } else 0
            }.getOrDefault(0)
        }
    }

    suspend fun createAsaasCheckout(
        cpfCnpj: String,
        billingType: String = "UNDEFINED"
    ): Result<AsaasCheckoutResult> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser ?: return@withContext Result.failure(
                IllegalStateException("Faça login para continuar.")
            )
            val cleanDoc = cpfCnpj.filter { it.isDigit() }
            if (cleanDoc.length != 11 && cleanDoc.length != 14) {
                return@withContext Result.failure(
                    IllegalArgumentException("Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido.")
                )
            }
            val idToken = user.getIdToken(false).await()?.token
                ?: return@withContext Result.failure(IllegalStateException("Token de sessão indisponível."))

            val conn = (URL(AdminConfig.ASAAS_CHECKOUT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            val bodyJson = JSONObject()
                .put("cpfCnpj", cleanDoc)
                .put("billingType", billingType)

            conn.outputStream.use { it.write(bodyJson.toString().toByteArray(Charsets.UTF_8)) }
            val statusCode = conn.responseCode
            val raw = readStreamSafe(if (statusCode in 200..299) conn.inputStream else conn.errorStream)
            conn.disconnect()

            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (statusCode !in 200..299 || json == null) {
                val errMsg = json?.optString("error").orEmpty().ifBlank {
                    "Servidor de cobrança Asaas indisponível (HTTP $statusCode). Publique as Firebase Functions primeiro."
                }
                return@withContext Result.failure(IllegalStateException(errMsg))
            }

            val invoiceUrl = json.optString("invoiceUrl").trim()
            if (!invoiceUrl.startsWith("https://")) {
                return@withContext Result.failure(IllegalStateException("Link de pagamento Asaas inválido."))
            }

            Result.success(
                AsaasCheckoutResult(
                    invoiceUrl = invoiceUrl,
                    subscriptionId = json.optString("subscriptionId"),
                    environment = json.optString("environment", "SANDBOX"),
                    amountCents = json.optLong("amountCents", 4990L)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AdminBillingRepo", "createAsaasCheckout error", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Não foi possível conectar ao checkout Asaas."
                )
            )
        }
    }

    private fun readStreamSafe(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}
