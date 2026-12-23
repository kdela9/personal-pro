package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ExerciseMotionType {
    CHEST_PRESS,
    CHEST_FLY,
    BACK_ROW,
    LAT_PULLDOWN,
    LEG_SQUAT,
    HIP_THRUST,
    SHOULDER_RAISE,
    OVERHEAD_PRESS,
    ARM_CURL,
    TRICEPS_PUSHDOWN,
    CORE_PLANK
}

enum class VideoRenderMode(val shortLabel: String) {
    STUDIO_AI("ESTÚDIO 3D"),
    XRAY_3D("RAIO-X 3D"),
    MUSCLE_FOCUS("FOCO")
}

data class RepTelemetry(
    val repFactor: Float,
    val phaseIndex: Int, // 0 = eccentric, 1 = peak isometric, 2 = concentric
    val phaseTag: String,
    val phaseSubtitle: String,
    val breathLabel: String,
    val tensionPercent: Int,
    val jointAngleDeg: Int,
    val repNumber: Int,
    val voiceCue: String
)

fun matchExerciseMotionType(name: String, muscleGroup: String = ""): ExerciseMotionType {
    val c = "$name $muscleGroup".lowercase()
    return when {
        c.contains("prancha") || c.contains("abdom") || c.contains("core") -> ExerciseMotionType.CORE_PLANK
        c.contains("pélvic") || c.contains("pelvic") || c.contains("hip thrust") || c.contains("glút") || c.contains("glut") || c.contains("stiff") || c.contains("flexora") ->
            ExerciseMotionType.HIP_THRUST
        c.contains("desenvolv") || c.contains("militar") || c.contains("arnold") -> ExerciseMotionType.OVERHEAD_PRESS
        c.contains("crucifix") && (c.contains("invert") || c.contains("ombro") || c.contains("posterior")) -> ExerciseMotionType.SHOULDER_RAISE
        c.contains("crucifix") || c.contains("peck") || c.contains("crossover") || c.contains("voador") -> ExerciseMotionType.CHEST_FLY
        c.contains("trícep") || c.contains("tricep") || c.contains("corda") || c.contains("testa") || c.contains("francês") || c.contains("frances") || c.contains("pulley") ->
            ExerciseMotionType.TRICEPS_PUSHDOWN
        c.contains("rosca") || c.contains("bícep") || c.contains("bicep") || c.contains("martelo") || c.contains("scott") ->
            ExerciseMotionType.ARM_CURL
        c.contains("puxada") || c.contains("barra fixa") || c.contains("pulldown") || c.contains("graviton") ->
            ExerciseMotionType.LAT_PULLDOWN
        c.contains("eleva") || c.contains("ombro") || c.contains("delto") -> ExerciseMotionType.SHOULDER_RAISE
        c.contains("remada") || c.contains("costas") || c.contains("dorsal") || c.contains("serrote") || c.contains("cavalinho") ->
            ExerciseMotionType.BACK_ROW
        c.contains("agach") || c.contains("leg") || c.contains("perna") || c.contains("quad") || c.contains("afundo") || c.contains("búlgaro") || c.contains("bulgaro") || c.contains("extensora") || c.contains("pantur") ->
            ExerciseMotionType.LEG_SQUAT
        else -> ExerciseMotionType.CHEST_PRESS
    }
}

/**
 * Computes rich 60 FPS biomechanical telemetry from elapsed video time across a 12-second (3-rep) clip.
 */
