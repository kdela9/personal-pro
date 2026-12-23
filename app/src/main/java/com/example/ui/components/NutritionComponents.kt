package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HabitDailyLog
import com.example.data.MealEntry
import com.example.data.MealPlan
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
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
import com.example.util.NutritionCalculatorEngine

/**
 * Stacked horizontal macronutrient ratio bar:
 * EmeraldActive = Protein (4 kcal/g), ChampagneGold = Carbs (4 kcal/g), AmberWarning = Fat (9 kcal/g).
 */
@Composable
fun MacroDistributionBar(
    proteinG: Long,
    carbsG: Long,
    fatG: Long,
    modifier: Modifier = Modifier
) {
    val (pPct, cPct, fPct) = remember(proteinG, carbsG, fatG) {
        NutritionCalculatorEngine.computeMacroPercentages(proteinG, carbsG, fatG)
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(GlassMedium)
        ) {
            if (pPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(pPct.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(EmeraldActive)
                )
            }
            if (cPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(cPct.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(ChampagneGold)
                )
            }
            if (fPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(fPct.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(AmberWarning)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MacroLegendDot(label = "Prot ${proteinG}g ($pPct%)", color = EmeraldActive)
            MacroLegendDot(label = "Carb ${carbsG}g ($cPct%)", color = ChampagneGold)
            MacroLegendDot(label = "Gord ${fatG}g ($fPct%)", color = AmberWarning)
        }
    }
}

@Composable
private fun MacroLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

/**
 * Sculptural daily calorie ring + 3 macronutrient progress bars for a student's active MealPlan.
 */
@Composable
fun MacroProgressDashboardCard(
    plan: MealPlan,
    completedMealIds: List<String>,
    modifier: Modifier = Modifier
) {
    val progress = remember(plan, completedMealIds) {
        NutritionCalculatorEngine.computeDailyProgress(plan, completedMealIds)
    }
    val calFraction = (progress.consumedCalories.toFloat() / plan.caloriesTarget.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_macro_dashboard_card"),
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "PLANO ALIMENTAR • METAS DE HOJE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PulsatingStatusPill(
                label = "${progress.completedMealsCount}/${progress.totalMealsCount} REFEIÇÕES",
                isPositive = progress.adherencePercent >= 80
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = plan.title.ifBlank { "Plano Alimentar Personalizado" },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuraProgressRing(
                progress = calFraction,
                centerLabel = "${progress.consumedCalories}",
                subLabel = "DE ${plan.caloriesTarget} KCAL",
                ringSize = 112.dp,
                accentColor = if (calFraction >= 0.85f) EmeraldActive else ChampagneGold
            )
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroProgressBarRow(
                    label = "Proteína",
                    consumedG = progress.consumedProteinG,
                    targetG = plan.proteinGrams,
                    accent = EmeraldActive
                )
                MacroProgressBarRow(
                    label = "Carboidrato",
                    consumedG = progress.consumedCarbsG,
                    targetG = plan.carbsGrams,
                    accent = ChampagneGold
                )
                MacroProgressBarRow(
                    label = "Gordura",
                    consumedG = progress.consumedFatG,
                    targetG = plan.fatGrams,
                    accent = AmberWarning
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(GlassMedium)
                .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (progress.remainingCalories > 0L) {
                    "Restam ${progress.remainingCalories} kcal • ${progress.remainingProteinG}g prot"
                } else {
                    "Meta calórica diária atingida! ✓"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (progress.remainingCalories == 0L) EmeraldActive else TextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${plan.waterGoalMl}ml",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
        }
    }
}

@Composable
private fun MacroProgressBarRow(
    label: String,
    consumedG: Long,
    targetG: Long,
    accent: Color
) {
    val pct = (consumedG.toFloat() / targetG.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${consumedG}g / ${targetG}g",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (pct >= 0.9f) accent else TextPrimary
            )
        }
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = GlassMedium
        )
    }
}

/**
 * Full student meal plan tracker rendered inside Screen07Copilot:
 * displays macro dashboard, checkable meal cards with expandable substitutions, coach notes,
 * or a clean zero-state if the Personal Trainer hasn't released a MealPlan yet.
 */
@Composable
fun StudentMealPlanSection(
    mealPlan: MealPlan?,
    todayHabit: HabitDailyLog?,
    onToggleMeal: (MealPlan, String) -> Unit,
    onAskCopilot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (mealPlan == null) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_meal_plan_empty_card"),
                cornerRadius = 22.dp,
                fillColor = GlassLow,
                borderBrush = SpecularRimBrush,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ImperialGold.copy(alpha = 0.14f))
                            .border(1.dp, VipGoldBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restaurant,
                            contentDescription = "Plano alimentar",
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PLANO ALIMENTAR & MACROS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold
                        )
                        Text(
                            text = "Aguardando liberação do seu Personal",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Assim que seu Personal montar e liberar suas metas diárias de calorias, proteínas, carboidratos, gorduras e refeições, elas aparecerão aqui para você marcar dia a dia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            return
        }

        val meals = remember(mealPlan.id, mealPlan.meals) { mealPlan.parsedMeals() }
        val completedIds = todayHabit?.completedMealIds.orEmpty()

        MacroProgressDashboardCard(
            plan = mealPlan,
            completedMealIds = completedIds
        )

        if (mealPlan.coachNotes.isNotBlank()) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                fillColor = ImperialGold.copy(alpha = 0.08f),
                borderBrush = VipGoldBorderBrush,
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = "ORIENTAÇÕES DO SEU PERSONAL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = mealPlan.coachNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        meals.forEachIndexed { idx, meal ->
            val isDone = meal.id in completedIds
            StudentMealCheckCard(
                meal = meal,
                index = idx,
                checked = isDone,
                onToggle = {
                    HapticFeedback.setComplete(context)
                    onToggleMeal(mealPlan, meal.id)
                },
                onAskSwap = {
                    HapticFeedback.tap(context)
                    onAskCopilot(
                        "Sugira 2 substituições equivalentes em proteína e calorias para minha refeição '${meal.name}' (${meal.foods} — ${meal.calories} kcal, ${meal.proteinG}g prot)."
                    )
                }
            )
        }
    }
}

