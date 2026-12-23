package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseItem
import com.example.data.ExerciseLogEntry
import com.example.data.PaymentRecord
import com.example.data.PendingWorkoutSummary
import com.example.data.Student
import com.example.data.TrainerProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.BarbellPlateCalculatorDialog
import com.example.ui.components.ExerciseMotionVideoDialog
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GoldParticleBurstOverlay
import com.example.ui.components.GoldSquircleCheckbox
import com.example.ui.components.GymHeroBannerCard
import com.example.ui.components.GymTelemetryEqualizer
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.SystemNotificationPermissionCard
import com.example.ui.components.VideoDemoPlayerDialog
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.matchExerciseImageRes
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.MetricMdStyle
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.PersonalProNotifications
import com.example.util.StrengthProgressionEngine
import com.example.util.WorkoutScheduleDecision
import com.example.util.WorkoutScheduleEngine
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tela 05 — /student/workout/active (Execução de Treino Ativo)
 * Regras oficiais:
 * - Se nenhuma ficha estiver liberada pelo Personal -> Tela 08 (Bloqueio).
 * - Se o aluno já concluiu o treino de hoje -> bloqueio automático até o próximo dia de treino
 *   agendado (mesmo que o Personal já tenha criado ou ainda vá criar a próxima ficha!).
 * - Vídeos guia 60 FPS para todos os exercícios + vídeos gravados pelo próprio Personal.
 */
