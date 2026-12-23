package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentRecord
import com.example.data.Student
import com.example.data.TrainerProfile
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GymTelemetryEqualizer
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.appleFloatingLevitation
import com.example.ui.components.appleSpecularSheen
import com.example.ui.components.formatBrlCents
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
import com.example.util.PixPayloadGenerator
import com.example.util.PixQrCodeCard

/**
 * Tela 08 — /student/waiting (Aguardando Liberação do Treino)
 * Tela de bloqueio elegante exibida quando o Personal ainda não liberou nenhuma ficha oficial.
 * Exibe foto do treinador e aviso oficial, mantendo acesso liberado a Hábitos/Copilot e Evolução.
 */
@Composable
fun Screen08StudentWaiting(
    trainerProfile: TrainerProfile?,
    activeStudent: Student?,
    onUpdateStudentPhoto: (studentId: String, photoData: String) -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenEvolution: () -> Unit,
    pendingPayment: PaymentRecord? = null,
    onSignOut: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var showStudentPhotoDialog by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "lockPulse")
    val lockScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "lockScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 114.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar with Optional Editable Student Avatar + Role Switch pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeStudent != null) {
                        AuraProfileAvatar(
                            photoData = activeStudent.photoData,
                            displayName = activeStudent.fullName,
                            size = 44.dp,
                            showEditBadge = true,
                            onClick = { showStudentPhotoDialog = true },
                            modifier = Modifier.testTag("student_waiting_avatar")
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        Text("ÁREA DO ALUNO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(activeStudent?.fullName?.ifBlank { "Meu Treino" } ?: "Meu Treino", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    }
                }
                IconButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair", tint = TextSecondary)
                }
            }

            if (pendingPayment != null && !trainerProfile?.pixKey.isNullOrBlank()) {
                StudentPendingPixBanner(
                    payment = pendingPayment,
                    trainerProfile = trainerProfile!!
                )
            }

            Spacer(Modifier.height(6.dp))

            // Sculpted 3D Olympic Plate + Golden Lock Telemetry Emblem
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .appleFloatingLevitation(amplitudeDp = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .scale(lockScale)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.16f))
                        .border(1.8.dp, VipGoldBorderBrush, CircleShape)
                        .appleSpecularSheen(enabled = true, durationMillis = 2800),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gym_plate_emblem_1795541406041),
                        contentDescription = "Periodização em construção",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GraphiteElevated)
                        .border(1.5.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockClock,
                        contentDescription = "Aguardando liberação",
                        tint = LightGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GymTelemetryEqualizer(barCount = 4, maxHeight = 14.dp)
                VipGoldBadge(label = "PERIODIZAÇÃO EM CONSTRUÇÃO")
            }

            Text(
                text = "Aguardando Liberação",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            // Official Trainer Card with exact business-rule copy
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleEntrance(2)
                    .testTag("student_waiting_lock_card"),
                cornerRadius = 24.dp,
                fillColor = GlassLow,
                borderBrush = VipGoldBorderBrush,
                specularSheen = true,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AuraProfileAvatar(
                        photoData = trainerProfile?.photoData,
                        displayName = trainerProfile?.displayName?.ifBlank { "Coach Personal Pro" } ?: "Coach Personal Pro",
                        size = 62.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        PulsatingStatusPill(label = "PERSONAL CONECTADO", isPositive = true)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = trainerProfile?.displayName?.ifBlank { "Coach Personal Pro" } ?: "Coach Personal Pro",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = trainerProfile?.cref?.ifBlank { "CREF Verificado" } ?: "CREF Verificado",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Seu Personal está montando sua periodização personalizada. Você receberá um alerta assim que for liberado.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Por segurança clínica, nenhum treino é liberado automaticamente sem a aprovação técnica do seu treinador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // While waiting, student can track daily habits / Copilot or check Evolution
            GoldFlowButton(
                text = "Abrir Copilot de Hábitos & Água",
                icon = Icons.Filled.AutoAwesome,
                onClick = onOpenCopilot,
                modifier = Modifier.fillMaxWidth(),
                tag = "waiting_open_copilot_button"
            )
            LiquidGlassButton(
                text = "Ver Minha Evolução Física",
                icon = Icons.Filled.ShowChart,
                onClick = onOpenEvolution,
                modifier = Modifier.fillMaxWidth(),
                tag = "waiting_open_evolution_button"
            )
        }
    }

    if (showStudentPhotoDialog && activeStudent != null) {
        ProfilePhotoPickerDialog(
            title = "Sua Foto de Perfil",
            displayName = activeStudent.fullName,
            currentPhotoData = activeStudent.photoData,
            onDismiss = { showStudentPhotoDialog = false },
            onPhotoSelected = { encoded -> onUpdateStudentPhoto(activeStudent.id, encoded) },
            onRemovePhoto = { onUpdateStudentPhoto(activeStudent.id, "") }
        )
    }
}

/**
 * Reusable Liquid Gold banner + Scannable Pix QR Code modal shown in the Student area
 * whenever the student has a pending consultancy fee and their Personal configured a Pix key.
 */
@Composable
fun StudentPendingPixBanner(
    payment: PaymentRecord,
    trainerProfile: TrainerProfile,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showPixDialog by remember { mutableStateOf(false) }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_pending_pix_banner"),
        cornerRadius = 20.dp,
        fillColor = ImperialGold.copy(alpha = 0.12f),
        borderBrush = VipGoldBorderBrush,
        specularSheen = true,
        contentPadding = PaddingValues(14.dp),
        onClick = {
            HapticFeedback.tap(context)
            showPixDialog = true
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.22f))
                        .border(1.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "MENSALIDADE PENDENTE • ${formatBrlCents(payment.amountCents)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampagneGold
                    )
                    Text(
                        text = "Vencimento ${payment.dueDateLabel} • Toque para pagar via Pix",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }

    if (showPixDialog) {
        val recipient = trainerProfile.pixRecipientName.ifBlank { trainerProfile.displayName.ifBlank { "Personal Trainer" } }
        val brCode = remember(payment, trainerProfile.pixKey, recipient) {
            PixPayloadGenerator.generateBrCode(
                pixKey = trainerProfile.pixKey,
                recipientName = recipient,
                amountCents = payment.amountCents,
                txId = "PP${payment.id.take(10).uppercase()}"
            )
        }
        var copied by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPixDialog = false },
            containerColor = GraphiteElevated,
            titleContentColor = TextPrimary,
            title = { Text("Pagar Mensalidade via Pix") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Consultoria com $recipient • ${formatBrlCents(payment.amountCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PixQrCodeCard(
                        payload = brCode,
                        size = 196.dp,
                        modifier = Modifier.testTag("student_pix_qr_code")
                    )
                    Text(
                        text = "Escaneie no app do seu banco ou copie o código Pix Copia e Cola:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassMedium)
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(brCode, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    if (copied) {
                        Text("Pix Copia e Cola copiado!", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                    }
                    LiquidGlassButton(
                        text = "Copiar Pix Copia e Cola",
                        icon = Icons.Filled.ContentCopy,
                        onClick = {
                            clipboard.setText(AnnotatedString(brCode))
                            HapticFeedback.setComplete(context)
                            copied = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "student_copy_pix_code"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPixDialog = false }) {
                    Text("Fechar", color = ChampagneGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
