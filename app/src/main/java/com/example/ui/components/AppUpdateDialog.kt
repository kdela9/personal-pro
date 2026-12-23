package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppReleaseCatalog
import com.example.data.AppUpdateStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.PersonalProNotifications

/**
 * Prominent top notification banner shown automatically ONLY when a newer app version arrives.
 * Tapping anywhere on the notification immediately transfers the user to the official download website.
 */
@Composable
fun AppUpdateNotificationBanner(
    updateStatus: AppUpdateStatus,
    modifier: Modifier = Modifier
) {
    if (!updateStatus.isUpdateAvailable) return
    val context = LocalContext.current

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_update_notification_banner"),
        cornerRadius = 18.dp,
        fillColor = AmberWarning.copy(alpha = 0.16f),
        borderBrush = VipGoldBorderBrush,
        specularSheen = true,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = {
            HapticFeedback.setComplete(context)
            AppReleaseCatalog.openOfficialUpdatePage(context, updateStatus)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AmberWarning.copy(alpha = 0.24f))
                    .border(1.dp, VipGoldBorderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Nova atualização disponível",
                    tint = LightGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Atualização v${updateStatus.latestVersionName} disponível!",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = "Toque aqui para abrir o site oficial e atualizar agora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold
                )
            }
            VipGoldBadge(label = "ATUALIZAR")
        }
    }
}

/**
 * In-App Update Center Dialog ("Atualizações do App").
 * Opens the official download website in the browser when an update is tapped.
 */
@Composable
fun AppUpdateCenterDialog(
    updateStatus: AppUpdateStatus,
    onCheckNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(GraphiteElevated)
                .border(1.2.dp, VipGoldBorderBrush, RoundedCornerShape(28.dp))
                .padding(20.dp)
                .testTag("app_update_center_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.18f))
                                .border(1.dp, VipGoldBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = LightGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ATUALIZAÇÕES DO APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "PERSONAL PRO v${updateStatus.installedVersionName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("app_update_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar atualizações", tint = TextSecondary)
                    }
                }

                // Current vs Latest status pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (updateStatus.isUpdateAvailable) AmberWarning.copy(alpha = 0.14f)
                            else EmeraldActive.copy(alpha = 0.12f)
                        )
                        .border(
                            1.dp,
                            if (updateStatus.isUpdateAvailable) AmberWarning.copy(alpha = 0.45f)
                            else EmeraldActive.copy(alpha = 0.40f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (updateStatus.isChecking) {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (updateStatus.isUpdateAvailable) Icons.Filled.Download else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (updateStatus.isUpdateAvailable) AmberWarning else EmeraldActive,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                updateStatus.isChecking -> "Verificando servidor de atualizações..."
                                updateStatus.isUpdateAvailable -> "Nova versão v${updateStatus.latestVersionName} disponível!"
                                else -> "Você está na versão mais recente (v${updateStatus.installedVersionName})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (updateStatus.isUpdateAvailable) {
                                "Toque em Atualizar Agora para ir direto ao site oficial e baixar a nova versão."
                            } else {
                                "Versão ${updateStatus.installedVersionName} (Build ${updateStatus.installedVersionCode}) instalada."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Latest Release Changelog Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassMedium)
                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VipGoldBadge(label = "NOVIDADES v${updateStatus.latestVersionName}")
                        Text(
                            text = updateStatus.releaseDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = updateStatus.headline,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = LightGold
                    )
                    updateStatus.highlights.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (updateStatus.isUpdateAvailable) {
                        GoldFlowButton(
                            text = "Atualizar Agora (v${updateStatus.latestVersionName})",
                            icon = Icons.Filled.Download,
                            onClick = {
                                HapticFeedback.setComplete(context)
                                AppReleaseCatalog.openOfficialUpdatePage(context, updateStatus)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "app_update_download_button"
                        )
                    }

                    LiquidGlassButton(
                        text = if (updateStatus.isChecking) "Buscando..." else "Verificar Atualizações",
                        icon = Icons.Filled.Refresh,
                        onClick = {
                            HapticFeedback.tap(context)
                            onCheckNow()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "app_update_check_now_button"
                    )
                }
            }
        }
    }
}

/**
 * Reusable Android 13+ System Notification permission prompt card.
 * Shows active status when granted, or 1-tap runtime permission request when needed.
 */
@Composable
fun SystemNotificationPermissionCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(PersonalProNotifications.hasNotificationPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        granted = isGranted
        if (isGranted) {
            PersonalProNotifications.ensureChannels(context)
            HapticFeedback.setComplete(context)
        }
    }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        fillColor = if (granted) EmeraldActive.copy(alpha = 0.08f) else GlassLow,
        borderBrush = if (granted) SpecularRimBrush else VipGoldBorderBrush,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (granted) EmeraldActive.copy(alpha = 0.16f) else ImperialGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = if (granted) EmeraldActive else ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (granted) "Alertas no Celular Ativados ✓" else title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = if (granted) {
                        "Você receberá avisos na barra de notificações do Android mesmo com o app em segundo plano."
                    } else {
                        description
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ImperialGold.copy(alpha = 0.22f))
                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                        .clickable {
                            HapticFeedback.tap(context)
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("enable_system_notifications_btn")
                ) {
                    Text(
                        text = "Ativar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LightGold
                    )
                }
            }
        }
    }
}
