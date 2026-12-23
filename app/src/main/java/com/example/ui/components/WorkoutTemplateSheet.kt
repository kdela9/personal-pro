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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CuratedSplitTemplate
import com.example.data.CuratedWorkoutPack
import com.example.data.Student
import com.example.data.WorkoutPlan
import com.example.data.WorkoutTemplateCatalog
import androidx.compose.ui.graphics.Color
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

/**
 * Biblioteca de Modelos Prontos (Packs A..E) + Meus Modelos (templates salvos na nuvem pelo Personal).
 */
@Composable
fun WorkoutTemplatesLibraryDialog(
    selectedStudent: Student?,
    currentSplit: String,
    savedTemplates: List<WorkoutPlan>,
    onLoadCuratedSplit: (CuratedSplitTemplate) -> Unit,
    onApplyCuratedPack: (CuratedWorkoutPack, Boolean) -> Unit,
    onLoadSavedTemplate: (WorkoutPlan) -> Unit,
    onDeleteSavedTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val curatedPacks = remember { WorkoutTemplateCatalog.CURATED_PACKS }
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedGoalFilter by remember { mutableStateOf("Todos") }
    var expandedPackId by remember { mutableStateOf<String?>(curatedPacks.firstOrNull()?.id) }
    var pendingDeleteTemplate by remember { mutableStateOf<WorkoutPlan?>(null) }

    val goalFilters = remember {
        listOf("Todos", "Hipertrofia", "Glúteos & Definição", "Emagrecimento", "Força & PR")
    }
    val filteredPacks = remember(curatedPacks, selectedGoalFilter) {
        if (selectedGoalFilter == "Todos") curatedPacks
        else curatedPacks.filter { it.goalTag.equals(selectedGoalFilter, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .padding(horizontal = 14.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(GraphiteElevated)
                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(26.dp))
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ImperialGold.copy(alpha = 0.16f))
                            .border(1.dp, VipGoldBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmarks,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modelos & Templates PRO",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = if (selectedStudent != null) {
                                "Aplicando para ${selectedStudent.fullName.substringBefore(" ")} • Ficha $currentSplit"
                            } else {
                                "Selecione um modelo para carregar no editor"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("templates_dialog_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar modelos", tint = TextSecondary)
                    }
                }

                Spacer(Modifier.height(14.dp))

                GlassSegmentedSwitch(
                    options = listOf(
                        "Prontos (${curatedPacks.size})",
                        "Meus Modelos (${savedTemplates.size})"
                    ),
                    selectedIndex = activeTab,
                    onSelect = { idx ->
                        HapticFeedback.tap(context)
                        activeTab = idx
                    },
                    modifier = Modifier.testTag("templates_library_tabs")
                )

                Spacer(Modifier.height(12.dp))

                if (activeTab == 0) {
                    // Goal Filter Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(goalFilters) { filter ->
                            val selected = filter == selectedGoalFilter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassLow)
                                    .border(
                                        1.dp,
                                        if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        selectedGoalFilter = filter
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ChampagneGold else TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(filteredPacks, key = { it.id }) { pack ->
                            val isExpanded = expandedPackId == pack.id
                            CuratedPackCard(
                                pack = pack,
                                isExpanded = isExpanded,
                                selectedStudent = selectedStudent,
                                onToggleExpand = {
                                    HapticFeedback.tap(context)
                                    expandedPackId = if (isExpanded) null else pack.id
                                },
                                onLoadSingleSplit = { split ->
                                    HapticFeedback.setComplete(context)
                                    onLoadCuratedSplit(split)
                                    onDismiss()
                                },
                                onApplyPack = { releaseImmediately ->
                                    HapticFeedback.workoutComplete(context)
                                    onApplyCuratedPack(pack, releaseImmediately)
                                    onDismiss()
                                }
                            )
                        }
                    }
                } else {
                    // Tab 1: Personal's own cloud-saved templates
                    if (savedTemplates.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 20.dp,
                                fillColor = GlassLow,
                                contentPadding = PaddingValues(20.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkAdded,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Sua biblioteca pessoal está vazia",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Monte qualquer ficha no Prescritor e toque em \"Salvar nos Meus Modelos\" para reutilizá-la em qualquer aluno com 1 toque.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(savedTemplates, key = { it.id }) { template ->
                                SavedTemplateCard(
                                    template = template,
                                    onLoad = {
                                        HapticFeedback.setComplete(context)
                                        onLoadSavedTemplate(template)
                                        onDismiss()
                                    },
                                    onDelete = {
                                        HapticFeedback.tap(context)
                                        pendingDeleteTemplate = template
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTemplate = null },
            containerColor = GraphiteElevated,
            title = {
                Text("Remover Modelo?", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            },
            text = {
                Text(
                    "\"${tpl.title}\" será removido dos seus modelos salvos. Treinos já enviados para alunos não serão afetados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSavedTemplate(tpl.id)
                        pendingDeleteTemplate = null
                    }
                ) {
                    Text("Remover", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTemplate = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CuratedPackCard(
    pack: CuratedWorkoutPack,
    isExpanded: Boolean,
    selectedStudent: Student?,
    onToggleExpand: () -> Unit,
    onLoadSingleSplit: (CuratedSplitTemplate) -> Unit,
    onApplyPack: (Boolean) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("curated_pack_${pack.id}"),
        cornerRadius = 20.dp,
        fillColor = if (isExpanded) ImperialGold.copy(alpha = 0.08f) else GlassLow,
        borderBrush = if (isExpanded) VipGoldBorderBrush else SpecularRimBrush,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VipGoldBadge(label = pack.splitLabel)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GlassMedium)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = pack.goalTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                    Text(
                        text = pack.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "${pack.levelTag} • ${pack.splits.size} fichas completas",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Recolher pacote" else "Ver fichas do pacote",
                    tint = ChampagneGold
                )
            }

            Text(
                text = pack.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pack.splits.forEach { split ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                .clickable { onLoadSingleSplit(split) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(ImperialGold.copy(alpha = 0.2f))
                                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = split.splitTab,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = split.muscleGroup,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${split.exercises.size} exercícios • RPE ${split.rpeTarget} • ~${split.estimatedMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Usar",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGold
                            )
                        }
                    }

                    if (selectedStudent != null) {
                        Spacer(Modifier.height(2.dp))
                        GoldFlowButton(
                            text = "Aplicar & Liberar ${pack.splits.size} Fichas para ${selectedStudent.fullName.substringBefore(" ")}",
                            icon = Icons.Filled.Publish,
                            onClick = { onApplyPack(true) },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "apply_release_pack_${pack.id}"
                        )
                        LiquidGlassButton(
                            text = "Aplicar ${pack.splits.size} Fichas como Rascunho",
                            icon = Icons.Filled.Save,
                            onClick = { onApplyPack(false) },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "apply_draft_pack_${pack.id}"
                        )
                    } else {
                        LiquidGlassButton(
                            text = "Carregar Ficha A no Editor",
                            icon = Icons.Filled.AutoAwesome,
                            onClick = { pack.splits.firstOrNull()?.let(onLoadSingleSplit) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedTemplateCard(
    template: WorkoutPlan,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val parsedExercises = remember(template.exercises) { template.parsedExercises() }
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_template_card_${template.id}"),
        cornerRadius = 18.dp,
        fillColor = GlassLow,
        borderBrush = SpecularRimBrush,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ImperialGold.copy(alpha = 0.18f))
                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = template.splitTab,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampagneGold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${template.muscleGroup} • ${parsedExercises.size} exercícios • RPE ${template.rpeTarget}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_template_${template.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remover modelo",
                        tint = CrimsonAlert
                    )
                }
            }

            if (parsedExercises.isNotEmpty()) {
                Text(
                    text = parsedExercises.take(3).joinToString(" • ") { it.name } +
                        if (parsedExercises.size > 3) " +${parsedExercises.size - 3}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldActive.copy(alpha = 0.16f))
                        .border(1.dp, EmeraldActive.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onLoad)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("load_template_${template.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = EmeraldActive,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Carregar no Editor",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldActive
                    )
                }
            }
        }
    }
}

/**
 * Dialog rápido para o Personal nomear e salvar a ficha atual como modelo reutilizável na nuvem.
 */
@Composable
fun SaveWorkoutTemplateDialog(
    initialTitle: String,
    splitTab: String,
    muscleGroup: String,
    exerciseCount: Int,
    onDismiss: () -> Unit,
    onConfirmSave: (templateTitle: String) -> Unit
) {
    var templateTitle by remember(initialTitle) { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        title = {
            Text(
                text = "Salvar nos Meus Modelos",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Salva esta Ficha $splitTab ($muscleGroup • $exerciseCount exercícios) na sua biblioteca privada para reutilizar em qualquer aluno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                ObsidianTextField(
                    value = templateTitle,
                    onValueChange = { templateTitle = it },
                    label = "Nome do Modelo",
                    placeholder = "Ex: Hipertrofia Ombros 3D • Feminino Glúteos",
                    modifier = Modifier.testTag("save_template_title_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (templateTitle.trim().isNotEmpty()) {
                        onConfirmSave(templateTitle.trim())
                    }
                },
                modifier = Modifier.testTag("save_template_confirm_btn")
            ) {
                Text("Salvar Modelo", color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
