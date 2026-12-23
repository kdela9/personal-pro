package com.example.util

import com.example.data.ExerciseItem
import com.example.data.Student
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WorkoutScheduleDecision(
    val isLockedUntilNextDay: Boolean,
    val lastCompletedLog: WorkoutLog?,
    val nextTrainingDateMillis: Long?,
    val nextTrainingDayLabel: String,
    val nextTrainingDateFormatted: String,
    val scheduledTrainingDays: Set<Int>, // Calendar-independent ISO: 1=Seg .. 7=Dom
    val todayIsoDay: Int,
    val nextExpectedSplit: String,
    val activeWorkoutForToday: WorkoutPlan?,
    val nextPreparedWorkout: WorkoutPlan?
)

/**
 * Engine determinística para:
 * 1. Garantir fichas A, B e C sempre distintas (nunca repetindo o mesmo treino entre abas).
 * 2. Controlar o bloqueio pós-treino: quando o aluno termina o treino de hoje, o próximo treino
 *    (tenha o Personal já criado/liberado ou não) só é liberado no próximo dia de treino agendado.
 */
object WorkoutScheduleEngine {

    val SPLIT_ORDER = listOf("A", "B", "C", "D", "E")

    /** ISO DayOfWeek: 1 = Seg, 2 = Ter, 3 = Qua, 4 = Qui, 5 = Sex, 6 = Sáb, 7 = Dom */
    fun shortDayLabel(isoDay: Int): String = when (isoDay) {
        1 -> "SEG"
        2 -> "TER"
        3 -> "QUA"
        4 -> "QUI"
        5 -> "SEX"
        6 -> "SÁB"
        else -> "DOM"
    }

