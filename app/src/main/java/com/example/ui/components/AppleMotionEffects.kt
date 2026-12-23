package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official Apple Motion easing curves:
 * - AppleMotionEasing: standard iOS spring-like cubic bezier (0.32, 0.72, 0, 1)
 * - AppleDecelEasing: dramatic keynote deceleration (0.16, 1, 0.3, 1)
 */
val AppleMotionEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
val AppleDecelEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Staggered Apple-style 3D kinetic fluid entrance animation:
 * Combines silky fade-in, gentle 3D perspective pitch unfold, vertical glide, and spring scale settle.
 */
fun Modifier.appleEntrance(
    index: Int = 0,
    initialOffsetY: Dp = 20.dp,
    staggerStepMs: Long = 45L
): Modifier = composed {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val delayMs = (index.coerceIn(0, 10) * staggerStepMs)
        if (delayMs > 0L) delay(delayMs)
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = AppleMotionEasing),
        label = "appleEntranceAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.945f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "appleEntranceScale"
    )
    val offsetFraction by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = tween(durationMillis = 480, easing = AppleDecelEasing),
        label = "appleEntranceOffset"
    )

    this.graphicsLayer {
        this.alpha = alpha
        this.scaleX = scale
        this.scaleY = scale
        this.translationY = initialOffsetY.toPx() * offsetFraction
        this.rotationX = 5.5f * offsetFraction
        this.cameraDistance = 14f * density
    }
}

/**
 * Apple iOS tactile spring press microinteraction with realistic compression & subtle depth.
 */
fun Modifier.appleSpringPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.56f,
            stiffness = 460f
        ),
        label = "appleSpringScale"
    )
    val liftY by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 460f),
        label = "appleSpringLift"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationY = liftY
    }
}

/**
 * Apple VisionOS liquid-glass multi-band specular sheen sweeping across luxury cards.
 */
fun Modifier.appleSpecularSheen(
    enabled: Boolean = true,
    tint: Color = Color(0xFFF5E27A),
    durationMillis: Int = 4000
): Modifier = composed {
    if (!enabled) return@composed this
    val transition = rememberInfiniteTransition(label = "appleSpecular")
    val progress by transition.animateFloat(
        initialValue = -0.65f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "specularSweep"
    )
    this.drawWithContent {
        drawContent()
        val xStart = size.width * progress
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    tint.copy(alpha = 0.07f),
                    Color.White.copy(alpha = 0.14f),
                    tint.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                start = Offset(xStart - size.width * 0.26f, 0f),
                end = Offset(xStart + size.width * 0.26f, size.height)
            )
        )
    }
}

/**
 * Gentle breathing scale/glow for hero gym emblems and performance rings.
 */
fun Modifier.appleBreathingPulse(
    minScale: Float = 0.975f,
    maxScale: Float = 1.038f,
    durationMillis: Int = 2200
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "appleBreath")
    val scale by transition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Subtle zero-gravity floating levitation effect for sculpted gym hardware renders.
 */
fun Modifier.appleFloatingLevitation(
    amplitudeDp: Dp = 5.dp,
    durationMillis: Int = 2800
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "appleLevitate")
    val phase by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "levitatePhase"
    )
    this.graphicsLayer {
        translationY = amplitudeDp.toPx() * phase
    }
}

/**
 * Celebratory Liquid Gold & Emerald particle burst overlay triggered on gym set completions & PRs.
 */
@Composable
fun GoldParticleBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = AppleDecelEasing)
            )
        }
    }

    val p = progress.value
    if (triggerKey <= 0 || p >= 0.99f) return

    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.28f)
        val maxRadius = size.minDimension * 0.48f
        val particleCount = 22
        val alpha = (1f - p).coerceIn(0f, 1f)

        // Expanding golden shockwave ring
        drawCircle(
            color = LightGold.copy(alpha = alpha * 0.35f),
            radius = maxRadius * 0.65f * p,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = (3.dp.toPx() * alpha).coerceAtLeast(0.5f))
        )

        for (i in 0 until particleCount) {
            val angle = (2.0 * PI * i / particleCount) + (i % 3) * 0.14
            val speedFactor = 0.55f + ((i * 37) % 10) * 0.055f
            val dist = maxRadius * p * speedFactor
            val gravityY = (p * p) * 38.dp.toPx()
            val px = center.x + (cos(angle) * dist).toFloat()
            val py = center.y + (sin(angle) * dist).toFloat() + gravityY
            val radius = ((2.2f + (i % 4) * 1.1f).dp.toPx()) * (0.4f + 0.6f * alpha)
            val color = when (i % 4) {
                0 -> LightGold
                1 -> ImperialGold
                2 -> EmeraldActive
                else -> Color.White
            }
            drawCircle(
                color = color.copy(alpha = alpha * 0.92f),
                radius = radius,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Live Athletic Biometric Telemetry Equalizer bars (for Loading Screen & Gym Active Status).
 */
@Composable
fun GymTelemetryEqualizer(
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    barColor: Color = ChampagneGold,
    maxHeight: Dp = 18.dp
) {
    val transition = rememberInfiniteTransition(label = "gymEqualizer")
    val phases = List(barCount) { idx ->
        transition.animateFloat(
            initialValue = 0.22f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 460 + idx * 115,
                    easing = AppleMotionEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eqBar$idx"
        )
    }

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        phases.forEachIndexed { idx, anim ->
            val hFrac = anim.value
            val tint = if (idx == barCount / 2) LightGold else barColor
            Canvas(
                modifier = Modifier
                    .width(3.dp)
                    .height(maxHeight)
            ) {
                val barHeight = (size.height * hFrac).coerceAtLeast(3.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(tint, ImperialGold.copy(alpha = 0.55f))),
                    topLeft = Offset(0f, size.height - barHeight),
                    size = Size(size.width, barHeight),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}
