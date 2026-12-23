package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.MetricMdStyle
import com.example.ui.theme.MetricXlStyle
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.ExerciseProgressionSummary
import com.example.util.HapticFeedback
import com.example.util.PlateLoadingResult
import com.example.util.StrengthProgressionEngine
import com.example.util.StudentStrengthAnalytics

private fun plateAccentColor(plateKg: Double): Color = when {
    plateKg >= 25.0 -> Color(0xFFE53935) // IWF Olympic Red
    plateKg >= 20.0 -> Color(0xFF1E88E5) // IWF Olympic Blue
    plateKg >= 15.0 -> ImperialGold      // IWF Olympic Yellow/Gold
    plateKg >= 10.0 -> EmeraldActive     // IWF Olympic Green
    plateKg >= 5.0 -> Color(0xFFE6E9F0)  // Clean Metallic Silver-White
    plateKg >= 2.5 -> Color(0xFF4B5563)  // Charcoal Matte
    else -> ChampagneGold                // Micro Fractional 1.25kg
}

private fun plateHeightFraction(plateKg: Double): Float = when {
    plateKg >= 25.0 -> 0.94f
    plateKg >= 20.0 -> 0.90f
    plateKg >= 15.0 -> 0.80f
    plateKg >= 10.0 -> 0.70f
    plateKg >= 5.0 -> 0.56f
    plateKg >= 2.5 -> 0.45f
    else -> 0.36f
}

private fun plateWidthDp(plateKg: Double): Float = when {
    plateKg >= 25.0 -> 14f
    plateKg >= 20.0 -> 13f
    plateKg >= 15.0 -> 11f
    plateKg >= 10.0 -> 10f
    plateKg >= 5.0 -> 8.5f
    plateKg >= 2.5 -> 7f
    else -> 6f
}

