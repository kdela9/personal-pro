package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppUpdateStatus
import com.example.data.BiometricAssessment
import com.example.data.Student
import com.example.data.WorkoutLog
import com.example.ui.components.AppUpdateNotificationBanner
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.BarbellPlateCalculatorDialog
import com.example.ui.components.BiometricPerformanceCard
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.GoldEvolutionAreaChart
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.ProfilePhotoPickerDialog
import com.example.ui.components.StrengthProgressionSection
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.decodeAvatarBytes
import com.example.ui.components.encodeUriToEvolutionPhotoData
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.StrengthProgressionEngine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private class HorizontalClipShape(private val fraction: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Rectangle(
            Rect(
                left = 0f,
                top = 0f,
                right = size.width * fraction.coerceIn(0f, 1f),
                bottom = size.height
            )
        )
    }
}

/**
 * Tela 06 — /student/evolution (Evolução Física, Medidas & Comparativo Antes/Depois)
 * Sem valores pré-preenchidos ou fotos falsas: o próprio aluno registra suas medidas e fotos
 * e acompanha toda a evolução de cargas e recordes pessoais em tempo real com seu Personal.
 */
@Composable
fun Screen06Evolution(
    activeStudent: Student?,
    assessments: List<BiometricAssessment>,
    workoutLogs: List<WorkoutLog> = emptyList(),
    students: List<Student>,
    updateStatus: AppUpdateStatus = AppUpdateStatus(),
    onUpdateStudentPhoto: (studentId: String, photoData: String) -> Unit,
    onUpdateEvolutionPhotos: (studentId: String, beforePhotoData: String?, afterPhotoData: String?) -> Unit,
    onAddAssessment: (BiometricAssessment) -> Unit,
    onSignOut: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var angleTabIndex by remember { mutableIntStateOf(0) } // 0 = Frontal, 1 = Lateral
    var sliderFraction by remember { mutableFloatStateOf(0.52f) }
    var beforeUri by remember { mutableStateOf<Uri?>(null) }
    var afterUri by remember { mutableStateOf<Uri?>(null) }
    var savingEvolutionPhoto by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showStudentPhotoDialog by remember { mutableStateOf(false) }
    var plateCalcRequest by remember { mutableStateOf<Pair<Double, String?>?>(null) }

    val persistedBeforeBytes = remember(activeStudent?.beforePhotoData) {
        decodeAvatarBytes(activeStudent?.beforePhotoData)
    }
    val persistedAfterBytes = remember(activeStudent?.afterPhotoData) {
        decodeAvatarBytes(activeStudent?.afterPhotoData)
    }

    val beforeModel: Any? = persistedBeforeBytes ?: beforeUri
    val afterModel: Any? = persistedAfterBytes ?: afterUri

    val studentAssessments = remember(assessments, activeStudent?.id, activeStudent?.fullName) {
        if (activeStudent == null) emptyList()
        else assessments.filter {
            it.studentId == activeStudent.id ||
                (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
        }
    }
    val studentLogs = remember(workoutLogs, activeStudent?.id, activeStudent?.fullName) {
        if (activeStudent == null) emptyList()
        else workoutLogs.filter {
            (it.studentId.isNotBlank() && it.studentId == activeStudent.id) ||
                (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
        }
    }
    val strengthAnalytics = remember(studentLogs) {
        StrengthProgressionEngine.analyzeStudentStrength(studentLogs)
    }
    val latest = studentAssessments.firstOrNull()
    val previous = studentAssessments.getOrNull(1)
    val orderedAsc = remember(studentAssessments) { studentAssessments.reversed() }

    val bodyFatSeries = remember(orderedAsc) {
        orderedAsc.filter { it.bodyFatPercent > 0.0 }
            .mapIndexed { idx, item -> "Av ${idx + 1}" to item.bodyFatPercent.toFloat() }
    }
    val leanMassSeries = remember(orderedAsc) {
        orderedAsc.filter { it.leanMassKg > 0.0 }
            .mapIndexed { idx, item -> "Av ${idx + 1}" to item.leanMassKg.toFloat() }
    }

    val beforePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            beforeUri = uri
            val stId = activeStudent?.id
            if (!stId.isNullOrBlank()) {
                scope.launch {
                    savingEvolutionPhoto = true
                    val encoded = encodeUriToEvolutionPhotoData(context, uri)
                    savingEvolutionPhoto = false
                    if (encoded != null) {
                        HapticFeedback.setComplete(context)
                        onUpdateEvolutionPhotos(stId, encoded, null)
                    }
                }
            }
        }
    }

    val afterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            afterUri = uri
            val stId = activeStudent?.id
            if (!stId.isNullOrBlank()) {
                scope.launch {
                    savingEvolutionPhoto = true
                    val encoded = encodeUriToEvolutionPhotoData(context, uri)
                    savingEvolutionPhoto = false
                    if (encoded != null) {
                        HapticFeedback.setComplete(context)
                        onUpdateEvolutionPhotos(stId, null, encoded)
                    }
                }
            }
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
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
                            Text("BIOMETRIA & TRANSFORMAÇÃO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text("Evolução Física", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                                .clickable {
                                    HapticFeedback.tap(context)
                                    showAddDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("evolution_add_assessment_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Nova avaliação manual", tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Medida", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sair", tint = TextSecondary)
                        }
                    }
                }
            }

            if (updateStatus.isUpdateAvailable) {
                item {
                    AppUpdateNotificationBanner(updateStatus = updateStatus)
                }
            }

            // Before / After Real Student Photo Comparator (Zero Stock Placeholder Photos)
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(1),
                    cornerRadius = 24.dp,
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
                        Text("FOTOS ANTES / DEPOIS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        VipGoldBadge(label = if (angleTabIndex == 0) "VISTA FRONTAL" else "VISTA LATERAL")
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassSegmentedSwitch(
                        options = listOf("Frontal", "Lateral"),
                        selectedIndex = angleTabIndex,
                        onSelect = {
                            HapticFeedback.tap(context)
                            angleTabIndex = it
                        },
                        modifier = Modifier.testTag("evolution_angle_toggle")
                    )
                    Spacer(Modifier.height(14.dp))

                    when {
                        beforeModel != null && afterModel != null -> {
                            // Both real student photos exist -> Interactive draggable comparator
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.85f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(18.dp))
                                    .clipToBounds()
                                    .pointerInput(Unit) {
                                        detectHorizontalDragGestures { change, dragAmount ->
                                            change.consume()
                                            val delta = dragAmount / size.width.toFloat()
                                            sliderFraction = (sliderFraction + delta).coerceIn(0.08f, 0.92f)
                                        }
                                    }
                                    .testTag("evolution_before_after_slider")
                            ) {
                                val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

                                AsyncImage(
                                    model = afterModel,
                                    contentDescription = "Foto Depois",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(HorizontalClipShape(sliderFraction))
                                ) {
                                    AsyncImage(
                                        model = beforeModel,
                                        contentDescription = "Foto Antes",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Text(
                                    text = if (angleTabIndex == 0) "ANTES • FRONTAL" else "ANTES • LATERAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(OnPrimaryObsidian.copy(alpha = 0.72f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                Text(
                                    text = if (angleTabIndex == 0) "DEPOIS • FRONTAL" else "DEPOIS • LATERAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(OnPrimaryObsidian.copy(alpha = 0.72f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )

                                val dividerX = (widthPx * sliderFraction).roundToInt()
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(dividerX - 2, 0) }
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(LightGold)
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .offset { IntOffset(dividerX - 22.dp.roundToPx(), 0) }
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(ImperialGold)
                                        .border(2.dp, LightGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CompareArrows,
                                        contentDescription = "Arrastar comparador",
                                        tint = OnPrimaryObsidian,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        beforeModel != null || afterModel != null -> {
                            // Only one real student photo uploaded so far
                            val singleModel = afterModel ?: beforeModel
                            val singleTag = if (afterModel != null) "FOTO ATUAL ENVIADA" else "FOTO ANTES ENVIADA"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(18.dp))
                            ) {
                                AsyncImage(
                                    model = singleModel,
                                    contentDescription = singleTag,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Text(
                                    text = singleTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(ObsidianCanvas.copy(alpha = 0.78f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(ObsidianCanvas.copy(alpha = 0.78f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "Envie a outra foto para liberar o comparador arrastável Antes/Depois.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        else -> {
                            // Zeroed empty state — no fake stock photos
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(206.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ObsidianCanvas.copy(alpha = 0.72f))
                                    .border(1.dp, SpecularRimBrush, RoundedCornerShape(18.dp))
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(ImperialGold.copy(alpha = 0.16f))
                                            .border(1.dp, VipGoldBorderBrush, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = null,
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = "Suas fotos de evolução ainda estão zeradas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Envie sua foto Antes e/ou Depois abaixo para seu Personal acompanhar cada evolução.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            text = if (savingEvolutionPhoto) "Salvando..." else "Foto Antes",
                            icon = Icons.Filled.PhotoLibrary,
                            onClick = {
                                if (!savingEvolutionPhoto) {
                                    beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            tag = "evolution_pick_before"
                        )
                        LiquidGlassButton(
                            text = if (savingEvolutionPhoto) "Salvando..." else "Foto Depois",
                            icon = Icons.Filled.PhotoLibrary,
                            onClick = {
                                if (!savingEvolutionPhoto) {
                                    afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            tag = "evolution_pick_after"
                        )
                    }
                    if (persistedBeforeBytes != null || persistedAfterBytes != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Fotos sincronizadas na nuvem — seu Personal já pode visualizá-las.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldActive
                        )
                    }
                }
            }

            // Strength Progression, Personal Records (PRs) & Barbell Plate Calculator
            item {
                StrengthProgressionSection(
                    analytics = strengthAnalytics,
                    title = "Progressão de Carga & Recordes (PR)",
                    onOpenPlateCalculator = { weightKg, exName ->
                        plateCalcRequest = weightKg to exName
                    },
                    modifier = Modifier.appleEntrance(2)
                )
            }

            // Key Bioimpedance KPIs (Zero-safe)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BiometricPerformanceCard(
                        label = "% Gordura",
                        value = latest?.bodyFatPercent?.takeIf { it > 0.0 }?.let { "%.1f".format(it) } ?: "--",
                        unit = "%",
                        badgeText = "BIOIMPEDÂNCIA",
                        badgePositive = true,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    BiometricPerformanceCard(
                        label = "Massa Magra",
                        value = latest?.leanMassKg?.takeIf { it > 0.0 }?.let { "%.1f".format(it) } ?: "--",
                        unit = "kg",
                        badgeText = "EVOLUÇÃO",
                        badgePositive = true,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Gains & Losses Delta Summary (when at least 2 assessments exist)
            if (latest != null && previous != null) {
                item {
                    GainsAndLossesCard(latest = latest, previous = previous)
                }
            }

            // Bioimpedance Area Charts (only positive recorded values)
            if (bodyFatSeries.isNotEmpty() || leanMassSeries.isNotEmpty()) {
                if (bodyFatSeries.isNotEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text("CURVA DE % GORDURA CORPORAL", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Spacer(Modifier.height(10.dp))
                            GoldEvolutionAreaChart(points = bodyFatSeries, height = 132.dp)
                        }
                    }
                }

                if (leanMassSeries.isNotEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text("GANHO DE MASSA MAGRA (KG)", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                            Spacer(Modifier.height(10.dp))
                            GoldEvolutionAreaChart(points = leanMassSeries, height = 132.dp)
                        }
                    }
                }
            } else {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text("SUA EVOLUÇÃO INDIVIDUAL", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Suas avaliações começam zeradas. Toque em \"+ Medida\" no topo para registrar suas medidas corporais e acompanhar a evolução.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Body Measurements Card (Zero-safe)
            item {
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
                        Text("HISTÓRICO DE MEDIDAS CORPORAIS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        if (latest != null) {
                            VipGoldBadge(label = "REGISTRO")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (latest != null) {
                        MeasurementRow("Peso", formatMetricOrDash(latest.weightKg, "kg"))
                        MeasurementRow("Tórax", formatMetricOrDash(latest.chestCm, "cm"))
                        MeasurementRow("Cintura", formatMetricOrDash(latest.waistCm, "cm"))
                        MeasurementRow("Quadril", formatMetricOrDash(latest.hipCm, "cm"))
                        MeasurementRow("Braço Contraído", formatMetricOrDash(latest.armCm, "cm"))
                        MeasurementRow("Coxa Medial", formatMetricOrDash(latest.thighCm, "cm"))
                    } else {
                        Text(
                            text = "Nenhuma medida registrada ainda. Toque em \"+ Medida\" no topo para adicionar sua primeira avaliação.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAssessmentDialog(
            defaultStudentId = activeStudent?.id.orEmpty(),
            defaultStudentName = activeStudent?.fullName ?: students.firstOrNull()?.fullName ?: "Aluno",
            onDismiss = { showAddDialog = false },
            onSave = { assessment ->
                onAddAssessment(assessment)
                showAddDialog = false
            }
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

    plateCalcRequest?.let { (weightKg, exName) ->
        BarbellPlateCalculatorDialog(
            initialWeightKg = weightKg,
            initialReps = 10,
            exerciseName = exName,
            onApplyWeight = null,
            onDismiss = { plateCalcRequest = null }
        )
    }
}

private fun formatMetricOrDash(value: Double, unit: String): String {
    return if (value > 0.0) "${"%.1f".format(value)} $unit" else "--"
}

@Composable
private fun GainsAndLossesCard(
    latest: BiometricAssessment,
    previous: BiometricAssessment
) {
    val deltas = buildList {
        if (latest.weightKg > 0.0 && previous.weightKg > 0.0) {
            val d = latest.weightKg - previous.weightKg
            add(Triple("Peso", formatDelta(d, "kg"), abs(d) < 0.05 || d >= 0.0))
        }
        if (latest.bodyFatPercent > 0.0 && previous.bodyFatPercent > 0.0) {
            val d = latest.bodyFatPercent - previous.bodyFatPercent
            add(Triple("% Gordura", formatDelta(d, "%"), d <= 0.0))
        }
        if (latest.leanMassKg > 0.0 && previous.leanMassKg > 0.0) {
            val d = latest.leanMassKg - previous.leanMassKg
            add(Triple("Massa Magra", formatDelta(d, "kg"), d >= 0.0))
        }
        if (latest.waistCm > 0.0 && previous.waistCm > 0.0) {
            val d = latest.waistCm - previous.waistCm
            add(Triple("Cintura", formatDelta(d, "cm"), d <= 0.0))
        }
        if (latest.armCm > 0.0 && previous.armCm > 0.0) {
            val d = latest.armCm - previous.armCm
            add(Triple("Braço", formatDelta(d, "cm"), d >= 0.0))
        }
    }
    if (deltas.isEmpty()) return

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        fillColor = GlassLow,
        borderBrush = VipGoldBorderBrush,
        contentPadding = PaddingValues(18.dp)
    ) {
        Text("GANHOS & PERDAS (ÚLTIMA COMPARAÇÃO)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        Spacer(Modifier.height(10.dp))
        deltas.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (label, deltaText, positive) ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassMedium)
                            .border(
                                1.dp,
                                if (positive) EmeraldActive.copy(alpha = 0.45f) else ChampagneGold.copy(alpha = 0.4f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (positive) EmeraldActive else ChampagneGold
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun formatDelta(delta: Double, unit: String): String {
    val sign = if (delta > 0.0) "+" else ""
    return "$sign${"%.1f".format(delta)} $unit"
}

@Composable
private fun MeasurementRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
    }
}

@Composable
private fun AddAssessmentDialog(
    defaultStudentId: String,
    defaultStudentName: String,
    onDismiss: () -> Unit,
    onSave: (BiometricAssessment) -> Unit
) {
    // Completely blank — zero hardcoded or pre-filled evaluations
    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hip by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }

    val parsedWeight = weight.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 300.0) ?: 0.0
    val parsedBodyFat = bodyFat.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 75.0) ?: 0.0
    val parsedChest = chest.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 220.0) ?: 0.0
    val parsedWaist = waist.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 220.0) ?: 0.0
    val parsedHip = hip.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 220.0) ?: 0.0
    val parsedArm = arm.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 90.0) ?: 0.0
    val parsedThigh = thigh.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 120.0) ?: 0.0

    val hasAnyValue = parsedWeight > 0.0 || parsedBodyFat > 0.0 || parsedChest > 0.0 ||
        parsedWaist > 0.0 || parsedHip > 0.0 || parsedArm > 0.0 || parsedThigh > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        titleContentColor = TextPrimary,
        title = { Text("Registrar Suas Medidas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Preencha apenas as medidas que você souber hoje. Deixe em branco o que não tiver medido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = weight,
                        onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "Peso (kg)",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = bodyFat,
                        onValueChange = { bodyFat = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "% Gordura",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = chest,
                        onValueChange = { chest = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "Tórax (cm)",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = waist,
                        onValueChange = { waist = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "Cintura (cm)",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField(
                        value = hip,
                        onValueChange = { hip = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "Quadril (cm)",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianTextField(
                        value = arm,
                        onValueChange = { arm = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = "Braço (cm)",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                ObsidianTextField(
                    value = thigh,
                    onValueChange = { thigh = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = "Coxa Medial (cm)",
                    placeholder = "Opcional",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = hasAnyValue,
                onClick = {
                    val lean = if (parsedWeight > 0.0 && parsedBodyFat > 0.0) {
                        parsedWeight * (1.0 - parsedBodyFat / 100.0)
                    } else 0.0
                    onSave(
                        BiometricAssessment(
                            studentId = defaultStudentId,
                            studentName = defaultStudentName,
                            weightKg = parsedWeight,
                            bodyFatPercent = parsedBodyFat,
                            leanMassKg = lean,
                            chestCm = parsedChest,
                            waistCm = parsedWaist,
                            hipCm = parsedHip,
                            armCm = parsedArm,
                            thighCm = parsedThigh,
                            source = "MANUAL"
                        )
                    )
                }
            ) {
                Text(
                    "Salvar",
                    color = if (hasAnyValue) ChampagneGold else TextSecondary,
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
}
