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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import com.example.data.PendingWorkoutSummary
import com.example.ui.components.AiTextState
import com.example.ui.components.AuraAiInsightCard
import com.example.ui.components.AuraTopBar
import com.example.ui.components.BiometricPerformanceCard
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GoldParticleBurstOverlay
import com.example.ui.components.GymHeroBannerCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleBreathingPulse
import com.example.ui.components.appleEntrance
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.StrengthProgressionEngine

/**
 * Tela 14 — /student/workout/summary (Resumo Pós-Treino & RPE)
 * Resumo de carga total levantada (kg), duração, seletor visual interativo de Escala Borg RPE (1-10)
 * com feedback háptico progressivo, campo de feedback direto ao treinador e botão "Finalizar Sessão".
 */
@Composable
fun Screen14WorkoutSummary(
    summary: PendingWorkoutSummary?,
    recoveryInsightState: AiTextState,
    onRequestRecoveryInsight: (PendingWorkoutSummary, selectedRpe: Int) -> Unit,
    onBack: () -> Unit,
    onFinalize: (PendingWorkoutSummary, rpe: Long, feedback: String) -> Unit
) {
    val context = LocalContext.current
    var selectedRpe by remember { mutableIntStateOf(8) }
    var feedbackText by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val rpeLabel = when (selectedRpe) {
        in 1..3 -> "Muito Leve • Recuperação Ativa"
        in 4..5 -> "Moderado • Controle Técnico"
        in 6..7 -> "Intenso • 2–3 Reps na Reserva"
        in 8..9 -> "Alta Intensidade • Estímulo Máximo"
        else -> "Esforço Máximo • Falha Concêntrica"
    }

    fun rpeColor(level: Int): Color = when (level) {
        in 1..3 -> EmeraldActive
        in 4..6 -> ChampagneGold
        in 7..8 -> AmberWarning
        else -> CrimsonAlert
    }

    ObsidianCanvasBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuraTopBar(
                    title = "Resumo do Treino",
                    subtitle = "Feedback & Escala Borg RPE",
                    onBack = onBack
                )

                if (summary == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Nenhuma sessão pendente para finalizar.", color = TextSecondary)
                    }
                    return@ObsidianCanvasBackground
                }

                val prEntries = remember(summary) {
                    summary.exerciseLogs.filter { it.prAchieved }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GymHeroBannerCard(
                        eyebrow = "Ficha ${summary.workout.splitTab} • Sessão Finalizada",
                        title = summary.workout.title,
                        subtitle = if (prEntries.isNotEmpty()) {
                            "Sensacional! Você bateu ${prEntries.size} novo(s) Recorde(s) Pessoal(is) hoje! Avalie o RPE e envie ao seu Personal."
                        } else {
                            "Treino de alta performance concluído! Avalie a intensidade (RPE) e envie seu feedback ao Personal."
                        },
                        statusBadge = if (prEntries.isNotEmpty()) "🏆 ${prEntries.size} NOVO(S) PR!" else "CONCLUÍDO",
                        stats = listOf(
                            "${"%.0f".format(summary.totalVolumeKg)} kg" to "Carga Total",
                            "${summary.durationMinutes} min" to "Duração",
                            "${summary.completedSets}" to "Séries"
                        ),
                        modifier = Modifier.appleEntrance(0)
                    )

                // Celebratory Personal Records (PRs) Achieved Today
                if (prEntries.isNotEmpty()) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(1)
                            .testTag("summary_pr_celebration_card"),
                        cornerRadius = 22.dp,
                        fillColor = ImperialGold.copy(alpha = 0.14f),
                        borderBrush = VipGoldBorderBrush,
                        specularSheen = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Recordes pessoais batidos",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "RECORDES PESSOAIS BATIDOS HOJE!",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = ChampagneGold
                                )
                            }
                            VipGoldBadge(label = "${prEntries.size} PR")
                        }
                        Spacer(Modifier.height(10.dp))
                        prEntries.forEach { pr ->
                            val prevBest = summary.previousBestWeights[pr.name]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassMedium)
                                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pr.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (prevBest != null && prevBest > 0.0) {
                                            "Antes: ${StrengthProgressionEngine.formatKg(prevBest)} kg → Novo PR • 1RM est. ${StrengthProgressionEngine.formatKg(pr.estimated1RmKg)} kg"
                                        } else {
                                            "Novo Recorde! • 1RM estimado ${StrengthProgressionEngine.formatKg(pr.estimated1RmKg)} kg"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldActive
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${StrengthProgressionEngine.formatKg(pr.weightKg)} kg",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }
                    }
                }

                // Volume + Duration + Sets Summary Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BiometricPerformanceCard(
                        label = "Carga Total",
                        value = "${"%.0f".format(summary.totalVolumeKg)}",
                        unit = "kg",
                        compact = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    BiometricPerformanceCard(
                        label = "Duração",
                        value = "${summary.durationMinutes}",
                        unit = "min",
                        compact = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    BiometricPerformanceCard(
                        label = "Séries",
                        value = "${summary.completedSets}",
                        compact = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                // Interactive Visual Borg RPE Scale (1–10)
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(2),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ESCALA BORG RPE (1–10)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(
                            text = "RPE $selectedRpe",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = rpeColor(selectedRpe)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(rpeLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(14.dp))

                    // Two clean rows of 5 RPE buttons (1..5 and 6..10) with Apple spring pop
                    for (rowStart in listOf(1, 6)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (level in rowStart until rowStart + 5) {
                                val selected = level == selectedRpe
                                val accent = rpeColor(level)
                                val rpeScale by animateFloatAsState(
                                    targetValue = if (selected) 1.09f else 1f,
                                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
                                    label = "rpePop_$level"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .scale(rpeScale)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) accent else GlassMedium)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) LightGold else accent.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            selectedRpe = level
                                            HapticFeedback.rpeSelect(context, level)
                                        }
                                        .testTag("rpe_level_$level"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$level",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) OnPrimaryObsidian else TextPrimary
                                    )
                                }
                            }
                        }
                        if (rowStart == 1) Spacer(Modifier.height(8.dp))
                    }
                }

                // AI Post-Workout Recovery Advice tailored to Volume & Borg RPE
                AuraAiInsightCard(
                    badgeLabel = "RECUPERAÇÃO PÓS-TREINO • GEMINI IA",
                    title = "Protocolo de Recuperação (RPE $selectedRpe)",
                    subtitle = "Orientações personalizadas de hidratação, sono e descanso muscular para o esforço de hoje.",
                    actionLabel = "Gerar Dica de Recuperação (IA)",
                    state = recoveryInsightState,
                    onGenerate = { onRequestRecoveryInsight(summary, selectedRpe) },
                    modifier = Modifier.appleEntrance(3),
                    buttonTag = "summary_ai_recovery_button"
                )

                // Direct Feedback Field to Trainer
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    ObsidianTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        label = "Feedback Direto ao Personal Trainer",
                        placeholder = "Como foram as cargas, articulações e energia hoje?",
                        leadingIcon = Icons.Filled.ChatBubbleOutline,
                        singleLine = false,
                        maxLines = 4,
                        tag = "summary_feedback_input"
                    )
                }

                GoldFlowButton(
                    text = "Finalizar Sessão & Enviar ao Personal",
                    icon = Icons.Filled.Send,
                    loading = saving,
                    onClick = {
                        saving = true
                        HapticFeedback.workoutComplete(context)
                        onFinalize(summary, selectedRpe.toLong(), feedbackText.trim())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "summary_finalize_cta"
                )

                    Spacer(Modifier.height(16.dp))
                }
            }

            // Celebratory golden particle burst on workout completion screen entry
            GoldParticleBurstOverlay(
                triggerKey = 1,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
