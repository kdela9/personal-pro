package com.example.messaging

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.data.OperationType
import com.example.data.RoleMode
import com.example.data.handleFirestoreError
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

/**
 * Manages Firebase Cloud Messaging (FCM) device registration tokens in Firestore
 * at `/users/{userId}/fcmTokens/{tokenId}` with strict owner-only rules parity.
 */
object FcmTokenManager {
    private const val TAG = "FcmTokenManager"
    private const val PREFS_NAME = "personal_pro_fcm_prefs"
    private const val KEY_LAST_TOKEN = "last_fcm_token"
    private const val KEY_SYNCED_UID = "synced_fcm_uid"

    fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "tok_${hex.take(24)}"
    }

    fun getCachedToken(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_TOKEN, "")
            .orEmpty()
    }

    fun isTokenSyncedForUser(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString(KEY_LAST_TOKEN, "").orEmpty()
        val syncedUid = prefs.getString(KEY_SYNCED_UID, "").orEmpty()
        return token.length >= 16 && syncedUid == userId
    }

    internal fun cacheRawToken(context: Context, token: String) {
        if (token.length < 16) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_TOKEN, token)
            .apply()
    }

    private fun deviceModelName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            manufacturer.isBlank() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        return combined.ifBlank { "Android Device" }.take(100)
    }

    suspend fun syncTokenToFirestore(
        context: Context,
        db: FirebaseFirestore,
        userId: String,
        roleMode: RoleMode,
        explicitToken: String? = null
    ): Result<String> {
        if (userId.isBlank()) {
            return Result.failure(IllegalStateException("Usuário não autenticado para registrar push FCM."))
        }
        var path = "users/$userId/fcmTokens"
        return try {
            val token = (explicitToken?.trim()?.takeIf { it.length in 16..512 })
                ?: FirebaseMessaging.getInstance().token.await().trim()
            if (token.length !in 16..512) {
                return Result.failure(IllegalArgumentException("Token FCM inválido."))
            }

            val docId = tokenDocId(token)
            val docRef = db.collection("users")
                .document(userId)
                .collection("fcmTokens")
                .document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "token" to token,
                        "platform" to "ANDROID",
                        "deviceName" to deviceModelName(),
                        "roleMode" to roleMode.name,
                        "enabled" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "token" to token,
                        "platform" to "ANDROID",
                        "deviceName" to deviceModelName(),
                        "roleMode" to roleMode.name,
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_TOKEN, token)
                .putString(KEY_SYNCED_UID, userId)
                .apply()

            Log.d(TAG, "FCM token synced at $path (${roleMode.name})")
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Log.w(TAG, "Failed to sync FCM token to Firestore", e)
            Result.failure(e)
        }
    }

    suspend fun unregisterCurrentToken(
        context: Context,
        db: FirebaseFirestore,
        userId: String
    ) {
        if (userId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        try {
            val token = prefs.getString(KEY_LAST_TOKEN, "")
                .orEmpty()
                .ifBlank {
                    runCatching { FirebaseMessaging.getInstance().token.await().trim() }.getOrDefault("")
                }
            if (token.length >= 16) {
                val docId = tokenDocId(token)
                db.collection("users")
                    .document(userId)
                    .collection("fcmTokens")
                    .document(docId)
                    .delete()
                    .await()
            }
            prefs.edit().remove(KEY_SYNCED_UID).apply()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unregister FCM token on sign-out", e)
        }
    }
}
