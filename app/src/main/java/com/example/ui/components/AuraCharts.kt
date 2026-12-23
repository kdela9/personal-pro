package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.MetricMdStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GoldEvolutionAreaChart(
    points: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp
) {
    val safePoints = if (points.isEmpty()) listOf("Base" to 0f) else points
    val minVal = safePoints.minOf { it.second }
    val maxVal = safePoints.maxOf { it.second }
    val range = (maxVal - minVal).coerceAtLeast(1f)

    var revealed by remember(safePoints) { mutableStateOf(false) }
    LaunchedEffect(safePoints) { revealed = true }
    val revealProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 780, easing = AppleMotionEasing),
        label = "areaChartReveal"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 16f
            val padBottom = 16f
            val chartH = (h - padTop - padBottom).coerceAtLeast(1f)

            for (i in 0..2) {
                val y = padTop + chartH * (i / 2f)
                drawLine(
                    color = Color(0x18FFFFFF),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val coords = safePoints.mapIndexed { idx, (_, value) ->
                val x = if (safePoints.size == 1) w / 2f else (idx.toFloat() / (safePoints.size - 1)) * w
                val normalized = ((value - minVal) / range) * revealProgress
                val y = padTop + chartH * (1f - normalized)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(ImperialGold.copy(alpha = 0.34f * revealProgress), Color.Transparent),
                        startY = padTop,
                        endY = h
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(ChampagneGold, ImperialGold, LightGold)),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = ImperialGold.copy(alpha = 0.34f * revealProgress), radius = 14f * revealProgress, center = pt)
                drawCircle(color = LightGold, radius = 6f * revealProgress, center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            safePoints.takeLast(5).forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun GoldVolumeBarChart(
    bars: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    height: Dp = 140.dp
) {
    val maxVal = bars.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f
    var revealed by remember(bars) { mutableStateOf(false) }
    LaunchedEffect(bars) { revealed = true }
    val growth by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = AppleMotionEasing),
        label = "barChartGrowth"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            if (bars.isEmpty()) return@Canvas
            val count = bars.size
            val slotW = size.width / count
            val barW = (slotW * 0.52f).coerceAtMost(44f)
            bars.forEachIndexed { idx, (_, value) ->
                val ratio = if (value <= 0f) 0f else (value / maxVal).coerceIn(0.08f, 1f) * growth
                val barH = size.height * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    color = GlassMedium,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                if (barH > 0.5f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(LightGold, ChampagneGold, ImperialGold)),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bars.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun AuraProgressRing(
    progress: Float,
    centerLabel: String,
    subLabel: String,
    ringSize: Dp = 128.dp,
    accentColor: Color = ImperialGold,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "appleWatchRing"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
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
                brush = Brush.sweepGradient(
                    listOf(accentColor, LightGold, EmeraldActive, accentColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MetricMdStyle,
                color = TextPrimary
            )
            Text(
                text = subLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