fun computeRepTelemetry(timeSec: Float, motionType: ExerciseMotionType): RepTelemetry {
    val repNumber = ((timeSec / 4.0f).toInt().coerceIn(0, 2)) + 1
    val repSec = timeSec % 4.0f

    if (motionType == ExerciseMotionType.CORE_PLANK) {
        val breathe = 0.5f + 0.5f * sin(timeSec * 2.1f)
        val phaseIdx = when {
            breathe < 0.38f -> 0
            breathe < 0.72f -> 1
            else -> 2
        }
        val tension = (74 + 22 * breathe).roundToInt().coerceIn(68, 98)
        return RepTelemetry(
            repFactor = breathe,
            phaseIndex = phaseIdx,
            phaseTag = "ISOMETRIA",
            phaseSubtitle = when (phaseIdx) {
                0 -> "ESTABILIZAÇÃO • Inspire expandindo as costelas"
                1 -> "ATIVAÇÃO MÁXIMA • Glúteo e abdômen travados"
                else -> "EXPIRE LENTO • Mantenha a coluna 100% neutra"
            },
            breathLabel = if (phaseIdx == 2) "EXPIRE ↑" else "INSPIRE ↓",
            tensionPercent = tension,
            jointAngleDeg = (176 + (breathe * 4f).roundToInt()).coerceIn(174, 180),
            repNumber = repNumber,
            voiceCue = when (phaseIdx) {
                0 -> "Inspire fundo mantendo o abdômen travado."
                1 -> "Ativação máxima do core, não deixe o quadril cair."
                else -> "Expire devagar mantendo a coluna totalmente alinhada."
            }
        )
    }

    val (repFactor, phaseIndex) = when {
        repSec < 2.1f -> {
            val t = repSec / 2.1f
            val eased = 0.5f - 0.5f * cos(t * PI).toFloat()
            eased to 0
        }
        repSec < 2.75f -> {
            1.0f to 1
        }
        else -> {
            val t = (repSec - 2.75f) / 1.25f
            val eased = 1.0f - (0.5f - 0.5f * cos(t * PI).toFloat())
            eased to 2
        }
    }

    val tension = when (phaseIndex) {
        0 -> (42 + 48 * repFactor).roundToInt()
        1 -> 97
        else -> (55 + 40 * repFactor).roundToInt()
    }.coerceIn(35, 99)

    val jointAngle = when (motionType) {
        ExerciseMotionType.CHEST_PRESS -> (162 - 74 * repFactor).roundToInt()
        ExerciseMotionType.CHEST_FLY -> (145 - 65 * repFactor).roundToInt()
        ExerciseMotionType.BACK_ROW -> (164 - 82 * repFactor).roundToInt()
        ExerciseMotionType.LAT_PULLDOWN -> (168 - 96 * repFactor).roundToInt()
        ExerciseMotionType.LEG_SQUAT -> (174 - 86 * repFactor).roundToInt()
        ExerciseMotionType.HIP_THRUST -> (112 + 66 * repFactor).roundToInt()
        ExerciseMotionType.SHOULDER_RAISE -> (16 + 74 * repFactor).roundToInt()
        ExerciseMotionType.OVERHEAD_PRESS -> (84 + 84 * repFactor).roundToInt()
        ExerciseMotionType.ARM_CURL -> (165 - 122 * repFactor).roundToInt()
        ExerciseMotionType.TRICEPS_PUSHDOWN -> (72 + 96 * repFactor).roundToInt()
        ExerciseMotionType.CORE_PLANK -> 178
    }

    val (phaseTag, subtitle, breath, voiceCue) = when (phaseIndex) {
        0 -> Quadruple(
            "EXCÊNTRICA",
            when (motionType) {
                ExerciseMotionType.SHOULDER_RAISE -> "ELEVAÇÃO CONTROLADA • Suba no plano escapular"
                ExerciseMotionType.OVERHEAD_PRESS -> "DESCIDA CONTROLADA • Traga até a linha das orelhas"
                ExerciseMotionType.CHEST_FLY -> "ABERTURA CONTROLADA • Alongue o peitoral em arco"
                ExerciseMotionType.HIP_THRUST -> "IMPULSO GLÚTEO • Eleve o quadril alinhando o tronco"
                ExerciseMotionType.BACK_ROW, ExerciseMotionType.LAT_PULLDOWN -> "PUXADA CONTROLADA • Escápulas firmes para baixo"
                ExerciseMotionType.ARM_CURL -> "FLEXÃO ESTRITA • Cotovelo fixo ao lado do tronco"
                ExerciseMotionType.TRICEPS_PUSHDOWN -> "EXTENSÃO CONTROLADA • Estenda sem abrir cotovelos"
                else -> "EXCÊNTRICA • Controle lento na descida (3s)"
            },
            "INSPIRE ↓",
            when (motionType) {
                ExerciseMotionType.LEG_SQUAT -> "Desça controlando, joelhos alinhados e peito aberto."
                ExerciseMotionType.HIP_THRUST -> "Eleve o quadril pelo calcanhar contraindo forte o glúteo."
                ExerciseMotionType.CHEST_FLY -> "Abra os braços em arco amplo alongando o peitoral."
                ExerciseMotionType.SHOULDER_RAISE -> "Eleve até a linha dos ombros sem encolher o trapézio."
                ExerciseMotionType.BACK_ROW, ExerciseMotionType.LAT_PULLDOWN -> "Puxe com os cotovelos fechando as escápulas."
                else -> "Controle a descida em três segundos inspirando."
            }
        )
        1 -> Quadruple(
            "PICO 1s",
            "PICO DE CONTRAÇÃO • Segure 1s com tensão máxima",
            "SEGURE •",
            "Segure um segundo no pico de contração."
        )
        else -> Quadruple(
            "CONCÊNTRICA",
            when (motionType) {
                ExerciseMotionType.SHOULDER_RAISE -> "DESCIDA FREADA • Retorne mantendo tensão contínua"
                ExerciseMotionType.CHEST_FLY -> "ADUÇÃO FORTE • Feche os braços esmagando o peitoral"
                ExerciseMotionType.HIP_THRUST -> "DESCIDA FREADA • Controle o quadril mantendo tensão"
                ExerciseMotionType.OVERHEAD_PRESS -> "PRESS VERTICAL • Empurre acima da cabeça expirando"
                ExerciseMotionType.BACK_ROW, ExerciseMotionType.LAT_PULLDOWN -> "RETORNO CONTROLADO • Alongue totalmente o dorsal"
                ExerciseMotionType.ARM_CURL -> "DESCIDA LENTA • Alongue o bíceps sem balançar"
                ExerciseMotionType.TRICEPS_PUSHDOWN -> "RETORNO CONTROLADO • Mantenha tensão no tríceps"
                else -> "CONCÊNTRICA • Empurre forte expirando"
            },
            "EXPIRE ↑",
            when (motionType) {
                ExerciseMotionType.SHOULDER_RAISE, ExerciseMotionType.ARM_CURL, ExerciseMotionType.HIP_THRUST ->
                    "Retorne devagar mantendo a tensão no músculo."
                else -> "Empurre com força expirando sem travar as articulações."
            }
        )
    }

    return RepTelemetry(
        repFactor = repFactor,
        phaseIndex = phaseIndex,
        phaseTag = phaseTag,
        phaseSubtitle = subtitle,
        breathLabel = breath,
        tensionPercent = tension,
        jointAngleDeg = jointAngle,
        repNumber = repNumber,
        voiceCue = voiceCue
    )
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * Main entry point to render the sculpted 3D-shaded biomechanical athlete, apparatus,
 * volumetric muscle heatmap, studio lighting, kinetic trajectory ribbon, and joint telemetry.
 */
fun DrawScope.drawProBiomechanicalScene(
    motionType: ExerciseMotionType,
    telemetry: RepTelemetry,
    timeSec: Float,
    renderMode: VideoRenderMode
) {
    val rep = telemetry.repFactor
    val phaseIndex = telemetry.phaseIndex
    val isXray = renderMode == VideoRenderMode.XRAY_3D

    drawStudioLightingAndFloor(rep = rep, isXray = isXray)

    when (motionType) {
        ExerciseMotionType.CHEST_PRESS -> drawSculptedChestPress(rep, phaseIndex, isXray)
        ExerciseMotionType.CHEST_FLY -> drawSculptedChestFly(rep, phaseIndex, isXray)
        ExerciseMotionType.BACK_ROW -> drawSculptedBackRow(rep, phaseIndex, isXray)
        ExerciseMotionType.LAT_PULLDOWN -> drawSculptedLatPulldown(rep, phaseIndex, isXray)
        ExerciseMotionType.LEG_SQUAT -> drawSculptedLegSquat(rep, phaseIndex, isXray)
        ExerciseMotionType.HIP_THRUST -> drawSculptedHipThrust(rep, phaseIndex, isXray)
        ExerciseMotionType.SHOULDER_RAISE -> drawSculptedShoulderRaise(rep, phaseIndex, isXray)
        ExerciseMotionType.OVERHEAD_PRESS -> drawSculptedOverheadPress(rep, phaseIndex, isXray)
        ExerciseMotionType.ARM_CURL -> drawSculptedArmCurl(rep, phaseIndex, isXray)
        ExerciseMotionType.TRICEPS_PUSHDOWN -> drawSculptedTricepsPushdown(rep, phaseIndex, isXray)
        ExerciseMotionType.CORE_PLANK -> drawSculptedCorePlank(timeSec, rep, isXray)
    }
}

private fun DrawScope.drawStudioLightingAndFloor(rep: Float, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    // Overhead volumetric studio spotlight cone
    val spotAlpha = if (isXray) 0.17f else 0.12f
    val spotPath = Path().apply {
        moveTo(w * 0.34f, 0f)
        lineTo(w * 0.66f, 0f)
        lineTo(w * 0.84f, floorY)
        lineTo(w * 0.16f, floorY)
        close()
    }
    drawPath(
        path = spotPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                LightGold.copy(alpha = spotAlpha + 0.04f * rep),
                ImperialGold.copy(alpha = spotAlpha * 0.35f),
                Color.Transparent
            ),
            startY = 0f,
            endY = floorY
        )
    )

    // Perspective 3D studio floor grid lines
    val gridColor = if (isXray) ChampagneGold.copy(alpha = 0.22f) else ImperialGold.copy(alpha = 0.14f)
    val horizonY = floorY - h * 0.05f
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, ImperialGold.copy(alpha = if (isXray) 0.55f else 0.36f), Color.Transparent)
        ),
        start = Offset(w * 0.05f, floorY),
        end = Offset(w * 0.95f, floorY),
        strokeWidth = 1.8.dp.toPx()
    )

    if (isXray) {
        for (i in -3..3) {
            val topX = w * 0.5f + i * w * 0.09f
            val botX = w * 0.5f + i * w * 0.18f
            drawLine(
                color = gridColor,
                start = Offset(topX, horizonY),
                end = Offset(botX, h),
                strokeWidth = 1.dp.toPx()
            )
        }
        drawLine(
            color = gridColor.copy(alpha = 0.14f),
            start = Offset(w * 0.10f, floorY + h * 0.08f),
            end = Offset(w * 0.90f, floorY + h * 0.08f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun DrawScope.drawFloorShadow(centerX: Float, widthPx: Float, floorY: Float = size.height * 0.805f) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
            center = Offset(centerX, floorY),
            radius = widthPx * 0.55f
        ),
        topLeft = Offset(centerX - widthPx * 0.5f, floorY - 6.dp.toPx()),
        size = Size(widthPx, 12.dp.toPx())
    )
}