/**
 * Interactive Luxury Barbell Plate Calculator & 1RM Epley Estimator Dialog.
 * Renders a 2D metallic Olympic barbell with color-coded symmetrical plates per side.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarbellPlateCalculatorDialog(
    initialWeightKg: Double = 60.0,
    initialReps: Int = 10,
    exerciseName: String? = null,
    onApplyWeight: ((Double) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Anilhas, 1 = 1RM & Zonas
    var targetWeightKg by remember(initialWeightKg) {
        mutableDoubleStateOf(initialWeightKg.coerceIn(0.0, 400.0).let { if (it <= 0.0) 60.0 else it })
    }
    var selectedBarWeightKg by remember { mutableDoubleStateOf(20.0) }
    var repsFor1Rm by remember(initialReps) { mutableIntStateOf(initialReps.coerceIn(1, 20)) }

    val plateResult = remember(targetWeightKg, selectedBarWeightKg) {
        StrengthProgressionEngine.calculateBarbellPlates(
            targetWeightKg = targetWeightKg,
            barWeightKg = selectedBarWeightKg
        )
    }
    val estimated1Rm = remember(targetWeightKg, repsFor1Rm) {
        StrengthProgressionEngine.estimate1RmEpley(targetWeightKg, repsFor1Rm)
    }
    val strengthZones = remember(estimated1Rm) {
        StrengthProgressionEngine.compute1RmZones(estimated1Rm)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(GraphiteElevated)
                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(28.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PERFORMANCE & CARGAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = exerciseName?.takeIf { it.isNotBlank() } ?: "Calculadora de Anilhas & 1RM",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("plate_calc_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar calculadora", tint = TextSecondary)
                    }
                }

                // Mode Switcher
                GlassSegmentedSwitch(
                    options = listOf("Anilhas na Barra", "Calculadora 1RM"),
                    selectedIndex = activeTab,
                    onSelect = {
                        HapticFeedback.tap(context)
                        activeTab = it
                    },
                    modifier = Modifier.testTag("plate_calc_mode_switch")
                )

                if (activeTab == 0) {
                    // --- TAB 0: INTERACTIVE BARBELL & PLATE LOADING ---
                    BarbellVisualCanvas(
                        result = plateResult,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ObsidianCanvas)
                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(20.dp))
                    )

                    // Weight Readout & Tactile Steppers
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("CARGA TOTAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = "${StrengthProgressionEngine.formatKg(targetWeightKg)} kg",
                                    style = MetricXlStyle,
                                    color = ChampagneGold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("CADA LADO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = "${StrengthProgressionEngine.formatKg(plateResult.perSideWeightKg)} kg",
                                    style = MetricMdStyle,
                                    color = EmeraldActive
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-5.0 to "-5", -2.5 to "-2.5", 2.5 to "+2.5", 5.0 to "+5").forEach { (delta, lbl) ->
                                val interaction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .appleSpringPress(interaction)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (delta > 0) ImperialGold.copy(alpha = 0.16f) else GlassMedium)
                                        .border(
                                            1.dp,
                                            if (delta > 0) VipGoldBorderBrush else SpecularRimBrush,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable(interactionSource = interaction, indication = null) {
                                            HapticFeedback.weightPlateTick(context, isUp = delta > 0)
                                            targetWeightKg = (targetWeightKg + delta).coerceIn(0.0, 400.0)
                                        }
                                        .testTag("plate_step_$lbl"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${lbl}kg",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (delta > 0) ChampagneGold else TextPrimary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Quick Target Presets
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(30.0, 40.0, 50.0, 60.0, 80.0, 100.0, 120.0, 140.0)) { preset ->
                                val active = kotlin.math.abs(targetWeightKg - preset) < 0.05
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) ImperialGold else GlassMedium)
                                        .clickable {
                                            HapticFeedback.tap(context)
                                            targetWeightKg = preset
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${preset.toInt()} kg",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) OnPrimaryObsidian else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Barbell Type Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TIPO DE BARRA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StrengthProgressionEngine.BARBELL_OPTIONS) { bar ->
                                val selected = kotlin.math.abs(selectedBarWeightKg - bar.weightKg) < 0.05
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
                                            selectedBarWeightKg = bar.weightKg
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = bar.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) ChampagneGold else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Per-Side Exact Plate Breakdown
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = if (selectedBarWeightKg > 0.0) "ANILHAS EM CADA LADO DA BARRA" else "ANILHAS POR LADO (SEM BARRA)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Spacer(Modifier.height(8.dp))
                        if (plateResult.platesPerSide.isEmpty()) {
                            Text(
                                text = if (targetWeightKg <= selectedBarWeightKg) {
                                    "Apenas a barra (${StrengthProgressionEngine.formatKg(selectedBarWeightKg)} kg) — nenhuma anilha adicional necessária."
                                } else {
                                    "Aumente a carga acima de ${StrengthProgressionEngine.formatKg(selectedBarWeightKg)} kg para calcular as anilhas."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            val grouped = plateResult.platesPerSide.groupingBy { it }.eachCount()
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                grouped.forEach { (plateKg, count) ->
                                    val dotColor = plateAccentColor(plateKg)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(GlassMedium)
                                            .border(1.dp, dotColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${count}× ${StrengthProgressionEngine.formatKg(plateKg)} kg",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                            if (plateResult.remainderKg > 0.0) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Carga real montada com anilhas padrão: ${StrengthProgressionEngine.formatKg(plateResult.loadedWeightKg)} kg (diferença de ${StrengthProgressionEngine.formatKg(plateResult.remainderKg)} kg).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarning
                                )
                            }
                        }
                    }

                    if (onApplyWeight != null) {
                        GoldFlowButton(
                            text = "Aplicar ${StrengthProgressionEngine.formatKg(plateResult.loadedWeightKg)} kg no Exercício",
                            icon = Icons.Filled.Check,
                            onClick = {
                                HapticFeedback.setComplete(context)
                                onApplyWeight(plateResult.loadedWeightKg)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "plate_calc_apply_button"
                        )
                    }
                } else {
                    // --- TAB 1: 1RM EPLEY CALCULATOR & TRAINING ZONES ---
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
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
                            Column {
                                Text("1RM ESTIMADO (EPLEY)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                Text(
                                    text = "${StrengthProgressionEngine.formatKg(estimated1Rm)} kg",
                                    style = MetricXlStyle,
                                    color = LightGold
                                )
                                Text(
                                    text = "Base: ${StrengthProgressionEngine.formatKg(targetWeightKg)} kg × $repsFor1Rm reps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Weight adjuster
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassMedium)
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("CARGA (KG)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChampagneGold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                HapticFeedback.weightPlateTick(context, isUp = false)
                                                targetWeightKg = (targetWeightKg - 2.5).coerceAtLeast(2.5)
                                            }
                                            .padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = StrengthProgressionEngine.formatKg(targetWeightKg),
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
                                                HapticFeedback.weightPlateTick(context, isUp = true)
                                                targetWeightKg = (targetWeightKg + 2.5).coerceAtMost(400.0)
                                            }
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            }

                            // Reps adjuster
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassMedium)
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("REPETIÇÕES", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChampagneGold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                HapticFeedback.tap(context)
                                                repsFor1Rm = (repsFor1Rm - 1).coerceAtLeast(1)
                                            }
                                            .padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = "$repsFor1Rm",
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
                                                repsFor1Rm = (repsFor1Rm + 1).coerceAtMost(20)
                                            }
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Training Percentage Zones (tap any zone to load plates!)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ZONAS DE TREINO (TOQUE PARA MONTAR ANILHAS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        strengthZones.forEach { zone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassLow)
                                    .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        targetWeightKg = zone.weightKg
                                        activeTab = 0
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ImperialGold.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${zone.percent}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChampagneGold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(zone.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(zone.repRange, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Text(
                                    text = "${StrengthProgressionEngine.formatKg(zone.weightKg)} kg",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldActive
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarbellVisualCanvas(
    result: PlateLoadingResult,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f

        // Subtle studio floor spotlight gradient
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(ImperialGold.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(w / 2f, cy),
                radius = w * 0.55f
            )
        )

        val shaftHeight = 7.dp.toPx()
        val sleeveHeight = 13.dp.toPx()
        val collarWidth = 8.dp.toPx()
        val collarHeight = 24.dp.toPx()
        val centerSectionHalf = w * 0.21f
        val leftCollarX = (w / 2f) - centerSectionHalf
        val rightCollarX = (w / 2f) + centerSectionHalf

        // Barbell Chrome Shaft
        if (result.barWeightKg > 0.0) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF4B5563))
                ),
                topLeft = Offset(12.dp.toPx(), cy - shaftHeight / 2f),
                size = Size(w - 24.dp.toPx(), shaftHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Left & Right Olympic Sleeves
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF6B7280))
                ),
                topLeft = Offset(10.dp.toPx(), cy - sleeveHeight / 2f),
                size = Size(leftCollarX - 10.dp.toPx(), sleeveHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF6B7280))
                ),
                topLeft = Offset(rightCollarX, cy - sleeveHeight / 2f),
                size = Size(w - 10.dp.toPx() - rightCollarX, sleeveHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Inner Gold Sleeve Collars
            drawRoundRect(
                color = ChampagneGold,
                topLeft = Offset(leftCollarX - collarWidth, cy - collarHeight / 2f),
                size = Size(collarWidth, collarHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = ChampagneGold,
                topLeft = Offset(rightCollarX, cy - collarHeight / 2f),
                size = Size(collarWidth, collarHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
        } else {
            // Subtle horizontal guide line for machine / no-barbell mode
            drawLine(
                color = ChampagneGold.copy(alpha = 0.28f),
                start = Offset(20.dp.toPx(), cy),
                end = Offset(w - 20.dp.toPx(), cy),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Symmetrical Color-Coded Olympic Plates stacked outwards from collars
        val gap = 2.5.dp.toPx()
        val maxPlateHeight = h * 0.78f
        var leftCursor = leftCollarX - collarWidth - gap
        var rightCursor = rightCollarX + collarWidth + gap

        result.platesPerSide.take(8).forEach { plateKg ->
            val pWidth = plateWidthDp(plateKg).dp.toPx()
            val pHeight = maxPlateHeight * plateHeightFraction(plateKg)
            val topY = cy - pHeight / 2f
            val baseColor = plateAccentColor(plateKg)
            val plateBrush = Brush.verticalGradient(
                listOf(
                    baseColor.copy(alpha = 0.95f),
                    baseColor,
                    baseColor.copy(alpha = 0.72f)
                )
            )

            // Left plate
            val lx = (leftCursor - pWidth).coerceAtLeast(8.dp.toPx())
            drawRoundRect(
                brush = plateBrush,
                topLeft = Offset(lx, topY),
                size = Size(pWidth, pHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Specular highlight stripe
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(lx + 1.5f, topY + 4f),
                size = Size(2.5f, pHeight * 0.35f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Right plate (mirror)
            val rx = rightCursor.coerceAtMost(w - 8.dp.toPx() - pWidth)
            drawRoundRect(
                brush = plateBrush,
                topLeft = Offset(rx, topY),
                size = Size(pWidth, pHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(rx + 1.5f, topY + 4f),
                size = Size(2.5f, pHeight * 0.35f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            leftCursor -= (pWidth + gap)
            rightCursor += (pWidth + gap)
        }
    }
}

/**
 * Reusable Luxury Strength Progression, Personal Records (PR) Wall & Load Evolution Chart Section.
 * Used in both Student Evolution (Screen 06) and Coach Student Profile (Screen 03).
 */
