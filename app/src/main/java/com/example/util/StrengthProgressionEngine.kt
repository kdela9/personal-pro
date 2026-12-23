package com.example.util

import com.example.data.WorkoutLog
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class BarbellOption(
    val label: String,
    val shortLabel: String,
    val weightKg: Double
)

data class PlateLoadingResult(
    val targetWeightKg: Double,
    val barWeightKg: Double,
    val loadedWeightKg: Double,
    val perSideWeightKg: Double,
    val platesPerSide: List<Double>,
    val remainderKg: Double
)

data class StrengthZone(
    val percent: Int,
    val label: String,
    val repRange: String,
    val weightKg: Double
)

data class ExerciseHistoryPoint(
    val dateLabel: String,
    val timestampMillis: Long,
    val weightKg: Double,
    val reps: Int,
    val estimated1RmKg: Double,
    val prAchieved: Boolean
)

data class ExerciseProgressionSummary(
    val normalizedKey: String,
    val displayName: String,
    val bestWeightKg: Double,
    val best1RmKg: Double,
    val bestDateLabel: String,
    val lastWeightKg: Double,
    val lastReps: Int,
    val firstWeightKg: Double,
    val progressionPercent: Double,
    val suggestedNextWeightKg: Double,
    val sessionCount: Int,
    val history: List<ExerciseHistoryPoint>
)

data class StudentStrengthAnalytics(
    val exercises: List<ExerciseProgressionSummary> = emptyList(),
    val totalPrsCount: Int = 0,
    val top1RmKg: Double = 0.0,
    val top1RmExerciseName: String = ""
) {
    private val byKey: Map<String, ExerciseProgressionSummary> by lazy {
        exercises.associateBy { it.normalizedKey }
    }

    fun findExercise(name: String): ExerciseProgressionSummary? =
        byKey[StrengthProgressionEngine.normalizeExerciseKey(name)]
}

/**
 * Core Strength Analytics, Personal Record (PR) Detector, 1RM Epley Estimator &
 * Metric Barbell Plate Calculator for PERSONAL PRO.
 */
object StrengthProgressionEngine {

    val BARBELL_OPTIONS: List<BarbellOption> = listOf(
        BarbellOption("Barra Olímpica Masculina", "Olímpica 20kg", 20.0),
        BarbellOption("Barra Olímpica Feminina / Técnica", "Média 15kg", 15.0),
        BarbellOption("Barra W / EZ / Guiada", "Barra W 12kg", 12.0),
        BarbellOption("Barra Curta / Reta Leve", "Curta 10kg", 10.0),
        BarbellOption("Sem Barra (Só Anilhas / Máquina)", "Sem Barra 0kg", 0.0)
    )

    val DEFAULT_PLATES_KG: List<Double> = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    fun normalizeExerciseKey(name: String): String {
        val decomposed = Normalizer.normalize(name.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace("[^a-z0-9]+".toRegex(), " ")
            .trim()
    }

    fun parseRepresentativeReps(repsRaw: String): Int {
        val matches = Regex("\\d+").findAll(repsRaw).mapNotNull { it.value.toIntOrNull() }.toList()
        if (matches.isEmpty()) return 10
        return if (matches.size >= 2) {
            ((matches[0] + matches[1]) / 2).coerceIn(1, 50)
        } else {
            matches[0].coerceIn(1, 50)
        }
    }

    /**
     * Epley 1RM estimation formula: 1RM = weight * (1 + reps / 30).
     */
    fun estimate1RmEpley(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0) return 0.0
        val cleanReps = reps.coerceIn(1, 30)
        if (cleanReps == 1) return roundToHalf(weightKg)
        val raw = weightKg * (1.0 + cleanReps / 30.0)
        return round(raw * 10.0) / 10.0
    }

