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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.data.BiometricAssessment
import com.example.data.EXERCISE_LIBRARY_GROUPS
import com.example.data.ExerciseItem
import com.example.data.HabitDailyLog
import com.example.data.MealPlan
import com.example.data.SleepQuality
import com.example.data.Student
import com.example.data.VISUAL_EXERCISE_LIBRARY
import com.example.data.WorkoutPlan
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import com.example.ui.components.AiExerciseVisualMotionCard
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraProgressRing
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.StudentMealPlanSection
import com.example.ui.components.VideoDemoPlayerDialog
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.viewmodel.CopilotChatMessage

/**
 * Tela 07 — /student/copilot (Hábitos, Dieta, Análise de Físico & Biblioteca Visual)
 * IA Copilot expandida: ajuda em dieta, macros, sono, água, recuperação e análise do físico/evolução
 * — NUNCA prescreve treinos (exclusivo do Personal Trainer).
 * Biblioteca com 24 exercícios em Estúdio Biomecânico IA 3D (60 FPS + Narrador) + vídeos gravados pelo próprio Personal.
 */
@Composable
fun Screen07Copilot(
    activeStudent: Student?,
    todayHabit: HabitDailyLog?,
    mealPlan: MealPlan? = null,
    studentAssessments: List<BiometricAssessment>,
    studentWorkouts: List<WorkoutPlan>,
    chatMessages: List<CopilotChatMessage>,
    isStreaming: Boolean,
    onUpdateStudentPhoto: (studentId: String, photoData: String) -> Unit,
    onUpdateHabit: (waterMl: Long, waterGoalMl: Long, sleepHours: Double, sleepQuality: SleepQuality) -> Unit,
    onToggleMealCheckIn: (mealPlan: MealPlan, mealId: String) -> Unit = { _, _ -> },
    onSendQuestion: (question: String, waterMl: Long, waterGoalMl: Long, sleepHours: Double) -> Unit,
    onOpenEvolutionForPhotoAi: () -> Unit,
    updateStatus: AppUpdateStatus = AppUpdateStatus(),
    onOpenAppUpdates: () -> Unit = {},
    onSignOut: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var showStudentPhotoDialog by remember { mutableStateOf(false) }
    var playingTrainerExercise by remember { mutableStateOf<ExerciseItem?>(null) }

    val waterMl = todayHabit?.waterMl ?: 1250L
    val waterGoalMl = todayHabit?.waterGoalMl ?: mealPlan?.waterGoalMl ?: 3000L
    val sleepHours = todayHabit?.sleepHours ?: 7.5
    val sleepQuality = SleepQuality.fromRaw(todayHabit?.sleepQuality)

    var promptInput by remember { mutableStateOf("") }
    var libraryGroupIndex by remember { mutableIntStateOf(0) }
    var librarySearchQuery by remember { mutableStateOf("") }
    val groups = EXERCISE_LIBRARY_GROUPS

    val trainerDemoExercises = remember(studentWorkouts) {
        studentWorkouts
            .flatMap { it.parsedExercises() }
            .filter { it.demoVideoUri.isNotBlank() }
            .distinctBy { "${it.name}_${it.demoVideoUri}" }
    }

    val quickPrompts = remember {
        listOf(
            "Ideia de dieta p/ meu objetivo",
            "Analise meu físico e evolução",
            "Quanto de proteína comer hoje?",
            "Dicas de sono e recuperação"
        )
    }

    val filteredLibrary = remember(libraryGroupIndex, librarySearchQuery) {
        val byGroup = if (libraryGroupIndex == 0) VISUAL_EXERCISE_LIBRARY
        else VISUAL_EXERCISE_LIBRARY.filter { it.group == groups[libraryGroupIndex] }
        val q = librarySearchQuery.trim().lowercase()
        if (q.isBlank()) byGroup
        else byGroup.filter {
            it.title.lowercase().contains(q) ||
                it.group.lowercase().contains(q) ||
                it.equipment.lowercase().contains(q)
        }
    }

    val hasAiProfile = !activeStudent?.aiPhysiqueProfile.isNullOrBlank() || studentAssessments.isNotEmpty()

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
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
                                size = 42.dp,
                                showEditBadge = true,
                                onClick = { showStudentPhotoDialog = true }
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column {
                            Text("DIETA, ROTINA & BIBLIOTECA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text("Copilot & Hábitos", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        }
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair", tint = TextSecondary)
                    }
                }
            }

            // Personalized Meal Plan & Daily Macro Tracker (released by Personal Trainer)
            item {
                StudentMealPlanSection(
                    mealPlan = mealPlan,
                    todayHabit = todayHabit,
                    onToggleMeal = { plan, mealId -> onToggleMealCheckIn(plan, mealId) },
                    onAskCopilot = { question ->
                        onSendQuestion(question, waterMl, waterGoalMl, sleepHours)
                    },
                    modifier = Modifier.appleEntrance(1)
                )
            }

            // Daily Hydration Control (ml) + Progress Ring
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(1),
                    cornerRadius = 24.dp,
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
                            progress = (waterMl.toFloat() / waterGoalMl.toFloat()).coerceIn(0f, 1f),
                            centerLabel = "${waterMl}ml",
                            subLabel = "META ${waterGoalMl}ml",
                            ringSize = 110.dp,
                            accentColor = ChampagneGold
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("HIDRATAÇÃO DIÁRIA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                            Text(
                                text = "Registre sua ingestão hídrica para otimizar síntese proteica e recuperação.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WaterAddPill(
                                    label = "+250ml",
                                    onClick = {
                                        HapticFeedback.setComplete(context)
                                        onUpdateHabit((waterMl + 250L).coerceAtMost(10000L), waterGoalMl, sleepHours, sleepQuality)
                                    },
                                    modifier = Modifier.weight(1f).testTag("water_add_250")
                                )
                                WaterAddPill(
                                    label = "+500ml",
                                    onClick = {
                                        HapticFeedback.setComplete(context)
                                        onUpdateHabit((waterMl + 500L).coerceAtMost(10000L), waterGoalMl, sleepHours, sleepQuality)
                                    },
                                    modifier = Modifier.weight(1f).testTag("water_add_500")
                                )
                            }
                        }
                    }
                }
            }

            // Sleep Tracker Card
            item {
                val qualities = SleepQuality.entries
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bedtime, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("SONO & RECUPERAÇÃO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "−",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        onUpdateHabit(waterMl, waterGoalMl, (sleepHours - 0.5).coerceAtLeast(3.0), sleepQuality)
                                    }
                                    .padding(horizontal = 10.dp)
                            )
                            Text(
                                text = "${"%.1f".format(sleepHours)}h",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        onUpdateHabit(waterMl, waterGoalMl, (sleepHours + 0.5).coerceAtMost(14.0), sleepQuality)
                                    }
                                    .padding(horizontal = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassSegmentedSwitch(
                        options = qualities.map { it.label },
                        selectedIndex = qualities.indexOf(sleepQuality).coerceAtLeast(0),
                        onSelect = { idx ->
                            HapticFeedback.tap(context)
                            onUpdateHabit(waterMl, waterGoalMl, sleepHours, qualities[idx])
                        }
                    )
                }
            }

            // Expanded Streaming Student AI Copilot Chat (Diet, Macros, Physique, Water, Sleep — NO Workouts)
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("IA COPILOT DO ALUNO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        VipGoldBadge(label = "DIETA • FÍSICO")
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ajudo com dieta, macros, sono, água, recuperação e análise do seu físico e evolução. Treinos são prescritos exclusivamente pelo seu Personal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (hasAiProfile) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "IA conectada ao seu histórico físico (${studentAssessments.size} avaliação(ões)).",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldActive
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    LiquidGlassButton(
                        text = "Avaliar meu Físico por Foto (IA Vision)",
                        icon = Icons.Filled.CameraAlt,
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenEvolutionForPhotoAi()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "copilot_open_vision_button"
                    )

                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { chip ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GlassMedium)
                                    .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isStreaming) {
                                        HapticFeedback.tap(context)
                                        onSendQuestion(chip, waterMl, waterGoalMl, sleepHours)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(chip, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chatMessages.takeLast(6).forEach { msg ->
                            val bg = when {
                                msg.fromUser -> ImperialGold.copy(alpha = 0.20f)
                                msg.isError -> CrimsonAlert.copy(alpha = 0.14f)
                                else -> GlassMedium
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = if (msg.fromUser) "VOCÊ" else "PERSONAL PRO COPILOT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.fromUser) ChampagneGold else if (msg.isError) CrimsonAlert else EmeraldActive
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            label = "Pergunte sobre dieta, físico ou rotina",
                            placeholder = "Ex: Montar ideias de refeições ricas em proteína",
                            modifier = Modifier.weight(1f),
                            tag = "copilot_prompt_input"
                        )
                        IconButton(
                            enabled = promptInput.isNotBlank() && !isStreaming,
                            onClick = {
                                val q = promptInput.trim()
                                promptInput = ""
                                HapticFeedback.tap(context)
                                onSendQuestion(q, waterMl, waterGoalMl, sleepHours)
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (promptInput.isNotBlank() && !isStreaming) ImperialGold else GlassMedium)
                                .testTag("copilot_send_button")
                        ) {
                            if (isStreaming) {
                                CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Enviar ao Copilot",
                                    tint = if (promptInput.isNotBlank()) OnPrimaryObsidian else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Trainer's Exclusive Demo Videos (if trainer created custom exercises with videos for this student)
            if (trainerDemoExercises.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "VÍDEOS EXCLUSIVOS DO SEU PERSONAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        trainerDemoExercises.forEach { ex ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                fillColor = GlassLow,
                                borderBrush = VipGoldBorderBrush,
                                contentPadding = PaddingValues(14.dp),
                                onClick = {
                                    HapticFeedback.tap(context)
                                    playingTrainerExercise = ex
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ImperialGold.copy(alpha = 0.2f))
                                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircleFilled,
                                            contentDescription = "Assistir vídeo do Personal",
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(14.dp))
                                            Text("GRAVADO PELO PERSONAL", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                        }
                                        Text(ex.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = "${ex.sets}x ${ex.reps} • Toque para assistir como executar",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Visual Exercise Video Library (24 Exercises • Cinema 3D AI + Instant Search)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VIDEOTECA IA 3D (${filteredLibrary.size}/${VISUAL_EXERCISE_LIBRARY.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        VipGoldBadge(label = "24 TREINOS 3D")
                    }

                    OutlinedTextField(
                        value = librarySearchQuery,
                        onValueChange = { librarySearchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                "Buscar exercício, músculo ou aparelho...",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar exercício",
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (librarySearchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { librarySearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Limpar busca",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ImperialGold,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = ChampagneGold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups.indices.toList()) { idx ->
                            val selected = idx == libraryGroupIndex
                            val count = if (idx == 0) VISUAL_EXERCISE_LIBRARY.size
                            else VISUAL_EXERCISE_LIBRARY.count { it.group == groups[idx] }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassLow)
                                    .border(
                                        1.dp,
                                        if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        libraryGroupIndex = idx
                                    }
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                                    .testTag("library_group_chip_${groups[idx].lowercase()}")
                            ) {
                                Text(
                                    text = "${groups[idx]} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ChampagneGold else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (filteredLibrary.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "Nenhum exercício encontrado para \"$librarySearchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(filteredLibrary, key = { it.title }) { guide ->
                    AiExerciseVisualMotionCard(
                        title = guide.title,
                        muscleGroup = "${guide.group} • ${guide.equipment}",
                        tempoLabel = guide.tempoLabel,
                        imageResId = guide.imageResId,
                        cues = guide.cues
                    )
                }
            }

            // Student In-App Update Center Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_app_update_card"),
                    cornerRadius = 18.dp,
                    fillColor = GlassLow,
                    borderBrush = if (updateStatus.isUpdateAvailable) VipGoldBorderBrush else SpecularRimBrush,
                    contentPadding = PaddingValues(14.dp),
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
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = "Atualizações do app",
                                tint = ChampagneGold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (updateStatus.isUpdateAvailable) {
                                    "Nova versão v${updateStatus.latestVersionName} disponível!"
                                } else {
                                    "Atualizações do App • v${updateStatus.installedVersionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Toque para verificar novidades e baixar atualizações direto pelo app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        VipGoldBadge(
                            label = if (updateStatus.isUpdateAvailable) "BAIXAR" else "ATUAL"
                        )
                    }
                }
            }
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

    playingTrainerExercise?.let { ex ->
        VideoDemoPlayerDialog(
            exerciseName = ex.name,
            videoUri = ex.demoVideoUri,
            executionCues = ex.executionCues,
            onDismiss = { playingTrainerExercise = null }
        )
    }
}

@Composable
private fun WaterAddPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(ImperialGold.copy(alpha = 0.20f))
            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ChampagneGold
        )
    }
}