/**
 * Draws a sculpted tapered anatomical limb/muscle segment with studio rim-lighting
 * instead of a flat stick-figure line.
 */
private fun DrawScope.drawSculptedSegment(
    a: Offset,
    b: Offset,
    startRadius: Float,
    endRadius: Float,
    bellyBulge: Float = 1.18f,
    isBackLimb: Boolean = false,
    isXray: Boolean = false
) {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    val midX = (a.x + b.x) * 0.5f
    val midY = (a.y + b.y) * 0.5f
    val midR = ((startRadius + endRadius) * 0.5f) * bellyBulge

    val path = Path().apply {
        moveTo(a.x + nx * startRadius, a.y + ny * startRadius)
        quadraticTo(midX + nx * midR, midY + ny * midR, b.x + nx * endRadius, b.y + ny * endRadius)
        lineTo(b.x - nx * endRadius, b.y - ny * endRadius)
        quadraticTo(midX - nx * midR, midY - ny * midR, a.x - nx * startRadius, a.y - ny * startRadius)
        close()
    }

    val fillBrush = when {
        isXray && isBackLimb -> Brush.linearGradient(
            colors = listOf(Color(0xFF282B36), Color(0xFF171922)),
            start = a,
            end = b
        )
        isXray -> Brush.linearGradient(
            colors = listOf(Color(0xFF43485C), Color(0xFF232633)),
            start = Offset(midX + nx * midR, midY + ny * midR),
            end = Offset(midX - nx * midR, midY - ny * midR)
        )
        isBackLimb -> Brush.linearGradient(
            colors = listOf(Color(0xFF3E3A36), Color(0xFF212025)),
            start = a,
            end = b
        )
        else -> Brush.linearGradient(
            colors = listOf(Color(0xFFE7D3B0), Color(0xFF8C7A63), Color(0xFF2F2D36)),
            start = Offset(midX + nx * midR, midY + ny * midR),
            end = Offset(midX - nx * midR, midY - ny * midR)
        )
    }

    // Round end caps at joints for seamless anatomy
    val capColor = when {
        isXray -> Color(0xFF343848)
        isBackLimb -> Color(0xFF323035)
        else -> Color(0xFF99856A)
    }
    drawCircle(color = capColor, radius = startRadius * 0.96f, center = a)
    drawCircle(color = capColor, radius = endRadius * 0.96f, center = b)
    drawPath(path = path, brush = fillBrush)

    // Studio golden specular rim stroke on front side
    val rimColor = when {
        isBackLimb -> ChampagneGold.copy(alpha = 0.22f)
        isXray -> LightGold.copy(alpha = 0.72f)
        else -> LightGold.copy(alpha = 0.58f)
    }
    drawPath(path = path, color = rimColor, style = Stroke(width = if (isXray) 1.5.dp.toPx() else 1.1.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawAnatomicalHead(headCenter: Offset, radius: Float, isXray: Boolean) {
    val brush = if (isXray) {
        Brush.radialGradient(
            colors = listOf(Color(0xFF4F556B), Color(0xFF1F222E)),
            center = headCenter + Offset(-radius * 0.25f, -radius * 0.25f),
            radius = radius * 1.4f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(Color(0xFFF0DEC0), Color(0xFF8B765B), Color(0xFF2B2A32)),
            center = headCenter + Offset(-radius * 0.25f, -radius * 0.30f),
            radius = radius * 1.4f
        )
    }
    drawCircle(brush = brush, radius = radius, center = headCenter)
    drawCircle(
        color = LightGold.copy(alpha = if (isXray) 0.75f else 0.52f),
        radius = radius,
        center = headCenter,
        style = Stroke(width = 1.2.dp.toPx())
    )
}

private fun DrawScope.drawAthleticShoe(ankle: Offset, facingRight: Boolean = true) {
    val dir = if (facingRight) 1f else -1f
    val shoeLen = 14.dp.toPx()
    val shoeH = 5.dp.toPx()
    val path = Path().apply {
        moveTo(ankle.x - dir * 4.dp.toPx(), ankle.y + shoeH * 0.3f)
        lineTo(ankle.x + dir * shoeLen, ankle.y + shoeH * 0.3f)
        quadraticTo(ankle.x + dir * shoeLen, ankle.y - shoeH * 0.7f, ankle.x + dir * 4.dp.toPx(), ankle.y - shoeH * 0.8f)
        lineTo(ankle.x - dir * 4.dp.toPx(), ankle.y - shoeH * 0.6f)
        close()
    }
    drawPath(path = path, color = Color(0xFF252630))
    drawPath(path = path, color = ChampagneGold.copy(alpha = 0.6f), style = Stroke(width = 1.dp.toPx()))
}

private fun DrawScope.drawProMuscleHeatmap(
    center: Offset,
    radius: Float,
    intensity: Float,
    phaseIndex: Int
) {
    val coreColor = when (phaseIndex) {
        1 -> CrimsonAlert
        2 -> EmeraldActive
        else -> ImperialGold
    }
    val alpha = (0.28f + 0.50f * intensity).coerceIn(0.25f, 0.82f)
    // Outer soft energy bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = alpha),
                ImperialGold.copy(alpha = alpha * 0.55f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.35f
        ),
        radius = radius * 1.35f,
        center = center
    )
    // Inner glowing EMG muscle fibers (3 subtle curved arcs)
    val fiberAlpha = (0.35f + 0.55f * intensity).coerceIn(0.3f, 0.9f)
    for (i in -1..1) {
        val offsetY = i * radius * 0.24f
        drawArc(
            color = LightGold.copy(alpha = fiberAlpha),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.55f, center.y - radius * 0.35f + offsetY),
            size = Size(radius * 1.1f, radius * 0.7f),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawActiveJointNode(center: Offset, intensity: Float, phaseIndex: Int) {
    val accent = if (phaseIndex == 2) EmeraldActive else LightGold
    drawCircle(
        color = accent.copy(alpha = 0.25f + 0.28f * intensity),
        radius = 8.dp.toPx(),
        center = center
    )
    drawCircle(color = accent, radius = 3.2.dp.toPx(), center = center)
    drawCircle(color = ObsidianCanvas, radius = 1.4.dp.toPx(), center = center)
}

private fun DrawScope.drawJointAngleArc(pivot: Offset, a: Offset, b: Offset, radius: Float, phaseIndex: Int) {
    val ang1 = Math.toDegrees(atan2((a.y - pivot.y).toDouble(), (a.x - pivot.x).toDouble())).toFloat()
    val ang2 = Math.toDegrees(atan2((b.y - pivot.y).toDouble(), (b.x - pivot.x).toDouble())).toFloat()
    var sweep = ang2 - ang1
    while (sweep > 180f) sweep -= 360f
    while (sweep < -180f) sweep += 360f
    val arcColor = if (phaseIndex == 2) EmeraldActive else ChampagneGold
    drawArc(
        color = arcColor.copy(alpha = 0.65f),
        startAngle = ang1,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(pivot.x - radius, pivot.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(
            width = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        )
    )
}

private fun DrawScope.drawKineticRibbon(start: Offset, end: Offset, phaseIndex: Int) {
    val accent = when (phaseIndex) {
        1 -> CrimsonAlert
        2 -> EmeraldActive
        else -> ChampagneGold
    }
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = 0.78f), LightGold),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Directional arrowhead at end
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble()).toFloat()
    val headLen = 7.dp.toPx()
    val leftWing = Offset(
        end.x - headLen * cos(angle - 0.55f),
        end.y - headLen * sin(angle - 0.55f)
    )
    val rightWing = Offset(
        end.x - headLen * cos(angle + 0.55f),
        end.y - headLen * sin(angle + 0.55f)
    )
    drawLine(LightGold, end, leftWing, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    drawLine(LightGold, end, rightWing, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawProDumbbell(center: Offset, radius: Float) {
    // Hexagonal chrome & matte black dumbbell plate look
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4A4D5A), Color(0xFF191B22)),
            center = center + Offset(-radius * 0.25f, -radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        brush = Brush.sweepGradient(listOf(ImperialGold, LightGold, ChampagneGold, ImperialGold)),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(color = Color(0xFFD6DAE4), radius = radius * 0.34f, center = center)
    drawCircle(color = ObsidianCanvas, radius = radius * 0.14f, center = center)
}

private fun DrawScope.drawOlympicPlate(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF3E424F), Color(0xFF14161D)),
            center = center + Offset(-radius * 0.3f, -radius * 0.3f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    drawCircle(color = ImperialGold, radius = radius, center = center, style = Stroke(width = 2.4.dp.toPx()))
    drawCircle(color = LightGold.copy(alpha = 0.55f), radius = radius * 0.68f, center = center, style = Stroke(width = 1.1.dp.toPx()))
    drawCircle(color = Color(0xFFE2E6EF), radius = radius * 0.26f, center = center)
    drawCircle(color = ObsidianCanvas, radius = radius * 0.11f, center = center)
}

// ===================== 8 SCULPTED BIOMECHANICAL EXERCISES =====================

private fun DrawScope.drawSculptedChestPress(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.48f, w * 0.44f, floorY)

    // Detailed 30° Incline Bench (steel legs + leather cushion)
    val benchSeat = Offset(w * 0.38f, h * 0.66f)
    val benchTop = Offset(w * 0.64f, h * 0.47f)
    drawLine(Color(0xFF2E313D), Offset(w * 0.33f, floorY), benchSeat, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF2E313D), Offset(w * 0.59f, floorY), Offset(w * 0.55f, h * 0.54f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF565B6B), Offset(w * 0.31f, floorY), Offset(w * 0.62f, floorY), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF3D404D), benchSeat, benchTop, strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
    drawLine(ChampagneGold.copy(alpha = 0.35f), benchSeat, benchTop, strokeWidth = 1.2.dp.toPx())

    val hip = Offset(w * 0.41f, h * 0.60f)
    val shoulder = Offset(w * 0.58f, h * 0.47f)
    val head = Offset(w * 0.65f, h * 0.40f)
    val knee = Offset(w * 0.29f, h * 0.63f)
    val ankle = Offset(w * 0.27f, floorY - 3.dp.toPx())

    val handTop = Offset(w * 0.52f, h * 0.17f)
    val hand = Offset(
        x = w * (0.52f + 0.04f * rep),
        y = h * (0.17f + 0.24f * rep)
    )
    val elbow = Offset(
        x = w * (0.55f + 0.09f * rep),
        y = h * (0.33f + 0.22f * rep)
    )

    // Back arm silhouette for 3D depth
    val farHand = hand + Offset(-w * 0.045f, -h * 0.015f)
    val farElbow = elbow + Offset(-w * 0.04f, -h * 0.02f)
    drawSculptedSegment(shoulder + Offset(-w * 0.02f, -h * 0.02f), farElbow, 6.dp.toPx(), 4.8.dp.toPx(), isBackLimb = true, isXray = isXray)
    drawSculptedSegment(farElbow, farHand, 4.8.dp.toPx(), 3.6.dp.toPx(), isBackLimb = true, isXray = isXray)
    drawProDumbbell(farHand, 7.5.dp.toPx())

    // Athlete lower body & sculpted torso
    drawAthleticShoe(ankle, facingRight = false)
    drawSculptedSegment(ankle, knee, 5.dp.toPx(), 6.8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 7.2.dp.toPx(), 9.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hip, shoulder, 9.5.dp.toPx(), 11.5.dp.toPx(), bellyBulge = 1.15f, isXray = isXray)
    drawAnatomicalHead(head, 9.dp.toPx(), isXray)

    // Pectoralis Major & Anterior Deltoid Volumetric Heatmap
    drawProMuscleHeatmap(center = shoulder + Offset(-w * 0.025f, h * 0.015f), radius = w * 0.088f, intensity = rep, phaseIndex = phaseIndex)

    // Front working arm + dumbbell + kinetic trail + angle arc
    drawJointAngleArc(elbow, shoulder, hand, 17.dp.toPx(), phaseIndex)
    drawSculptedSegment(shoulder, elbow, 7.2.dp.toPx(), 5.5.dp.toPx(), isXray = isXray)
    drawSculptedSegment(elbow, hand, 5.4.dp.toPx(), 4.2.dp.toPx(), isXray = isXray)
    drawActiveJointNode(shoulder, rep, phaseIndex)
    drawActiveJointNode(elbow, rep, phaseIndex)
    drawProDumbbell(hand, 9.5.dp.toPx())

    // Kinetic ribbon showing exact vertical press path
    val ribbonStart = if (phaseIndex == 2) Offset(w * 0.44f, h * 0.41f) else Offset(w * 0.44f, h * 0.18f)
    val ribbonEnd = if (phaseIndex == 2) Offset(w * 0.44f, h * 0.18f) else Offset(w * 0.44f, h * 0.41f)
    drawKineticRibbon(ribbonStart, ribbonEnd, phaseIndex)
    drawLine(
        color = LightGold.copy(alpha = 0.25f),
        start = handTop,
        end = hand,
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
    )
}

private fun DrawScope.drawSculptedBackRow(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.50f, w * 0.34f, floorY)

    val ankle = Offset(w * 0.43f, floorY - 3.dp.toPx())
    val knee = Offset(w * 0.46f, h * 0.60f)
    val hip = Offset(w * 0.38f, h * 0.45f)
    val shoulder = Offset(w * 0.56f, h * 0.31f)
    val head = Offset(w * 0.64f, h * 0.25f)

    val hand = Offset(
        x = w * (0.57f - 0.12f * rep),
        y = h * (0.64f - 0.16f * rep)
    )
    val elbow = Offset(
        x = w * (0.57f - 0.15f * rep),
        y = h * (0.48f - 0.19f * rep)
    )

    // Back leg for athletic stance depth
    drawSculptedSegment(ankle + Offset(w * 0.045f, 0f), knee + Offset(w * 0.04f, 0f), 5.dp.toPx(), 6.8.dp.toPx(), isBackLimb = true, isXray = isXray)
    drawSculptedSegment(knee + Offset(w * 0.04f, 0f), hip + Offset(w * 0.02f, 0f), 7.dp.toPx(), 9.dp.toPx(), isBackLimb = true, isXray = isXray)

    drawAthleticShoe(ankle, facingRight = true)
    drawSculptedSegment(ankle, knee, 5.2.dp.toPx(), 7.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 7.5.dp.toPx(), 9.6.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hip, shoulder, 9.8.dp.toPx(), 12.dp.toPx(), bellyBulge = 1.18f, isXray = isXray)
    drawAnatomicalHead(head, 9.dp.toPx(), isXray)

    // Latissimus Dorsi & Rhomboids Heatmap
    drawProMuscleHeatmap(center = Offset(w * 0.48f, h * 0.37f), radius = w * 0.095f, intensity = rep, phaseIndex = phaseIndex)

    drawJointAngleArc(elbow, shoulder, hand, 16.dp.toPx(), phaseIndex)
    drawSculptedSegment(shoulder, elbow, 7.dp.toPx(), 5.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(elbow, hand, 5.4.dp.toPx(), 4.2.dp.toPx(), isXray = isXray)
    drawActiveJointNode(shoulder, rep, phaseIndex)
    drawActiveJointNode(elbow, rep, phaseIndex)
    drawOlympicPlate(hand, 11.5.dp.toPx())

    val ribbonStart = if (phaseIndex == 0) Offset(w * 0.66f, h * 0.63f) else Offset(w * 0.66f, h * 0.44f)
    val ribbonEnd = if (phaseIndex == 0) Offset(w * 0.66f, h * 0.44f) else Offset(w * 0.66f, h * 0.63f)
    drawKineticRibbon(ribbonStart, ribbonEnd, phaseIndex)
}

private fun DrawScope.drawSculptedLatPulldown(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.50f, w * 0.38f, floorY)

    // Overhead Pulley Beam & Steel Cable
    drawLine(Color(0xFF424654), Offset(w * 0.30f, h * 0.06f), Offset(w * 0.70f, h * 0.06f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    val pulleyCenter = Offset(w * 0.50f, h * 0.08f)
    drawCircle(ImperialGold, radius = 5.dp.toPx(), center = pulleyCenter)

    // Seat bench
    drawLine(Color(0xFF3E424F), Offset(w * 0.42f, h * 0.63f), Offset(w * 0.58f, h * 0.63f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF2D303B), Offset(w * 0.50f, h * 0.63f), Offset(w * 0.50f, floorY), strokeWidth = 5.dp.toPx())

    val hipCenter = Offset(w * 0.50f, h * 0.59f)
    val chestCenter = Offset(w * 0.50f, h * 0.38f)
    val head = Offset(w * 0.50f, h * 0.27f)
    val leftShoulder = Offset(w * 0.41f, h * 0.36f)
    val rightShoulder = Offset(w * 0.59f, h * 0.36f)

    // Bar descends from overhead (h * 0.14f) to upper chest (h * 0.34f)
    val barY = h * (0.14f + 0.20f * rep)
    val barLeft = Offset(w * 0.31f, barY)
    val barRight = Offset(w * 0.69f, barY)
    val leftElbow = Offset(w * (0.34f + 0.03f * rep), h * (0.25f + 0.24f * rep))
    val rightElbow = Offset(w * (0.66f - 0.03f * rep), h * (0.25f + 0.24f * rep))

    // Steel cable
    drawLine(Color(0xFFB5BAC9), pulleyCenter, Offset(w * 0.50f, barY), strokeWidth = 2.dp.toPx())

    // V-Taper Lat Heatmap (both sides)
    drawProMuscleHeatmap(Offset(w * 0.43f, h * 0.44f), w * 0.075f, rep, phaseIndex)
    drawProMuscleHeatmap(Offset(w * 0.57f, h * 0.44f), w * 0.075f, rep, phaseIndex)

    // Legs & V-Taper Torso
    drawSculptedSegment(Offset(w * 0.44f, floorY - 3.dp.toPx()), Offset(w * 0.45f, h * 0.61f), 5.dp.toPx(), 7.dp.toPx(), isXray = isXray)
    drawSculptedSegment(Offset(w * 0.56f, floorY - 3.dp.toPx()), Offset(w * 0.55f, h * 0.61f), 5.dp.toPx(), 7.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hipCenter, chestCenter, 12.dp.toPx(), 18.dp.toPx(), bellyBulge = 1.05f, isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)

    // Both arms pulling lat bar
    drawSculptedSegment(leftShoulder, leftElbow, 6.5.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(leftElbow, barLeft + Offset(w * 0.03f, 0f), 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightShoulder, rightElbow, 6.5.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightElbow, barRight - Offset(w * 0.03f, 0f), 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)

    // Wide Lat Bar
    drawLine(Color(0xFFDCE1EC), barLeft, barRight, strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(ImperialGold, barLeft, barLeft + Offset(w * 0.06f, 0f), strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(ImperialGold, barRight, barRight - Offset(w * 0.06f, 0f), strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)
    drawActiveJointNode(leftElbow, rep, phaseIndex)
    drawActiveJointNode(rightElbow, rep, phaseIndex)
}

private fun DrawScope.drawSculptedLegSquat(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * (0.49f - 0.02f * rep), w * (0.28f + 0.08f * rep), floorY)

    // Vertical laser plumb line over midfoot (ideal barbell track)
    drawLine(
        color = ChampagneGold.copy(alpha = 0.30f),
        start = Offset(w * 0.50f, h * 0.14f),
        end = Offset(w * 0.50f, floorY),
        strokeWidth = 1.4.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
    )

    val ankle = Offset(w * 0.50f, floorY - 3.dp.toPx())
    val knee = Offset(
        x = w * (0.51f + 0.085f * rep),
        y = h * (0.58f + 0.045f * rep)
    )
    val hip = Offset(
        x = w * (0.49f - 0.11f * rep),
        y = h * (0.41f + 0.19f * rep)
    )
    val shoulder = Offset(
        x = w * (0.50f + 0.02f * rep),
        y = h * (0.22f + 0.19f * rep)
    )
    val head = shoulder + Offset(w * 0.025f, -h * 0.085f)
    val elbow = shoulder + Offset(-w * 0.03f, h * 0.10f)
    val hand = shoulder + Offset(-w * 0.01f, -h * 0.01f)

    // Quad & Glute Volumetric Heatmap
    val quadCenter = Offset((hip.x + knee.x) * 0.52f, (hip.y + knee.y) * 0.50f)
    drawProMuscleHeatmap(center = quadCenter, radius = w * 0.10f, intensity = rep, phaseIndex = phaseIndex)
    drawProMuscleHeatmap(center = hip + Offset(-w * 0.02f, h * 0.01f), radius = w * 0.075f, intensity = rep, phaseIndex = phaseIndex)

    // Far leg for 3D depth
    drawSculptedSegment(ankle + Offset(-w * 0.025f, 0f), knee + Offset(-w * 0.02f, 0f), 5.2.dp.toPx(), 7.dp.toPx(), isBackLimb = true, isXray = isXray)
    drawSculptedSegment(knee + Offset(-w * 0.02f, 0f), hip + Offset(-w * 0.015f, 0f), 7.8.dp.toPx(), 10.dp.toPx(), isBackLimb = true, isXray = isXray)

    drawAthleticShoe(ankle, facingRight = true)
    drawJointAngleArc(knee, ankle, hip, 18.dp.toPx(), phaseIndex)
    drawSculptedSegment(ankle, knee, 5.5.dp.toPx(), 7.4.dp.toPx(), bellyBulge = 1.2f, isXray = isXray)
    drawSculptedSegment(knee, hip, 8.2.dp.toPx(), 10.6.dp.toPx(), bellyBulge = 1.24f, isXray = isXray)
    drawSculptedSegment(hip, shoulder, 10.dp.toPx(), 12.dp.toPx(), bellyBulge = 1.15f, isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)
    drawSculptedSegment(shoulder, elbow, 6.2.dp.toPx(), 4.8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(elbow, hand, 4.8.dp.toPx(), 4.dp.toPx(), isXray = isXray)

    drawActiveJointNode(knee, rep, phaseIndex)
    drawActiveJointNode(hip, rep, phaseIndex)
    drawOlympicPlate(hand, 13.5.dp.toPx())

    val ribbonStart = if (phaseIndex == 2) Offset(w * 0.31f, h * 0.56f) else Offset(w * 0.31f, h * 0.24f)
    val ribbonEnd = if (phaseIndex == 2) Offset(w * 0.31f, h * 0.24f) else Offset(w * 0.31f, h * 0.56f)
    drawKineticRibbon(ribbonStart, ribbonEnd, phaseIndex)
}

private fun DrawScope.drawSculptedShoulderRaise(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.50f, w * 0.30f, floorY)

    val hipCenter = Offset(w * 0.50f, h * 0.56f)
    val chestCenter = Offset(w * 0.50f, h * 0.34f)
    val head = Offset(w * 0.50f, h * 0.21f)
    val leftShoulder = Offset(w * 0.42f, h * 0.33f)
    val rightShoulder = Offset(w * 0.58f, h * 0.33f)

    val angleRad = ((16f + 74f * rep) * PI / 180.0).toFloat()
    val upperLen = w * 0.105f
    val lowerLen = w * 0.085f

    val leftElbow = Offset(
        x = leftShoulder.x - sin(angleRad) * upperLen,
        y = leftShoulder.y + cos(angleRad) * upperLen
    )
    val leftHand = Offset(
        x = leftElbow.x - sin(angleRad + 0.18f) * lowerLen,
        y = leftElbow.y + cos(angleRad + 0.18f) * lowerLen
    )
    val rightElbow = Offset(
        x = rightShoulder.x + sin(angleRad) * upperLen,
        y = rightShoulder.y + cos(angleRad) * upperLen
    )
    val rightHand = Offset(
        x = rightElbow.x + sin(angleRad + 0.18f) * lowerLen,
        y = rightElbow.y + cos(angleRad + 0.18f) * lowerLen
    )

    // Lateral Deltoid Volumetric Glow Caps
    drawProMuscleHeatmap(leftShoulder, w * 0.072f, rep, phaseIndex)
    drawProMuscleHeatmap(rightShoulder, w * 0.072f, rep, phaseIndex)

    // Sculpted athletic legs + V-taper torso
    drawSculptedSegment(Offset(w * 0.45f, floorY - 3.dp.toPx()), Offset(w * 0.46f, h * 0.56f), 5.2.dp.toPx(), 8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(Offset(w * 0.55f, floorY - 3.dp.toPx()), Offset(w * 0.54f, h * 0.56f), 5.2.dp.toPx(), 8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hipCenter, chestCenter, 12.5.dp.toPx(), 18.5.dp.toPx(), bellyBulge = 1.06f, isXray = isXray)
    drawAnatomicalHead(head, 9.dp.toPx(), isXray)

    // Scapular elevation trajectory arcs
    val totalArm = upperLen + lowerLen
    val arcColor = if (phaseIndex == 1) CrimsonAlert else ChampagneGold
    drawArc(
        color = arcColor.copy(alpha = 0.45f),
        startAngle = 105f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(leftShoulder.x - totalArm, leftShoulder.y - totalArm),
        size = Size(totalArm * 2f, totalArm * 2f),
        style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
    )
    drawArc(
        color = arcColor.copy(alpha = 0.45f),
        startAngle = 3f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(rightShoulder.x - totalArm, rightShoulder.y - totalArm),
        size = Size(totalArm * 2f, totalArm * 2f),
        style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
    )

    // Arms + Chrome Dumbbells
    drawSculptedSegment(leftShoulder, leftElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(leftElbow, leftHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightShoulder, rightElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightElbow, rightHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawActiveJointNode(leftShoulder, rep, phaseIndex)
    drawActiveJointNode(rightShoulder, rep, phaseIndex)
    drawProDumbbell(leftHand, 8.dp.toPx())
    drawProDumbbell(rightHand, 8.dp.toPx())
}

private fun DrawScope.drawSculptedArmCurl(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.49f, w * 0.28f, floorY)

    val ankle = Offset(w * 0.47f, floorY - 3.dp.toPx())
    val knee = Offset(w * 0.48f, h * 0.62f)
    val hip = Offset(w * 0.47f, h * 0.49f)
    val shoulder = Offset(w * 0.48f, h * 0.28f)
    val head = Offset(w * 0.49f, h * 0.18f)
    val elbow = Offset(w * 0.49f, h * 0.46f)

    val forearmLen = w * 0.145f
    val angle = ((15f + 126f * rep) * PI / 180.0).toFloat()
    val hand = Offset(
        x = elbow.x + sin(angle) * forearmLen,
        y = elbow.y + cos(angle) * forearmLen
    )

    // Biceps Brachii Volumetric Heatmap (pulsing peak bulge)
    drawProMuscleHeatmap(Offset(w * 0.505f, h * 0.37f), w * 0.078f, rep, phaseIndex)

    drawAthleticShoe(ankle, facingRight = true)
    drawSculptedSegment(ankle, knee, 5.2.dp.toPx(), 7.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 7.5.dp.toPx(), 9.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hip, shoulder, 9.5.dp.toPx(), 11.8.dp.toPx(), isXray = isXray)
    drawAnatomicalHead(head, 9.dp.toPx(), isXray)

    // Curled path arc
    drawArc(
        color = (if (phaseIndex == 1) CrimsonAlert else ChampagneGold).copy(alpha = 0.50f),
        startAngle = -55f,
        sweepAngle = 128f,
        useCenter = false,
        topLeft = Offset(elbow.x - forearmLen, elbow.y - forearmLen),
        size = Size(forearmLen * 2f, forearmLen * 2f),
        style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
    )

    drawJointAngleArc(elbow, shoulder, hand, 17.dp.toPx(), phaseIndex)
    drawSculptedSegment(shoulder, elbow, 7.6.dp.toPx(), 5.8.dp.toPx(), bellyBulge = 1.22f + 0.16f * rep, isXray = isXray)
    drawSculptedSegment(elbow, hand, 5.6.dp.toPx(), 4.2.dp.toPx(), isXray = isXray)
    drawActiveJointNode(elbow, rep, phaseIndex)
    drawProDumbbell(hand, 8.8.dp.toPx())
}

private fun DrawScope.drawSculptedTricepsPushdown(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.48f, w * 0.34f, floorY)

    // Cable Machine Tower on the right
    val towerX = w * 0.72f
    drawLine(Color(0xFF3A3E4C), Offset(towerX, h * 0.08f), Offset(towerX, floorY), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
    val pulleyTop = Offset(towerX - w * 0.05f, h * 0.12f)
    drawLine(Color(0xFF4C5162), Offset(towerX, h * 0.12f), pulleyTop, strokeWidth = 4.dp.toPx())
    drawCircle(ImperialGold, radius = 4.5.dp.toPx(), center = pulleyTop)

    val ankle = Offset(w * 0.43f, floorY - 3.dp.toPx())
    val knee = Offset(w * 0.45f, h * 0.62f)
    val hip = Offset(w * 0.44f, h * 0.49f)
    val shoulder = Offset(w * 0.47f, h * 0.29f)
    val head = Offset(w * 0.50f, h * 0.19f)
    val elbow = Offset(w * 0.48f, h * 0.45f)

    // Forearm extends from 70° down to full 168° lock-out
    val forearmLen = w * 0.14f
    val angleDeg = 105f - 85f * rep // 105° = bent up toward chest; 20° = extended down
    val angleRad = (angleDeg * PI / 180.0).toFloat()
    val hand = Offset(
        x = elbow.x + sin(angleRad) * forearmLen,
        y = elbow.y + cos(angleRad) * forearmLen
    )

    // Taut Steel Cable
    drawLine(Color(0xFFB5BAC9), pulleyTop, hand, strokeWidth = 2.dp.toPx())

    // Triceps Brachii Volumetric Heatmap (posterior upper arm)
    drawProMuscleHeatmap(Offset(w * 0.455f, h * 0.38f), w * 0.075f, rep, phaseIndex)

    drawAthleticShoe(ankle, facingRight = true)
    drawSculptedSegment(ankle, knee, 5.2.dp.toPx(), 7.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 7.4.dp.toPx(), 9.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hip, shoulder, 9.5.dp.toPx(), 11.6.dp.toPx(), isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)

    drawJointAngleArc(elbow, shoulder, hand, 17.dp.toPx(), phaseIndex)
    drawSculptedSegment(shoulder, elbow, 7.5.dp.toPx(), 5.8.dp.toPx(), bellyBulge = 1.20f + 0.14f * rep, isXray = isXray)
    drawSculptedSegment(elbow, hand, 5.4.dp.toPx(), 4.2.dp.toPx(), isXray = isXray)
    drawActiveJointNode(elbow, rep, phaseIndex)
    drawCircle(ImperialGold, radius = 6.dp.toPx(), center = hand)
    drawCircle(LightGold, radius = 2.8.dp.toPx(), center = hand)
}

private fun DrawScope.drawSculptedCorePlank(timeSec: Float, breathe: Float, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    // Matte Gym Mat on floor
    drawRoundRect(
        color = Color(0xFF22252F),
        topLeft = Offset(w * 0.16f, floorY - 4.dp.toPx()),
        size = Size(w * 0.68f, 8.dp.toPx()),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = ChampagneGold.copy(alpha = 0.32f),
        topLeft = Offset(w * 0.16f, floorY - 4.dp.toPx()),
        size = Size(w * 0.68f, 8.dp.toPx()),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.dp.toPx())
    )

    val toe = Offset(w * 0.23f, floorY - 5.dp.toPx())
    val knee = Offset(w * 0.36f, h * 0.65f)
    val hip = Offset(w * 0.49f, h * (0.55f - 0.014f * breathe))
    val shoulder = Offset(w * 0.68f, h * 0.51f)
    val head = Offset(w * 0.77f, h * 0.48f)
    val elbow = Offset(w * 0.67f, floorY - 6.dp.toPx())
    val hand = Offset(w * 0.77f, floorY - 6.dp.toPx())

    // Laser-straight spinal alignment guide beam
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, EmeraldActive.copy(alpha = 0.65f), Color.Transparent)),
        start = toe + Offset(0f, -h * 0.14f),
        end = shoulder + Offset(w * 0.04f, -h * 0.06f),
        strokeWidth = 1.6.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
    )

    // Core & Oblique Volumetric Heatmap
    drawProMuscleHeatmap(Offset(w * 0.56f, h * 0.54f), w * 0.115f, breathe, phaseIndex = if (breathe > 0.65f) 1 else 2)

    drawSculptedSegment(toe, knee, 4.8.dp.toPx(), 6.8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 7.2.dp.toPx(), 9.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hip, shoulder, 9.6.dp.toPx(), 11.4.dp.toPx(), isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)
    drawSculptedSegment(shoulder, elbow, 6.8.dp.toPx(), 5.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(elbow, hand, 5.2.dp.toPx(), 4.2.dp.toPx(), isXray = isXray)
    drawActiveJointNode(hip, breathe, phaseIndex = 2)
    drawActiveJointNode(shoulder, breathe, phaseIndex = 2)
}

private fun DrawScope.drawSculptedChestFly(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.50f, w * 0.36f, floorY)

    // Front-facing standing crossover / peck-deck bilateral horizontal adduction
    val hipCenter = Offset(w * 0.50f, h * 0.58f)
    val chestCenter = Offset(w * 0.50f, h * 0.36f)
    val head = Offset(w * 0.50f, h * 0.22f)
    val leftShoulder = Offset(w * 0.41f, h * 0.34f)
    val rightShoulder = Offset(w * 0.59f, h * 0.34f)

    // Dual cable towers on sides
    drawLine(Color(0xFF3A3E4C), Offset(w * 0.14f, h * 0.12f), Offset(w * 0.14f, floorY), strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF3A3E4C), Offset(w * 0.86f, h * 0.12f), Offset(w * 0.86f, floorY), strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
    val leftPulley = Offset(w * 0.15f, h * 0.22f)
    val rightPulley = Offset(w * 0.85f, h * 0.22f)
    drawCircle(ImperialGold, radius = 4.dp.toPx(), center = leftPulley)
    drawCircle(ImperialGold, radius = 4.dp.toPx(), center = rightPulley)

    // rep = 0 -> arms squeezed together at sternum; rep = 1 -> wide horizontal stretch
    val spreadX = 0.045f + 0.17f * rep
    val leftElbow = Offset(w * (0.45f - 0.15f * rep), h * (0.41f - 0.04f * rep))
    val rightElbow = Offset(w * (0.55f + 0.15f * rep), h * (0.41f - 0.04f * rep))
    val leftHand = Offset(w * (0.50f - spreadX), h * (0.43f - 0.06f * rep))
    val rightHand = Offset(w * (0.50f + spreadX), h * (0.43f - 0.06f * rep))

    // Taut crossover cables
    drawLine(Color(0xFFB5BAC9), leftPulley, leftHand, strokeWidth = 1.8.dp.toPx())
    drawLine(Color(0xFFB5BAC9), rightPulley, rightHand, strokeWidth = 1.8.dp.toPx())

    // Inner & Outer Pectoral Volumetric Heatmap (strongest as arms squeeze inward or stretch deeply)
    drawProMuscleHeatmap(Offset(w * 0.46f, h * 0.37f), w * 0.075f, 1f - 0.35f * rep, phaseIndex)
    drawProMuscleHeatmap(Offset(w * 0.54f, h * 0.37f), w * 0.075f, 1f - 0.35f * rep, phaseIndex)

    drawSculptedSegment(Offset(w * 0.45f, floorY - 3.dp.toPx()), Offset(w * 0.46f, h * 0.58f), 5.2.dp.toPx(), 7.8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(Offset(w * 0.55f, floorY - 3.dp.toPx()), Offset(w * 0.54f, h * 0.58f), 5.2.dp.toPx(), 7.8.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hipCenter, chestCenter, 12.5.dp.toPx(), 18.5.dp.toPx(), bellyBulge = 1.08f, isXray = isXray)
    drawAnatomicalHead(head, 9.dp.toPx(), isXray)

    drawSculptedSegment(leftShoulder, leftElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(leftElbow, leftHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightShoulder, rightElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightElbow, rightHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawActiveJointNode(leftShoulder, rep, phaseIndex)
    drawActiveJointNode(rightShoulder, rep, phaseIndex)
    drawCircle(ImperialGold, radius = 6.dp.toPx(), center = leftHand)
    drawCircle(ImperialGold, radius = 6.dp.toPx(), center = rightHand)
}

private fun DrawScope.drawSculptedHipThrust(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.52f, w * 0.50f, floorY)

    // Support Bench behind upper back
    val benchLeft = w * 0.16f
    val benchRight = w * 0.34f
    val benchTopY = h * 0.51f
    drawRoundRect(
        color = Color(0xFF343844),
        topLeft = Offset(benchLeft, benchTopY),
        size = Size(benchRight - benchLeft, floorY - benchTopY),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = ChampagneGold.copy(alpha = 0.35f),
        topLeft = Offset(benchLeft, benchTopY),
        size = Size(benchRight - benchLeft, floorY - benchTopY),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Athlete pivoting scapulae on bench edge: rep = 0 lowered hips, rep = 1 full glute bridge lockout
    val shoulder = Offset(w * 0.33f, h * 0.49f)
    val head = Offset(w * 0.25f, h * (0.43f + 0.03f * rep))
    val hip = Offset(
        x = w * (0.48f + 0.03f * rep),
        y = h * (0.69f - 0.19f * rep)
    )
    val knee = Offset(
        x = w * (0.66f + 0.02f * rep),
        y = h * (0.55f - 0.04f * rep)
    )
    val ankle = Offset(w * 0.68f, floorY - 3.dp.toPx())
    val elbow = Offset(w * 0.40f, h * (0.58f - 0.06f * rep))

    // Gluteus Maximus & Hamstring Volumetric Heatmap
    drawProMuscleHeatmap(center = hip + Offset(-w * 0.02f, h * 0.02f), radius = w * 0.105f, intensity = rep, phaseIndex = phaseIndex)

    drawAthleticShoe(ankle, facingRight = true)
    drawJointAngleArc(hip, shoulder, knee, 18.dp.toPx(), phaseIndex)
    drawSculptedSegment(ankle, knee, 5.4.dp.toPx(), 7.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(knee, hip, 8.2.dp.toPx(), 10.6.dp.toPx(), bellyBulge = 1.22f, isXray = isXray)
    drawSculptedSegment(hip, shoulder, 10.dp.toPx(), 11.4.dp.toPx(), isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)
    drawSculptedSegment(shoulder, elbow, 6.4.dp.toPx(), 5.dp.toPx(), isXray = isXray)
    drawSculptedSegment(elbow, hip, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)

    drawActiveJointNode(hip, rep, phaseIndex)
    drawOlympicPlate(hip + Offset(w * 0.01f, -h * 0.02f), 14.dp.toPx())

    val ribbonStart = if (phaseIndex == 0) Offset(w * 0.50f, h * 0.68f) else Offset(w * 0.50f, h * 0.46f)
    val ribbonEnd = if (phaseIndex == 0) Offset(w * 0.50f, h * 0.46f) else Offset(w * 0.50f, h * 0.68f)
    drawKineticRibbon(ribbonStart, ribbonEnd, phaseIndex)
}

private fun DrawScope.drawSculptedOverheadPress(rep: Float, phaseIndex: Int, isXray: Boolean) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.80f

    drawFloorShadow(w * 0.50f, w * 0.30f, floorY)

    // Seated 80° Shoulder Press Bench silhouette
    drawLine(Color(0xFF3E424F), Offset(w * 0.42f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
    drawLine(Color(0xFF2D303B), Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, floorY), strokeWidth = 5.dp.toPx())

    val hipCenter = Offset(w * 0.50f, h * 0.60f)
    val chestCenter = Offset(w * 0.50f, h * 0.39f)
    val head = Offset(w * 0.50f, h * 0.27f)
    val leftShoulder = Offset(w * 0.41f, h * 0.38f)
    val rightShoulder = Offset(w * 0.59f, h * 0.38f)

    // rep = 0 -> pressed high overhead; rep = 1 -> lowered to ear level
    val leftElbow = Offset(w * (0.37f - 0.05f * rep), h * (0.25f + 0.16f * rep))
    val rightElbow = Offset(w * (0.63f + 0.05f * rep), h * (0.25f + 0.16f * rep))
    val leftHand = Offset(w * (0.41f - 0.08f * rep), h * (0.11f + 0.17f * rep))
    val rightHand = Offset(w * (0.59f + 0.08f * rep), h * (0.11f + 0.17f * rep))

    // Anterior & Medial Deltoid Heatmap
    drawProMuscleHeatmap(leftShoulder, w * 0.075f, 1f - 0.2f * rep, phaseIndex)
    drawProMuscleHeatmap(rightShoulder, w * 0.075f, 1f - 0.2f * rep, phaseIndex)

    drawSculptedSegment(Offset(w * 0.44f, floorY - 3.dp.toPx()), Offset(w * 0.45f, h * 0.61f), 5.2.dp.toPx(), 7.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(Offset(w * 0.56f, floorY - 3.dp.toPx()), Offset(w * 0.55f, h * 0.61f), 5.2.dp.toPx(), 7.4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(hipCenter, chestCenter, 12.5.dp.toPx(), 18.5.dp.toPx(), bellyBulge = 1.06f, isXray = isXray)
    drawAnatomicalHead(head, 8.8.dp.toPx(), isXray)

    drawSculptedSegment(leftShoulder, leftElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(leftElbow, leftHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightShoulder, rightElbow, 6.6.dp.toPx(), 5.2.dp.toPx(), isXray = isXray)
    drawSculptedSegment(rightElbow, rightHand, 5.dp.toPx(), 4.dp.toPx(), isXray = isXray)
    drawActiveJointNode(leftShoulder, rep, phaseIndex)
    drawActiveJointNode(rightShoulder, rep, phaseIndex)
    drawProDumbbell(leftHand, 8.5.dp.toPx())
    drawProDumbbell(rightHand, 8.5.dp.toPx())

    val ribbonStart = if (phaseIndex == 2) Offset(w * 0.27f, h * 0.30f) else Offset(w * 0.27f, h * 0.12f)
    val ribbonEnd = if (phaseIndex == 2) Offset(w * 0.27f, h * 0.12f) else Offset(w * 0.27f, h * 0.30f)
    drawKineticRibbon(ribbonStart, ribbonEnd, phaseIndex)
}