    fun compute1RmZones(oneRmKg: Double): List<StrengthZone> {
        if (oneRmKg <= 0.0) return emptyList()
        val specs = listOf(
            Triple(100, "1RM Máximo", "1 rep"),
            Triple(90, "Força Pura", "3–4 reps"),
            Triple(85, "Força & Tensão", "5–6 reps"),
            Triple(80, "Hipertrofia Pesada", "6–8 reps"),
            Triple(75, "Hipertrofia Clássica", "8–10 reps"),
            Triple(70, "Volume & Controle", "10–12 reps"),
            Triple(60, "Aquecimento Técnico", "12–15 reps")
        )
        return specs.map { (pct, label, range) ->
            StrengthZone(
                percent = pct,
                label = label,
                repRange = range,
                weightKg = roundToHalf(oneRmKg * (pct / 100.0))
            )
        }
    }

    /**
     * Computes exact plates to load on EACH side of the barbell to reach targetWeightKg.
     */
    fun calculateBarbellPlates(
        targetWeightKg: Double,
        barWeightKg: Double,
        availablePlates: List<Double> = DEFAULT_PLATES_KG
    ): PlateLoadingResult {
        val cleanTarget = targetWeightKg.coerceIn(0.0, 600.0)
        val cleanBar = barWeightKg.coerceIn(0.0, 45.0)
        if (cleanTarget <= cleanBar) {
            return PlateLoadingResult(
                targetWeightKg = cleanTarget,
                barWeightKg = cleanBar,
                loadedWeightKg = cleanBar,
                perSideWeightKg = 0.0,
                platesPerSide = emptyList(),
                remainderKg = 0.0
            )
        }

        val sortedPlates = availablePlates.filter { it > 0.0 }.sortedDescending()
        val desiredPerSide = (cleanTarget - cleanBar) / 2.0
        var remainingPerSide = desiredPerSide
        val selected = mutableListOf<Double>()

        for (plate in sortedPlates) {
            while (remainingPerSide + 0.001 >= plate && selected.size < 14) {
                selected.add(plate)
                remainingPerSide -= plate
            }
        }

        val perSideLoaded = selected.sum()
        val totalLoaded = cleanBar + (perSideLoaded * 2.0)
        val remainder = abs(cleanTarget - totalLoaded).let { if (it < 0.05) 0.0 else round(it * 100.0) / 100.0 }

        return PlateLoadingResult(
            targetWeightKg = cleanTarget,
            barWeightKg = cleanBar,
            loadedWeightKg = round(totalLoaded * 100.0) / 100.0,
            perSideWeightKg = round(perSideLoaded * 100.0) / 100.0,
            platesPerSide = selected,
            remainderKg = remainder
        )
    }