@Composable
fun Screen05ActiveWorkout(
    trainerProfile: TrainerProfile?,
    activeStudent: Student?,
    workouts: List<WorkoutPlan>,
    workoutLogs: List<WorkoutLog> = emptyList(),
    onUpdateStudentPhoto: (studentId: String, photoData: String) -> Unit,
    onNotifyWorkoutStarted: (WorkoutPlan) -> Unit,
    onFinishToSummary: (PendingWorkoutSummary) -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenEvolution: () -> Unit,
    pendingPayment: PaymentRecord? = null,
    preferredWorkoutId: String? = null,
    preferredSplitTab: String? = null,
    onConsumePreferredWorkout: () -> Unit = {},
    onOpenCompletedWorkout: (logId: String, workoutId: String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    contentPadding: PaddingValues
) {
    // Isolamento estrito por aluno: o aluno só visualiza treinos liberados especificamente para o seu ID
    val releasedWorkouts = remember(workouts, activeStudent?.id) {
        if (activeStudent == null) emptyList()
        else workouts
            .filter { !it.templateFlag && it.released && it.studentId == activeStudent.id }
            .sortedBy { plan ->
                val idx = WorkoutScheduleEngine.SPLIT_ORDER.indexOf(plan.splitTab.uppercase())
                if (idx >= 0) idx else 99
            }
    }

    val studentLogs = remember(workoutLogs, activeStudent?.id, activeStudent?.fullName) {
        if (activeStudent == null) emptyList()
        else workoutLogs.filter {
            (it.studentId.isNotBlank() && it.studentId == activeStudent.id) ||
                (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
        }
    }

    // Regra de negócio: aluno não vê treino algum enquanto o Personal não liberar sua ficha individual
    if (releasedWorkouts.isEmpty()) {
        Screen08StudentWaiting(
            trainerProfile = trainerProfile,
            activeStudent = activeStudent,
            onUpdateStudentPhoto = onUpdateStudentPhoto,
            onOpenCopilot = onOpenCopilot,
            onOpenEvolution = onOpenEvolution,
            pendingPayment = pendingPayment,
            onSignOut = onSignOut,
            contentPadding = contentPadding
        )
        return
    }

    // Live clock ticker (1s) so post-workout next-training-day lock counts down and unlocks automatically at 00:00
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val scheduleDecision = remember(activeStudent, releasedWorkouts, studentLogs, nowMillis / 60_000L) {
        WorkoutScheduleEngine.evaluateSchedule(
            student = activeStudent,
            releasedWorkouts = releasedWorkouts,
            studentLogs = studentLogs,
            nowMillis = nowMillis
        )
    }

    val context = LocalContext.current
    var showStudentPhotoDialog by remember { mutableStateOf(false) }

    // Regra de liberação diária: ao terminar o treino, o próximo (pronto ou não) só libera no próximo dia de treino!
    if (scheduleDecision.isLockedUntilNextDay) {
        NextTrainingDayLockedView(
            trainerProfile = trainerProfile,
            activeStudent = activeStudent,
            schedule = scheduleDecision,
            nowMillis = nowMillis,
            pendingPayment = pendingPayment,
            onOpenAvatarDialog = { showStudentPhotoDialog = true },
            onOpenCompletedWorkout = onOpenCompletedWorkout,
            onOpenEvolution = onOpenEvolution,
            onOpenCopilot = onOpenCopilot,
            onSignOut = onSignOut,
            contentPadding = contentPadding
        )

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
        return
    }

    var playingDemoExercise by remember { mutableStateOf<ExerciseItem?>(null) }
    var visualGuideExercise by remember { mutableStateOf<ExerciseItem?>(null) }
    var plateCalcExerciseIdx by remember { mutableStateOf<Int?>(null) }
    var showQuickPlateCalc by remember { mutableStateOf(false) }

    val strengthAnalytics = remember(studentLogs) {
        StrengthProgressionEngine.analyzeStudentStrength(studentLogs)
    }

    val defaultScheduledWorkout = scheduleDecision.activeWorkoutForToday ?: releasedWorkouts.first()
    var selectedWorkoutId by remember(defaultScheduledWorkout.id, activeStudent?.id) {
        mutableStateOf(defaultScheduledWorkout.id)
    }
    LaunchedEffect(preferredWorkoutId, preferredSplitTab, releasedWorkouts) {
        val targetId = preferredWorkoutId?.trim().orEmpty()
        val targetSplit = preferredSplitTab?.trim().orEmpty()
        if (targetId.isNotBlank() || targetSplit.isNotBlank()) {
            val matched = releasedWorkouts.firstOrNull { targetId.isNotBlank() && it.id == targetId }
                ?: releasedWorkouts.firstOrNull { targetSplit.isNotBlank() && it.splitTab.equals(targetSplit, ignoreCase = true) }
            if (matched != null) {
                selectedWorkoutId = matched.id
            }
            onConsumePreferredWorkout()
        }
    }
    val activeWorkout = releasedWorkouts.firstOrNull { it.id == selectedWorkoutId } ?: defaultScheduledWorkout
    val exercises = remember(activeWorkout.id, activeWorkout.exercises) { activeWorkout.parsedExercises() }

    // Session elapsed timer
    var elapsedSeconds by remember(activeWorkout.id) { mutableIntStateOf(0) }
    var notifiedStart by remember(activeWorkout.id) { mutableStateOf(false) }

    // Rest countdown timer + celebratory spark trigger
    var restTotalSeconds by remember { mutableIntStateOf(60) }
    var restRemainingSeconds by remember { mutableIntStateOf(0) }
    var particleBurstTrigger by remember { mutableIntStateOf(0) }

    // Per-set checked map: key = "exIdx_setIdx"
    val completedSetsMap = remember(activeWorkout.id) { mutableStateMapOf<String, Boolean>() }
    val exerciseWeights = remember(activeWorkout.id) {
        mutableStateMapOf<Int, Double>().apply {
            exercises.forEachIndexed { i, ex ->
                val historical = strengthAnalytics.findExercise(ex.name)?.lastWeightKg
                put(i, historical?.takeIf { it > 0.0 } ?: ex.weightKg)
            }
        }
    }

    LaunchedEffect(activeWorkout.id) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(restRemainingSeconds) {
        if (restRemainingSeconds > 0) {
            if (restRemainingSeconds in 1..3) {
                HapticFeedback.restCountdownTick(context)
            }
            delay(1000L)
            restRemainingSeconds = (restRemainingSeconds - 1).coerceAtLeast(0)
            if (restRemainingSeconds == 0) {
                HapticFeedback.restComplete(context)
            }
        }
    }

    val completedCount = completedSetsMap.values.count { it }
    val totalSets = exercises.sumOf { it.sets.toInt().coerceAtLeast(1) }.coerceAtLeast(1)
    var computedVolume by remember { mutableDoubleStateOf(0.0) }
    computedVolume = exercises.mapIndexed { exIdx, ex ->
        val w = exerciseWeights[exIdx] ?: ex.weightKg
        val repsNum = ex.reps.filter(Char::isDigit).take(2).toIntOrNull()?.coerceIn(1, 50) ?: 10
        val checkedInEx = (0 until ex.sets.toInt()).count { setIdx -> completedSetsMap["${exIdx}_$setIdx"] == true }
        checkedInEx * repsNum * w.coerceAtLeast(5.0)
    }.sum()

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Optional Editable Student Avatar + Role Switch
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeStudent != null) {
                        AuraProfileAvatar(
                            photoData = activeStudent.photoData,
                            displayName = activeStudent.fullName,
                            size = 44.dp,
                            showEditBadge = true,
                            onClick = { showStudentPhotoDialog = true },
                            modifier = Modifier.testTag("active_workout_student_avatar")
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TREINO DE HOJE • FICHA ${activeWorkout.splitTab}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = activeWorkout.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair", tint = TextSecondary)
                    }
                }
            }

            // Luxury Iron Gym Active Session Hero Banner
            item {
                val mins = elapsedSeconds / 60
                val secs = elapsedSeconds % 60
                GymHeroBannerCard(
                    eyebrow = "Ficha ${activeWorkout.splitTab} • ${activeWorkout.muscleGroup.ifBlank { "Força & Hipertrofia" }}",
                    title = activeWorkout.title,
                    subtitle = "RPE Alvo ${activeWorkout.rpeTarget}/10 • Ao concluir, o próximo treino liberará no seu próximo dia agendado.",
                    statusBadge = if (restRemainingSeconds > 0) "PAUSA ${restRemainingSeconds}S" else "TREINO DE HOJE",
                    stats = listOf(
                        "%02d:%02d".format(mins, secs) to "Duração",
                        "%.0f kg".format(computedVolume) to "Volume Total",
                        "$completedCount/$totalSets" to "Séries Feitas"
                    ),
                    modifier = Modifier.appleEntrance(1)
                )
            }

            if (pendingPayment != null && !trainerProfile?.pixKey.isNullOrBlank()) {
                item {
                    StudentPendingPixBanner(
                        payment = pendingPayment,
                        trainerProfile = trainerProfile!!
                    )
                }
            }

            // Split sequence indicator: displays today's active split and upcoming locked splits
            if (releasedWorkouts.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(releasedWorkouts, key = { it.id }) { plan ->
                            val selected = plan.id == activeWorkout.id
                            val isScheduledToday = plan.id == defaultScheduledWorkout.id
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassLow)
                                    .border(
                                        1.dp,
                                        if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .then(
                                        if (isScheduledToday) Modifier.clickable {
                                            HapticFeedback.tap(context)
                                            selectedWorkoutId = plan.id
                                        } else Modifier
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isScheduledToday) {
                                    Icon(Icons.Filled.LockClock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = if (isScheduledToday) {
                                        "Ficha ${plan.splitTab} • HOJE"
                                    } else {
                                        "Ficha ${plan.splitTab} • Próximo dia"
                                    },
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

            // Circular Animated Rest Timer Card (-15s / +15s / Pular)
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
                        val targetProgress = if (restRemainingSeconds > 0 && restTotalSeconds > 0) {
                            restRemainingSeconds.toFloat() / restTotalSeconds.toFloat()
                        } else {
                            completedCount.toFloat() / totalSets.toFloat()
                        }
                        val progress by animateFloatAsState(
                            targetValue = targetProgress.coerceIn(0f, 1f),
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
                            label = "appleRestArc"
                        )

                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = GlassMedium,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(ImperialGold, LightGold, EmeraldActive, ImperialGold)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                if (progress > 0.02f) {
                                    val tipAngle = (-90f + 360f * progress.coerceIn(0f, 1f)) * (PI / 180.0)
                                    val r = arcSize.width / 2f
                                    val cx = size.width / 2f + (cos(tipAngle) * r).toFloat()
                                    val cy = size.height / 2f + (sin(tipAngle) * r).toFloat()
                                    drawCircle(
                                        color = LightGold.copy(alpha = 0.45f),
                                        radius = 8.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 3.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (restRemainingSeconds > 0) "${restRemainingSeconds}s" else "$completedCount/$totalSets",
                                    style = MetricMdStyle,
                                    color = if (restRemainingSeconds > 0) ChampagneGold else TextPrimary
                                )
                                Text(
                                    text = if (restRemainingSeconds > 0) "DESCANSO" else "SÉRIES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GymTelemetryEqualizer(barCount = 4, maxHeight = 14.dp)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                val mins = elapsedSeconds / 60
                                val secs = elapsedSeconds % 60
                                Text(
                                    text = "%02d:%02d • %.0f kg".format(mins, secs, computedVolume),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                            Text(
                                text = if (restRemainingSeconds > 0) "Recuperação entre séries" else "Marque uma série para iniciar a pausa",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RestPillButton(
                                    label = "-15s",
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        restRemainingSeconds = (restRemainingSeconds - 15).coerceAtLeast(0)
                                    },
                                    modifier = Modifier.weight(1f).testTag("rest_minus_15")
                                )
                                RestPillButton(
                                    label = "+15s",
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        restRemainingSeconds += 15
                                        if (restRemainingSeconds > restTotalSeconds) restTotalSeconds = restRemainingSeconds
                                    },
                                    modifier = Modifier.weight(1f).testTag("rest_plus_15")
                                )
                                RestPillButton(
                                    label = "Pular",
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        restRemainingSeconds = 0
                                    },
                                    modifier = Modifier.weight(1f).testTag("rest_skip")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ImperialGold.copy(alpha = 0.14f))
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                            .clickable {
                                HapticFeedback.tap(context)
                                showQuickPlateCalc = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("active_workout_plate_calculator_cta"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = "Abrir calculadora de anilhas e 1RM",
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Calculadora de Anilhas na Barra & Estimador 1RM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold
                        )
                    }
                }
            }

            // Exercise Cards with Tactile Set Checklist, Live PR Detection, Plate Calc & Video Guide
            itemsIndexed(exercises) { exIdx, exercise ->
                val currentWeight = exerciseWeights[exIdx] ?: exercise.weightKg
                val exHistory = remember(strengthAnalytics, exercise.name) {
                    strengthAnalytics.findExercise(exercise.name)
                }
                val repCount = remember(exercise.reps) {
                    StrengthProgressionEngine.parseRepresentativeReps(exercise.reps)
                }
                val isLivePr = remember(strengthAnalytics, exercise.name, currentWeight, repCount) {
                    StrengthProgressionEngine.isNewPersonalRecord(
                        exerciseName = exercise.name,
                        weightKg = currentWeight,
                        reps = repCount,
                        analytics = strengthAnalytics
                    )
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    borderBrush = if (isLivePr) VipGoldBorderBrush else SpecularRimBrush,
                    specularSheen = isLivePr,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${exIdx + 1}. ${exercise.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isLivePr) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ImperialGold)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = "Novo recorde pessoal",
                                            tint = OnPrimaryObsidian,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "NOVO PR!",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = OnPrimaryObsidian
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${exercise.sets} séries • ${exercise.reps} reps • Pausa ${exercise.restSec}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (exHistory != null) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "Última: ${StrengthProgressionEngine.formatKg(exHistory.lastWeightKg)}kg • PR: ${StrengthProgressionEngine.formatKg(exHistory.bestWeightKg)}kg • Meta: ${StrengthProgressionEngine.formatKg(exHistory.suggestedNextWeightKg)}kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLivePr) ChampagneGold else EmeraldActive
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GlassMedium)
                                .border(1.dp, if (isLivePr) VipGoldBorderBrush else SpecularRimBrush, RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "−",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedback.weightPlateTick(context, isUp = false)
                                        exerciseWeights[exIdx] = (currentWeight - 2.5).coerceAtLeast(0.0)
                                    }
                                    .padding(horizontal = 6.dp)
                            )
                            Text(
                                text = "${StrengthProgressionEngine.formatKg(currentWeight)} kg",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isLivePr) ChampagneGold else TextPrimary
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticFeedback.weightPlateTick(context, isUp = true)
                                        exerciseWeights[exIdx] = (currentWeight + 2.5).coerceAtMost(500.0)
                                    }
                                    .padding(horizontal = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Personal Trainer Video Demo / 60FPS Video Guide + Barbell Plate Calculator Shortcut
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (exercise.demoVideoUri.isNotBlank()) ImperialGold.copy(alpha = 0.16f)
                                    else GlassMedium
                                )
                                .border(
                                    1.dp,
                                    if (exercise.demoVideoUri.isNotBlank()) VipGoldBorderBrush else SpecularRimBrush,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    HapticFeedback.tap(context)
                                    if (exercise.demoVideoUri.isNotBlank()) {
                                        playingDemoExercise = exercise
                                    } else {
                                        visualGuideExercise = exercise
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("active_ex_demo_$exIdx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (exercise.demoVideoUri.isNotBlank()) Icons.Filled.Videocam else Icons.Filled.PlayCircleFilled,
                                contentDescription = null,
                                tint = if (exercise.demoVideoUri.isNotBlank()) LightGold else ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (exercise.demoVideoUri.isNotBlank()) {
                                    "Vídeo do Personal"
                                } else {
                                    "Vídeo Guia (${exercise.tempo})"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (exercise.demoVideoUri.isNotBlank()) LightGold else ChampagneGold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(ImperialGold.copy(alpha = 0.14f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp))
                                .clickable {
                                    HapticFeedback.tap(context)
                                    plateCalcExerciseIdx = exIdx
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("active_ex_plates_$exIdx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Calculate,
                                contentDescription = "Calcular anilhas para ${exercise.name}",
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Anilhas",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    for (setIdx in 0 until exercise.sets.toInt().coerceAtLeast(1)) {
                        val key = "${exIdx}_$setIdx"
                        val isDone = completedSetsMap[key] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDone) EmeraldActive.copy(alpha = 0.10f) else GlassMedium)
                                .border(
                                    1.dp,
                                    if (isDone) EmeraldActive.copy(alpha = 0.35f) else Color(0x14FFFFFF),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Série ${setIdx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDone) EmeraldActive else TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${StrengthProgressionEngine.formatKg(currentWeight)} kg × ${exercise.reps}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.width(8.dp))
                            GoldSquircleCheckbox(
                                checked = isDone,
                                onCheckedChange = { nowChecked ->
                                    completedSetsMap[key] = nowChecked
                                    if (nowChecked) {
                                        if (!notifiedStart) {
                                            notifiedStart = true
                                            onNotifyWorkoutStarted(activeWorkout)
                                        }
                                        HapticFeedback.setComplete(context)
                                        particleBurstTrigger += 1
                                        restTotalSeconds = exercise.restSec.toInt().coerceAtLeast(15)
                                        restRemainingSeconds = restTotalSeconds
                                    } else {
                                        HapticFeedback.tap(context)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Concluir Treino CTA -> Screen 14 (Summary, PR Celebration & Borg RPE)
            item {
                GoldFlowButton(
                    text = "Concluir Treino ($completedCount/$totalSets séries)",
                    icon = Icons.Filled.CheckCircle,
                    onClick = {
                        HapticFeedback.workoutComplete(context)
                        val prevBests = mutableMapOf<String, Double>()
                        val loggedEntries = exercises.mapIndexedNotNull { exIdx, ex ->
                            val setsTarget = ex.sets.toInt().coerceAtLeast(1)
                            val checkedInEx = (0 until setsTarget).count { setIdx ->
                                completedSetsMap["${exIdx}_$setIdx"] == true
                            }
                            if (completedCount > 0 && checkedInEx == 0) {
                                null
                            } else {
                                val effectiveSets = if (checkedInEx > 0) checkedInEx else setsTarget
                                val w = (exerciseWeights[exIdx] ?: ex.weightKg).coerceAtLeast(0.0)
                                val reps = StrengthProgressionEngine.parseRepresentativeReps(ex.reps)
                                val est1Rm = StrengthProgressionEngine.estimate1RmEpley(w, reps)
                                val vol = effectiveSets * reps * w
                                val isPr = StrengthProgressionEngine.isNewPersonalRecord(
                                    exerciseName = ex.name,
                                    weightKg = w,
                                    reps = reps,
                                    analytics = strengthAnalytics
                                )
                                strengthAnalytics.findExercise(ex.name)?.let { hist ->
                                    prevBests[ex.name] = hist.bestWeightKg
                                }
                                ExerciseLogEntry(
                                    name = ex.name,
                                    weightKg = w,
                                    reps = reps.toLong(),
                                    setsCompleted = effectiveSets.toLong(),
                                    estimated1RmKg = est1Rm,
                                    volumeKg = vol,
                                    prAchieved = isPr
                                )
                            }
                        }
                        onFinishToSummary(
                            PendingWorkoutSummary(
                                workout = activeWorkout,
                                durationMinutes = (elapsedSeconds / 60L).coerceAtLeast(1L),
                                totalVolumeKg = computedVolume,
                                completedSets = completedCount.toLong(),
                                exerciseLogs = loggedEntries,
                                previousBestWeights = prevBests
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "active_workout_finish_cta"
                )
            }
        }

        GoldParticleBurstOverlay(
            triggerKey = particleBurstTrigger,
            modifier = Modifier.fillMaxSize()
        )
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

    playingDemoExercise?.let { ex ->
        VideoDemoPlayerDialog(
            exerciseName = ex.name,
            videoUri = ex.demoVideoUri,
            executionCues = ex.executionCues,
            onDismiss = { playingDemoExercise = null }
        )
    }

    visualGuideExercise?.let { ex ->
        ExerciseMotionVideoDialog(
            title = ex.name,
            muscleGroup = activeWorkout.muscleGroup.ifBlank { "Treino" },
            tempoLabel = ex.tempo.ifBlank { "3-1-1-0" },
            imageResId = matchExerciseImageRes(ex.name, activeWorkout.muscleGroup),
            cues = buildList {
                if (ex.executionCues.isNotBlank()) add(ex.executionCues)
                add("Mantenha postura firme e controle total na fase excêntrica.")
                add("Respeite o descanso prescrito de ${ex.restSec}s entre séries.")
            },
            onDismiss = { visualGuideExercise = null }
        )
    }

    plateCalcExerciseIdx?.let { idx ->
        val ex = exercises.getOrNull(idx)
        if (ex != null) {
            BarbellPlateCalculatorDialog(
                initialWeightKg = exerciseWeights[idx] ?: ex.weightKg,
                initialReps = StrengthProgressionEngine.parseRepresentativeReps(ex.reps),
                exerciseName = ex.name,
                onApplyWeight = { appliedKg ->
                    exerciseWeights[idx] = appliedKg
                    plateCalcExerciseIdx = null
                },
                onDismiss = { plateCalcExerciseIdx = null }
            )
        }
    }

    if (showQuickPlateCalc) {
        val firstWeight = exerciseWeights[0] ?: exercises.firstOrNull()?.weightKg ?: 60.0
        BarbellPlateCalculatorDialog(
            initialWeightKg = firstWeight,
            initialReps = 10,
            exerciseName = null,
            onApplyWeight = null,
            onDismiss = { showQuickPlateCalc = false }
        )
    }
}

/**
 * Post-Workout Recovery Gate:
 * Shown immediately after finishing a workout; keeps the next workout locked (whether already created
 * by the Personal or not) until the student's next scheduled training day.
 */
@Composable
private fun NextTrainingDayLockedView(
    trainerProfile: TrainerProfile?,
    activeStudent: Student?,
    schedule: WorkoutScheduleDecision,
    nowMillis: Long,
    pendingPayment: PaymentRecord?,
    onOpenAvatarDialog: () -> Unit,
    onOpenCompletedWorkout: (logId: String, workoutId: String) -> Unit,
    onOpenEvolution: () -> Unit,
    onOpenCopilot: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val countdown = schedule.nextTrainingDateMillis?.let {
        WorkoutScheduleEngine.formatCountdown(it, nowMillis)
    } ?: "--:--:--"

    // Automatically schedule a real Android background alert so the student is notified on their next training day even with the app closed!
    LaunchedEffect(schedule.nextTrainingDateMillis, activeStudent?.fullName, schedule.nextExpectedSplit) {
        val unlockMs = schedule.nextTrainingDateMillis
        if (unlockMs != null) {
            PersonalProNotifications.scheduleNextTrainingDayAlert(
                context = context,
                studentName = activeStudent?.fullName.orEmpty(),
                nextSplit = schedule.nextPreparedWorkout?.splitTab ?: schedule.nextExpectedSplit,
                unlockMidnightMillis = unlockMs
            )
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().appleEntrance(0),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (activeStudent != null) {
                            AuraProfileAvatar(
                                photoData = activeStudent.photoData,
                                displayName = activeStudent.fullName,
                                size = 44.dp,
                                showEditBadge = true,
                                onClick = onOpenAvatarDialog
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column {
                            Text("DESCANSO & RECUPERAÇÃO", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                            Text("Treino Concluído!", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        }
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair", tint = TextSecondary)
                    }
                }
            }

            if (pendingPayment != null && !trainerProfile?.pixKey.isNullOrBlank()) {
                item {
                    StudentPendingPixBanner(payment = pendingPayment, trainerProfile = trainerProfile!!)
                }
            }

            // Completed Workout Celebration Card (tap to open full completed workout detail screen)
            schedule.lastCompletedLog?.let { log ->
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(1)
                            .testTag("completed_workout_summary_card"),
                        cornerRadius = 24.dp,
                        fillColor = EmeraldActive.copy(alpha = 0.10f),
                        borderBrush = Brush.linearGradient(listOf(EmeraldActive.copy(alpha = 0.65f), ChampagneGold.copy(alpha = 0.4f))),
                        contentPadding = PaddingValues(18.dp),
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenCompletedWorkout(log.id, log.workoutId)
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldActive.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(26.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("TREINO FINALIZADO COM SUCESSO", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                                Text(log.workoutTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${log.durationMinutes} min • ${"%.0f".format(log.totalVolumeKg)} kg • RPE ${log.rpeAchieved}/10",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Toque para ver detalhes, cargas e PRs →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold
                                )
                            }
                        }
                    }
                }
            }

            // Next Training Day Lock Card + Live Countdown
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(2)
                        .testTag("workout_next_day_lock_card"),
                    cornerRadius = 26.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.16f))
                                .border(1.5.dp, VipGoldBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.LockClock, contentDescription = null, tint = LightGold, modifier = Modifier.size(30.dp))
                        }

                        VipGoldBadge(label = "PRÓXIMO TREINO BLOQUEADO")

                        Text(
                            text = "Liberado em ${schedule.nextTrainingDayLabel}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Dia ${schedule.nextTrainingDateFormatted} às 00:00",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianCanvas.copy(alpha = 0.78f))
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(16.dp))
                                .padding(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = LightGold
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        // Weekly Training Schedule Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..7).forEach { isoDay ->
                                val isTrainingDay = isoDay in schedule.scheduledTrainingDays
                                val isToday = isoDay == schedule.todayIsoDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isToday -> EmeraldActive.copy(alpha = 0.20f)
                                                isTrainingDay -> ImperialGold.copy(alpha = 0.18f)
                                                else -> GlassMedium
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                isToday -> EmeraldActive.copy(alpha = 0.6f)
                                                isTrainingDay -> ChampagneGold.copy(alpha = 0.5f)
                                                else -> Color(0x14FFFFFF)
                                            },
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = WorkoutScheduleEngine.shortDayLabel(isoDay),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            isToday -> EmeraldActive
                                            isTrainingDay -> ChampagneGold
                                            else -> TextSecondary
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        // Next Split Status (whether trainer already built it or not!)
                        val prepared = schedule.nextPreparedWorkout
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (prepared != null) {
                                    "Seu Personal já preparou a Ficha ${prepared.splitTab} (${prepared.title}). Ela será liberada automaticamente no seu próximo dia de treino."
                                } else {
                                    "Próxima etapa: Ficha ${schedule.nextExpectedSplit}. Mesmo quando o Personal finalizar ou atualizar a ficha, ela só será liberada no seu próximo dia de treino."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Background Unlock Notification Permission Prompt
            item {
                SystemNotificationPermissionCard(
                    title = "Avisar Quando o Próximo Treino Liberar",
                    description = "Ative as notificações do Android para receber o aviso automático no dia ${schedule.nextTrainingDateFormatted}, mesmo com o app fechado."
                )
            }

            // Helpful recovery actions while resting
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        text = "Evolução & IA",
                        icon = Icons.Filled.ShowChart,
                        onClick = onOpenEvolution,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassButton(
                        text = "Dieta & Sono",
                        icon = Icons.Filled.AutoAwesome,
                        onClick = onOpenCopilot,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RestPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(GlassMedium)
            .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ChampagneGold
        )
    }
}
