package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.RoleMode
import com.example.data.SessionStatus
import com.example.data.Student
import com.example.data.StudentStatus
import com.example.data.TrainerProfile
import com.example.data.TrainingSession
import com.example.data.WorkoutPlan
import com.example.ui.components.AuraEmptyStateCard
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.BiometricPerformanceCard
import com.example.ui.components.AiTextState
import com.example.ui.components.AuraAiInsightCard
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GymHeroBannerCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.appleSpringPress
import com.example.ui.components.formatBrlCents
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.InviteLinkUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tela 02 — /coach/dashboard (Dashboard do Personal)
 * Header executivo com faturamento mensal, alunos ativos, carrossel horizontal da agenda do dia,
 * fila de alunos aguardando liberação de ficha, carteira clicável e botão "+ Novo Aluno".
 */
@Composable
fun Screen02CoachDashboard(
    trainerUid: String,
    profile: TrainerProfile?,
    students: List<Student>,
    workouts: List<WorkoutPlan>,
    sessions: List<TrainingSession>,
    payments: List<PaymentRecord>,
    unreadNotificationsCount: Int,
    coachBriefingState: AiTextState,
    onRequestCoachBriefing: () -> Unit,
    onOpenNewStudent: () -> Unit,
    onOpenStudentProfile: (String) -> Unit,
    onOpenWorkoutBuilder: (studentId: String?) -> Unit,
    onOpenFinancial: () -> Unit,
    onOpenNotifications: () -> Unit,
    onAddSession: (TrainingSession) -> Unit,
    onToggleSessionStatus: (String, SessionStatus) -> Unit,
    onUpdateTrainerPhoto: (String) -> Unit,
    onOpenPersonalSite: () -> Unit = {},
    unreadChatCount: Int = 0,
    unreadChatByStudent: Map<String, Int> = emptyMap(),
    onOpenChatInbox: () -> Unit = {},
    onOpenStudentChat: (String) -> Unit = {},
    updateStatus: AppUpdateStatus = AppUpdateStatus(),
    onOpenAppUpdates: () -> Unit = {},
    isSuperAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onSignOut: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showTrainerPhotoDialog by remember { mutableStateOf(false) }
    val trainerCode = remember(trainerUid, profile?.displayName) {
        InviteLinkUtil.trainerCodeFor(trainerUid, profile?.displayName.orEmpty())
    }

    val activeStudentsCount = students.count { it.status == StudentStatus.ACTIVE.name }
    val waitingStudents = students.filter { !it.workoutReleased }
    val mrrCents = payments.filter { it.status == PaymentStatus.PAID.name }.sumOf { it.amountCents }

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Executive Trainer Header with Optional Editable Profile Photo
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuraProfileAvatar(
                        photoData = profile?.photoData,
                        displayName = profile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
                        size = 54.dp,
                        showEditBadge = true,
                        onClick = { showTrainerPhotoDialog = true },
                        modifier = Modifier.testTag("coach_profile_avatar")
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${profile?.studioName?.ifBlank { "PERSONAL PRO" } ?: "PERSONAL PRO"} • ID $trainerCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                HapticFeedback.tap(context)
                                onOpenChatInbox()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("dashboard_open_chat_inbox_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = "Chat Direto com Alunos",
                                tint = ChampagneGold
                            )
                        }
                        if (unreadChatCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ImperialGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadChatCount > 9) "9+" else unreadChatCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = OnPrimaryObsidian
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenPersonalSite()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("dashboard_open_website_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Site do App e Atualizações",
                            tint = ChampagneGold
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onSignOut()
                        },
                        modifier = Modifier
                            .testTag("dashboard_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sair da conta",
                            tint = TextSecondary
                        )
                    }
                }
            }

            // Exclusive SuperAdmin Master Control Card (visible ONLY for fpsdog166@gmail.com)
            if (isSuperAdmin) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(0)
                            .testTag("dashboard_open_admin_panel_card"),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        specularSheen = true,
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            HapticFeedback.setComplete(context)
                            onOpenAdminPanel()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ImperialGold.copy(alpha = 0.20f))
                                    .border(1.dp, VipGoldBorderBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Painel Admin Master",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Painel Admin Master",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold
                                )
                                Text(
                                    text = "Limpar contas de teste, liberar Personais sem plano (VIP) e ativar Asaas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Signature Luxury Gym Studio Hero Banner
            item {
                val releasedPlansCount = workouts.count { !it.templateFlag && it.released }
                GymHeroBannerCard(
                    eyebrow = "Centro de Performance • ID $trainerCode",
                    title = if (waitingStudents.isNotEmpty()) {
                        "${waitingStudents.size} aluno(s) aguardando ficha"
                    } else {
                        "Studio pronto para alta intensidade"
                    },
                    subtitle = "Gerencie treinos individuais, cargas e recebimentos Pix em tempo real.",
                    statusBadge = "STUDIO ATIVO",
                    isPositiveStatus = waitingStudents.isEmpty(),
                    stats = listOf(
                        "$activeStudentsCount" to "Atletas Ativos",
                        "$releasedPlansCount" to "Fichas Ativas",
                        "${sessions.size}" to "Sessões Hoje"
                    ),
                    onClick = onOpenNewStudent,
                    modifier = Modifier.appleEntrance(1)
                )
            }

            // Executive KPI Cards: Faturamento Mensal + Alunos Ativos
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(1),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BiometricPerformanceCard(
                        label = "Faturamento Mensal",
                        value = formatBrlCents(mrrCents),
                        badgeText = "PIX & RECEBÍVEIS",
                        badgePositive = true,
                        compact = true,
                        onClick = onOpenFinancial,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("dashboard_mrr_card")
                    )
                    BiometricPerformanceCard(
                        label = "Alunos Ativos",
                        value = "$activeStudentsCount",
                        unit = "/ ${students.size}",
                        badgeText = if (waitingStudents.isEmpty()) "EM DIA" else "${waitingStudents.size} PEND.",
                        badgePositive = waitingStudents.isEmpty(),
                        compact = true,
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("dashboard_active_students_card")
                    )
                }
            }

            // Executive AI Briefing Card (Firebase AI Logic — Gemini 3.8 Flash)
            item {
                AuraAiInsightCard(
                    badgeLabel = "COPILOT EXECUTIVO • GEMINI IA",
                    title = "Prioridades do Personal Hoje",
                    subtitle = "Analisa sua carteira, liberações pendentes, agenda do dia e cobranças Pix para sugerir ações imediatas.",
                    actionLabel = "Gerar Briefing Executivo (IA)",
                    state = coachBriefingState,
                    onGenerate = onRequestCoachBriefing,
                    modifier = Modifier.appleEntrance(2),
                    buttonTag = "dashboard_ai_briefing_button"
                )
            }

            // Primary Quick Actions: "+ Novo Aluno" & "Prescrever Treino"
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldFlowButton(
                        text = "+ Novo Aluno",
                        icon = Icons.Filled.PersonAdd,
                        onClick = onOpenNewStudent,
                        modifier = Modifier.weight(1f),
                        tag = "dashboard_new_student_cta"
                    )
                    LiquidGlassButton(
                        text = "Montar Treino",
                        icon = Icons.Filled.FitnessCenter,
                        onClick = { onOpenWorkoutBuilder(null) },
                        modifier = Modifier.weight(1f),
                        tag = "dashboard_new_workout_cta"
                    )
                }
            }

            // In-App Update Center & Synced Website Quick Bar
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_app_update_card"),
                    cornerRadius = 18.dp,
                    fillColor = if (updateStatus.isUpdateAvailable) AmberWarning.copy(alpha = 0.12f) else GlassLow,
                    borderBrush = if (updateStatus.isUpdateAvailable) VipGoldBorderBrush else SpecularRimBrush,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = {
                        HapticFeedback.tap(context)
                        onOpenAppUpdates()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (updateStatus.isUpdateAvailable) AmberWarning.copy(alpha = 0.22f)
                                    else ImperialGold.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = "Atualizações do app",
                                tint = if (updateStatus.isUpdateAvailable) AmberWarning else ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (updateStatus.isUpdateAvailable) {
                                    "Nova Atualização v${updateStatus.latestVersionName} Disponível"
                                } else {
                                    "PERSONAL PRO v${updateStatus.installedVersionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (updateStatus.isUpdateAvailable) {
                                    "Toque para ver as novidades e baixar a atualização."
                                } else {
                                    "Verificar atualizações no app • Sincronizado com o site"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        VipGoldBadge(
                            label = if (updateStatus.isUpdateAvailable) "ATUALIZAR" else "v${updateStatus.installedVersionName}"
                        )
                    }
                }
            }

            // Horizontal Carousel: Agenda de Treinos do Dia
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AGENDA DO DIA",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "Sessões Presenciais & Online",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                                .clickable {
                                    HapticFeedback.tap(context)
                                    showScheduleDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("dashboard_add_session_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Agendar", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }

                    if (sessions.isEmpty()) {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(16.dp),
                            onClick = { showScheduleDialog = true }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Nenhuma sessão agendada hoje", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Toque para incluir um horário no carrossel do dia.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("dashboard_agenda_carousel")
                        ) {
                            items(sessions, key = { it.id }) { session ->
                                val completed = session.status == SessionStatus.COMPLETED.name
                                LiquidGlassCard(
                                    modifier = Modifier.width(230.dp),
                                    cornerRadius = 20.dp,
                                    fillColor = GlassLow,
                                    borderBrush = if (completed) SpecularRimBrush else VipGoldBorderBrush,
                                    contentPadding = PaddingValues(16.dp),
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        onToggleSessionStatus(
                                            session.id,
                                            if (completed) SessionStatus.SCHEDULED else SessionStatus.COMPLETED
                                        )
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = session.timeSlot,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ChampagneGold
                                            )
                                        }
                                        PulsatingStatusPill(
                                            label = if (completed) "FEITO" else "HOJE",
                                            isPositive = true
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = session.studentName.ifBlank { "Aluno" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${session.title} • ${session.location}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Queue: Alunos Aguardando Liberação de Ficha
            if (waitingStudents.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LockClock, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "AGUARDANDO LIBERAÇÃO DE TREINO (${waitingStudents.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning
                            )
                        }
                        waitingStudents.forEach { st ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                borderBrush = VipGoldBorderBrush,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = st.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Objetivo: ${st.goal} • App bloqueado na Tela 08",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ImperialGold.copy(alpha = 0.2f))
                                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                                            .clickable {
                                                HapticFeedback.tap(context)
                                                onOpenWorkoutBuilder(st.id)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Liberar Ficha",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChampagneGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Student Roster Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CARTEIRA DE ALUNOS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text("Alunos, Evolução & Prontuário", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    if (unreadNotificationsCount > 0) {
                        VipGoldBadge(label = "$unreadNotificationsCount ALERTAS")
                    }
                }
            }

            if (students.isEmpty()) {
                item {
                    AuraEmptyStateCard(
                        icon = Icons.Filled.PersonAdd,
                        title = "Convide seu primeiro aluno",
                        description = "Gere um convite gratuito para o aluno se cadastrar sozinho. Depois que ele entrar, escolha o preço da mensalidade e monte a ficha de treino.",
                        ctaText = "Gerar Link de Convite",
                        onCtaClick = onOpenNewStudent
                    )
                }
            } else {
                items(students, key = { it.id }) { student ->
                    val studentWorkoutsCount = workouts.count { !it.templateFlag && it.studentId == student.id && it.released }
                    val needsPricing = student.monthlyFeeCents <= 0L
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(2)
                            .testTag("student_card_${student.id}"),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(16.dp),
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenStudentProfile(student.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuraProfileAvatar(
                                photoData = student.photoData,
                                displayName = student.fullName,
                                size = 44.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (needsPricing) {
                                        "${student.goal} • ${student.weeklyFrequency}x/sem • Preço a definir"
                                    } else {
                                        "${student.goal} • ${student.weeklyFrequency}x/sem • ${formatBrlCents(student.monthlyFeeCents)}/mês"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (needsPricing) AmberWarning else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            PulsatingStatusPill(
                                label = when {
                                    needsPricing -> "DEFINIR PREÇO"
                                    student.workoutReleased -> "LIBERADO"
                                    else -> "AGUARDANDO"
                                },
                                isPositive = student.workoutReleased && !needsPricing
                            )
                        }

                        if (student.injuryAlerts.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonAlert.copy(alpha = 0.12f))
                                    .border(1.dp, CrimsonBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Alerta articular",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = student.injuryAlerts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAlert,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        val studentUnreadChat = unreadChatByStudent[student.id] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Código: ${student.inviteToken.ifBlank { "PENDENTE" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$studentWorkoutsCount fichas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (studentUnreadChat > 0) ImperialGold.copy(alpha = 0.22f)
                                            else GlassMedium
                                        )
                                        .border(
                                            1.dp,
                                            if (studentUnreadChat > 0) VipGoldBorderBrush else SpecularRimBrush,
                                            RoundedCornerShape(999.dp)
                                        )
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            onOpenStudentChat(student.id)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("student_card_chat_${student.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forum,
                                        contentDescription = "Abrir chat com ${student.fullName}",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (studentUnreadChat > 0) "Chat ($studentUnreadChat)" else "Chat",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (studentUnreadChat > 0) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (studentUnreadChat > 0) ChampagneGold else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        AddQuickSessionDialog(
            students = students,
            onDismiss = { showScheduleDialog = false },
            onSave = { session ->
                onAddSession(session)
                showScheduleDialog = false
            }
        )
    }

    if (showTrainerPhotoDialog) {
        ProfilePhotoPickerDialog(
            title = "Foto de Perfil do Personal",
            displayName = profile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
            currentPhotoData = profile?.photoData,
            onDismiss = { showTrainerPhotoDialog = false },
            onPhotoSelected = { encoded -> onUpdateTrainerPhoto(encoded) },
            onRemovePhoto = { onUpdateTrainerPhoto("") }
        )
    }
}

@Composable
private fun AddQuickSessionDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSave: (TrainingSession) -> Unit
) {
    var studentName by remember { mutableStateOf(students.firstOrNull()?.fullName.orEmpty()) }
    var title by remember { mutableStateOf("Treino A — Hipertrofia") }
    var timeSlot by remember { mutableStateOf("08:00") }
    var location by remember { mutableStateOf("Studio Aura") }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Agendar Treino de Hoje") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = "Aluno",
                    placeholder = "Nome do aluno"
                )
                ObsidianTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Sessão / Ficha",
                    placeholder = "Ex: Treino A — Peito e Tríceps"
                )
                ObsidianTextField(
                    value = timeSlot,
                    onValueChange = { timeSlot = it },
                    label = "Horário",
                    placeholder = "08:00"
                )
                ObsidianTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Local",
                    placeholder = "Studio Aura / Online"
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = studentName.isNotBlank() && title.isNotBlank(),
                onClick = {
                    val matched = students.firstOrNull { it.fullName.equals(studentName.trim(), ignoreCase = true) }
                    onSave(
                        TrainingSession(
                            studentName = studentName.trim(),
                            studentId = matched?.id.orEmpty(),
                            title = title.trim(),
                            dayKey = todayKey,
                            timeSlot = timeSlot.trim().ifBlank { "08:00" },
                            location = location.trim().ifBlank { "Studio Aura" },
                            status = SessionStatus.SCHEDULED.name
                        )
                    )
                }
            ) {
                Text("Salvar", color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