    /**
     * Analyzes all workoutLogs for a single student and builds chronological load progression,
     * all-time PRs, estimated 1RM, and next-session overload suggestions per exercise.
     */
    fun analyzeStudentStrength(logs: List<WorkoutLog>): StudentStrengthAnalytics {
        if (logs.isEmpty()) return StudentStrengthAnalytics()

        val dateFmt = SimpleDateFormat("dd/MM", Locale("pt", "BR"))
        val chronologicalLogs = logs.sortedBy { it.createdAt?.toDate()?.time ?: 0L }

        val grouped = linkedMapOf<String, MutableList<Pair<String, ExerciseHistoryPoint>>>()
        val displayNames = mutableMapOf<String, String>()
        val lastRpeByKey = mutableMapOf<String, Long>()
        var totalPrs = 0

        for (log in chronologicalLogs) {
            val entries = log.parsedExerciseLogs()
            if (entries.isEmpty()) continue
            val tsMillis = log.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val label = dateFmt.format(Date(tsMillis))
            for (entry in entries) {
                if (entry.name.isBlank() || entry.weightKg <= 0.0) continue
                val key = normalizeExerciseKey(entry.name)
                if (key.isBlank()) continue
                displayNames[key] = entry.name.trim()
                lastRpeByKey[key] = log.rpeAchieved

                val est1Rm = if (entry.estimated1RmKg > 0.0) {
                    entry.estimated1RmKg
                } else {
                    estimate1RmEpley(entry.weightKg, entry.reps.toInt())
                }
                if (entry.prAchieved) totalPrs += 1

                val point = ExerciseHistoryPoint(
                    dateLabel = label,
                    timestampMillis = tsMillis,
                    weightKg = entry.weightKg,
                    reps = entry.reps.toInt().coerceAtLeast(1),
                    estimated1RmKg = est1Rm,
                    prAchieved = entry.prAchieved
                )
                grouped.getOrPut(key) { mutableListOf() }.add(entry.name.trim() to point)
            }
        }

        val summaries = grouped.map { (key, pairs) ->
            val points = pairs.map { it.second }.sortedBy { it.timestampMillis }
            val first = points.first()
            val last = points.last()
            val bestWeightPoint = points.maxByOrNull { it.weightKg } ?: last
            val best1RmPoint = points.maxByOrNull { it.estimated1RmKg } ?: last

            val pctGain = if (first.weightKg > 0.0 && points.size >= 2) {
                round(((last.weightKg - first.weightKg) / first.weightKg) * 1000.0) / 10.0
            } else 0.0

            val lastRpe = lastRpeByKey[key] ?: 8L
            val increment = when {
                lastRpe <= 7L -> if (last.weightKg >= 60.0) 2.5 else 2.0
                lastRpe == 8L -> if (last.weightKg >= 80.0) 2.5 else 1.5
                else -> 0.0 // RPE 9-10: consolidate load first
            }
            val suggested = roundToHalf(last.weightKg + increment)

            ExerciseProgressionSummary(
                normalizedKey = key,
                displayName = displayNames[key] ?: key,
                bestWeightKg = bestWeightPoint.weightKg,
                best1RmKg = best1RmPoint.estimated1RmKg,
                bestDateLabel = bestWeightPoint.dateLabel,
                lastWeightKg = last.weightKg,
                lastReps = last.reps,
                firstWeightKg = first.weightKg,
                progressionPercent = pctGain,
                suggestedNextWeightKg = suggested,
                sessionCount = points.size,
                history = points
            )
        }.sortedWith(
            compareByDescending<ExerciseProgressionSummary> { it.best1RmKg }
                .thenByDescending { it.sessionCount }
        )

        // Ensure PR count reflects at least the number of unique tracked exercises with a best record if logged
        val effectivePrCount = if (totalPrs > 0) totalPrs else summaries.size
        val top1Rm = summaries.maxByOrNull { it.best1RmKg }

        return StudentStrengthAnalytics(
            exercises = summaries,
            totalPrsCount = effectivePrCount,
            top1RmKg = top1Rm?.best1RmKg ?: 0.0,
            top1RmExerciseName = top1Rm?.displayName.orEmpty()
        )
    }

    /**
     * Checks live during Screen05ActiveWorkout if the current weight/reps beats the student's
     * historical all-time best weight or estimated 1RM for that exercise.
     */
    fun isNewPersonalRecord(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        analytics: StudentStrengthAnalytics
    ): Boolean {
        if (weightKg <= 0.0) return false
        val history = analytics.findExercise(exerciseName) ?: return false // First-ever session sets baseline
        val current1Rm = estimate1RmEpley(weightKg, reps)
        return weightKg > history.bestWeightKg + 0.05 || current1Rm > history.best1RmKg + 0.5
    }

    fun formatKg(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        return if (abs(rounded - rounded.toInt()) < 0.01) {
            "${rounded.toInt()}"
        } else if (abs((rounded * 10) - (rounded * 10).toInt()) < 0.01) {
            "%.1f".format(Locale.US, rounded)
        } else {
            "%.2f".format(Locale.US, rounded)
        }
    }

    private fun roundToHalf(v: Double): Double = round(v * 2.0) / 2.0
}
