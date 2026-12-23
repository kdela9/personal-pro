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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.InviteTicket
import com.example.data.Student
import com.example.data.TrainerProfile
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.viewmodel.InviteLookupState

/**
 * Tela 11 — /invite/[token] (Ativação de Convite do Aluno)
 * Aberta pelo código/link exclusivo enviado pelo Personal.
 * O próprio aluno preenche: foto (opcional), nome, objetivo, treinos/semana e lesões (opcional).
 */
@Composable
fun Screen11Invite(
    token: String,
    currentUserId: String,
    trainerProfile: TrainerProfile?,
    matchedStudent: Student?,
    inviteLookupState: InviteLookupState = InviteLookupState.Idle,
    onBack: () -> Unit,
    onActivate: (
        token: String,
        studentName: String,
        goal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        existingStudentId: String?,
        photoData: String
    ) -> Unit,
    onRedeemExternalInvite: (
        ticket: InviteTicket,
        studentName: String,
        goal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        photoData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val externalTicket = (inviteLookupState as? InviteLookupState.Found)?.ticket
    val isExternalAccountRedeem = externalTicket != null && externalTicket.trainerUid != currentUserId
    val isOwnTrainerInvite = externalTicket != null && externalTicket.trainerUid == currentUserId
    val isClaimedByAnother = externalTicket != null &&
        externalTicket.claimedByUid.isNotBlank() &&
        externalTicket.claimedByUid != currentUserId

    val safeToken = token.ifBlank { externalTicket?.token ?: matchedStudent?.inviteToken?.ifBlank { "CONVITE-ALUNO" } ?: "CONVITE-ALUNO" }
    val goals = remember { listOf("Hipertrofia", "Ganho de Massa", "Emagrecimento", "Performance") }
    val frequencyOptions = remember { listOf(2L, 3L, 4L, 5L, 6L, 7L) }

    val resolvedTrainerName = externalTicket?.trainerName?.ifBlank { null }
        ?: trainerProfile?.displayName?.ifBlank { "Personal Trainer" }
        ?: "Personal Trainer"
    val resolvedTrainerSpecialty = externalTicket?.trainerSpecialty?.ifBlank { null }
        ?: trainerProfile?.specialty?.ifBlank { "Alta Performance & Hipertrofia" }
        ?: "Alta Performance & Hipertrofia"
    val resolvedTrainerPhoto = externalTicket?.trainerPhotoData?.ifBlank { null }
        ?: trainerProfile?.photoData

    val initialName = externalTicket?.studentName?.ifBlank { null } ?: matchedStudent?.fullName.orEmpty()
    val initialGoal = externalTicket?.goal?.ifBlank { null } ?: matchedStudent?.goal.orEmpty()

    var studentName by remember(matchedStudent?.id, externalTicket?.token) { mutableStateOf(initialName) }
    var studentPhotoData by remember(matchedStudent?.id) { mutableStateOf(matchedStudent?.photoData.orEmpty()) }
    var showPhotoDialog by remember { mutableStateOf(false) }
    var selectedGoalIndex by remember(matchedStudent?.id, externalTicket?.token) {
        val idx = goals.indexOfFirst { it.equals(initialGoal, ignoreCase = true) }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    var selectedWeeklyFrequency by remember(matchedStudent?.id) {
        mutableStateOf((matchedStudent?.weeklyFrequency ?: 4L).coerceIn(2L, 7L))
    }
    var injuryAlerts by remember(matchedStudent?.id) {
        mutableStateOf(matchedStudent?.injuryAlerts.orEmpty())
    }
    var activating by remember { mutableStateOf(false) }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuraTopBar(
                title = "Convite do Personal",
                subtitle = "Acesso 100% Gratuito",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Exclusive Trainer Invitation Card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
                    cornerRadius = 24.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VipGoldBadge(label = "CONVITE EXCLUSIVO")
                        PulsatingStatusPill(label = "GRATUITO", isPositive = true)
                    }

                    Spacer(Modifier.height(16.dp))

                    if (inviteLookupState is InviteLookupState.Loading) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Validando convite do Personal...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    } else if (inviteLookupState is InviteLookupState.NotFound && matchedStudent == null) {
                        Text(
                            text = "Código \"$safeToken\" não encontrado. Verifique o código ou peça ao seu Personal Trainer para gerar um novo convite.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning
                        )
                        Spacer(Modifier.height(8.dp))
                    } else if (isClaimedByAnother) {
                        Text(
                            text = "Este convite já foi vinculado a outra conta Google. Solicite um novo código ao seu Personal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuraProfileAvatar(
                            photoData = resolvedTrainerPhoto,
                            displayName = resolvedTrainerName,
                            size = 64.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = resolvedTrainerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verificado",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = resolvedTrainerSpecialty,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Código vinculado: $safeToken",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldActive.copy(alpha = 0.10f))
                            .border(1.dp, EmeraldActive.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            tint = EmeraldActive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Você nunca paga assinatura pelo app PERSONAL PRO. Seu treinador liberou seu acesso gratuitamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                // Student Self-Registration Form (Name, Optional Photo, Goal, Weekly Frequency, Optional Injuries)
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(1),
                    cornerRadius = 24.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Text(
                        text = "SEU PERFIL DE ALUNO",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Preencha suas informações para que seu Personal monte sua periodização sob medida",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuraProfileAvatar(
                            photoData = studentPhotoData,
                            displayName = studentName.ifBlank { "Aluno" },
                            size = 58.dp,
                            showEditBadge = true,
                            onClick = { showPhotoDialog = true },
                            modifier = Modifier.testTag("invite_student_avatar_picker")
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (studentPhotoData.isBlank()) "Foto de Perfil (Opcional)" else "Foto Selecionada",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Toque no avatar para escolher da galeria ou deixe sem foto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    ObsidianTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = "Seu Nome Completo",
                        placeholder = "Ex: Lucas Andrade",
                        leadingIcon = Icons.Filled.Person,
                        tag = "invite_name_input"
                    )

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "SEU OBJETIVO PRINCIPAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (rowStart in listOf(0, 2)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (idx in rowStart until rowStart + 2) {
                                    val selected = selectedGoalIndex == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassMedium)
                                            .border(
                                                1.dp,
                                                if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                HapticFeedback.tap(context)
                                                selectedGoalIndex = idx
                                            }
                                            .padding(vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = goals[idx],
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) ChampagneGold else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "QUANTOS DIAS VOCÊ TREINA POR SEMANA?",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        frequencyOptions.forEach { freq ->
                            val selected = selectedWeeklyFrequency == freq
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassMedium)
                                    .border(
                                        1.dp,
                                        if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        selectedWeeklyFrequency = freq
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${freq}x",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ChampagneGold else TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    ObsidianTextField(
                        value = injuryAlerts,
                        onValueChange = { injuryAlerts = it },
                        label = "Lesões ou Restrições Articulares (Opcional)",
                        placeholder = "Ex: Dor no joelho direito, hérnia lombar...",
                        leadingIcon = Icons.Filled.MedicalServices,
                        singleLine = false,
                        maxLines = 3,
                        tag = "invite_injuries_input"
                    )

                    Spacer(Modifier.height(22.dp))
                    if (isOwnTrainerInvite) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ImperialGold.copy(alpha = 0.14f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Você está conectado na sua conta de Personal Trainer. Envie este link para seu aluno abrir na conta Google dele.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        GoldFlowButton(
                            text = "Voltar ao Painel do Personal",
                            icon = Icons.Filled.CheckCircle,
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "invite_own_trainer_back_button"
                        )
                    } else {
                        val canActivate = studentName.isNotBlank() &&
                            !isClaimedByAnother &&
                            inviteLookupState !is InviteLookupState.Loading &&
                            isExternalAccountRedeem &&
                            externalTicket != null

                        GoldFlowButton(
                            text = "Conectar com ${resolvedTrainerName.substringBefore(" ")}",
                            icon = Icons.Filled.CheckCircle,
                            loading = activating,
                            enabled = canActivate,
                            onClick = {
                                val ticket = externalTicket ?: return@GoldFlowButton
                                activating = true
                                HapticFeedback.workoutComplete(context)
                                onRedeemExternalInvite(
                                    ticket,
                                    studentName.trim(),
                                    goals[selectedGoalIndex],
                                    selectedWeeklyFrequency,
                                    injuryAlerts.trim(),
                                    studentPhotoData
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "invite_activate_button"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPhotoDialog) {
        ProfilePhotoPickerDialog(
            title = "Sua Foto de Perfil (Opcional)",
            displayName = studentName.ifBlank { "Aluno" },
            currentPhotoData = studentPhotoData,
            onDismiss = { showPhotoDialog = false },
            onPhotoSelected = { studentPhotoData = it },
            onRemovePhoto = { studentPhotoData = "" }
        )
    }
}