@Composable
fun StrengthProgressionSection(
    analytics: StudentStrengthAnalytics,
    title: String = "Progressão de Carga & Recordes (PR)",
    onOpenPlateCalculator: (initialWeightKg: Double, exerciseName: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedExerciseKey by remember(analytics.exercises) {
        mutableStateOf(analytics.exercises.firstOrNull()?.normalizedKey.orEmpty())
    }
    val selectedExercise: ExerciseProgressionSummary? = remember(analytics.exercises, selectedExerciseKey) {
        analytics.exercises.firstOrNull { it.normalizedKey == selectedExerciseKey }
            ?: analytics.exercises.firstOrNull()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Header + Quick Plate Calculator CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FORÇA & SOBRECARGA PROGRESSIVA",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(ImperialGold.copy(alpha = 0.16f))
                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                    .clickable {
                        HapticFeedback.tap(context)
                        onOpenPlateCalculator(
                            selectedExercise?.lastWeightKg ?: 60.0,
                            selectedExercise?.displayName
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("strength_open_plate_calc_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Calculate,
                    contentDescription = "Abrir calculadora de anilhas",
                    tint = ChampagneGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Anilhas & 1RM",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold
                )
            }
        }

        if (analytics.exercises.isEmpty()) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                fillColor = GlassLow,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ImperialGold.copy(alpha = 0.14f))
                            .border(1.dp, VipGoldBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Recordes e cargas ainda zerados",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Assim que os treinos forem finalizados no app com as cargas usadas, seus Recordes Pessoais (PR), estimativa de 1RM e gráfico de evolução aparecerão aqui automaticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            return
        }

        // Top 3 KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BiometricPerformanceCard(
                label = "Recordes (PR)",
                value = "${analytics.totalPrsCount}",
                badgeText = "TROFÉUS",
                badgePositive = true,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            BiometricPerformanceCard(
                label = "Maior 1RM Est.",
                value = StrengthProgressionEngine.formatKg(analytics.top1RmKg),
                unit = "kg",
                badgeText = analytics.top1RmExerciseName.take(12).uppercase().ifBlank { "1RM" },
                badgePositive = true,
                compact = true,
                modifier = Modifier.weight(1.25f)
            )
        }

        // Personal Records Trophy Wall (Horizontal Carousel)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("pr_trophy_wall")
        ) {
            items(analytics.exercises.take(10), key = { it.normalizedKey }) { ex ->
                val isSelected = ex.normalizedKey == selectedExercise?.normalizedKey
                LiquidGlassCard(
                    modifier = Modifier.width(196.dp),
                    cornerRadius = 18.dp,
                    fillColor = if (isSelected) ImperialGold.copy(alpha = 0.13f) else GlassLow,
                    borderBrush = if (isSelected) VipGoldBorderBrush else SpecularRimBrush,
                    contentPadding = PaddingValues(13.dp),
                    onClick = {
                        HapticFeedback.tap(context)
                        selectedExerciseKey = ex.normalizedKey
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Recorde pessoal",
                                tint = ImperialGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("PR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = ChampagneGold)
                        }
                        if (ex.progressionPercent > 0.0) {
                            Text(
                                text = "+${"%.1f".format(ex.progressionPercent)}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldActive
                            )
                        } else {
                            Text(
                                text = ex.bestDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = ex.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${StrengthProgressionEngine.formatKg(ex.bestWeightKg)} kg",
                        style = MetricMdStyle,
                        color = ChampagneGold
                    )
                    Text(
                        text = "1RM Est.: ${StrengthProgressionEngine.formatKg(ex.best1RmKg)} kg • ${ex.sessionCount}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Selected Exercise Load Progression Chart + Progressive Overload Suggestion
        if (selectedExercise != null) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                fillColor = GlassLow,
                borderBrush = VipGoldBorderBrush,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROGRESSÃO DE CARGA (KG)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = selectedExercise.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selectedExercise.progressionPercent != 0.0) {
                        val isGain = selectedExercise.progressionPercent > 0.0
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background((if (isGain) EmeraldActive else AmberWarning).copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = if (isGain) EmeraldActive else AmberWarning,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${if (isGain) "+" else ""}${"%.1f".format(selectedExercise.progressionPercent)}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isGain) EmeraldActive else AmberWarning
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                val chartPoints = remember(selectedExercise) {
                    selectedExercise.history.map { it.dateLabel to it.weightKg.toFloat() }
                }
                GoldEvolutionAreaChart(
                    points = chartPoints,
                    height = 148.dp
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassMedium)
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                        .clickable {
                            HapticFeedback.tap(context)
                            onOpenPlateCalculator(
                                selectedExercise.suggestedNextWeightKg,
                                selectedExercise.displayName
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Próxima meta sugerida: ${StrengthProgressionEngine.formatKg(selectedExercise.suggestedNextWeightKg)} kg",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Última: ${StrengthProgressionEngine.formatKg(selectedExercise.lastWeightKg)} kg × ${selectedExercise.lastReps} • Toque p/ ver anilhas",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Text(
                        text = "ANILHAS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = ChampagneGold
                    )
                }
            }
        }
    }
}
