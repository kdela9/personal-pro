package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Structured deep-link payload parsed from either an Android FCM background notification tap
 * (where Firebase delivers `data` keys directly as Intent extras) or an in-app/foreground
 * system notification posted by [PersonalProNotifications.showSystemNotification].
 */
data class PushNotificationPayload(
    val route: String = "",
    val notificationType: String = "",
    val workoutId: String = "",
    val workoutLogId: String = "",
    val studentId: String = "",
    val splitTab: String = ""
) {
    val hasTarget: Boolean
        get() = route.isNotBlank() ||
            workoutLogId.isNotBlank() ||
            workoutId.isNotBlank() ||
            notificationType.isNotBlank()

    val isCompletedWorkoutTarget: Boolean
        get() = route.startsWith("student/workout/completed", ignoreCase = true) ||
            workoutLogId.isNotBlank() ||
            notificationType.equals("WORKOUT_COMPLETED_STUDENT", ignoreCase = true) ||
            (notificationType.equals("WORKOUT_COMPLETED", ignoreCase = true) && !route.startsWith("coach/", ignoreCase = true))
}

/**
 * Real Android OS Notification Manager + Background Next-Training-Day Unlock Scheduler.
 *
 * Play Policy Compliant:
 * - Uses runtime POST_NOTIFICATIONS permission on Android 13+ (API 33+).
 * - Uses inexact AlarmManager.setAndAllowWhileIdle (no SCHEDULE_EXACT_ALARM needed).
 */
object PersonalProNotifications {
    const val CHANNEL_TRAINER = "personal_pro_trainer_alerts"
    const val CHANNEL_STUDENT = "personal_pro_student_alerts"
    const val CHANNEL_UPDATES = "personal_pro_app_updates"

    const val EXTRA_STUDENT_NAME = "extra_student_name"
    const val EXTRA_NEXT_SPLIT = "extra_next_split"
    const val EXTRA_NOTIFICATION_ROUTE = "extra_notification_route"
    const val EXTRA_NOTIFICATION_TYPE = "extra_notification_type"
    const val EXTRA_WORKOUT_ID = "extra_workout_id"
    const val EXTRA_WORKOUT_LOG_ID = "extra_workout_log_id"
    const val EXTRA_STUDENT_ID = "extra_student_id"
    const val EXTRA_SPLIT_TAB = "extra_split_tab"

    private const val PREFS_NAME = "personal_pro_notifications_prefs"
    private const val KEY_LAST_SCHEDULED_UNLOCK_MS = "last_scheduled_unlock_ms"
    private const val KEY_LAST_NOTIFIED_UPDATE_CODE = "last_notified_update_code"
    private const val UNLOCK_ALARM_REQUEST_CODE = 4401
    private const val UPDATE_NOTIFICATION_ID = 4900
    private const val TAG = "PersonalProNotif"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val trainerChannel = NotificationChannel(
            CHANNEL_TRAINER,
            "Alertas do Personal",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos em tempo real de treinos concluídos, novos alunos e avaliações físicas."
            enableVibration(true)
        }

        val studentChannel = NotificationChannel(
            CHANNEL_STUDENT,
            "Treinos & Liberação do Aluno",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos de treinos concluídos, novas fichas liberadas e desbloqueio automático do próximo dia de treino."
            enableVibration(true)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "Atualizações do Aplicativo",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Aviso quando uma nova versão do PERSONAL PRO estiver disponível para download no site."
            enableVibration(true)
        }

