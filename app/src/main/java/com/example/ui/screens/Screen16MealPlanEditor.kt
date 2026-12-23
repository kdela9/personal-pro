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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MealEntry
import com.example.data.MealPlan
import com.example.data.Student
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.appleEntrance
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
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
import com.example.util.NutritionCalculatorEngine
import com.example.viewmodel.MealPlanAiState

/**
 * Tela 16 — /coach/nutrition/{studentId}
 * Editor completo de Plano Alimentar & Metas de Macros (Calorias/Proteína/Carbo/Gordura/Água)
 * com Auto-Cálculo Esportivo, Rascunho Estruturado via IA Gemini, Trocas por Refeição e Liberação Real-Time ao Aluno.
 */
@Composable
fun Screen16MealPlanEditor(
    student: Student?,
    existingPlan: MealPlan?,
    aiState: MealPlanAiState,
    onRequestAiDraft: (
        studentName: String,
        goal: String,
        weightKg: Double,
        weeklyFrequency: Long,
        caloriesTarget: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatGrams: Long,
        waterGoalMl: Long,
        restrictionsOrNotes: String
    ) -> Unit,
    onClearAiState: () -> Unit,
    onSavePlan: (plan: MealPlan, meals: List<MealEntry>, releaseToStudent: Boolean) -> Unit,
    onDeletePlan: (studentId: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    if (student == null) {
        ObsidianCanvasBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                AuraTopBar(title = "Plano Alimentar", subtitle = "Metas & Refeições", onBack = onBack)
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aluno não encontrado.", color = TextSecondary)
                }
            }
        }
        return
    }

    val initialPreset = remember(student.id, student.weightKg, student.goal, student.weeklyFrequency) {
        NutritionCalculatorEngine.calculateRecommendedTargets(
            weightKg = student.weightKg,
            goal = student.goal,
            weeklyFrequency = student.weeklyFrequency
        )
    }

    var title by remember(existingPlan?.id, student.id) {
        mutableStateOf(
            existingPlan?.title?.ifBlank { "Plano ${student.goal}" }
                ?: "Plano ${student.goal} (${initialPreset.caloriesTarget} kcal)"
        )
    }
    var caloriesStr by remember(existingPlan?.id, student.id) {
        mutableStateOf((existingPlan?.caloriesTarget ?: initialPreset.caloriesTarget).toString())
    }
    var proteinStr by remember(existingPlan?.id, student.id) {
        mutableStateOf((existingPlan?.proteinGrams ?: initialPreset.proteinGrams).toString())
    }
    var carbsStr by remember(existingPlan?.id, student.id) {
        mutableStateOf((existingPlan?.carbsGrams ?: initialPreset.carbsGrams).toString())
    }
    var fatStr by remember(existingPlan?.id, student.id) {
        mutableStateOf((existingPlan?.fatGrams ?: initialPreset.fatGrams).toString())
    }
    var waterStr by remember(existingPlan?.id, student.id) {
        mutableStateOf((existingPlan?.waterGoalMl ?: initialPreset.waterGoalMl).toString())
    }
    var coachNotes by remember(existingPlan?.id, student.id) {
        mutableStateOf(existingPlan?.coachNotes.orEmpty())
    }
    var meals by remember(existingPlan?.id, student.id) {
        mutableStateOf(existingPlan?.parsedMeals().orEmpty())
    }
    var aiRestrictionsInput by remember(student.id) { mutableStateOf("") }
    var strategyBanner by remember(student.id) { mutableStateOf<String?>(null) }

    var editingMealIndex by remember { mutableStateOf<Int?>(null) }
    var showAddMealDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Apply Gemini AI draft seamlessly into the editable fields once returned
    LaunchedEffect(aiState) {
        if (aiState is MealPlanAiState.Success) {
            val d = aiState.draft
            title = d.title
            caloriesStr = d.caloriesTarget.toString()
            proteinStr = d.proteinGrams.toString()
            carbsStr = d.carbsGrams.toString()
            fatStr = d.fatGrams.toString()
            waterStr = d.waterGoalMl.toString()
            meals = d.meals
            if (d.coachNotes.isNotBlank()) coachNotes = d.coachNotes
            strategyBanner = "Rascunho gerado pela IA Gemini — revise e personalize antes de liberar ao aluno."
            onClearAiState()
        }
    }

    val targetP = proteinStr.toLongOrNull()?.coerceIn(20L, 600L) ?: 150L
    val targetC = carbsStr.toLongOrNull()?.coerceIn(0L, 1200L) ?: 220L
    val targetF = fatStr.toLongOrNull()?.coerceIn(10L, 400L) ?: 65L
    val targetKcal = caloriesStr.toLongOrNull()?.coerceIn(800L, 10000L)
        ?: NutritionCalculatorEngine.computeMacroCalories(targetP, targetC, targetF).coerceIn(800L, 10000L)
    val targetWater = waterStr.toLongOrNull()?.coerceIn(500L, 10000L) ?: 3000L

    val mealSums = remember(meals) { NutritionCalculatorEngine.sumMeals(meals) }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuraTopBar(
                title = "Plano Alimentar",
                subtitle = student.fullName,
                onBack = {
                    onClearAiState()
                    onBack()
                },
                trailingAction = {
                    if (existingPlan != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("meal_plan_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remover plano alimentar",
                                tint = CrimsonAlert
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Student Summary Header + Status
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(0),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AuraProfileAvatar(
                                    photoData = student.photoData,
                                    displayName = student.fullName,
                                    size = 50.dp,
                                    showEditBadge = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    val weightLabel = if (student.weightKg > 20.0) "${"%.1f".format(student.weightKg)} kg" else "Peso não informado"
                                    Text(
                                        text = "${student.goal} • $weightLabel • ${student.weeklyFrequency}x/sem",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneGold
                                    )
                                }
                            }
                            if (existingPlan != null) {
                                PulsatingStatusPill(
                                    label = if (existingPlan.released) "LIBERADO" else "RASCUNHO",
                                    isPositive = existingPlan.released
                                )
                            }
                        }
                    }
                }

                // Smart Tools: 1-Tap Auto-Calculate + Gemini AI Cardápio Draft Generator
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(1),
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
                                text = "ASSISTENTE DE MACROS & CARDÁPIO IA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Calcule automaticamente as metas esportivas pelo peso/objetivo ou gere um rascunho de 5 refeições editáveis com a IA Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        ObsidianTextField(
                            value = aiRestrictionsInput,
                            onValueChange = { aiRestrictionsInput = it },
                            label = "Restrições ou Preferências (opcional para IA)",
                            placeholder = "Ex: sem lactose, orçamento acessível, treina às 18h",
                            singleLine = true,
                            tag = "meal_plan_ai_restrictions_input"
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassButton(
                                text = "Auto-Macros",
                                icon = Icons.Filled.Calculate,
                                onClick = {
                                    HapticFeedback.tap(context)
                                    val calc = NutritionCalculatorEngine.calculateRecommendedTargets(
                                        weightKg = student.weightKg,
                                        goal = student.goal,
                                        weeklyFrequency = student.weeklyFrequency
                                    )
                                    caloriesStr = calc.caloriesTarget.toString()
                                    proteinStr = calc.proteinGrams.toString()
                                    carbsStr = calc.carbsGrams.toString()
                                    fatStr = calc.fatGrams.toString()
                                    waterStr = calc.waterGoalMl.toString()
                                    strategyBanner = "${calc.strategyLabel} aplicado (${calc.caloriesTarget} kcal)."
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("meal_plan_auto_calc_button")
                            )
                            GoldFlowButton(
                                text = if (aiState is MealPlanAiState.Loading) "Gerando..." else "Gerar com IA",
                                icon = if (aiState is MealPlanAiState.Loading) null else Icons.Filled.AutoAwesome,
                                enabled = aiState !is MealPlanAiState.Loading,
                                onClick = {
                                    HapticFeedback.tap(context)
                                    onRequestAiDraft(
                                        student.fullName,
                                        student.goal,
                                        student.weightKg,
                                        student.weeklyFrequency,
                                        targetKcal,
                                        targetP,
                                        targetC,
                                        targetF,
                                        targetWater,
                                        aiRestrictionsInput
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("meal_plan_ai_generate_button")
                            )
                        }

                        if (aiState is MealPlanAiState.Loading) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = ChampagneGold,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Montando cardápio equilibrado com trocas práticas...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                            }
                        } else if (aiState is MealPlanAiState.Error) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAlert
                            )
                        } else if (!strategyBanner.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strategyBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldActive
                            )
                        }
                    }
                }

                // Macro Targets Card
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(2),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = SpecularRimBrush,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "METAS DIÁRIAS DE MACRONUTRIENTES",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold
                        )
                        Spacer(Modifier.height(10.dp))
                        ObsidianTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "Título do Plano Alimentar",
                            placeholder = "Ex: Hipertrofia Limpa 2600 kcal",
                            tag = "meal_plan_title_input"
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ObsidianTextField(
                                value = caloriesStr,
                                onValueChange = { caloriesStr = it.filter(Char::isDigit).take(5) },
                                label = "Calorias (kcal)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                tag = "meal_plan_kcal_input"
                            )
                            ObsidianTextField(
                                value = waterStr,
                                onValueChange = { waterStr = it.filter(Char::isDigit).take(5) },
                                label = "Água (ml)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                tag = "meal_plan_water_input"
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ObsidianTextField(
                                value = proteinStr,
                                onValueChange = { proteinStr = it.filter(Char::isDigit).take(4) },
                                label = "Proteína (g)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                tag = "meal_plan_protein_input"
                            )
                            ObsidianTextField(
                                value = carbsStr,
                                onValueChange = { carbsStr = it.filter(Char::isDigit).take(4) },
                                label = "Carbo (g)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                tag = "meal_plan_carbs_input"
                            )
                            ObsidianTextField(
                                value = fatStr,
                                onValueChange = { fatStr = it.filter(Char::isDigit).take(4) },
                                label = "Gordura (g)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                tag = "meal_plan_fat_input"
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        MacroDistributionBar(
                            proteinG = targetP,
                            carbsG = targetC,
                            fatG = targetF
                        )

                        val computedKcal = NutritionCalculatorEngine.computeMacroCalories(targetP, targetC, targetF)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassMedium)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Macros somam $computedKcal kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            if (computedKcal != targetKcal) {
                                Text(
                                    text = "Sincronizar kcal",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold,
                                    modifier = Modifier.clickable {
                                        HapticFeedback.tap(context)
                                        caloriesStr = computedKcal.coerceIn(800L, 10000L).toString()
                                    }
                                )
                            }
                        }
                    }
                }

                // Meals List Header + Sum vs Target
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "REFEIÇÕES DO DIA (${meals.size}/12)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGold
                            )
                            if (meals.isNotEmpty()) {
                                Text(
                                    text = "Soma: ${mealSums.first} kcal • P ${mealSums.second}g • C ${mealSums.third}g • G ${mealSums.fourth}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (kotlin.math.abs(mealSums.first - targetKcal) <= 180L) EmeraldActive else AmberWarning
                                )
                            }
                        }
                        if (meals.size < 12) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ImperialGold.copy(alpha = 0.16f))
                                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        showAddMealDialog = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("meal_plan_add_meal_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Refeição", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChampagneGold)
                            }
                        }
                    }
                }

                if (meals.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Restaurant, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Nenhuma refeição adicionada ainda. Toque em \"+ Refeição\" ou use \"Gerar com IA\" acima para montar o cardápio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(meals, key = { idx, m -> "${m.id}_$idx" }) { idx, meal ->
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coach_meal_item_$idx"),
                            cornerRadius = 18.dp,
                            fillColor = GlassLow,
                            borderBrush = SpecularRimBrush,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(ImperialGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChampagneGold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(meal.name.ifBlank { "Refeição ${idx + 1}" }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = "${meal.timeLabel} • ${meal.calories} kcal • P:${meal.proteinG}g C:${meal.carbsG}g G:${meal.fatG}g",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingMealIndex = idx }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Editar refeição", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        HapticFeedback.tap(context)
                                        meals = meals.toMutableList().also { it.removeAt(idx) }
                                    }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover refeição", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (meal.foods.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(meal.foods, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (meal.substitutions.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Trocas: ${meal.substitutions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // General Coach Notes
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        ObsidianTextField(
                            value = coachNotes,
                            onValueChange = { coachNotes = it },
                            label = "Observações & Orientações do Personal",
                            placeholder = "Ex: Priorizar carboidrato 60 min antes do treino, 5g creatina diária...",
                            singleLine = false,
                            maxLines = 4,
                            tag = "meal_plan_coach_notes_input"
                        )
                    }
                }

                // Save Draft & Release to Student Buttons
                item {
                    val buildPlan = {
                        MealPlan(
                            id = student.id,
                            studentId = student.id,
                            studentName = student.fullName,
                            title = title.trim().ifBlank { "Plano Alimentar" },
                            caloriesTarget = targetKcal,
                            proteinGrams = targetP,
                            carbsGrams = targetC,
                            fatGrams = targetF,
                            waterGoalMl = targetWater,
                            coachNotes = coachNotes.trim()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoldFlowButton(
                            text = "Salvar & Liberar p/ Aluno",
                            icon = Icons.Filled.Send,
                            onClick = {
                                HapticFeedback.setComplete(context)
                                onSavePlan(buildPlan(), meals, true)
                            },
                            modifier = Modifier.testTag("meal_plan_release_button")
                        )
                        LiquidGlassButton(
                            text = "Salvar como Rascunho",
                            onClick = {
                                HapticFeedback.tap(context)
                                onSavePlan(buildPlan(), meals, false)
                            },
                            modifier = Modifier.testTag("meal_plan_draft_button")
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showAddMealDialog || editingMealIndex != null) {
        val currentIdx = editingMealIndex
        val existingMeal = currentIdx?.let { meals.getOrNull(it) }
        MealEntryEditorDialog(
            initial = existingMeal,
            defaultIndex = meals.size + 1,
            onDismiss = {
                showAddMealDialog = false
                editingMealIndex = null
            },
            onConfirm = { saved ->
                meals = if (currentIdx != null && currentIdx in meals.indices) {
                    meals.toMutableList().also { it[currentIdx] = saved }
                } else {
                    meals + saved
                }
                showAddMealDialog = false
                editingMealIndex = null
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = GraphiteElevated,
            title = { Text("Remover Plano Alimentar?", color = TextPrimary) },
            text = {
                Text(
                    "O plano alimentar e metas de macros de ${student.fullName} serão removidos do app do aluno.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlan(student.id)
                    }
                ) {
                    Text("Remover", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MealEntryEditorDialog(
    initial: MealEntry?,
    defaultIndex: Int,
    onDismiss: () -> Unit,
    onConfirm: (MealEntry) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "Refeição $defaultIndex") }
    var timeLabel by remember(initial) { mutableStateOf(initial?.timeLabel ?: "12:00") }
    var foods by remember(initial) { mutableStateOf(initial?.foods.orEmpty()) }
    var proteinStr by remember(initial) { mutableStateOf((initial?.proteinG ?: 35L).toString()) }
    var carbsStr by remember(initial) { mutableStateOf((initial?.carbsG ?: 55L).toString()) }
    var fatStr by remember(initial) { mutableStateOf((initial?.fatG ?: 12L).toString()) }
    var caloriesStr by remember(initial) {
        val initKcal = initial?.calories?.takeIf { it > 0L }
            ?: NutritionCalculatorEngine.computeMacroCalories(initial?.proteinG ?: 35L, initial?.carbsG ?: 55L, initial?.fatG ?: 12L)
        mutableStateOf(initKcal.toString())
    }
    var substitutions by remember(initial) { mutableStateOf(initial?.substitutions.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        title = {
            Text(
                text = if (initial == null) "Nova Refeição" else "Editar Refeição",
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Nome",
                        placeholder = "Almoço",
                        modifier = Modifier.weight(1.4f),
                        tag = "meal_dialog_name_input"
                    )
                    ObsidianTextField(
                        value = timeLabel,
                        onValueChange = { timeLabel = it.take(10) },
                        label = "Horário",
                        placeholder = "12:30",
                        leadingIcon = Icons.Filled.Schedule,
                        modifier = Modifier.weight(1f),
                        tag = "meal_dialog_time_input"
                    )
                }
                ObsidianTextField(
                    value = foods,
                    onValueChange = { foods = it },
                    label = "Alimentos e Porções",
                    placeholder = "Ex: 150g frango grelhado + 180g arroz + salada",
                    singleLine = false,
                    maxLines = 3,
                    tag = "meal_dialog_foods_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ObsidianTextField(
                        value = proteinStr,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit).take(3)
                            proteinStr = clean
                            val p = clean.toLongOrNull() ?: 0L
                            val c = carbsStr.toLongOrNull() ?: 0L
                            val f = fatStr.toLongOrNull() ?: 0L
                            caloriesStr = NutritionCalculatorEngine.computeMacroCalories(p, c, f).toString()
                        },
                        label = "Prot (g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = carbsStr,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit).take(3)
                            carbsStr = clean
                            val p = proteinStr.toLongOrNull() ?: 0L
                            val c = clean.toLongOrNull() ?: 0L
                            val f = fatStr.toLongOrNull() ?: 0L
                            caloriesStr = NutritionCalculatorEngine.computeMacroCalories(p, c, f).toString()
                        },
                        label = "Carb (g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = fatStr,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit).take(3)
                            fatStr = clean
                            val p = proteinStr.toLongOrNull() ?: 0L
                            val c = carbsStr.toLongOrNull() ?: 0L
                            val f = clean.toLongOrNull() ?: 0L
                            caloriesStr = NutritionCalculatorEngine.computeMacroCalories(p, c, f).toString()
                        },
                        label = "Gord (g)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                ObsidianTextField(
                    value = caloriesStr,
                    onValueChange = { caloriesStr = it.filter(Char::isDigit).take(4) },
                    label = "Calorias da Refeição (kcal)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                ObsidianTextField(
                    value = substitutions,
                    onValueChange = { substitutions = it },
                    label = "Opções de Troca (opcional)",
                    placeholder = "Ex: Trocar frango por patinho ou tilápia",
                    singleLine = false,
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val p = proteinStr.toLongOrNull()?.coerceIn(0L, 300L) ?: 0L
                    val c = carbsStr.toLongOrNull()?.coerceIn(0L, 500L) ?: 0L
                    val f = fatStr.toLongOrNull()?.coerceIn(0L, 200L) ?: 0L
                    val kcal = caloriesStr.toLongOrNull()?.coerceIn(0L, 5000L)
                        ?: NutritionCalculatorEngine.computeMacroCalories(p, c, f)
                    onConfirm(
                        MealEntry(
                            id = initial?.id?.ifBlank { "meal_${System.currentTimeMillis()}" }
                                ?: "meal_${System.currentTimeMillis()}",
                            name = name.trim().ifBlank { "Refeição $defaultIndex" },
                            timeLabel = timeLabel.trim().ifBlank { "12:00" },
                            foods = foods.trim().ifBlank { "Refeição personalizada" },
                            calories = kcal,
                            proteinG = p,
                            carbsG = c,
                            fatG = f,
                            substitutions = substitutions.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("meal_dialog_confirm_button")
            ) {
                Text("Salvar", color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
