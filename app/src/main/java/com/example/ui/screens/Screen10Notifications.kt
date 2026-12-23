package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoachNotification
import com.example.data.NotificationType
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.SystemNotificationPermissionCard
import com.example.ui.components.appleEntrance
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Tela 10 — /coach/notifications (Central de Notificações)
 * Feed funcional em tempo real de atividades dos alunos: início e conclusão de treinos com RPE,
 * ativações de convite, liberações de fichas e confirmações de Pix — com filtros e "Marcar todas como lidas".
 */
@Composable
fun Screen10Notifications(
    notifications: List<CoachNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    contentPadding: PaddingValues,
    fcmPushSynced: Boolean = false,
    onResyncFcmToken: () -> Unit = {}
) {
    val context = LocalContext.current
    var filterIndex by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("dd/MM • HH:mm", Locale("pt", "BR")) }

    val unreadIds = remember(notifications) {
        notifications.filter { !it.readFlag }.map { it.id }
    }
    val filteredNotifications = remember(notifications, filterIndex) {
        when (filterIndex) {
            1 -> notifications.filter {
                val t = NotificationType.fromRaw(it.type)
                t == NotificationType.WORKOUT_STARTED || t == NotificationType.WORKOUT_COMPLETED || t == NotificationType.WORKOUT_RELEASED
            }
            2 -> notifications.filter {
                val t = NotificationType.fromRaw(it.type)
                t == NotificationType.BIOMETRIC_ASSESSMENT || t == NotificationType.AI_ASSESSMENT
            }
            3 -> notifications.filter { NotificationType.fromRaw(it.type) == NotificationType.PIX_RECEIVED }
            else -> notifications
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AuraTopBar(
                    title = "Notificações",
                    subtitle = "Atualizações em Tempo Real"
                )
            }

            // Live Summary + Mark All Read Bar
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            PulsatingStatusPill(
                                label = if (unreadIds.isEmpty()) "TUDO EM DIA" else "${unreadIds.size} NÃO LIDAS",
                                isPositive = unreadIds.isEmpty()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Central de Avisos do Personal",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Receba push FCM em segundo plano quando alunos concluírem treinos, enviarem avaliações físicas/IA ou confirmarem Pix.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (fcmPushSynced) EmeraldActive.copy(alpha = 0.12f)
                                else ImperialGold.copy(alpha = 0.10f)
                            )
                            .border(
                                1.dp,
                                if (fcmPushSynced) EmeraldActive.copy(alpha = 0.35f) else ChampagneGold.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                HapticFeedback.tap(context)
                                onResyncFcmToken()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("notifications_sync_fcm_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (fcmPushSynced) Icons.Filled.CloudDone else Icons.Filled.Sync,
                                contentDescription = null,
                                tint = if (fcmPushSynced) EmeraldActive else ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (fcmPushSynced) {
                                    "Push FCM conectado neste aparelho"
                                } else {
                                    "Sincronizar aparelho para Push FCM"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (fcmPushSynced) EmeraldActive else ChampagneGold
                            )
                        }
                        Text(
                            text = if (fcmPushSynced) "Revalidar" else "Conectar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }

                    if (unreadIds.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ImperialGold.copy(alpha = 0.14f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticFeedback.setComplete(context)
                                    onMarkAllRead(unreadIds)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("notifications_mark_all_read"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Marcar todas como lidas (${unreadIds.size})", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        }
                    }
                }
            }

            // Real Android System Tray Notification Permission Card
            item {
                SystemNotificationPermissionCard(
                    title = "Ativar Notificações Push no Celular",
                    description = "Receba alertas push via Firebase Cloud Messaging quando seus alunos concluírem um treino ou enviarem uma avaliação física.",
                    modifier = Modifier.appleEntrance(1)
                )
            }

            // Category Filters
            item {
                GlassSegmentedSwitch(
                    options = listOf("Todas", "Treinos", "Avaliações", "Pix"),
                    selectedIndex = filterIndex,
                    onSelect = {
                        HapticFeedback.tap(context)
                        filterIndex = it
                    },
                    modifier = Modifier
                        .appleEntrance(1)
                        .testTag("notifications_filter_switch")
                )
            }

            if (filteredNotifications.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(2),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = ChampagneGold)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Nenhuma notificação nesta categoria",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Quando seus alunos concluírem treinos, enviarem avaliações físicas/IA ou você confirmar Pix, os avisos aparecerão aqui automaticamente.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(filteredNotifications, key = { _, n -> n.id }) { idx, notif ->
                    val type = NotificationType.fromRaw(notif.type)
                    val (icon, tint) = when (type) {
                        NotificationType.CHECKIN -> Icons.Filled.CheckCircle to EmeraldActive
                        NotificationType.WORKOUT_STARTED -> Icons.Filled.PlayArrow to ChampagneGold
                        NotificationType.WORKOUT_COMPLETED -> Icons.Filled.CheckCircle to EmeraldActive
                        NotificationType.PIX_RECEIVED -> Icons.Filled.AttachMoney to LightGold
                        NotificationType.INVITE_ACTIVATED -> Icons.Filled.PersonAdd to ChampagneGold
                        NotificationType.WORKOUT_RELEASED -> Icons.Filled.Publish to ImperialGold
                        NotificationType.BIOMETRIC_ASSESSMENT -> Icons.Filled.MonitorWeight to EmeraldActive
                        NotificationType.AI_ASSESSMENT -> Icons.Filled.AutoAwesome to LightGold
                        NotificationType.DIRECT_MESSAGE -> Icons.Filled.Forum to ChampagneGold
                        NotificationType.MEAL_PLAN_RELEASED -> Icons.Filled.Restaurant to ChampagneGold
                    }
                    val timeLabel = notif.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Agora"

                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(index = (idx + 2).coerceAtMost(8)),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        borderBrush = if (!notif.readFlag) VipGoldBorderBrush else SpecularRimBrush,
                        specularSheen = !notif.readFlag,
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            if (!notif.readFlag) {
                                HapticFeedback.tap(context)
                                onMarkRead(notif.id)
                            }
                        }
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.14f))
                                    .border(1.dp, tint.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = type.label, tint = tint, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (!notif.readFlag) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!notif.readFlag) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(AmberWarning)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${type.label.uppercase()} • ${notif.studentName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tint
                                    )
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
