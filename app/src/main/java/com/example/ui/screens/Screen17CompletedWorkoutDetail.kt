package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Student
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.ui.components.AuraTopBar
import com.example.ui.components.BiometricPerformanceCard
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GymHeroBannerCard
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.StrengthProgressionEngine
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Tela 17 — /student/workout/completed (Detalhes do Treino Concluído via Push FCM ou Histórico)
 * Exibe exatamente o treino concluído referenciado pela notificação push (por workoutLogId,
 * workoutId ou splitTab), incluindo carga total, duração, RPE, PRs batidos, exercícios executados
 * e feedback enviado ao Personal Trainer.
 */
@Composable
fun Screen17CompletedWorkoutDetail(
    logId: String?,
    workoutId: String?,
    splitTab: String?,
    activeStudent: Student?,
    workouts: List<WorkoutPlan>,
    workoutLogs: List<WorkoutLog>,
    onOpenEvolution: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale("pt", "BR")) }

    val studentLogs = remember(workoutLogs, activeStudent?.id, activeStudent?.fullName) {
        val scoped = if (activeStudent == null) {
            workoutLogs
        } else {
            workoutLogs.filter {
                (it.studentId.isNotBlank() && it.studentId == activeStudent.id) ||
                    (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
            }.ifEmpty { workoutLogs }
        }
        scoped.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    val resolvedLog = remember(studentLogs, workouts, logId, workoutId, splitTab) {
        val cleanLogId = logId?.trim().orEmpty()
        val cleanWorkoutId = workoutId?.trim().orEmpty()
        val cleanSplit = splitTab?.trim()?.uppercase().orEmpty()

        studentLogs.firstOrNull { cleanLogId.isNotBlank() && it.id == cleanLogId }
            ?: studentLogs.firstOrNull { cleanWorkoutId.isNotBlank() && it.workoutId == cleanWorkoutId }
            ?: if (cleanSplit.isNotBlank()) {
                val matchingPlanIds = workouts
                    .filter { it.splitTab.equals(cleanSplit, ignoreCase = true) }
                    .map { it.id }
                    .toSet()
                studentLogs.firstOrNull {
                    it.workoutId in matchingPlanIds ||
                        it.workoutTitle.contains("Treino $cleanSplit", ignoreCase = true) ||
                        it.workoutTitle.contains("Ficha $cleanSplit", ignoreCase = true)
                }
            } else {
                null
            }
            ?: studentLogs.firstOrNull()
    }

    val matchedPlan = remember(workouts, resolvedLog, workoutId, splitTab) {
        val targetId = resolvedLog?.workoutId?.takeIf { it.isNotBlank() } ?: workoutId?.trim().orEmpty()
        workouts.firstOrNull { targetId.isNotBlank() && it.id == targetId }
            ?: workouts.firstOrNull {
                !splitTab.isNullOrBlank() &&
                    it.splitTab.equals(splitTab, ignoreCase = true) &&
                    (activeStudent == null || it.studentId == activeStudent.id)
            }
    }

    val exerciseLogs = remember(resolvedLog) {
        resolvedLog?.parsedExerciseLogs().orEmpty()
    }
    val fallbackPrescribedExercises = remember(matchedPlan) {
        matchedPlan?.parsedExercises().orEmpty()
    }

    fun rpeAccent(level: Long): Color = when (level) {
        in 1L..3L -> EmeraldActive
        in 4L..6L -> ChampagneGold
        in 7L..8L -> AmberWarning
        else -> CrimsonAlert
    }

    fun rpeDescription(level: Long): String = when (level) {
        in 1L..3L -> "Muito Leve • Recuperação Ativa"
        in 4L..5L -> "Moderado • Controle Técnico"
        in 6L..7L -> "Intenso • 2–3 Reps na Reserva"
        in 8L..9L -> "Alta Intensidade • Estímulo Máximo"
        else -> "Esforço Máximo • Falha Concêntrica"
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
                title = "Treino Concluído",
                subtitle = matchedPlan?.let { "Ficha ${it.splitTab} • ${it.muscleGroup}" }
                    ?: splitTab?.takeIf { it.isNotBlank() }?.let { "Ficha ${it.uppercase()} • Registro Confirmado" }
                    ?: "Registro Confirmado na Nuvem",
                onBack = onBack
            )

            if (resolvedLog == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        cornerRadius = 24.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = "Nenhum treino concluído encontrado",
                                tint = ChampagneGold,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Treino ainda não encontrado",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Não localizamos este registro de treino concluído na sua conta. Volte para a tela de treinos para acompanhar sua ficha atual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            GoldFlowButton(
                                text = "Voltar aos Treinos",
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth(),
                                tag = "completed_workout_empty_back_button"
                            )
                        }
                    }
                }
                return@ObsidianCanvasBackground
            }

            val completedDateLabel = resolvedLog.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Concluído recentemente"
            val splitLabel = matchedPlan?.splitTab?.takeIf { it.isNotBlank() }
                ?: splitTab?.takeIf { it.isNotBlank() }?.uppercase()
                ?: "PRO"
            val prEntries = remember(exerciseLogs) { exerciseLogs.filter { it.prAchieved } }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GymHeroBannerCard(
                        eyebrow = "Ficha $splitLabel • $completedDateLabel",
                        title = resolvedLog.workoutTitle.ifBlank { matchedPlan?.title ?: "Treino Concluído" },
                        subtitle = if (resolvedLog.prCount > 0L) {
                            "Treino finalizado com ${resolvedLog.prCount} novo(s) Recorde(s) Pessoal(is)! Seu Personal recebeu o relatório completo."
                        } else {
                            "Treino finalizado e registrado com sucesso na sua evolução. Confira todas as cargas e séries realizadas."
                        },
                        statusBadge = if (resolvedLog.prCount > 0L) "🏆 ${resolvedLog.prCount} PR BATIDO" else "✓ CONCLUÍDO",
                        stats = listOf(
                            "${"%.0f".format(resolvedLog.totalVolumeKg)} kg" to "Carga Total",
                            "${resolvedLog.durationMinutes} min" to "Duração",
                            "${resolvedLog.completedSets}" to "Séries"
                        ),
                        modifier = Modifier
                            .appleEntrance(0)
                            .testTag("completed_workout_hero_card")
                    )
                }

                // Performance Metrics + Borg RPE
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(1),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BiometricPerformanceCard(
                            label = "Volume Total",
                            value = "${"%.0f".format(resolvedLog.totalVolumeKg)}",
                            unit = "kg",
                            compact = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        BiometricPerformanceCard(
                            label = "RPE Borg",
                            value = "${resolvedLog.rpeAchieved}",
                            unit = "/10",
                            compact = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        BiometricPerformanceCard(
                            label = "Recordes",
                            value = "${resolvedLog.prCount}",
                            unit = "PR",
                            compact = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }

                // RPE Intensity Card
                item {
                    val accent = rpeAccent(resolvedLog.rpeAchieved)
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(2),
                        cornerRadius = 20.dp,
                        fillColor = accent.copy(alpha = 0.10f),
                        borderBrush = Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.65f), ChampagneGold.copy(alpha = 0.35f))
                        ),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.20f))
                                    .border(1.dp, accent.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Intensidade RPE",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ESFORÇO PERCEBIDO • RPE ${resolvedLog.rpeAchieved}/10",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = rpeDescription(resolvedLog.rpeAchieved),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Student Feedback sent to Trainer
                if (resolvedLog.studentFeedback.isNotBlank()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(3),
                            cornerRadius = 20.dp,
                            fillColor = GlassLow,
                            borderBrush = SpecularRimBrush,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = "Feedback enviado ao Personal",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "SEU FEEDBACK ENVIADO AO PERSONAL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "\"${resolvedLog.studentFeedback}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // PR Highlight Header if PRs were set
                if (prEntries.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Recordes batidos",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "RECORDES BATIDOS NESTA SESSÃO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = ChampagneGold
                                )
                            }
                            VipGoldBadge(label = "${prEntries.size} PR")
                        }
                    }
                }

                // Exercises Executed Section
                item {
                    Text(
                        text = if (exerciseLogs.isNotEmpty()) {
                            "EXERCÍCIOS REALIZADOS (${exerciseLogs.size})"
                        } else if (fallbackPrescribedExercises.isNotEmpty()) {
                            "EXERCÍCIOS DA FICHA (${fallbackPrescribedExercises.size})"
                        } else {
                            "RESUMO DA SESSÃO"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (exerciseLogs.isNotEmpty()) {
                    itemsIndexed(exerciseLogs, key = { idx, entry -> "${entry.name}_$idx" }) { idx, entry ->
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(index = (idx + 3).coerceAtMost(8)),
                            cornerRadius = 18.dp,
                            fillColor = if (entry.prAchieved) ImperialGold.copy(alpha = 0.12f) else GlassLow,
                            borderBrush = if (entry.prAchieved) VipGoldBorderBrush else SpecularRimBrush,
                            specularSheen = entry.prAchieved,
                            contentPadding = PaddingValues(14.dp)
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
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (entry.prAchieved) ImperialGold.copy(alpha = 0.22f)
                                                else EmeraldActive.copy(alpha = 0.16f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (entry.prAchieved) Icons.Filled.EmojiEvents else Icons.Filled.CheckCircle,
                                            contentDescription = if (entry.prAchieved) "Recorde pessoal" else "Exercício concluído",
                                            tint = if (entry.prAchieved) ChampagneGold else EmeraldActive,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.name.ifBlank { "Exercício ${idx + 1}" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${entry.setsCompleted} séries • ${entry.reps} reps • Vol: ${"%.0f".format(entry.volumeKg)} kg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        if (entry.estimated1RmKg > 0.0) {
                                            Text(
                                                text = "1RM est. ${StrengthProgressionEngine.formatKg(entry.estimated1RmKg)} kg",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.prAchieved) ChampagneGold else EmeraldActive
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (entry.prAchieved) {
                                            Icon(
                                                imageVector = Icons.Filled.TrendingUp,
                                                contentDescription = null,
                                                tint = ChampagneGold,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = "${StrengthProgressionEngine.formatKg(entry.weightKg)} kg",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (entry.prAchieved) ChampagneGold else LightGold
                                        )
                                    }
                                    if (entry.prAchieved) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(ImperialGold.copy(alpha = 0.24f))
                                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "NOVO PR",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                color = ChampagneGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (fallbackPrescribedExercises.isNotEmpty()) {
                    itemsIndexed(fallbackPrescribedExercises, key = { idx, ex -> "${ex.name}_$idx" }) { idx, ex ->
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(index = (idx + 3).coerceAtMost(8)),
                            cornerRadius = 18.dp,
                            fillColor = GlassLow,
                            borderBrush = SpecularRimBrush,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Exercício concluído",
                                        tint = EmeraldActive,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = ex.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${ex.sets} séries × ${ex.reps} reps • Pausa ${ex.restSec}s",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                if (ex.weightKg > 0.0) {
                                    Text(
                                        text = "${StrengthProgressionEngine.formatKg(ex.weightKg)} kg",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Actions
                item {
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoldFlowButton(
                            text = "Ver Evolução & Recordes (PR)",
                            icon = Icons.Filled.ShowChart,
                            onClick = onOpenEvolution,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "completed_workout_open_evolution_button"
                        )
                        LiquidGlassButton(
                            text = "Voltar para Meus Treinos",
                            icon = Icons.Filled.FitnessCenter,
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("completed_workout_back_button")
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
