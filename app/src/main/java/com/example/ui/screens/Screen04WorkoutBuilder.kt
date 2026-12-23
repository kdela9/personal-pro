package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CloudVideoRepository
import com.example.data.CuratedWorkoutPack
import com.example.data.ExerciseItem
import com.example.data.Student
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.WorkoutTemplateCatalog
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.SaveWorkoutTemplateDialog
import com.example.ui.components.VideoDemoPlayerDialog
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.WorkoutTemplatesLibraryDialog
import com.example.ui.components.appleEntrance
import com.example.ui.components.appleSpringPress
import com.example.ui.components.copyVideoToInternalStorage
import com.example.ui.components.createTrainerVideoCaptureUri
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.WorkoutScheduleEngine
import com.example.viewmodel.AiSuggestionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class SplitDraftState(
    val workoutId: String,
    val title: String,
    val muscleGroup: String,
    val rpeTargetText: String,
    val exercises: List<ExerciseItem>
)

/**
 * Tela 04 — /coach/workout/builder (Montagem & Ficha de Treino)
 * Prescritor profissional com abas A/B/C/D/E, biblioteca de Modelos Prontos & Templates salvos na nuvem,
 * reordenação de exercícios, controle de séries/reps/carga/descanso, sugestão IA e liberação imediata.
 */