        manager.createNotificationChannel(trainerChannel)
        manager.createNotificationChannel(studentChannel)
        manager.createNotificationChannel(updatesChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Parses FCM background notification extras (raw keys such as `route`, `workoutId`,
     * `workoutLogId`, `logId`, `studentId`, `splitTab`, `type`) as well as local notification
     * `extra_*` keys and route query parameters.
     */
    fun extractPushPayload(intent: Intent?): PushNotificationPayload? {
        if (intent == null) return null
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null

        fun firstExtra(vararg keys: String): String {
            for (key in keys) {
                val value = intent.getStringExtra(key)?.trim()
                if (!value.isNullOrBlank()) return value
            }
            return ""
        }

        val rawRoute = firstExtra(EXTRA_NOTIFICATION_ROUTE, "route", "screen")
        val parsedUri = if (rawRoute.contains("?")) {
            runCatching { Uri.parse("https://personalpro.local/$rawRoute") }.getOrNull()
        } else {
            null
        }
        val baseRoute = rawRoute.substringBefore("?").trim()

        val notificationType = firstExtra(EXTRA_NOTIFICATION_TYPE, "type", "notificationType")
        val workoutLogId = firstExtra(EXTRA_WORKOUT_LOG_ID, "workoutLogId", "workout_log_id", "logId")
            .ifBlank { parsedUri?.getQueryParameter("logId").orEmpty().trim() }
        val workoutId = firstExtra(EXTRA_WORKOUT_ID, "workoutId", "workout_id")
            .ifBlank { parsedUri?.getQueryParameter("workoutId").orEmpty().trim() }
        val studentId = firstExtra(EXTRA_STUDENT_ID, "studentId", "student_id")
            .ifBlank { parsedUri?.getQueryParameter("studentId").orEmpty().trim() }
        val splitTab = firstExtra(EXTRA_SPLIT_TAB, "splitTab", "split_tab")
            .ifBlank { parsedUri?.getQueryParameter("splitTab").orEmpty().trim() }
            .uppercase()

        val payload = PushNotificationPayload(
            route = baseRoute,
            notificationType = notificationType,
            workoutId = workoutId,
            workoutLogId = workoutLogId,
            studentId = studentId,
            splitTab = splitTab
        )
        return payload.takeIf { it.hasTarget }
    }

    fun showSystemNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        route: String? = null,
        notificationType: String? = null,
        workoutId: String? = null,
        workoutLogId: String? = null,
        studentId: String? = null,
        splitTab: String? = null
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            // Unique action prevents Android PendingIntent coalescing across different workouts
            action = "com.example.action.OPEN_PUSH_$notificationId"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!route.isNullOrBlank()) {
                putExtra(EXTRA_NOTIFICATION_ROUTE, route.trim())
            }
            if (!notificationType.isNullOrBlank()) {
                putExtra(EXTRA_NOTIFICATION_TYPE, notificationType.trim())
            }
            if (!workoutId.isNullOrBlank()) {
                putExtra(EXTRA_WORKOUT_ID, workoutId.trim())
            }
            if (!workoutLogId.isNullOrBlank()) {
                putExtra(EXTRA_WORKOUT_LOG_ID, workoutLogId.trim())
            }
            if (!studentId.isNullOrBlank()) {
                putExtra(EXTRA_STUDENT_ID, studentId.trim())
            }
            if (!splitTab.isNullOrBlank()) {
                putExtra(EXTRA_SPLIT_TAB, splitTab.trim().uppercase())
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification permission missing when posting notification", se)
        } catch (e: Exception) {
            Log.w(TAG, "Failed posting notification", e)
        }
    }

    /**
     * Posts a native Android notification when a newer version of the app arrives.
     * Tapping the notification transfers the user directly to the official download website.
     */
    fun showUpdateAvailableNotification(
        context: Context,
        latestVersionCode: Int,
        latestVersionName: String,
        headline: String,
        siteUrl: String
    ) {
        if (!hasNotificationPermission(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_LAST_NOTIFIED_UPDATE_CODE, 0) >= latestVersionCode) return

        ensureChannels(context)
        val safeUrl = siteUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: "https://gen-lang-client-0440452948.web.app"
        val openSiteIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openSiteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Atualização disponível • PERSONAL PRO v$latestVersionName"
        val body = "${headline.ifBlank { "Nova versão disponível!" }} Toque aqui para abrir o site e atualizar."

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
            prefs.edit().putInt(KEY_LAST_NOTIFIED_UPDATE_CODE, latestVersionCode).apply()
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification permission missing when posting update notification", se)
        } catch (e: Exception) {
            Log.w(TAG, "Failed posting update notification", e)
        }
    }

    /**
     * Schedules an inexact background wake-up alert so when the student's next training day
     * arrives (07:30 AM or right at unlock time if later), Android delivers a native system
     * notification even if the app is completely closed!
     */
    fun scheduleNextTrainingDayAlert(
        context: Context,
        studentName: String,
        nextSplit: String,
        unlockMidnightMillis: Long
    ) {
        val now = System.currentTimeMillis()
        // Notify around 07:30 AM on the next training day (or unlock time if already past 07:30)
        val morningNotifyMillis = unlockMidnightMillis + (7L * 60L + 30L) * 60L * 1000L
        val triggerAtMillis = if (morningNotifyMillis > now + 60_000L) morningNotifyMillis else unlockMidnightMillis
        if (triggerAtMillis <= now + 30_000L) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastScheduled = prefs.getLong(KEY_LAST_SCHEDULED_UNLOCK_MS, 0L)
        if (lastScheduled == triggerAtMillis) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TrainingUnlockAlarmReceiver::class.java).apply {
            putExtra(EXTRA_STUDENT_NAME, studentName.ifBlank { "Atleta" })
            putExtra(EXTRA_NEXT_SPLIT, nextSplit.ifBlank { "A" })
        }
        val pi = PendingIntent.getBroadcast(
            context,
            UNLOCK_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            // Inexact alarm with Doze wakeup — requires ZERO exact alarm special permissions!
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            prefs.edit().putLong(KEY_LAST_SCHEDULED_UNLOCK_MS, triggerAtMillis).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Could not schedule next training day notification", e)
        }
    }

    fun cancelNextTrainingDayAlert(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TrainingUnlockAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            UNLOCK_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_SCHEDULED_UNLOCK_MS)
            .apply()
    }
}
