package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires a real Android notification on the student's next scheduled training day,
 * even when PERSONAL PRO is closed in the background.
 */
class TrainingUnlockAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val studentName = intent?.getStringExtra(PersonalProNotifications.EXTRA_STUDENT_NAME)
            ?.substringBefore(" ")
            ?.takeIf { it.isNotBlank() }
            ?: "Atleta"
        val nextSplit = intent?.getStringExtra(PersonalProNotifications.EXTRA_NEXT_SPLIT)
            ?.takeIf { it.isNotBlank() }
            ?: "A"

        PersonalProNotifications.showSystemNotification(
            context = context,
            channelId = PersonalProNotifications.CHANNEL_STUDENT,
            notificationId = 9001,
            title = "Treino de Hoje Liberado! • Ficha $nextSplit",
            body = "Bom dia, $studentName! Seu período de descanso terminou e a Ficha $nextSplit já está desbloqueada no PERSONAL PRO.",
            route = "student/workout/active",
            notificationType = "WORKOUT_RELEASED",
            splitTab = nextSplit
        )
    }
}