@Composable
fun Screen04WorkoutBuilder(
    existingWorkout: WorkoutPlan?,
    preselectedStudentId: String?,
    initialSplitTab: String? = null,
    students: List<Student>,
    workouts: List<WorkoutPlan> = emptyList(),
    workoutLogs: List<WorkoutLog>,
    aiSuggestionState: AiSuggestionState,
    onRequestAiSuggestion: (
        studentName: String,
        splitTab: String,
        muscleGroup: String,
        studentGoal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        recentRpeAvg: Double?,
        coachNotes: String,
        aiPhysiqueContext: String
    ) -> Unit,
    onClearAiSuggestion: () -> Unit,
    onUpdateStudentTrainingDays: (studentId: String, trainingDays: String, weeklyFrequency: Long) -> Unit = { _, _, _ -> },
    onUploadDemoVideo: suspend (localFile: File, onProgress: (Float) -> Unit) -> Result<String> = { file, _ ->
        Result.success(Uri.fromFile(file).toString())
    },
    onSaveAsTemplate: (
        title: String,
        splitTab: String,
        muscleGroup: String,
        rpeTarget: Long,
        estimatedMinutes: Long,
        exercises: List<ExerciseItem>
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteTemplate: (workoutId: String) -> Unit = {},
    onDeleteWorkout: (workoutId: String) -> Unit = {},
    onApplyCuratedPack: (student: Student, pack: CuratedWorkoutPack, releaseImmediately: Boolean) -> Unit = { _, _, _ -> },
    onBack: (() -> Unit)?,
    onSaveWorkout: (WorkoutPlan, List<ExerciseItem>, Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val splitTabs = remember { WorkoutScheduleEngine.SPLIT_ORDER }
    var splitIndex by remember(existingWorkout?.id, initialSplitTab) {
        val targetSplit = existingWorkout?.splitTab?.uppercase()
            ?: initialSplitTab?.uppercase()?.takeIf { it in splitTabs }
            ?: "A"
        mutableIntStateOf(splitTabs.indexOf(targetSplit).coerceAtLeast(0))
    }
    val currentSplit = splitTabs[splitIndex]

    val savedTemplates = remember(workouts) {
        workouts.filter { it.templateFlag }
    }

    var selectedStudentId by remember(existingWorkout?.id, preselectedStudentId) {
        mutableStateOf(
            existingWorkout?.studentId?.ifBlank { null }
                ?: preselectedStudentId?.ifBlank { null }
                ?: students.firstOrNull()?.id.orEmpty()
        )
    }
    LaunchedEffect(students, existingWorkout?.studentId, preselectedStudentId) {
        val currentValid = selectedStudentId.isNotBlank() && students.any { it.id == selectedStudentId }
        if (!currentValid && students.isNotEmpty()) {
            selectedStudentId = existingWorkout?.studentId?.takeIf { id -> students.any { it.id == id } }
                ?: preselectedStudentId?.takeIf { id -> students.any { it.id == id } }
                ?: students.first().id
        }
    }
    val selectedStudent = students.firstOrNull { it.id == selectedStudentId }
    val selectedStudentLogs = remember(workoutLogs, selectedStudent?.id, selectedStudent?.fullName) {
        if (selectedStudent == null) emptyList()
        else workoutLogs.filter {
            (it.studentId.isNotBlank() && it.studentId == selectedStudent.id) ||
                (it.studentId.isBlank() && it.studentName.equals(selectedStudent.fullName, ignoreCase = true))
        }
    }
    val selectedStudentAvgRpe = remember(selectedStudentLogs) {
        selectedStudentLogs.map { it.rpeAchieved.toDouble() }.takeIf { it.isNotEmpty() }?.average()
    }

    // Resolve saved Firestore plan for THIS exact (studentId, splitTab) excluding private trainer templates!
    val savedPlanForCurrentSplit = remember(workouts, existingWorkout, selectedStudentId, currentSplit) {
        val directMatch = existingWorkout?.takeIf {
            !it.templateFlag &&
                it.splitTab.equals(currentSplit, ignoreCase = true) &&
                (selectedStudentId.isBlank() || it.studentId == selectedStudentId)
        }
        directMatch ?: workouts.firstOrNull {
            !it.templateFlag &&
                selectedStudentId.isNotBlank() &&
                it.studentId == selectedStudentId &&
                it.splitTab.equals(currentSplit, ignoreCase = true)
        }
    }

    // Preserve unsaved edits per (studentId, splitTab) when toggling between Fichas A, B, C, D e E
    val localSplitDrafts = remember { mutableMapOf<String, SplitDraftState>() }
    var activeDraftKey by remember { mutableStateOf("") }

    var editingWorkoutId by remember { mutableStateOf(savedPlanForCurrentSplit?.id.orEmpty()) }
    var title by remember { mutableStateOf(WorkoutScheduleEngine.defaultTitleForSplit(currentSplit, selectedStudent?.goal)) }
    var muscleGroup by remember { mutableStateOf(WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit)) }
    var rpeTargetText by remember { mutableStateOf("8") }
    var aiCoachNotes by remember(selectedStudentId, currentSplit) { mutableStateOf("") }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var editingExerciseIndex by remember { mutableIntStateOf(-1) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showDeleteSplitDialog by remember { mutableStateOf(false) }
    var previewVideoExercise by remember { mutableStateOf<ExerciseItem?>(null) }
    var attachingVideoIndex by remember { mutableIntStateOf(-1) }
    var uploadingExerciseIndex by remember { mutableIntStateOf(-1) }
    var inlineUploadPercent by remember { mutableIntStateOf(0) }
    var inlineUploadError by remember { mutableStateOf<String?>(null) }

    val exercises = remember { mutableStateListOf<ExerciseItem>() }

    // Whenever student or split tab (A/B/C) changes, switch cleanly to THAT split's saved plan or distinct default template!
    LaunchedEffect(selectedStudentId, currentSplit, savedPlanForCurrentSplit?.id, savedPlanForCurrentSplit?.updatedAt) {
        val newKey = "${selectedStudentId}_${currentSplit}"
        if (activeDraftKey.isNotBlank() && activeDraftKey != newKey && exercises.isNotEmpty()) {
            localSplitDrafts[activeDraftKey] = SplitDraftState(
                workoutId = editingWorkoutId,
                title = title,
                muscleGroup = muscleGroup,
                rpeTargetText = rpeTargetText,
                exercises = exercises.toList()
            )
        }
        onClearAiSuggestion()

        val draft = localSplitDrafts[newKey]
        val plan = savedPlanForCurrentSplit
        when {
            draft != null -> {
                editingWorkoutId = plan?.id?.ifBlank { draft.workoutId } ?: draft.workoutId
                title = draft.title
                muscleGroup = draft.muscleGroup
                rpeTargetText = draft.rpeTargetText
                exercises.clear()
                exercises.addAll(draft.exercises)
            }
            plan != null -> {
                editingWorkoutId = plan.id
                title = plan.title.ifBlank { WorkoutScheduleEngine.defaultTitleForSplit(currentSplit, selectedStudent?.goal) }
                muscleGroup = plan.muscleGroup.ifBlank { WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit) }
                rpeTargetText = plan.rpeTarget.toString()
                exercises.clear()
                val parsed = plan.parsedExercises()
                if (parsed.isNotEmpty()) exercises.addAll(parsed)
                else exercises.addAll(WorkoutScheduleEngine.defaultExercisesForSplit(currentSplit))
            }
            else -> {
                editingWorkoutId = ""
                title = WorkoutScheduleEngine.defaultTitleForSplit(currentSplit, selectedStudent?.goal)
                muscleGroup = WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit)
                rpeTargetText = "8"
                exercises.clear()
                exercises.addAll(WorkoutScheduleEngine.defaultExercisesForSplit(currentSplit))
            }
        }
        activeDraftKey = newKey
    }

    val inlineVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val idx = attachingVideoIndex
        attachingVideoIndex = -1
        if (uri != null && idx in exercises.indices) {
            scope.launch {
                inlineUploadError = null
                uploadingExerciseIndex = idx
                inlineUploadPercent = 0
                val savedLocalUri = withContext(Dispatchers.IO) { copyVideoToInternalStorage(context, uri) }
                val localFile = savedLocalUri?.let { Uri.parse(it).path }?.let { File(it) }
                if (localFile != null && localFile.exists()) {
                    onUploadDemoVideo(localFile) { p ->
                        inlineUploadPercent = (p * 100f).toInt().coerceIn(0, 100)
                    }.fold(
                        onSuccess = { cloudUri ->
                            if (idx in exercises.indices) {
                                HapticFeedback.setComplete(context)
                                exercises[idx] = exercises[idx].copy(demoVideoUri = cloudUri, customByTrainer = true)
                            }
                        },
                        onFailure = { err ->
                            inlineUploadError = err.localizedMessage ?: "Falha ao enviar vídeo para a nuvem."
                        }
                    )
                } else {
                    inlineUploadError = "Não foi possível ler o vídeo selecionado."
                }
                uploadingExerciseIndex = -1
            }
        }
    }

    val selectedPhysiqueContext = remember(selectedStudent) {
        if (selectedStudent == null) ""
        else listOfNotNull(
            selectedStudent.aiPhysiqueProfile.takeIf { it.isNotBlank() }?.let { "Perfil: $it" },
            selectedStudent.aiStrengths.takeIf { it.isNotBlank() }?.let { "Pontos fortes: $it" },
            selectedStudent.aiImprovements.takeIf { it.isNotBlank() }?.let { "Melhorar: $it" },
            selectedStudent.aiCoachGuidance.takeIf { it.isNotBlank() }?.let { "Diretriz IA: $it" }
        ).joinToString(" | ")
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
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = if (onBack == null) 114.dp else 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AuraTopBar(
                    title = "Prescritor de Treino",
                    subtitle = "Ficha Oficial $currentSplit",
                    onBack = onBack
                )
            }

            // A / B / C / D / E Split Tabs — each tab is completely independent (saved & distinct per student)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassSegmentedSwitch(
                        options = splitTabs,
                        selectedIndex = splitIndex,
                        onSelect = { idx ->
                            HapticFeedback.tap(context)
                            splitIndex = idx
                        },
                        modifier = Modifier.testTag("builder_split_tabs")
                    )
                    if (selectedStudent != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            splitTabs.forEachIndexed { idx, tab ->
                                val savedTab = workouts.firstOrNull {
                                    !it.templateFlag &&
                                        it.studentId == selectedStudent.id &&
                                        it.splitTab.equals(tab, ignoreCase = true)
                                }
                                val statusLabel = when {
                                    savedTab?.released == true -> "✓ Ativa"
                                    savedTab != null -> "• Salva"
                                    else -> "Nova"
                                }
                                val tint = when {
                                    savedTab?.released == true -> EmeraldActive
                                    savedTab != null -> ChampagneGold
                                    else -> TextSecondary
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (idx == splitIndex) ImperialGold.copy(alpha = 0.14f) else GlassLow)
                                        .border(
                                            1.dp,
                                            if (idx == splitIndex) VipGoldBorderBrush else SpecularRimBrush,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            splitIndex = idx
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$tab $statusLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Modelos Prontos (Packs A..E) & Meus Modelos (Templates salvos na nuvem)
            item {
                val templatesInteraction = remember { MutableInteractionSource() }
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleSpringPress(templatesInteraction)
                        .clickable(
                            interactionSource = templatesInteraction,
                            indication = null
                        ) {
                            HapticFeedback.tap(context)
                            showTemplatesDialog = true
                        }
                        .testTag("builder_open_templates_card"),
                    cornerRadius = 18.dp,
                    fillColor = ImperialGold.copy(alpha = 0.10f),
                    borderBrush = VipGoldBorderBrush,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ImperialGold.copy(alpha = 0.18f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmarks,
                                contentDescription = "Abrir biblioteca de modelos",
                                tint = ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modelos Prontos & Meus Templates",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "${WorkoutTemplateCatalog.CURATED_PACKS.size} pacotes (ABC • ABCD • ABCDE) • ${savedTemplates.size} salvos por você",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                        VipGoldBadge(label = "ABRIR")
                    }
                }
            }

            // Student Selector Chips (or empty notice if no student has registered yet)
            if (students.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        fillColor = ImperialGold.copy(alpha = 0.12f),
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "NENHUM ALUNO NA CARTEIRA AINDA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Para liberar um treino que chegue no app do aluno, primeiro convide um aluno em \"+ Novo Aluno\" no Painel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ALUNO DESTINATÁRIO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(students, key = { it.id }) { st ->
                                val isSelected = st.id == selectedStudentId
                                val chipInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .appleSpringPress(chipInteraction)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isSelected) ImperialGold.copy(alpha = 0.22f) else GlassLow)
                                        .border(
                                            1.dp,
                                            if (isSelected) VipGoldBorderBrush else SpecularRimBrush,
                                            RoundedCornerShape(999.dp)
                                        )
                                        .clickable(
                                            interactionSource = chipInteraction,
                                            indication = null
                                        ) {
                                            HapticFeedback.tap(context)
                                            selectedStudentId = st.id
                                        }
                                        .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AuraProfileAvatar(
                                        photoData = st.photoData,
                                        displayName = st.fullName,
                                        size = 24.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = st.fullName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) ChampagneGold else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected student weekly training days schedule (controls automatic next-day unlock!)
            if (selectedStudent != null) {
                item {
                    val activeDays = remember(selectedStudent.trainingDays, selectedStudent.weeklyFrequency) {
                        WorkoutScheduleEngine.parseTrainingDays(selectedStudent.trainingDays, selectedStudent.weeklyFrequency)
                    }
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DIAS DE TREINO DO ALUNO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text("${activeDays.size}x / semana", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ao concluir o treino do dia, a próxima ficha só libera automaticamente no próximo dia marcado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..7).forEach { isoDay ->
                                val selected = isoDay in activeDays
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) ImperialGold.copy(alpha = 0.24f) else GlassMedium)
                                        .border(
                                            1.dp,
                                            if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            val updated = if (selected) {
                                                if (activeDays.size > 1) activeDays - isoDay else activeDays
                                            } else {
                                                activeDays + isoDay
                                            }
                                            if (updated != activeDays) {
                                                HapticFeedback.tap(context)
                                                onUpdateStudentTrainingDays(
                                                    selectedStudent.id,
                                                    WorkoutScheduleEngine.encodeTrainingDays(updated),
                                                    updated.size.toLong()
                                                )
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = WorkoutScheduleEngine.shortDayLabel(isoDay),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) ChampagneGold else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected student injury warning banner
            if (selectedStudent != null && selectedStudent.injuryAlerts.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CrimsonAlert.copy(alpha = 0.14f))
                            .border(1.dp, CrimsonBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Restrição clínica de ${selectedStudent.fullName}: ${selectedStudent.injuryAlerts}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Plan Metadata Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(index = 1),
                    cornerRadius = 20.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    ObsidianTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Nome da Ficha",
                        placeholder = "Ex: Hipertrofia Superiores",
                        tag = "builder_title_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ObsidianTextField(
                            value = muscleGroup,
                            onValueChange = { muscleGroup = it },
                            label = "Grupamento",
                            placeholder = "Peito & Ombros",
                            modifier = Modifier.weight(1.6f)
                        )
                        ObsidianTextField(
                            value = rpeTargetText,
                            onValueChange = { rpeTargetText = it.filter(Char::isDigit).take(2) },
                            label = "RPE Alvo",
                            placeholder = "8",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }

            // AI Assisted Coach Suggestion Card (Firebase AI Logic)
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(index = 2),
                    cornerRadius = 20.dp,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("IA INDIVIDUAL POR ALUNO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        VipGoldBadge(label = (selectedStudent?.goal ?: "PERSONALIZADO").uppercase())
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (selectedStudent != null) {
                            "Sugestão exclusiva para ${selectedStudent.fullName} (Objetivo: ${selectedStudent.goal} • ${selectedStudent.weeklyFrequency}x/sem), respeitando restrições articulares e avaliação corporal."
                        } else {
                            "Cadastre e selecione um aluno para gerar sugestões personalizadas por objetivo (Hipertrofia, Ganho de Massa, Emagrecimento)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (selectedPhysiqueContext.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldActive.copy(alpha = 0.12f))
                                .border(1.dp, EmeraldActive.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Avaliação Física por IA detectada — sugestões adaptadas ao físico de ${selectedStudent?.fullName?.substringBefore(" ")}!",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldActive
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ObsidianTextField(
                        value = aiCoachNotes,
                        onValueChange = { aiCoachNotes = it },
                        label = "Foco extra para este aluno (Opcional)",
                        placeholder = "Ex: Ênfase em ganho de massa superior ou máquinas"
                    )
                    Spacer(Modifier.height(12.dp))

                    when (aiSuggestionState) {
                        AiSuggestionState.Idle -> {
                            LiquidGlassButton(
                                text = "Gerar Treino IA p/ ${selectedStudent?.fullName?.substringBefore(" ") ?: "Aluno"}",
                                icon = Icons.Filled.AutoAwesome,
                                onClick = {
                                    HapticFeedback.tap(context)
                                    onRequestAiSuggestion(
                                        selectedStudent?.fullName ?: "Aluno",
                                        currentSplit,
                                        muscleGroup.ifBlank { "Full Body" },
                                        selectedStudent?.goal ?: "Hipertrofia",
                                        selectedStudent?.weeklyFrequency ?: 4L,
                                        selectedStudent?.injuryAlerts.orEmpty(),
                                        selectedStudentAvgRpe,
                                        aiCoachNotes.trim(),
                                        selectedPhysiqueContext
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                tag = "builder_ai_suggest_button"
                            )
                        }

                        AiSuggestionState.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = ImperialGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Personalizando treino com Gemini IA...", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                            }
                        }

                        is AiSuggestionState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(aiSuggestionState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                                LiquidGlassButton(
                                    text = "Tentar Novamente",
                                    icon = Icons.Filled.AutoAwesome,
                                    onClick = {
                                        onRequestAiSuggestion(
                                            selectedStudent?.fullName ?: "Aluno",
                                            currentSplit,
                                            muscleGroup.ifBlank { "Full Body" },
                                            selectedStudent?.goal ?: "Hipertrofia",
                                            selectedStudent?.weeklyFrequency ?: 4L,
                                            selectedStudent?.injuryAlerts.orEmpty(),
                                            selectedStudentAvgRpe,
                                            aiCoachNotes.trim(),
                                            selectedPhysiqueContext
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        is AiSuggestionState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(aiSuggestionState.rationale, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                aiSuggestionState.exercises.forEach { ex ->
                                    Text(
                                        text = "• ${ex.name} — ${ex.sets}x${ex.reps} • ${ex.restSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GoldFlowButton(
                                        text = "Aplicar na Ficha",
                                        icon = Icons.Filled.CheckCircle,
                                        onClick = {
                                            exercises.clear()
                                            exercises.addAll(aiSuggestionState.exercises)
                                            onClearAiSuggestion()
                                        },
                                        modifier = Modifier.weight(1f),
                                        tag = "builder_apply_ai_button"
                                    )
                                    IconButton(onClick = onClearAiSuggestion) {
                                        Icon(Icons.Filled.Close, contentDescription = "Descartar sugestão", tint = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Exercises List Header + Add Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXERCÍCIOS DA FICHA $currentSplit (${exercises.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ImperialGold.copy(alpha = 0.16f))
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                            .clickable {
                                HapticFeedback.tap(context)
                                showAddExerciseDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("builder_add_exercise_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Exercício", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                }
            }

            // Reorderable Exercise Cards
            itemsIndexed(exercises, key = { index, item -> "${index}_${item.name}" }) { index, item ->
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(index = index + 3),
                    cornerRadius = 18.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        // Edit Exercise
                        IconButton(
                            onClick = {
                                HapticFeedback.tap(context)
                                editingExerciseIndex = index
                            },
                            modifier = Modifier.testTag("builder_edit_exercise_$index")
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Editar exercício",
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Reorder Up
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                HapticFeedback.tap(context)
                                val moved = exercises.removeAt(index)
                                exercises.add(index - 1, moved)
                            }
                        ) {
                            Icon(
                                Icons.Filled.ArrowUpward,
                                contentDescription = "Mover para cima",
                                tint = if (index > 0) ChampagneGold else TextSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Reorder Down
                        IconButton(
                            enabled = index < exercises.lastIndex,
                            onClick = {
                                HapticFeedback.tap(context)
                                val moved = exercises.removeAt(index)
                                exercises.add(index + 1, moved)
                            }
                        ) {
                            Icon(
                                Icons.Filled.ArrowDownward,
                                contentDescription = "Mover para baixo",
                                tint = if (index < exercises.lastIndex) ChampagneGold else TextSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                HapticFeedback.tap(context)
                                exercises.removeAt(index)
                            }
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover exercício", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Inline Stepper Controls: Séries | Carga (kg) | Descanso (s)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactMetricStepper(
                            label = "SÉRIES",
                            valueText = "${item.sets}x${item.reps}",
                            onDecrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(sets = (item.sets - 1L).coerceAtLeast(1L))
                            },
                            onIncrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(sets = (item.sets + 1L).coerceAtMost(12L))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetricStepper(
                            label = "CARGA",
                            valueText = "${"%.0f".format(item.weightKg)}kg",
                            onDecrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(weightKg = (item.weightKg - 2.0).coerceAtLeast(0.0))
                            },
                            onIncrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(weightKg = (item.weightKg + 2.0).coerceAtMost(500.0))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetricStepper(
                            label = "PAUSA",
                            valueText = "${item.restSec}s",
                            onDecrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(restSec = (item.restSec - 15L).coerceAtLeast(15L))
                            },
                            onIncrement = {
                                HapticFeedback.tap(context)
                                exercises[index] = item.copy(restSec = (item.restSec + 15L).coerceAtMost(300L))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    // Trainer Demonstration Video Status & Quick Actions (Cloud Synced for Multi-Device Playback)
                    if (uploadingExerciseIndex == index) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ImperialGold.copy(alpha = 0.14f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Enviando vídeo para a nuvem dos alunos ($inlineUploadPercent%)...",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.demoVideoUri.isNotBlank()) {
                                val isCloud = CloudVideoRepository.isCloudVideoUri(item.demoVideoUri)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldActive.copy(alpha = 0.14f))
                                        .border(1.dp, EmeraldActive.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            previewVideoExercise = item
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isCloud) "VÍDEO NA NUVEM ✓ (VER)" else "VÍDEO LOCAL ✓ (VER)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldActive
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GlassMedium)
                                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            attachingVideoIndex = index
                                            inlineVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Trocar", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GlassMedium)
                                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            attachingVideoIndex = index
                                            inlineVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Videocam, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Enviar vídeo demonstrativo na nuvem (até 6 MB)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    if (!inlineUploadError.isNullOrBlank() && index == 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = inlineUploadError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonAlert
                        )
                    }
                }
            }

            // Release & Draft Save Actions
            item {
                val buildPlan = { release: Boolean ->
                    val base = savedPlanForCurrentSplit ?: WorkoutPlan()
                    val plan = base.copy(
                        id = editingWorkoutId.ifBlank { base.id },
                        title = title.trim().ifBlank { "Treino $currentSplit" },
                        splitTab = currentSplit,
                        muscleGroup = muscleGroup.trim().ifBlank { WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit) },
                        studentId = selectedStudent?.id.orEmpty(),
                        studentName = selectedStudent?.fullName ?: "Aluno",
                        rpeTarget = (rpeTargetText.toLongOrNull() ?: 8L).coerceIn(1L, 10L),
                        estimatedMinutes = (exercises.size * 12L).coerceIn(20L, 120L),
                        released = release
                    )
                    localSplitDrafts.remove("${selectedStudentId}_${currentSplit}")
                    onSaveWorkout(plan, exercises.toList(), release)
                }

                val canRelease = selectedStudent != null && exercises.isNotEmpty() && title.isNotBlank()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldFlowButton(
                        text = if (selectedStudent != null) {
                            "Liberar Treino para ${selectedStudent.fullName.substringBefore(" ")}"
                        } else {
                            "Selecione um Aluno para Liberar"
                        },
                        icon = Icons.Filled.Publish,
                        enabled = canRelease,
                        onClick = {
                            HapticFeedback.workoutComplete(context)
                            buildPlan(true)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "builder_release_workout_cta"
                    )
                    LiquidGlassButton(
                        text = "Salvar como Rascunho (Não Liberar)",
                        icon = Icons.Filled.Save,
                        onClick = {
                            HapticFeedback.tap(context)
                            buildPlan(false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "builder_save_draft_button"
                    )
                    LiquidGlassButton(
                        text = "Salvar nos Meus Modelos (Reutilizável)",
                        icon = Icons.Filled.BookmarkAdd,
                        onClick = {
                            if (exercises.isNotEmpty() && title.isNotBlank()) {
                                HapticFeedback.tap(context)
                                showSaveTemplateDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "builder_save_template_button"
                    )
                    if (savedPlanForCurrentSplit != null && savedPlanForCurrentSplit.id.isNotBlank()) {
                        LiquidGlassButton(
                            text = "Remover Ficha $currentSplit deste Aluno",
                            icon = Icons.Filled.DeleteOutline,
                            onClick = {
                                HapticFeedback.tap(context)
                                showDeleteSplitDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "builder_delete_split_button"
                        )
                    }
                }
            }
        }
    }

    if (showDeleteSplitDialog && savedPlanForCurrentSplit != null) {
        AlertDialog(
            onDismissRequest = { showDeleteSplitDialog = false },
            containerColor = GraphiteElevated,
            title = {
                Text(
                    text = "Remover Ficha $currentSplit?",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "A Ficha $currentSplit (${savedPlanForCurrentSplit.title}) será removida deste aluno. A rotação automática será ajustada para as demais fichas ativas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        localSplitDrafts.remove("${selectedStudentId}_${currentSplit}")
                        onDeleteWorkout(savedPlanForCurrentSplit.id)
                        showDeleteSplitDialog = false
                    }
                ) {
                    Text("Remover", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSplitDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showTemplatesDialog) {
        WorkoutTemplatesLibraryDialog(
            selectedStudent = selectedStudent,
            currentSplit = currentSplit,
            savedTemplates = savedTemplates,
            onLoadCuratedSplit = { curated ->
                title = curated.title
                muscleGroup = curated.muscleGroup
                rpeTargetText = curated.rpeTarget.toString()
                exercises.clear()
                exercises.addAll(curated.exercises)
                localSplitDrafts.remove("${selectedStudentId}_${currentSplit}")
            },
            onApplyCuratedPack = { pack, releaseImmediately ->
                val student = selectedStudent
                if (student != null) {
                    localSplitDrafts.clear()
                    onApplyCuratedPack(student, pack, releaseImmediately)
                }
            },
            onLoadSavedTemplate = { template ->
                title = template.title
                muscleGroup = template.muscleGroup.ifBlank { WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit) }
                rpeTargetText = template.rpeTarget.toString()
                exercises.clear()
                val parsed = template.parsedExercises()
                if (parsed.isNotEmpty()) exercises.addAll(parsed)
                localSplitDrafts.remove("${selectedStudentId}_${currentSplit}")
            },
            onDeleteSavedTemplate = onDeleteTemplate,
            onDismiss = { showTemplatesDialog = false }
        )
    }

    if (showSaveTemplateDialog) {
        SaveWorkoutTemplateDialog(
            initialTitle = title.trim().ifBlank { "Modelo Ficha $currentSplit" },
            splitTab = currentSplit,
            muscleGroup = muscleGroup.trim().ifBlank { WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit) },
            exerciseCount = exercises.size,
            onDismiss = { showSaveTemplateDialog = false },
            onConfirmSave = { templateTitle ->
                HapticFeedback.setComplete(context)
                onSaveAsTemplate(
                    templateTitle,
                    currentSplit,
                    muscleGroup.trim().ifBlank { WorkoutScheduleEngine.defaultMuscleGroupForSplit(currentSplit) },
                    (rpeTargetText.toLongOrNull() ?: 8L).coerceIn(1L, 10L),
                    (exercises.size * 12L).coerceIn(20L, 120L),
                    exercises.toList()
                )
                showSaveTemplateDialog = false
            }
        )
    }

    if (showAddExerciseDialog) {
        AddExerciseDialog(
            initialExercise = null,
            onUploadDemoVideo = onUploadDemoVideo,
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { ex ->
                exercises.add(ex)
                showAddExerciseDialog = false
            }
        )
    }

    if (editingExerciseIndex in exercises.indices) {
        val currentIdx = editingExerciseIndex
        AddExerciseDialog(
            initialExercise = exercises[currentIdx],
            onUploadDemoVideo = onUploadDemoVideo,
            onDismiss = { editingExerciseIndex = -1 },
            onAdd = { updated ->
                if (currentIdx in exercises.indices) {
                    exercises[currentIdx] = updated
                }
                editingExerciseIndex = -1
            }
        )
    }

    previewVideoExercise?.let { ex ->
        VideoDemoPlayerDialog(
            exerciseName = ex.name,
            videoUri = ex.demoVideoUri,
            executionCues = ex.executionCues,
            onDismiss = { previewVideoExercise = null }
        )
    }
}

@Composable
private fun CompactMetricStepper(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GlassMedium)
            .border(1.dp, SpecularRimBrush, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "−",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Text(
                text = "+",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onIncrement)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AddExerciseDialog(
    initialExercise: ExerciseItem? = null,
    onUploadDemoVideo: suspend (localFile: File, onProgress: (Float) -> Unit) -> Result<String>,
    onDismiss: () -> Unit,
    onAdd: (ExerciseItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = initialExercise != null
    var name by remember(initialExercise) { mutableStateOf(initialExercise?.name.orEmpty()) }
    var sets by remember(initialExercise) { mutableStateOf((initialExercise?.sets ?: 4L).toString()) }
    var reps by remember(initialExercise) { mutableStateOf(initialExercise?.reps ?: "10-12") }
    var weight by remember(initialExercise) {
        val w = initialExercise?.weightKg ?: 20.0
        mutableStateOf(if (w % 1.0 == 0.0) w.toInt().toString() else w.toString())
    }
    var rest by remember(initialExercise) { mutableStateOf((initialExercise?.restSec ?: 60L).toString()) }
    var tempo by remember(initialExercise) { mutableStateOf(initialExercise?.tempo ?: "3-1-1-0") }
    var cues by remember(initialExercise) { mutableStateOf(initialExercise?.executionCues.orEmpty()) }
    var demoVideoUri by remember(initialExercise) { mutableStateOf(initialExercise?.demoVideoUri.orEmpty()) }
    var processingVideo by remember { mutableStateOf(false) }
    var uploadPercent by remember { mutableIntStateOf(0) }
    var videoError by remember { mutableStateOf<String?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var showVideoPreview by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val uploadLocalFile: (File) -> Unit = { localFile ->
        scope.launch {
            processingVideo = true
            uploadPercent = 0
            videoError = null
            onUploadDemoVideo(localFile) { p ->
                uploadPercent = (p * 100f).toInt().coerceIn(0, 100)
            }.fold(
                onSuccess = { cloudUri ->
                    HapticFeedback.setComplete(context)
                    demoVideoUri = cloudUri
                },
                onFailure = { err ->
                    videoError = err.localizedMessage ?: "Falha ao enviar vídeo para a nuvem."
                }
            )
            processingVideo = false
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                processingVideo = true
                videoError = null
                val saved = withContext(Dispatchers.IO) { copyVideoToInternalStorage(context, uri) }
                val localFile = saved?.let { Uri.parse(it).path }?.let { File(it) }
                if (localFile != null && localFile.exists()) {
                    uploadLocalFile(localFile)
                } else {
                    processingVideo = false
                    videoError = "Não foi possível ler o vídeo selecionado."
                }
            }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (success && file != null && file.exists() && file.length() > 0L) {
            uploadLocalFile(file)
        } else {
            runCatching { file?.delete() }
        }
    }

    val videoRequired = !isEditing

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        titleContentColor = TextPrimary,
        title = { Text(if (isEditing) "Editar Exercício" else "Novo Exercício do Personal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nome do Exercício",
                    placeholder = "Ex: Remada Curvada",
                    tag = "custom_ex_name_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = sets,
                        onValueChange = { sets = it.filter(Char::isDigit).take(2) },
                        label = "Séries",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = reps,
                        onValueChange = { reps = it },
                        label = "Reps",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = weight,
                        onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                        label = "Carga (kg)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = rest,
                        onValueChange = { rest = it.filter(Char::isDigit).take(3) },
                        label = "Descanso (s)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                ObsidianTextField(
                    value = tempo,
                    onValueChange = { tempo = it.take(16) },
                    label = "Cadência (Tempo)",
                    placeholder = "Ex: 3-1-1-0"
                )
                ObsidianTextField(
                    value = cues,
                    onValueChange = { cues = it },
                    label = "Orientação de Execução (Opcional)",
                    placeholder = "Ex: Cotovelos a 45°, segurar 1s no pico"
                )

                // Personal Trainer Demonstration Video Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (demoVideoUri.isNotBlank()) EmeraldActive.copy(alpha = 0.12f)
                            else if (videoRequired) AmberWarning.copy(alpha = 0.10f)
                            else GlassMedium
                        )
                        .border(
                            1.dp,
                            if (demoVideoUri.isNotBlank()) EmeraldActive.copy(alpha = 0.45f)
                            else if (videoRequired) AmberWarning.copy(alpha = 0.45f)
                            else ChampagneGold.copy(alpha = 0.35f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (demoVideoUri.isNotBlank()) Icons.Filled.CheckCircle else Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = if (demoVideoUri.isNotBlank()) EmeraldActive else if (videoRequired) AmberWarning else ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                demoVideoUri.isNotBlank() -> "VÍDEO DEMONSTRATIVO ANEXADO ✓"
                                videoRequired -> "VÍDEO DEMONSTRATIVO OBRIGATÓRIO"
                                else -> "VÍDEO DEMONSTRATIVO (OPCIONAL)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (demoVideoUri.isNotBlank()) EmeraldActive else if (videoRequired) AmberWarning else ChampagneGold
                        )
                    }
                    Text(
                        text = if (demoVideoUri.isNotBlank()) {
                            "Seu aluno poderá assistir exatamente como você executa este movimento."
                        } else if (videoRequired) {
                            "Para exercícios criados por você, grave ou selecione um vídeo mostrando ao aluno como fazer corretamente."
                        } else {
                            "Se quiser, grave ou anexe seu vídeo demonstrativo na nuvem para este exercício."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (!videoError.isNullOrBlank()) {
                        Text(
                            text = videoError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonAlert
                        )
                    }
                    if (processingVideo) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = ChampagneGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (uploadPercent > 0) "Enviando para nuvem ($uploadPercent%)..." else "Preparando vídeo para nuvem...",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                text = "Gravar Vídeo",
                                icon = Icons.Filled.Videocam,
                                onClick = {
                                    HapticFeedback.tap(context)
                                    val pair = createTrainerVideoCaptureUri(context)
                                    if (pair != null) {
                                        pendingCaptureFile = pair.second
                                        runCatching { captureVideoLauncher.launch(pair.first) }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                tag = "custom_ex_record_video_btn"
                            )
                            LiquidGlassButton(
                                text = "Galeria",
                                icon = Icons.Filled.VideoLibrary,
                                onClick = {
                                    HapticFeedback.tap(context)
                                    pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                modifier = Modifier.weight(1f),
                                tag = "custom_ex_pick_video_btn"
                            )
                        }
                        if (demoVideoUri.isNotBlank()) {
                            TextButton(
                                onClick = { showVideoPreview = true },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Pré-visualizar Vídeo", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val canConfirm = name.isNotBlank() && (!videoRequired || demoVideoUri.isNotBlank()) && !processingVideo
            TextButton(
                enabled = canConfirm,
                onClick = {
                    onAdd(
                        ExerciseItem(
                            name = name.trim(),
                            sets = (sets.toLongOrNull() ?: 4L).coerceIn(1L, 12L),
                            reps = reps.trim().ifBlank { "10-12" },
                            weightKg = (weight.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 500.0),
                            restSec = (rest.toLongOrNull() ?: 60L).coerceIn(15L, 300L),
                            tempo = tempo.trim().ifBlank { "3-1-1-0" },
                            demoVideoUri = demoVideoUri,
                            customByTrainer = if (isEditing) (initialExercise?.customByTrainer == true || demoVideoUri.isNotBlank()) else true,
                            executionCues = cues.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("custom_ex_confirm_add")
            ) {
                Text(
                    text = when {
                        isEditing -> "Salvar Alterações"
                        demoVideoUri.isBlank() -> "Anexe o Vídeo"
                        else -> "Adicionar"
                    },
                    color = if (canConfirm) ChampagneGold else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )

    if (showVideoPreview && demoVideoUri.isNotBlank()) {
        VideoDemoPlayerDialog(
            exerciseName = name.ifBlank { "Prévia do Personal" },
            videoUri = demoVideoUri,
            executionCues = cues,
            onDismiss = { showVideoPreview = false }
        )
    }
}
