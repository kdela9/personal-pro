package com.example.messaging

import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.data.RoleMode
import com.example.util.PersonalProNotifications
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Receives real-time Firebase Cloud Messaging (FCM) push notifications for Personal Trainers
 * (completed student workouts, physical assessments, new invites) and Students (released workouts,
 * completed workout details, app updates) and keeps refreshed FCM device tokens synchronized in Firestore.
 */
class PersonalProMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM registration token received")
        FcmTokenManager.cacheRawToken(applicationContext, token)

        val currentUid = Firebase.auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) return

        serviceScope.launch {
            try {
                val databaseId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val hasStudentLink = runCatching {
                    db.collection("studentLinks").document(currentUid).get().await().exists()
                }.getOrDefault(false)
                val roleMode = if (hasStudentLink) {
                    RoleMode.STUDENT
                } else {
                    val profileSnap = runCatching {
                        db.collection("users").document(currentUid).get().await()
                    }.getOrNull()
                    RoleMode.fromRaw(profileSnap?.getString("roleMode"))
                }
                FcmTokenManager.syncTokenToFirestore(
                    context = applicationContext,
                    db = db,
                    userId = currentUid,
                    roleMode = roleMode,
                    explicitToken = token
                )
            } catch (e: Exception) {
                Log.w(TAG, "Error persisting refreshed FCM token", e)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data

        val type = data["type"].orEmpty().trim()
        val audience = (data["audience"] ?: data["targetRole"]).orEmpty().trim().uppercase()
        val studentName = data["studentName"].orEmpty().trim()
        val workoutTitle = data["workoutTitle"].orEmpty().trim()
        val workoutId = (data["workoutId"] ?: data["workout_id"]).orEmpty().trim()
        val workoutLogId = (data["workoutLogId"] ?: data["workout_log_id"] ?: data["logId"]).orEmpty().trim()
        val studentId = (data["studentId"] ?: data["student_id"]).orEmpty().trim()
        val splitTab = (data["splitTab"] ?: data["split_tab"]).orEmpty().trim().uppercase()
        val explicitRoute = data["route"].orEmpty().trim()

        if (type == "APP_UPDATE") {
            val versionCode = data["versionCode"]?.toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1)
            val versionName = data["versionName"].orEmpty().ifBlank { "nova versão" }
            val headline = data["body"]?.takeIf { it.isNotBlank() }
                ?: remoteMessage.notification?.body?.takeIf { it.isNotBlank() }
                ?: "Toque para abrir o site oficial e baixar a versão mais recente."
            val siteUrl = data["storeUrl"].orEmpty()
            PersonalProNotifications.showUpdateAvailableNotification(
                context = applicationContext,
                latestVersionCode = versionCode,
                latestVersionName = versionName,
                headline = headline,
                siteUrl = siteUrl
            )
            return
        }

        val isStudentMessage = audience == "STUDENT" ||
            data["channelId"] == PersonalProNotifications.CHANNEL_STUDENT ||
            explicitRoute.startsWith("student/", ignoreCase = true) ||
            type == "WORKOUT_RELEASED" ||
            type == "WORKOUT_COMPLETED_STUDENT"

        val channelId = when (data["channelId"]) {
            PersonalProNotifications.CHANNEL_STUDENT -> PersonalProNotifications.CHANNEL_STUDENT
            PersonalProNotifications.CHANNEL_TRAINER -> PersonalProNotifications.CHANNEL_TRAINER
            else -> if (isStudentMessage) {
                PersonalProNotifications.CHANNEL_STUDENT
            } else {
                PersonalProNotifications.CHANNEL_TRAINER
            }
        }

        val rawTitle = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title?.takeIf { it.isNotBlank() }
            ?: when {
                isStudentMessage && (type == "WORKOUT_COMPLETED" || type == "WORKOUT_COMPLETED_STUDENT" || workoutLogId.isNotBlank()) -> {
                    if (workoutTitle.isNotBlank()) "Treino Concluído! • $workoutTitle" else "Treino Concluído!"
                }
                type == "WORKOUT_COMPLETED" -> "Treino Concluído!"
                type == "WORKOUT_RELEASED" -> "Novo Treino Liberado!"
                type == "BIOMETRIC_ASSESSMENT" -> "Nova Avaliação Física!"
                else -> "PERSONAL PRO"
            }

        val title = if (!isStudentMessage && studentName.isNotBlank() && !rawTitle.contains(studentName, ignoreCase = true)) {
            "$rawTitle • $studentName"
        } else {
            rawTitle
        }

        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body?.takeIf { it.isNotBlank() }
            ?: if (isStudentMessage && workoutLogId.isNotBlank()) {
                "Toque para abrir o resumo completo, cargas e recordes do treino concluído."
            } else {
                "Abra o PERSONAL PRO para conferir os detalhes."
            }

        val route = explicitRoute.takeIf { it.isNotBlank() }
            ?: if (isStudentMessage) {
                when {
                    workoutLogId.isNotBlank() || type == "WORKOUT_COMPLETED" || type == "WORKOUT_COMPLETED_STUDENT" ->
                        "student/workout/completed"
                    else ->
                        "student/workout/active"
                }
            } else {
                "coach/notifications"
            }

        val notificationId = (
            data["notificationId"]
                ?: workoutLogId.takeIf { it.isNotBlank() }?.let { "wklog_$it" }
                ?: remoteMessage.messageId
                ?: "$route:$workoutId:$title"
            ).hashCode()

        PersonalProNotifications.showSystemNotification(
            context = applicationContext,
            channelId = channelId,
            notificationId = notificationId,
            title = title,
            body = body,
            route = route,
            notificationType = if (isStudentMessage && type == "WORKOUT_COMPLETED") "WORKOUT_COMPLETED_STUDENT" else type,
            workoutId = workoutId,
            workoutLogId = workoutLogId,
            studentId = studentId,
            splitTab = splitTab
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PersonalProFCM"
    }
}
