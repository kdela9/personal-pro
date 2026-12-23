package com.example.util

import com.example.data.MealEntry
import com.example.data.MealPlan
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class MacroTargetPreset(
    val caloriesTarget: Long,
    val proteinGrams: Long,
    val carbsGrams: Long,
    val fatGrams: Long,
    val waterGoalMl: Long,
    val strategyLabel: String
)

data class DailyNutritionProgress(
    val completedMealsCount: Int,
    val totalMealsCount: Int,
    val consumedCalories: Long,
    val consumedProteinG: Long,
    val consumedCarbsG: Long,
    val consumedFatG: Long,
    val remainingCalories: Long,
    val remainingProteinG: Long,
    val remainingCarbsG: Long,
    val remainingFatG: Long,
    val adherencePercent: Int
)

/**
 * Pure sports-nutrition calculation engine for macro targets, macro-derived kcal,
 * macronutrient split percentages, and real-time daily meal plan adherence.
 */
object NutritionCalculatorEngine {

    fun computeMacroCalories(proteinG: Long, carbsG: Long, fatG: Long): Long =
        (proteinG.coerceAtLeast(0L) * 4L) +
            (carbsG.coerceAtLeast(0L) * 4L) +
            (fatG.coerceAtLeast(0L) * 9L)

    fun computeMacroPercentages(proteinG: Long, carbsG: Long, fatG: Long): Triple<Int, Int, Int> {
        val pKcal = proteinG.coerceAtLeast(0L) * 4.0
        val cKcal = carbsG.coerceAtLeast(0L) * 4.0
        val fKcal = fatG.coerceAtLeast(0L) * 9.0
        val total = pKcal + cKcal + fKcal
        if (total <= 0.0) return Triple(30, 45, 25)
        val pPct = ((pKcal / total) * 100.0).roundToInt().coerceIn(0, 100)
        val cPct = ((cKcal / total) * 100.0).roundToInt().coerceIn(0, 100)
        val fPct = (100 - pPct - cPct).coerceIn(0, 100)
        return Triple(pPct, cPct, fPct)
    }

    /**
     * Estimates daily kcal, Protein, Carbs, Fat, and Water goal based on body weight,
     * training goal, and weekly training frequency (Mifflin-St Jeor + sports nutrition guidelines).
     */
    fun calculateRecommendedTargets(
        weightKg: Double,
        goal: String,
        weeklyFrequency: Long
    ): MacroTargetPreset {
        val safeWeight = if (weightKg in 35.0..200.0) weightKg else 72.0
        val freq = weeklyFrequency.coerceIn(1L, 7L)
        val activityFactor = when {
            freq <= 2L -> 1.38
            freq <= 4L -> 1.52
            freq == 5L -> 1.62
            else -> 1.72
        }
        // Baseline BMR approximation centered on adult athletic population (~22.5 kcal/kg)
        val estimatedTdee = safeWeight * 22.5 * activityFactor
        val normalizedGoal = goal.lowercase()

        val (calMultiplier, proteinPerKg, fatPerKg, strategyLabel) = when {
            normalizedGoal.contains("emagrec") ||
                normalizedGoal.contains("defini") ||
                normalizedGoal.contains("cut") ||
                normalizedGoal.contains("secar") ||
                normalizedGoal.contains("perda") ->
                Quad(0.82, 2.2, 0.8, "Déficit Calórico Controlado (-18%)")

            normalizedGoal.contains("hipertrof") ||
                normalizedGoal.contains("massa") ||
                normalizedGoal.contains("ganho") ||
                normalizedGoal.contains("bulk") ->
                Quad(1.12, 2.0, 0.9, "Superávit Limpo para Hipertrofia (+12%)")

            normalizedGoal.contains("força") ||
                normalizedGoal.contains("performance") ||
                normalizedGoal.contains("atleta") ->
                Quad(1.08, 2.0, 0.95, "Alta Performance & Força (+8%)")

            else ->
                Quad(1.0, 1.9, 0.85, "Recomposição & Manutenção Corporal")
        }

        val rawCalories = (estimatedTdee * calMultiplier).roundToLong()
        val targetCalories = ((rawCalories + 25L) / 50L * 50L).coerceIn(1200L, 5500L)
        val proteinG = (safeWeight * proteinPerKg).roundToLong().coerceIn(70L, 320L)
        val fatG = (safeWeight * fatPerKg).roundToLong().coerceIn(35L, 160L)
        val remainingKcalForCarbs = (targetCalories - (proteinG * 4L) - (fatG * 9L)).coerceAtLeast(240L)
        val carbsG = (remainingKcalForCarbs / 4.0).roundToLong().coerceIn(60L, 750L)
        val finalCalories = computeMacroCalories(proteinG, carbsG, fatG).coerceIn(1100L, 6000L)
        val waterGoalMl = ((safeWeight * 40.0) / 100.0).roundToLong() * 100L
        val safeWater = waterGoalMl.coerceIn(2000L, 5500L)

        return MacroTargetPreset(
            caloriesTarget = finalCalories,
            proteinGrams = proteinG,
            carbsGrams = carbsG,
            fatGrams = fatG,
            waterGoalMl = safeWater,
            strategyLabel = strategyLabel
        )
    }

    fun sumMeals(meals: List<MealEntry>): Quad<Long, Long, Long, Long> {
        var kcal = 0L
        var p = 0L
        var c = 0L
        var f = 0L
        meals.forEach { m ->
            kcal += if (m.calories > 0L) m.calories else computeMacroCalories(m.proteinG, m.carbsG, m.fatG)
            p += m.proteinG.coerceAtLeast(0L)
            c += m.carbsG.coerceAtLeast(0L)
            f += m.fatG.coerceAtLeast(0L)
        }
        return Quad(kcal, p, c, f)
    }

    fun computeDailyProgress(
        plan: MealPlan,
        completedMealIds: List<String>
    ): DailyNutritionProgress {
        val meals = plan.parsedMeals()
        val doneSet = completedMealIds.toSet()
        val completedMeals = meals.filter { it.id in doneSet }
        val (kcal, p, c, f) = sumMeals(completedMeals)
        val adherence = if (meals.isNotEmpty()) {
            ((completedMeals.size.toDouble() / meals.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else if (plan.caloriesTarget > 0L) {
            ((kcal.toDouble() / plan.caloriesTarget.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        return DailyNutritionProgress(
            completedMealsCount = completedMeals.size,
            totalMealsCount = meals.size,
            consumedCalories = kcal,
            consumedProteinG = p,
            consumedCarbsG = c,
            consumedFatG = f,
            remainingCalories = (plan.caloriesTarget - kcal).coerceAtLeast(0L),
            remainingProteinG = (plan.proteinGrams - p).coerceAtLeast(0L),
            remainingCarbsG = (plan.carbsGrams - c).coerceAtLeast(0L),
            remainingFatG = (plan.fatGrams - f).coerceAtLeast(0L),
            adherencePercent = adherence
        )
    }

    data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