    fun fullDayLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Segunda-feira"
        2 -> "Terça-feira"
        3 -> "Quarta-feira"
        4 -> "Quinta-feira"
        5 -> "Sexta-feira"
        6 -> "Sábado"
        else -> "Domingo"
    }

    fun defaultTrainingDaysForFrequency(weeklyFrequency: Long): Set<Int> {
        return when (weeklyFrequency.coerceIn(1L, 7L).toInt()) {
            1 -> setOf(1)
            2 -> setOf(1, 4)
            3 -> setOf(1, 3, 5)
            4 -> setOf(1, 2, 4, 5)
            5 -> setOf(1, 2, 3, 4, 5)
            6 -> setOf(1, 2, 3, 4, 5, 6)
            else -> setOf(1, 2, 3, 4, 5, 6, 7)
        }
    }

    fun parseTrainingDays(raw: String, weeklyFrequency: Long): Set<Int> {
        val parsed = raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return if (parsed.isNotEmpty()) parsed else defaultTrainingDaysForFrequency(weeklyFrequency)
    }

    fun encodeTrainingDays(days: Set<Int>): String =
        days.filter { it in 1..7 }.sorted().joinToString(",")

    fun defaultMuscleGroupForSplit(splitTab: String): String = when (splitTab.uppercase()) {
        "A" -> "Peito, Ombros & Tríceps"
        "B" -> "Costas, Posterior & Bíceps"
        "C" -> "Pernas, Quadríceps & Core"
        "D" -> "Ombros, Trapézio & Braços"
        "E" -> "Glúteos, Posterior & Core"
        else -> "Peito, Ombros & Tríceps"
    }

    fun defaultTitleForSplit(splitTab: String, goal: String?): String {
        val cleanGoal = goal?.trim().orEmpty().ifBlank { "Hipertrofia" }
        return when (splitTab.uppercase()) {
            "A" -> "$cleanGoal — Ficha A (Empurrar)"
            "B" -> "$cleanGoal — Ficha B (Puxar)"
            "C" -> "$cleanGoal — Ficha C (Inferiores)"
            "D" -> "$cleanGoal — Ficha D (Ombros & Braços)"
            "E" -> "$cleanGoal — Ficha E (Glúteos & Posterior)"
            else -> "$cleanGoal — Ficha A (Empurrar)"
        }
    }

    /** Exercícios iniciais totalmente distintos para Fichas A, B, C, D e E */
    fun defaultExercisesForSplit(splitTab: String): List<ExerciseItem> = when (splitTab.uppercase()) {
        "A" -> listOf(
            ExerciseItem(
                name = "Supino Inclinado com Halteres",
                sets = 4,
                reps = "10-12",
                weightKg = 24.0,
                restSec = 75,
                tempo = "3-1-1-0",
                executionCues = "Banco a 30°, escápulas retraídas e descida controlada em 3s."
            ),
            ExerciseItem(
                name = "Crucifixo Inclinado / Peck Deck",
                sets = 3,
                reps = "12-15",
                weightKg = 15.0,
                restSec = 60,
                tempo = "2-1-2-0",
                executionCues = "Cotovelos levemente flexionados, foco na adução peitoral."
            ),
            ExerciseItem(
                name = "Elevação Lateral no Plano Escapular",
                sets = 4,
                reps = "12-15",
                weightKg = 10.0,
                restSec = 45,
                tempo = "2-1-2-0",
                executionCues = "Eleve no plano escapular até a linha do ombro sem encolher trapézio."
            ),
            ExerciseItem(
                name = "Tríceps Pulley / Corda na Polia",
                sets = 3,
                reps = "12-15",
                weightKg = 20.0,
                restSec = 60,
                tempo = "2-1-2-0",
                executionCues = "Cotovelos fixos ao tronco, abra a corda no final da extensão."
            )
        )

        "B" -> listOf(
            ExerciseItem(
                name = "Puxada Alta na Polia (Dorsal)",
                sets = 4,
                reps = "10-12",
                weightKg = 45.0,
                restSec = 75,
                tempo = "2-1-2-0",
                executionCues = "Deprima os ombros antes de puxar a barra em direção ao peito."
            ),
            ExerciseItem(
                name = "Remada Curvada Biomecânica",
                sets = 4,
                reps = "8-10",
                weightKg = 40.0,
                restSec = 90,
                tempo = "2-1-2-0",
                executionCues = "Coluna neutra, puxe a barra para a linha umbilical segurando 1s no pico."
            ),
            ExerciseItem(
                name = "Remada Baixa Triângulo na Polia",
                sets = 3,
                reps = "10-12",
                weightKg = 35.0,
                restSec = 60,
                tempo = "2-1-3-0",
                executionCues = "Peito aberto, traga o triângulo ao umbigo fechando as escápulas."
            ),
            ExerciseItem(
                name = "Rosca Bíceps Estrita com Halteres",
                sets = 3,
                reps = "10-12",
                weightKg = 14.0,
                restSec = 60,
                tempo = "2-1-3-0",
                executionCues = "Sem embalo lombar; controle a fase excêntrica até quase estender."
            )
        )

        "C" -> listOf(
            ExerciseItem(
                name = "Agachamento Livre com Barra",
                sets = 4,
                reps = "8-10",
                weightKg = 60.0,
                restSec = 90,
                tempo = "3-1-1-0",
                executionCues = "Abdômen travado, joelhos alinhados aos pés e descida abaixo da paralela."
            ),
            ExerciseItem(
                name = "Leg Press 45° Biomecânico",
                sets = 4,
                reps = "10-12",
                weightKg = 120.0,
                restSec = 90,
                tempo = "3-1-1-0",
                executionCues = "Mantenha o sacro colado ao encosto e não trave os joelhos no topo."
            ),
            ExerciseItem(
                name = "Cadeira Extensora (Foco Quadríceps)",
                sets = 3,
                reps = "12-15",
                weightKg = 45.0,
                restSec = 60,
                tempo = "2-1-3-0",
                executionCues = "Segure 1s no topo contraindo o quadríceps e controle a descida."
            ),
            ExerciseItem(
                name = "Prancha Isométrica & Estabilidade Core",
                sets = 3,
                reps = "45s",
                weightKg = 0.0,
                restSec = 45,
                tempo = "ISOMETRIA",
                executionCues = "Glúteos e abdômen contraídos, mantenha ombros, quadril e tornozelos alinhados."
            )
        )

        "D" -> listOf(
            ExerciseItem(
                name = "Desenvolvimento Militar com Halteres",
                sets = 4,
                reps = "8-10",
                weightKg = 20.0,
                restSec = 75,
                tempo = "3-1-1-0",
                executionCues = "Banco a 80°, abdômen firme e empurre acima da cabeça com controle."
            ),
            ExerciseItem(
                name = "Elevação Lateral no Plano Escapular",
                sets = 4,
                reps = "12-15",
                weightKg = 10.0,
                restSec = 45,
                tempo = "2-1-2-0",
                executionCues = "Eleve até a linha dos ombros mantendo tensão contínua no deltoide lateral."
            ),
            ExerciseItem(
                name = "Crucifixo Invertido (Posterior de Ombro)",
                sets = 3,
                reps = "12-15",
                weightKg = 12.0,
                restSec = 60,
                tempo = "2-1-2-0",
                executionCues = "Peito apoiado, abra os braços focando no deltoide posterior."
            ),
            ExerciseItem(
                name = "Rosca Martelo (Braquial e Antebraço)",
                sets = 3,
                reps = "10-12",
                weightKg = 14.0,
                restSec = 60,
                tempo = "2-1-2-0",
                executionCues = "Pegada neutra sem avançar os cotovelos, controle total na descida."
            ),
            ExerciseItem(
                name = "Tríceps Francês / Testa na Polia",
                sets = 3,
                reps = "10-12",
                weightKg = 22.0,
                restSec = 60,
                tempo = "3-1-1-0",
                executionCues = "Alongue completamente a cabeça longa do tríceps atrás da cabeça."
            )
        )

        else -> listOf(
            ExerciseItem(
                name = "Elevação Pélvica com Barra (Hip Thrust)",
                sets = 4,
                reps = "10-12",
                weightKg = 70.0,
                restSec = 90,
                tempo = "2-2-1-0",
                executionCues = "Escápulas apoiadas no banco, segure 2s no topo contraindo máximo os glúteos."
            ),
            ExerciseItem(
                name = "Stiff com Barra / Halteres (Posterior)",
                sets = 4,
                reps = "10-12",
                weightKg = 40.0,
                restSec = 75,
                tempo = "3-1-1-0",
                executionCues = "Quadril para trás, coluna neutra e barra deslizando rente às pernas."
            ),
            ExerciseItem(
                name = "Mesa Flexora (Isquiotibiais)",
                sets = 4,
                reps = "12-15",
                weightKg = 35.0,
                restSec = 60,
                tempo = "2-1-3-0",
                executionCues = "Quadril pressionado contra o banco, flexione sem compensar com a lombar."
            ),
            ExerciseItem(
                name = "Afundo Búlgaro com Halteres",
                sets = 3,
                reps = "10-12",
                weightKg = 14.0,
                restSec = 75,
                tempo = "3-1-1-0",
                executionCues = "Tronco levemente inclinado à frente para maximizar ativação de glúteo."
            ),
            ExerciseItem(
                name = "Abdominal Infra / Prancha Dinâmica",
                sets = 3,
                reps = "15-20",
                weightKg = 0.0,
                restSec = 45,
                tempo = "2-1-2-0",
                executionCues = "Lombar estável, aproxime a pelve das costelas expirando na subida."
            )
        )
    }

    private fun calendarToIsoDay(cal: Calendar): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
    }

    private fun startOfDay(cal: Calendar): Calendar {
        return (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun nextScheduledTrainingDayAfter(completedDate: Calendar, trainingDays: Set<Int>): Calendar {
        val candidate = startOfDay(completedDate)
        val safeDays = trainingDays.ifEmpty { setOf(1, 3, 5) }
        for (offset in 1..7) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
            if (calendarToIsoDay(candidate) in safeDays) {
                return candidate
            }
        }
        return startOfDay(completedDate).apply { add(Calendar.DAY_OF_YEAR, 1) }
    }

    private fun inferSplitTab(log: WorkoutLog, allWorkouts: List<WorkoutPlan>): String {
        val byId = allWorkouts.firstOrNull { it.id.isNotBlank() && it.id == log.workoutId }
        if (byId != null && byId.splitTab in SPLIT_ORDER) return byId.splitTab
        val titleUp = log.workoutTitle.uppercase(Locale.ROOT)
        return when {
            titleUp.contains("FICHA E") || titleUp.contains("TREINO E") -> "E"
            titleUp.contains("FICHA D") || titleUp.contains("TREINO D") -> "D"
            titleUp.contains("FICHA C") || titleUp.contains("TREINO C") || titleUp.contains("PERNA") -> "C"
            titleUp.contains("FICHA B") || titleUp.contains("TREINO B") || titleUp.contains("COSTA") -> "B"
            else -> "A"
        }
    }

    /**
     * Rotaciona dinamicamente entre as fichas efetivamente configuradas para o aluno
     * (ex: A->B->A para 2 fichas, A->B->C->A para 3, A->B->C->D->E->A para 5).
     */
    private fun nextSplitInRotation(lastSplit: String, configuredSplits: List<String>): String {
        val ordered = configuredSplits
            .map { it.uppercase(Locale.ROOT) }
            .filter { it in SPLIT_ORDER }
            .distinct()
            .sortedBy { SPLIT_ORDER.indexOf(it) }

        if (ordered.size >= 2) {
            val idx = ordered.indexOf(lastSplit.uppercase(Locale.ROOT))
            return if (idx >= 0) ordered[(idx + 1) % ordered.size] else ordered.first()
        }
        // Quando o aluno ainda tem 0 ou 1 ficha liberada, aponta a próxima letra sequencial
        val globalIdx = SPLIT_ORDER.indexOf(lastSplit.uppercase(Locale.ROOT)).coerceAtLeast(0)
        return SPLIT_ORDER[(globalIdx + 1) % SPLIT_ORDER.size]
    }

    /**
     * Avalia se o aluno pode treinar agora ou se está em período de recuperação/bloqueio
     * até o próximo dia de treino agendado.
     */
    fun evaluateSchedule(
        student: Student?,
        releasedWorkouts: List<WorkoutPlan>,
        studentLogs: List<WorkoutLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): WorkoutScheduleDecision {
        val trainingDays = parseTrainingDays(
            raw = student?.trainingDays.orEmpty(),
            weeklyFrequency = student?.weeklyFrequency ?: 4L
        )
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayStart = startOfDay(nowCal)
        val todayIso = calendarToIsoDay(nowCal)

        // Sort released student workouts deterministically A -> B -> C -> D -> E (excluding templates)
        val sortedReleased = releasedWorkouts
            .filter { !it.templateFlag }
            .sortedBy { plan ->
                val idx = SPLIT_ORDER.indexOf(plan.splitTab.uppercase())
                if (idx >= 0) idx else 99
            }

        val lastLog = studentLogs
            .filter { it.createdAt != null }
            .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
            ?: studentLogs.firstOrNull()

        if (lastLog == null) {
            // Aluno ainda não concluiu nenhum treino -> libera a primeira ficha (Ficha A) imediatamente
            return WorkoutScheduleDecision(
                isLockedUntilNextDay = false,
                lastCompletedLog = null,
                nextTrainingDateMillis = null,
                nextTrainingDayLabel = fullDayLabel(todayIso),
                nextTrainingDateFormatted = formatShortDate(todayStart.time),
                scheduledTrainingDays = trainingDays,
                todayIsoDay = todayIso,
                nextExpectedSplit = sortedReleased.firstOrNull()?.splitTab ?: "A",
                activeWorkoutForToday = sortedReleased.firstOrNull(),
                nextPreparedWorkout = sortedReleased.firstOrNull()
            )
        }

        val lastLogMillis = lastLog.createdAt?.toDate()?.time ?: nowMillis
        val lastLogCal = Calendar.getInstance().apply { timeInMillis = lastLogMillis }
        val nextUnlockCal = nextScheduledTrainingDayAfter(lastLogCal, trainingDays)

        val lastSplit = inferSplitTab(lastLog, sortedReleased)
        val nextSplit = nextSplitInRotation(lastSplit, sortedReleased.map { it.splitTab })
        val nextPrepared = sortedReleased.firstOrNull { it.splitTab.equals(nextSplit, ignoreCase = true) }

        val isLocked = todayStart.timeInMillis < nextUnlockCal.timeInMillis

        // Choose which workout unlocks on the next training day:
        // Prefer the exact next split (A->B->C->D->E->A); fall back cleanly if only 1 split exists
        val activeWhenUnlocked = nextPrepared
            ?: sortedReleased.firstOrNull { !it.splitTab.equals(lastSplit, ignoreCase = true) }
            ?: sortedReleased.firstOrNull()

        val nextIso = calendarToIsoDay(nextUnlockCal)
        val tomorrowStart = (todayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val dayPrefix = if (nextUnlockCal.timeInMillis == tomorrowStart.timeInMillis) {
            "Amanhã (${fullDayLabel(nextIso)})"
        } else {
            fullDayLabel(nextIso)
        }

        return WorkoutScheduleDecision(
            isLockedUntilNextDay = isLocked,
            lastCompletedLog = lastLog,
            nextTrainingDateMillis = nextUnlockCal.timeInMillis,
            nextTrainingDayLabel = dayPrefix,
            nextTrainingDateFormatted = formatShortDate(nextUnlockCal.time),
            scheduledTrainingDays = trainingDays,
            todayIsoDay = todayIso,
            nextExpectedSplit = nextSplit,
            activeWorkoutForToday = if (isLocked) null else activeWhenUnlocked,
            nextPreparedWorkout = nextPrepared
        )
    }

    fun formatShortDate(date: Date): String {
        val sdf = SimpleDateFormat("dd/MM", Locale("pt", "BR"))
        return sdf.format(date)
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
        val diffSec = ((targetMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val days = diffSec / 86400L
        val hours = (diffSec % 86400L) / 3600L
        val mins = (diffSec % 3600L) / 60L
        val secs = diffSec % 60L
        return if (days > 0L) {
            "${days}d %02dh %02dm %02ds".format(hours, mins, secs)
        } else {
            "%02dh %02dm %02ds".format(hours, mins, secs)
        }
    }
}