@Composable
private fun StudentMealCheckCard(
    meal: MealEntry,
    index: Int,
    checked: Boolean,
    onToggle: () -> Unit,
    onAskSwap: () -> Unit
) {
    var expanded by remember(meal.id) { mutableStateOf(false) }
    val kcalDisplay = if (meal.calories > 0L) meal.calories
    else NutritionCalculatorEngine.computeMacroCalories(meal.proteinG, meal.carbsG, meal.fatG)

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_meal_card_$index"),
        cornerRadius = 18.dp,
        fillColor = if (checked) EmeraldActive.copy(alpha = 0.10f) else GlassLow,
        borderBrush = if (checked) {
            Brush.linearGradient(listOf(EmeraldActive.copy(alpha = 0.65f), EmeraldActive.copy(alpha = 0.25f)))
        } else {
            SpecularRimBrush
        },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            GoldSquircleCheckbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                contentDescription = "Marcar refeição ${meal.name} concluída",
                modifier = Modifier.testTag("student_meal_checkbox_$index")
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = meal.name.ifBlank { "Refeição ${index + 1}" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (checked) EmeraldActive else TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (meal.timeLabel.isNotBlank()) {
                        Text(
                            text = meal.timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ImperialGold.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = meal.foods,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) TextSecondary else TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MacroMiniChip("${kcalDisplay} kcal", ChampagneGold)
                    MacroMiniChip("P ${meal.proteinG}g", EmeraldActive)
                    MacroMiniChip("C ${meal.carbsG}g", ChampagneGold)
                    MacroMiniChip("G ${meal.fatG}g", AmberWarning)
                }

                if (meal.substitutions.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { expanded = !expanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (expanded) "Ocultar trocas" else "Ver opções de troca",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChampagneGold
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "OPÇÕES DE SUBSTITUIÇÃO",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = meal.substitutions,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ImperialGold.copy(alpha = 0.14f))
                                    .clickable { onAskSwap() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pedir mais trocas ao Copilot IA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroMiniChip(text: String, accent: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = accent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

/**
 * Compact Coach Nutrition card displayed on Screen03StudentProfile showing the student's
 * current Meal Plan targets, release status, today's meal adherence, and 1-tap CTA to open Screen16MealPlanEditor.
 */
@Composable
fun CoachNutritionSummaryCard(
    studentName: String,
    mealPlan: MealPlan?,
    todayHabit: HabitDailyLog?,
    onOpenEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val firstName = studentName.substringBefore(" ").ifBlank { "Aluno" }
    val mealsCount = mealPlan?.parsedMeals()?.size ?: 0
    val completedToday = todayHabit?.completedMealIds?.size ?: 0
    val consumedKcalToday = todayHabit?.consumedCalories ?: 0L

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("coach_nutrition_summary_card"),
        cornerRadius = 22.dp,
        fillColor = if (mealPlan?.released == true) ImperialGold.copy(alpha = 0.10f) else GlassLow,
        borderBrush = VipGoldBorderBrush,
        specularSheen = mealPlan?.released == true,
        contentPadding = PaddingValues(16.dp),
        onClick = {
            HapticFeedback.tap(context)
            onOpenEditor()
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.18f))
                        .border(1.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = "Plano alimentar do aluno",
                        tint = ChampagneGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "PLANO ALIMENTAR & MACROS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampagneGold
                    )
                    Text(
                        text = mealPlan?.title?.ifBlank { "Plano de $firstName" }
                            ?: "Criar Plano Alimentar de $firstName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (mealPlan != null) {
                PulsatingStatusPill(
                    label = if (mealPlan.released) "LIBERADO" else "RASCUNHO",
                    isPositive = mealPlan.released
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (mealPlan == null) {
            Text(
                text = "Defina metas de calorias, proteínas, carboidratos, gorduras e refeições (com auto-cálculo + IA Gemini) para $firstName acompanhar diariamente.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else {
            MacroDistributionBar(
                proteinG = mealPlan.proteinGrams,
                carbsG = mealPlan.carbsGrams,
                fatG = mealPlan.fatGrams
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${mealPlan.caloriesTarget} kcal/dia • $mealsCount refeições",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold
                )
                Text(
                    text = if (mealsCount > 0) {
                        "Hoje: $completedToday/$mealsCount • ${consumedKcalToday} kcal"
                    } else {
                        "Toque para editar"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (completedToday > 0) EmeraldActive else TextSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ImperialGold.copy(alpha = 0.16f))
                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (mealPlan == null) "Montar Plano Alimentar & Macros" else "Editar / Liberar Plano Alimentar",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ChampagneGold
            )
        }
    }
}
