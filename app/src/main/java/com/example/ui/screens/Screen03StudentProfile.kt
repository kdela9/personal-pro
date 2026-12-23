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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BiometricAssessment
import com.example.data.HabitDailyLog
import com.example.data.MealPlan
import com.example.data.SleepQuality
import com.example.data.Student
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.ui.components.ActiveWorkoutTile
import com.example.ui.components.AiTextState
import com.example.ui.components.AuraAiInsightCard
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraProgressRing
import com.example.ui.components.AuraTopBar
import com.example.ui.components.BarbellPlateCalculatorDialog
import com.example.ui.components.BiometricPerformanceCard
import com.example.ui.components.CoachNutritionSummaryCard
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.GoldEvolutionAreaChart
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.StrengthProgressionSection
import com.example.ui.components.appleEntrance
import com.example.ui.components.decodeAvatarBytes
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
import com.example.util.StrengthProgressionEngine
import com.example.util.WorkoutScheduleEngine
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Tela 03 — /coach/student/[id] (Gestão, Prontuário, Treinos Individuais & Evolução do Aluno)
 * - Avatar somente leitura (apenas o próprio aluno preenche/altera sua foto).
 * - Mensalidade individual editável (preço fixo padrão ou valor exclusivo deste aluno).
 * - Aba 1 ("Prontuário & Treinos"): alertas articulares, IA clínica, link exclusivo e fichas individuais.
 * - Aba 2 ("Evolução & O Que Fez"): progresso semanal, fichas feitas vs não feitas, histórico com RPE/feedback e bioimpedância.
 */
