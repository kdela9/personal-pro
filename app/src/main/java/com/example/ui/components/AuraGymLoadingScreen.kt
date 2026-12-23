package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cinematic Apple-Style Luxury Gym Loading / Splash Screen.
 * Features a sculpted 3D obsidian & brushed liquid-gold Olympic weight plate emblem,
 * dual counter-rotating Apple Fitness+ luminous activity rings, live biometric equalizer,
 * and smooth cycling studio status telemetry.
 */
@Composable
fun AuraGymLoadingScreen(
    statusHeadline: String? = null,
    playChime: Boolean = false
) {
    val context = LocalContext.current
    val statuses = remember(statusHeadline) {
        if (!statusHeadline.isNullOrBlank()) {
            listOf(statusHeadline)
        } else {
            listOf(
                "CALIBRANDO AURA PERFORMANCE...",
                "SINCRONIZANDO FICHAS & CARGAS...",
                "PREPARANDO STUDIO PRO..."
            )
        }
    }
    var statusIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(playChime) {
        if (playChime) {
            HapticFeedback.splashChime(context)
        }
    }

    LaunchedEffect(statuses) {
        if (statuses.size > 1) {
            while (true) {
                delay(1450L)
                statusIndex = (statusIndex + 1) % statuses.size
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "gymSplashMotion")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerRingAngle"
    )
    val innerAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "innerRingAngle"
    )
    val plateRotation by infinite.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "plateTilt"
    )
    val scanBeam by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "progressScan"
    )

    ObsidianCanvasBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("aura_gym_loading_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Kinetic Dual-Ring Olympic Weight Plate Emblem
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .appleFloatingLevitation(amplitudeDp = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient Gold Halo + Dual Counter-Rotating Apple Fitness Rings
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ImperialGold.copy(alpha = 0.24f),
                                    ChampagneGold.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.56f
                            ),
                            radius = size.minDimension * 0.56f,
                            center = center
                        )

                        // Outer Track
                        val outerStroke = 5.dp.toPx()
                        val outerInset = outerStroke + 4.dp.toPx()
                        val outerSize = Size(size.width - outerInset * 2, size.height - outerInset * 2)
                        drawArc(
                            color = GlassMedium,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(outerInset, outerInset),
                            size = outerSize,
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )

                        // Outer Rotating Liquid Gold Sweep
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ImperialGold.copy(alpha = 0.35f),
                                    ChampagneGold,
                                    LightGold,
                                    Color.White
                                )
                            ),
                            startAngle = outerAngle,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(outerInset, outerInset),
                            size = outerSize,
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )

                        // Glowing Orbital Spark at Outer Arc Tip
                        val tipRad = (outerAngle + 210f) * (PI / 180.0)
                        val rOuter = outerSize.width / 2f
                        val tipPos = Offset(
                            x = center.x + (cos(tipRad) * rOuter).toFloat(),
                            y = center.y + (sin(tipRad) * rOuter).toFloat()
                        )
                        drawCircle(
                            color = LightGold.copy(alpha = 0.38f),
                            radius = 9.dp.toPx(),
                            center = tipPos
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.2.dp.toPx(),
                            center = tipPos
                        )

                        // Inner Counter-Rotating Performance Emerald Ring
                        val innerStroke = 3.dp.toPx()
                        val innerInset = outerInset + 13.dp.toPx()
                        val innerSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    EmeraldActive.copy(alpha = 0.25f),
                                    EmeraldActive,
                                    LightGold
                                )
                            ),
                            startAngle = innerAngle,
                            sweepAngle = 145f,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                        )
                    }

                    // Sculpted 3D Obsidian & Liquid Gold Olympic Weight Plate
                    Box(
                        modifier = Modifier
                            .size(122.dp)
                            .appleBreathingPulse(minScale = 0.97f, maxScale = 1.035f, durationMillis = 2000)
                            .rotate(plateRotation)
                            .clip(CircleShape)
                            .background(ObsidianCanvas)
                            .border(1.5.dp, VipGoldBorderBrush, CircleShape)
                            .appleSpecularSheen(enabled = true, durationMillis = 2400),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_gym_plate_emblem_1795541406041),
                            contentDescription = "Emblema Olímpico Personal Pro",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                // Brand Wordmark
                Text(
                    text = "PERSONAL PRO",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.5.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "IRON PERFORMANCE • AURA LIQUID GOLD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ChampagneGold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(26.dp))

                // Sleek Scanning Kinetic Bar
                Box(
                    modifier = Modifier
                        .width(196.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(GlassLow)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barWidth = size.width * 0.42f
                        val startX = (size.width - barWidth) * scanBeam
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(ImperialGold.copy(alpha = 0.1f), LightGold, ImperialGold.copy(alpha = 0.1f)),
                                startX = startX,
                                endX = startX + barWidth
                            ),
                            topLeft = Offset(startX, 0f),
                            size = Size(barWidth, size.height)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Live Equalizer + Cycling Status Telemetry
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    GymTelemetryEqualizer(barCount = 4, maxHeight = 14.dp)
                    Spacer(Modifier.width(10.dp))
                    AnimatedContent(
                        targetState = statuses[statusIndex],
                        transitionSpec = {
                            fadeIn(tween(320, easing = AppleMotionEasing)) togetherWith
                                fadeOut(tween(240, easing = AppleMotionEasing))
                        },
                        label = "loadingStatusText"
                    ) { statusText ->
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