@Composable
fun Screen03StudentProfile(
    trainerUid: String,
    trainerName: String,
    defaultMonthlyFeeCents: Long,
    student: Student?,
    workouts: List<WorkoutPlan>,
    workoutLogs: List<WorkoutLog>,
    assessments: List<BiometricAssessment>,
    habits: List<HabitDailyLog> = emptyList(),
    clinicalInsightState: AiTextState,
    onRequestClinicalInsight: (Student, List<WorkoutLog>) -> Unit,
    onEnsureInvitePublished: (Student) -> Unit = {},
    onBack: () -> Unit,
    onPrescribeWorkout: (studentId: String, splitTab: String?) -> Unit,
    onEditWorkout: (workoutId: String, studentId: String) -> Unit,
    onOpenStudentWebPortal: (coachCode: String, token: String, trainerName: String) -> Unit = { _, _, _ -> },
    onUpdateInjuryAlerts: (studentId: String, alerts: String) -> Unit,
    onUpdateStudentFee: (studentId: String, monthlyFeeCents: Long, studentName: String, createPendingCharge: Boolean) -> Unit,
    unreadChatCount: Int = 0,
    onOpenDirectChat: (studentId: String) -> Unit = {},
    mealPlan: MealPlan? = null,
    onOpenMealPlanEditor: (studentId: String) -> Unit = {},
    onDeleteStudent: (studentId: String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val dateFormat = remember { SimpleDateFormat("dd/MM • HH:mm", Locale("pt", "BR")) }
    var sectionTabIndex by remember { mutableIntStateOf(0) } // 0 = Prontuário & Treinos, 1 = Evolução & O Que Fez
    var showInjuryDialog by remember { mutableStateOf(false) }
    var showFeeDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var plateCalcRequest by remember { mutableStateOf<Pair<Double, String?>?>(null) }

    LaunchedEffect(student?.id, student?.inviteToken) {
        if (student != null && student.inviteToken.isNotBlank()) {
            onEnsureInvitePublished(student)
        }
    }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuraTopBar(
                title = student?.fullName ?: "Perfil do Aluno",
                subtitle = "Gestão Individual & Evolução",
                onBack = onBack
            )

            if (student == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aluno não encontrado.", color = TextSecondary)
                }
                return@ObsidianCanvasBackground
            }

            // Strictly isolated per-student datasets (excluding trainer private templates), sorted A -> E!
            val studentWorkouts = remember(workouts, student.id, student.fullName) {
                workouts
                    .filter { !it.templateFlag && it.studentId == student.id }
                    .sortedBy { wk ->
                        val idx = WorkoutScheduleEngine.SPLIT_ORDER.indexOf(wk.splitTab.uppercase())
                        if (idx >= 0) idx else 99
                    }
            }
            val studentLogs = remember(workoutLogs, student.id, student.fullName) {
                workoutLogs.filter {
                    (it.studentId.isNotBlank() && it.studentId == student.id) ||
                        (it.studentId.isBlank() && it.studentName.equals(student.fullName, ignoreCase = true))
                }
            }
            val studentAssessments = remember(assessments, student.id, student.fullName) {
                assessments.filter {
                    (it.studentId.isNotBlank() && it.studentId == student.id) ||
                        it.studentName.equals(student.fullName, ignoreCase = true)
                }
            }
            val studentLatestHabit = remember(habits, student.id) {
                habits.firstOrNull { it.studentId == student.id }
            }
            val strengthAnalytics = remember(studentLogs) {
                StrengthProgressionEngine.analyzeStudentStrength(studentLogs)
            }
            val beforePhotoBytes = remember(student.beforePhotoData) { decodeAvatarBytes(student.beforePhotoData) }
            val afterPhotoBytes = remember(student.afterPhotoData) { decodeAvatarBytes(student.afterPhotoData) }

            val weeklyTarget = student.weeklyFrequency.toInt().coerceAtLeast(1)
            val completedThisWeek = studentLogs.size.coerceAtMost(weeklyTarget)
            val weekProgress = (completedThisWeek.toFloat() / weeklyTarget.toFloat()).coerceIn(0f, 1f)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Read-Only Student Identity Card (only the student sets/edits their own photo)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuraProfileAvatar(
                                photoData = student.photoData,
                                displayName = student.fullName,
                                size = 62.dp,
                                showEditBadge = false,
                                modifier = Modifier.testTag("student_detail_avatar")
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.fullName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(
                                    text = "Objetivo: ${student.goal} • ${student.weeklyFrequency}x/semana",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = if (student.inviteActivated) "Cadastro ativado pelo aluno" else "Aguardando aluno ativar o link",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (student.inviteActivated) EmeraldActive else AmberWarning
                                )
                            }
                        }
                    }
                }

                // Direct 1-on-1 Chat CTA Card
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(0)
                            .testTag("student_profile_direct_chat_card"),
                        cornerRadius = 18.dp,
                        fillColor = if (unreadChatCount > 0) ImperialGold.copy(alpha = 0.14f) else GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        specularSheen = unreadChatCount > 0,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenDirectChat(student.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(ImperialGold.copy(alpha = 0.18f))
                                        .border(1.dp, VipGoldBorderBrush, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forum,
                                        contentDescription = "Chat direto com aluno",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Chat Direto com ${student.fullName.substringBefore(" ")}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (unreadChatCount > 0) {
                                            "$unreadChatCount nova(s) mensagem(ns) aguardando resposta"
                                        } else {
                                            "Envie orientações, fotos de execução/refeições e tire dúvidas em tempo real"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (unreadChatCount > 0) ChampagneGold else TextSecondary
                                    )
                                }
                            }
                            if (unreadChatCount > 0) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(ImperialGold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadChatCount > 9) "9+" else unreadChatCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = OnPrimaryObsidian
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Switcher: Prontuário & Treinos vs Evolução & O Que Fez
                item {
                    GlassSegmentedSwitch(
                        options = listOf("Prontuário & Treinos", "Evolução & O Que Fez"),
                        selectedIndex = sectionTabIndex,
                        onSelect = {
                            HapticFeedback.tap(context)
                            sectionTabIndex = it
                        },
                        modifier = Modifier
                            .appleEntrance(1)
                            .testTag("student_profile_section_tabs")
                    )
                }

                if (sectionTabIndex == 0) {
                    // --- TAB 0: PLANO ALIMENTAR, PRONTUÁRIO, PREÇO, LINK & TREINOS INDIVIDUAIS ---
                    item {
                        CoachNutritionSummaryCard(
                            studentName = student.fullName,
                            mealPlan = mealPlan,
                            todayHabit = studentLatestHabit,
                            onOpenEditor = { onOpenMealPlanEditor(student.id) },
                            modifier = Modifier.appleEntrance(1)
                        )
                    }

                    item {
                        val hasAlert = student.injuryAlerts.isNotBlank()
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(1),
                            cornerRadius = 22.dp,
                            fillColor = if (hasAlert) CrimsonAlert.copy(alpha = 0.14f) else GlassLow,
                            borderBrush = if (hasAlert) {
                                Brush.linearGradient(listOf(CrimsonAlert, CrimsonBorder))
                            } else {
                                VipGoldBorderBrush
                            },
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (hasAlert) Icons.Filled.Warning else Icons.Filled.MedicalServices,
                                        contentDescription = "Alerta clínico",
                                        tint = if (hasAlert) CrimsonAlert else EmeraldActive,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (hasAlert) "ALERTA ARTICULAR / CLÍNICO" else "PRONTUÁRIO CLÍNICO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (hasAlert) CrimsonAlert else EmeraldActive
                                    )
                                }
                                IconButton(onClick = { showInjuryDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Editar alertas clínicos",
                                        tint = if (hasAlert) CrimsonAlert else ChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (hasAlert) {
                                    student.injuryAlerts
                                } else {
                                    "Sem restrições articulares cadastradas. Toque no lápis para registrar lesões."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (hasAlert) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (hasAlert) TextPrimary else TextSecondary
                            )
                        }
                    }

                    // AI Clinical & Load Progression Card
                    item {
                        AuraAiInsightCard(
                            badgeLabel = "ANÁLISE CLÍNICA & PROGRESSÃO • IA",
                            title = "Auxílio Técnico para ${student.fullName.substringBefore(" ")}",
                            subtitle = "Cruza objetivo (${student.goal}), lesões, frequência e histórico de RPE/cargas deste aluno.",
                            actionLabel = "Analisar Aluno com IA",
                            state = clinicalInsightState,
                            onGenerate = { onRequestClinicalInsight(student, studentLogs) },
                            modifier = Modifier.appleEntrance(2),
                            buttonTag = "student_profile_ai_clinical_button"
                        )
                    }

                    // Frequency + Editable Monthly Fee KPIs
                    item {
                        val needsPricing = student.monthlyFeeCents <= 0L
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (needsPricing) {
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_define_fee_banner"),
                                    cornerRadius = 18.dp,
                                    fillColor = ImperialGold.copy(alpha = 0.14f),
                                    borderBrush = VipGoldBorderBrush,
                                    specularSheen = true,
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        showFeeDialog = true
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "PREÇO AINDA NÃO DEFINIDO",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ChampagneGold
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${student.fullName.substringBefore(" ")} acabou de se cadastrar. Toque para escolher a mensalidade.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Filled.AttachMoney,
                                            contentDescription = "Definir preço",
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BiometricPerformanceCard(
                                    label = "Treinos Feitos",
                                    value = "${studentLogs.size}",
                                    unit = "sessões",
                                    badgeText = "${student.weeklyFrequency}x / SEM",
                                    badgePositive = studentLogs.isNotEmpty(),
                                    compact = true,
                                    onClick = { sectionTabIndex = 1 },
                                    modifier = Modifier.weight(1f)
                                )
                                BiometricPerformanceCard(
                                    label = if (needsPricing) "Mensalidade (Toque p/ definir)" else "Mensalidade (Toque p/ editar)",
                                    value = if (needsPricing) "A definir" else formatBrlCents(student.monthlyFeeCents),
                                    badgeText = when {
                                        needsPricing -> "ESCOLHER PREÇO"
                                        student.monthlyFeeCents == defaultMonthlyFeeCents -> "PREÇO FIXO"
                                        else -> "PERSONALIZADO"
                                    },
                                    badgePositive = !needsPricing,
                                    compact = true,
                                    onClick = { showFeeDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("student_edit_fee_card")
                                )
                            }
                        }
                    }

                    // Exclusive Invite Link Card
                    item {
                        val coachCode = remember(trainerUid, trainerName) {
                            InviteLinkUtil.trainerCodeFor(trainerUid, trainerName)
                        }
                        val token = remember(student.id, student.inviteToken, trainerUid, trainerName) {
                            InviteLinkUtil.normalizeToken(student.inviteToken, trainerUid, trainerName)
                        }
                        val inviteUrl = remember(token, trainerUid, trainerName) {
                            InviteLinkUtil.buildInviteUrl(token, trainerUid, trainerName)
                        }
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            onOpenStudentWebPortal(coachCode, token, trainerName)
                                        }
                                ) {
                                    Text("SITE EXCLUSIVO DO ALUNO (GRATUITO)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(inviteUrl, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(inviteUrl))
                                        HapticFeedback.setComplete(context)
                                        copiedFeedback = true
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar link", tint = ChampagneGold)
                                }
                                IconButton(
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        InviteLinkUtil.shareInviteLink(
                                            context = context,
                                            trainerName = trainerName,
                                            studentName = student.fullName,
                                            token = token,
                                            trainerUid = trainerUid
                                        )
                                    }
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Compartilhar link", tint = ChampagneGold)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LiquidGlassButton(
                                text = if (copiedFeedback) "Link Copiado! Abrir Site do Aluno" else "Abrir Site de Convite do Aluno",
                                icon = Icons.Filled.Language,
                                onClick = { onOpenStudentWebPortal(coachCode, token, trainerName) },
                                modifier = Modifier.fillMaxWidth(),
                                tag = "student_profile_open_invite"
                            )
                        }
                    }

                    // Primary CTA: Prescribe New Workout specifically for this student
                    item {
                        GoldFlowButton(
                            text = "Prescrever Treino Exclusivo p/ ${student.fullName.substringBefore(" ")}",
                            icon = Icons.Filled.FitnessCenter,
                            onClick = { onPrescribeWorkout(student.id, null) },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "student_profile_prescribe_cta"
                        )
                    }

                    // Prescribed Workouts strictly for THIS student (A..E visual strip + list)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DIVISÃO DE TREINOS A–E (${studentWorkouts.size}/5 FICHAS)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkoutScheduleEngine.SPLIT_ORDER.forEach { tab ->
                                    val wk = studentWorkouts.firstOrNull { it.splitTab.equals(tab, ignoreCase = true) }
                                    val statusText = when {
                                        wk?.released == true -> "✓ Ativa"
                                        wk != null -> "• Salva"
                                        else -> "+"
                                    }
                                    val tint = when {
                                        wk?.released == true -> EmeraldActive
                                        wk != null -> ChampagneGold
                                        else -> TextSecondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (wk?.released == true) EmeraldActive.copy(alpha = 0.12f) else GlassLow)
                                            .border(
                                                1.dp,
                                                if (wk != null) VipGoldBorderBrush else SpecularRimBrush,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                HapticFeedback.tap(context)
                                                if (wk != null) onEditWorkout(wk.id, student.id)
                                                else onPrescribeWorkout(student.id, tab)
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$tab $statusText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (studentWorkouts.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = "Nenhuma ficha montada para ${student.fullName} ainda. Cada aluno recebe apenas suas próprias fichas individuais.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(studentWorkouts, key = { it.id }) { wk ->
                            ActiveWorkoutTile(
                                title = "Ficha ${wk.splitTab} • ${wk.title}",
                                subtitle = "${wk.muscleGroup} • ${wk.parsedExercises().size} exercícios",
                                metaLine = if (wk.released) {
                                    "LIBERADA • Feita ${wk.completedCount}x • RPE Alvo ${wk.rpeTarget}"
                                } else {
                                    "RASCUNHO (Ainda não liberada ao aluno)"
                                },
                                onClick = { onEditWorkout(wk.id, student.id) }
                            )
                        }
                    }

                    // Remove student action
                    item {
                        Spacer(Modifier.height(4.dp))
                        LiquidGlassButton(
                            text = "Remover Aluno",
                            icon = Icons.Filled.DeleteOutline,
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "student_profile_delete_button"
                        )
                    }
                } else {
                    // --- TAB 1: EVOLUÇÃO & O QUE O ALUNO FEZ / NÃO FEZ ---
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(1),
                            cornerRadius = 22.dp,
                            fillColor = GlassLow,
                            borderBrush = VipGoldBorderBrush,
                            specularSheen = true,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AuraProgressRing(
                                    progress = weekProgress,
                                    centerLabel = "$completedThisWeek/$weeklyTarget",
                                    subLabel = "META SEM.",
                                    ringSize = 92.dp
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    PulsatingStatusPill(
                                        label = if (completedThisWeek >= weeklyTarget) "META SEMANAL BATIDA" else "EM ANDAMENTO",
                                        isPositive = completedThisWeek >= weeklyTarget
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text("Acompanhamento de Execução", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "${student.fullName} concluiu ${studentLogs.size} treino(s) registrado(s) e tem ${studentWorkouts.count { it.released }} ficha(s) liberada(s).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Per-Student Daily Habits Card (Hydration & Sleep)
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(2),
                            cornerRadius = 20.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = "HÁBITOS DIÁRIOS DO ALUNO (ÁGUA, SONO & DIETA)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(10.dp))
                            if (studentLatestHabit == null) {
                                Text(
                                    text = "${student.fullName.substringBefore(" ")} ainda não registrou água, sono ou refeições hoje no Copilot.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                val waterPct = ((studentLatestHabit.waterMl * 100L) / studentLatestHabit.waterGoalMl.coerceAtLeast(1L)).coerceIn(0L, 100L)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("${studentLatestHabit.waterMl}ml", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            Text("Meta ${studentLatestHabit.waterGoalMl}ml ($waterPct%)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("${"%.1f".format(studentLatestHabit.sleepHours)}h sono", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            Text(SleepQuality.fromRaw(studentLatestHabit.sleepQuality).label, style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                        }
                                    }
                                }
                                if (mealPlan != null || studentLatestHabit.completedMealIds.isNotEmpty()) {
                                    val totalMeals = mealPlan?.parsedMeals()?.size ?: studentLatestHabit.completedMealIds.size
                                    val doneMeals = studentLatestHabit.completedMealIds.size
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Dieta hoje: $doneMeals/$totalMeals refeições marcadas",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${studentLatestHabit.consumedCalories} kcal • P:${studentLatestHabit.consumedProteinG}g • C:${studentLatestHabit.consumedCarbsG}g • G:${studentLatestHabit.consumedFatG}g",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Persisted Before & After Transformation Photos uploaded by Student
                    if (beforePhotoBytes != null || afterPhotoBytes != null) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleEntrance(2),
                                cornerRadius = 20.dp,
                                fillColor = GlassLow,
                                borderBrush = VipGoldBorderBrush,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = "FOTOS DE EVOLUÇÃO (ANTES & DEPOIS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.8f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (beforePhotoBytes != null) {
                                            AsyncImage(
                                                model = beforePhotoBytes,
                                                contentDescription = "Foto Antes do aluno",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text("Sem foto Antes", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        Text(
                                            text = "ANTES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(GraphiteElevated.copy(alpha = 0.85f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.8f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (afterPhotoBytes != null) {
                                            AsyncImage(
                                                model = afterPhotoBytes,
                                                contentDescription = "Foto Depois do aluno",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text("Sem foto Depois", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        Text(
                                            text = "DEPOIS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(GraphiteElevated.copy(alpha = 0.85f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // AI Vision Physique Characteristics & Training Guidance synced from Student's photo evaluation
                    if (student.aiPhysiqueProfile.isNotBlank() || student.aiCoachGuidance.isNotBlank()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleEntrance(2),
                                cornerRadius = 22.dp,
                                fillColor = ImperialGold.copy(alpha = 0.08f),
                                borderBrush = VipGoldBorderBrush,
                                specularSheen = true,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "AVALIAÇÃO FÍSICA POR IA VISION (FOTOS DO ALUNO)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChampagneGold
                                    )
                                }
                                if (student.aiPhysiqueProfile.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(student.aiPhysiqueProfile, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                if (student.aiStrengths.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("PONTOS FORTES", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                    Text(student.aiStrengths, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (student.aiImprovements.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("PONTOS A DESENVOLVER", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                    Text(student.aiImprovements, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (student.aiCoachGuidance.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("SUGESTÃO DA IA P/ MONTAGEM DE TREINO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(student.aiCoachGuidance, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }

                    // Strength Progression, Personal Records (PRs) & Barbell Plate Calculator
                    item {
                        StrengthProgressionSection(
                            analytics = strengthAnalytics,
                            title = "Cargas & Recordes de ${student.fullName.substringBefore(" ")}",
                            onOpenPlateCalculator = { weightKg, exName ->
                                plateCalcRequest = weightKg to exName
                            },
                            modifier = Modifier.appleEntrance(2)
                        )
                    }

                    // Checklist: What the Student DID vs DID NOT DO across prescribed plans
                    item {
                        Text(
                            text = "STATUS DAS FICHAS PRESCRITAS (FEITO vs PENDENTE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }

                    if (studentWorkouts.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = "Nenhuma ficha prescrita ainda para acompanhar execução.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(studentWorkouts, key = { "exec_${it.id}" }) { wk ->
                            val wasDone = wk.completedCount > 0L
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleEntrance(2),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                borderBrush = if (wasDone) {
                                    Brush.linearGradient(listOf(EmeraldActive.copy(alpha = 0.6f), SpecularRimBrush.let { EmeraldActive.copy(alpha = 0.25f) }))
                                } else {
                                    VipGoldBorderBrush
                                },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (wasDone) EmeraldActive.copy(alpha = 0.16f) else AmberWarning.copy(alpha = 0.16f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (wasDone) Icons.Filled.CheckCircle else Icons.Filled.HourglassEmpty,
                                            contentDescription = null,
                                            tint = if (wasDone) EmeraldActive else AmberWarning,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Ficha ${wk.splitTab} • ${wk.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = when {
                                                !wk.released -> "Rascunho — ainda não liberada ao aluno"
                                                wasDone -> "FEITO ${wk.completedCount}x pelo aluno"
                                                else -> "NÃO FEITO AINDA — liberada e aguardando execução"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (wasDone) EmeraldActive else AmberWarning
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Workout Execution History (with Borg RPE & Feedback)
                    item {
                        Text(
                            text = "HISTÓRICO DE TREINOS CONCLUÍDOS (${studentLogs.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }

                    if (studentLogs.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = "O aluno ainda não concluiu nenhum treino registrado. Assim que ele finalizar uma sessão, o volume total (kg), duração, escala Borg RPE e feedback aparecerão aqui.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(studentLogs, key = { it.id }) { log ->
                            val dateStr = log.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Recente"
                            val exEntries = remember(log.id, log.exerciseLogs) { log.parsedExerciseLogs() }
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleEntrance(3),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                borderBrush = if (log.prCount > 0L) VipGoldBorderBrush else SpecularRimBrush,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.workoutTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (log.prCount > 0L) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(ImperialGold)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.EmojiEvents,
                                                    contentDescription = "Recordes batidos",
                                                    tint = OnPrimaryObsidian,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "${log.prCount} PR",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                    color = OnPrimaryObsidian
                                                )
                                            }
                                        }
                                        Text(
                                            text = "RPE ${log.rpeAchieved}/10",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (log.rpeAchieved >= 9) CrimsonAlert else ChampagneGold
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$dateStr • ${"%.0f".format(log.totalVolumeKg)} kg • ${log.durationMinutes} min • ${log.completedSets} séries",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldActive
                                )
                                if (exEntries.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    exEntries.take(4).forEach { entry ->
                                        Text(
                                            text = "• ${entry.name}: ${StrengthProgressionEngine.formatKg(entry.weightKg)}kg × ${entry.reps} (${entry.setsCompleted}x)" +
                                                if (entry.prAchieved) " 🏆 PR" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.prAchieved) ChampagneGold else TextSecondary
                                        )
                                    }
                                }
                                if (log.studentFeedback.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Feedback do aluno: \"${log.studentFeedback}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Biometric Evolution for THIS Student
                    item {
                        Text(
                            text = "EVOLUÇÃO BIOMÉTRICA (${studentAssessments.size} AVALIAÇÕES)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }

                    if (studentAssessments.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Text(
                                    text = "Nenhuma avaliação biométrica registrada ainda para ${student.fullName}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        val latestBio = studentAssessments.first()
                        val orderedAsc = studentAssessments.reversed()
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BiometricPerformanceCard(
                                    label = "Peso Atual",
                                    value = if (latestBio.weightKg > 0) "%.1f".format(latestBio.weightKg) else "--",
                                    unit = "kg",
                                    badgeText = if (latestBio.source == "AI_VISION") "IA VISION" else "MANUAL",
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                                BiometricPerformanceCard(
                                    label = "% Gordura",
                                    value = if (latestBio.bodyFatPercent > 0) "%.1f".format(latestBio.bodyFatPercent) else "--",
                                    unit = "%",
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                                BiometricPerformanceCard(
                                    label = "Massa Magra",
                                    value = if (latestBio.leanMassKg > 0) "%.1f".format(latestBio.leanMassKg) else "--",
                                    unit = "kg",
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (latestBio.aiGainsAndLosses.isNotBlank()) {
                            item {
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 18.dp,
                                    fillColor = GlassLow,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Text("GANHOS & PERDAS (COMPARATIVO IA)", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                    Spacer(Modifier.height(4.dp))
                                    Text(latestBio.aiGainsAndLosses, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                        if (orderedAsc.count { it.leanMassKg > 0 } >= 2) {
                            item {
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 20.dp,
                                    fillColor = GlassLow,
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Text("CURVA DE MASSA MAGRA (KG)", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                    Spacer(Modifier.height(10.dp))
                                    GoldEvolutionAreaChart(
                                        points = orderedAsc.filter { it.leanMassKg > 0 }.mapIndexed { idx, a -> "Av ${idx + 1}" to a.leanMassKg.toFloat() },
                                        height = 128.dp
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(18.dp)) }
            }

            if (showInjuryDialog) {
                var draft by remember { mutableStateOf(student.injuryAlerts) }
                AlertDialog(
                    onDismissRequest = { showInjuryDialog = false },
                    containerColor = GraphiteElevated,
                    titleContentColor = TextPrimary,
                    title = { Text("Prontuário & Alertas Articulares") },
                    text = {
                        ObsidianTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = "Lesões / Restrições",
                            placeholder = "Ex: Condromalácia Grau 2 • Evitar impacto",
                            singleLine = false,
                            maxLines = 4
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            onUpdateInjuryAlerts(student.id, draft)
                            showInjuryDialog = false
                        }) {
                            Text("Salvar", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showInjuryDialog = false }) {
                            Text("Cancelar", color = TextSecondary)
                        }
                    }
                )
            }

            if (showFeeDialog) {
                var useFixed by remember {
                    mutableStateOf(student.monthlyFeeCents <= 0L || student.monthlyFeeCents == defaultMonthlyFeeCents)
                }
                var customReais by remember {
                    val base = if (student.monthlyFeeCents > 0L) student.monthlyFeeCents else defaultMonthlyFeeCents
                    mutableStateOf("%.0f".format(base / 100.0))
                }
                var createCharge by remember { mutableStateOf(student.monthlyFeeCents <= 0L) }
                AlertDialog(
                    onDismissRequest = { showFeeDialog = false },
                    containerColor = GraphiteElevated,
                    titleContentColor = TextPrimary,
                    title = { Text("Mensalidade de ${student.fullName.substringBefore(" ")}") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassSegmentedSwitch(
                                options = listOf("Preço Fixo", "Valor Diferente"),
                                selectedIndex = if (useFixed) 0 else 1,
                                onSelect = {
                                    useFixed = it == 0
                                    if (useFixed) customReais = "%.0f".format(defaultMonthlyFeeCents / 100.0)
                                }
                            )
                            if (useFixed) {
                                Text(
                                    text = "Usando seu preço fixo padrão: ${formatBrlCents(defaultMonthlyFeeCents)}/mês.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                            } else {
                                ObsidianTextField(
                                    value = customReais,
                                    onValueChange = { customReais = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = "Valor exclusivo deste aluno (R$)",
                                    leadingIcon = Icons.Filled.AttachMoney,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (createCharge) ImperialGold.copy(alpha = 0.16f) else GlassMedium)
                                    .border(
                                        1.dp,
                                        if (createCharge) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        createCharge = !createCharge
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (createCharge) ChampagneGold else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Gerar cobrança Pix pendente no Financeiro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (createCharge) TextPrimary else TextSecondary
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val newCents = if (useFixed) {
                                defaultMonthlyFeeCents
                            } else {
                                ((customReais.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0L)
                            }
                            onUpdateStudentFee(student.id, newCents, student.fullName, createCharge)
                            showFeeDialog = false
                        }) {
                            Text("Salvar Valor", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFeeDialog = false }) {
                            Text("Cancelar", color = TextSecondary)
                        }
                    }
                )
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    containerColor = GraphiteElevated,
                    titleContentColor = TextPrimary,
                    title = { Text("Remover ${student.fullName}?") },
                    text = { Text("Essa ação exclui o perfil do aluno da sua carteira.", color = TextSecondary) },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteDialog = false
                            onDeleteStudent(student.id)
                        }) {
                            Text("Remover", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancelar", color = TextSecondary)
                        }
                    }
                )
            }

            plateCalcRequest?.let { (weightKg, exName) ->
                BarbellPlateCalculatorDialog(
                    initialWeightKg = weightKg,
                    initialReps = 10,
                    exerciseName = exName,
                    onApplyWeight = null,
                    onDismiss = { plateCalcRequest = null }
                )
            }
        }
    }
}
