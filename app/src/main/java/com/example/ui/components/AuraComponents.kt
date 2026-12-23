package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassFloatingBar
import com.example.ui.theme.GlassHigh
import com.example.ui.theme.GlassInput
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GoldAmbientGlow
import com.example.ui.theme.GoldFlowBrush
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.InputBorderIdle
import com.example.ui.theme.LightGold
import com.example.ui.theme.MetricMdStyle
import com.example.ui.theme.MetricXlStyle
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.SurfaceSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import java.text.NumberFormat
import java.util.Locale

fun Modifier.tactilePressScale(interactionSource: MutableInteractionSource): Modifier =
    this.appleSpringPress(interactionSource, pressedScale = 0.955f)

/**
 * Luxury Obsidian Gym & Apple Aurora Canvas:
 * Combines subtle architectural athletic precision micro-grid, dramatic studio top-right spotlight,
 * drifting golden/emerald ambient aurora orbs, and floating golden embers.
 */
@Composable
fun ObsidianCanvasBackground(
    modifier: Modifier = Modifier,
    goldGlowTopEnd: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val auroraTransition = rememberInfiniteTransition(label = "appleAurora")
    val driftA by auroraTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftA"
    )
    val driftB by auroraTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9600, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftB"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .drawBehind {
                // Subtle Architectural Gym Telemetry Micro-Grid (barely perceptible precision feel)
                val gridStep = 44.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.022f)
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 0.8f
                    )
                    x += gridStep
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.8f
                    )
                    y += gridStep
                }

                // Studio Diagonal Spotlight Beam
                if (goldGlowTopEnd) {
                    val goldCenter = Offset(
                        x = size.width * (0.84f + 0.07f * driftA),
                        y = size.height * (0.05f + 0.04f * driftB)
                    )
                    val goldRadius = size.width * (0.78f + 0.08f * driftA)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x32D4AF37),
                                Color(0x14F5E27A),
                                Color.Transparent
                            ),
                            center = goldCenter,
                            radius = goldRadius
                        ),
                        center = goldCenter,
                        radius = goldRadius
                    )
                }

                // Bottom-Left Athletic Emerald Recovery Aura
                val emeraldCenter = Offset(
                    x = size.width * (0.10f - 0.05f * driftB),
                    y = size.height * (0.86f - 0.05f * driftA)
                )
                val emeraldRadius = size.width * (0.68f + 0.07f * driftB)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1A22C55E), Color.Transparent),
                        center = emeraldCenter,
                        radius = emeraldRadius
                    ),
                    center = emeraldCenter,
                    radius = emeraldRadius
                )

                // Mid Ambient Liquid Gold Orb
                val midOrbCenter = Offset(
                    x = size.width * (0.28f + 0.24f * driftA),
                    y = size.height * (0.42f + 0.08f * driftB)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x10E5C54F), Color.Transparent),
                        center = midOrbCenter,
                        radius = size.width * 0.54f
                    ),
                    center = midOrbCenter,
                    radius = size.width * 0.54f
                )

                // Ambient Floating Golden Dust Particles
                val motes = listOf(
                    Triple(0.14f, 0.14f, 2.2f),
                    Triple(0.79f, 0.21f, 2.8f),
                    Triple(0.88f, 0.49f, 2.0f),
                    Triple(0.20f, 0.64f, 2.5f),
                    Triple(0.67f, 0.78f, 2.1f),
                    Triple(0.44f, 0.31f, 1.7f),
                    Triple(0.54f, 0.88f, 1.9f)
                )
                motes.forEachIndexed { idx, (fx, fy, radius) ->
                    val phase = if (idx % 2 == 0) driftA else driftB
                    val cx = size.width * (fx + (phase - 0.5f) * 0.05f)
                    val cy = size.height * (fy - (phase - 0.5f) * 0.04f)
                    drawCircle(
                        color = LightGold.copy(alpha = 0.12f + 0.24f * phase),
                        radius = radius * density,
                        center = Offset(cx, cy)
                    )
                }
            },
        content = content
    )
}

/**
 * Signature Luxury Gym Hero Banner Card featuring full-bleed dark iron studio photography,
 * Apple editorial gradient scrim, pulsing studio telemetry badge, and VisionOS glass sheen.
 */
@Composable
fun GymHeroBannerCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    statusBadge: String,
    modifier: Modifier = Modifier,
    isPositiveStatus: Boolean = true,
    stats: List<Pair<String, String>> = emptyList(),
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(26.dp)
    val interactionSource = remember { MutableInteractionSource() }

    val clickMod = if (onClick != null) {
        Modifier
            .tactilePressScale(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(clickMod)
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.75f),
                spotColor = GoldAmbientGlow
            )
            .clip(shape)
            .background(ObsidianCanvas)
            .border(1.2.dp, VipGoldBorderBrush, shape)
            .appleSpecularSheen(enabled = true, durationMillis = 4800)
    ) {
        // Editorial Dark Iron Gym Photography
        Image(
            painter = painterResource(id = R.drawable.img_gym_hero_banner_1795541406216),
            contentDescription = "Ambiente Studio Personal Pro",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 0.62f }
        )

        // Apple Cinematic Vignette Scrim for crystal-clear typography contrast
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEE0B0B0D),
                            Color(0xB80E0E10),
                            Color(0x55131315)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x400B0B0D),
                            Color(0x880B0B0D),
                            Color(0xE60B0B0D)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(ImperialGold.copy(alpha = 0.18f))
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ChampagneGold
                    )
                }
                PulsatingStatusPill(label = statusBadge, isPositive = isPositiveStatus)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (stats.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stats.forEach { (statValue, statLabel) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xAA131315))
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = statValue,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = LightGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    fillColor: Color = GlassLow,
    borderBrush: Brush = SpecularRimBrush,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    specularSheen: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animatedFill by animateColorAsState(
        targetValue = if (onClick != null && pressed) GlassHigh else fillColor,
        animationSpec = tween(180, easing = AppleMotionEasing),
        label = "glassCardFill"
    )

    val clickMod = if (onClick != null) {
        Modifier
            .tactilePressScale(interactionSource)
            .clip(shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
    } else {
        Modifier.clip(shape)
    }

    Column(
        modifier = modifier
            .then(clickMod)
            .background(animatedFill, shape)
            // VisionOS glass top specular refraction edge
            .drawWithContent {
                drawContent()
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.16f),
                            LightGold.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.dp.toPx()),
                    end = Offset(size.width * 0.92f, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .then(if (specularSheen) Modifier.appleSpecularSheen() else Modifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GoldFlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    tag: String? = null
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    val shimmerTransition = rememberInfiniteTransition(label = "goldShimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -300f,
        targetValue = 950f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = AppleMotionEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .tactilePressScale(interactionSource)
            .shadow(
                elevation = if (enabled) 18.dp else 0.dp,
                shape = shape,
                ambientColor = GoldAmbientGlow,
                spotColor = GoldAmbientGlow
            )
            .clip(shape)
            .background(
                brush = if (enabled) GoldFlowBrush else Brush.linearGradient(
                    listOf(GlassMedium, GlassLow)
                ),
                shape = shape
            )
            .drawBehind {
                if (enabled && !loading) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerOffset, 0f),
                            end = Offset(shimmerOffset + 190f, size.height)
                        )
                    )
                }
            }
            .border(
                width = 1.dp,
                color = if (enabled) LightGold.copy(alpha = 0.78f) else InputBorderIdle,
                shape = shape
            )
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    HapticFeedback.tap(context)
                    onClick()
                }
            )
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = OnPrimaryObsidian,
                strokeWidth = 2.4.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) OnPrimaryObsidian else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) OnPrimaryObsidian else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tag: String? = null
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .tactilePressScale(interactionSource)
            .clip(shape)
            .background(if (pressed) GlassHigh else GlassMedium, shape)
            .border(1.dp, SpecularRimBrush, shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DestructiveGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tag: String? = null
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .tactilePressScale(interactionSource)
            .clip(shape)
            .background(CrimsonAlert.copy(alpha = 0.08f), shape)
            .border(1.dp, CrimsonBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CrimsonAlert,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = CrimsonAlert
            )
        }
    }
}

@Composable
fun VipGoldBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(ImperialGold.copy(alpha = 0.14f))
            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = ChampagneGold,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ChampagneGold
        )
    }
}

@Composable
fun PulsatingStatusPill(
    label: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "statusPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val dotColor = if (isPositive) EmeraldActive else CrimsonAlert
    val glowColor = if (isPositive) EmeraldGlow else CrimsonGlow

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(dotColor.copy(alpha = 0.12f))
            .border(1.dp, dotColor.copy(alpha = 0.38f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(glowColor.copy(alpha = pulseAlpha), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = dotColor
        )
    }
}

@Composable
fun ObsidianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    tag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) ImperialGold else InputBorderIdle,
        animationSpec = tween(180),
        label = "inputBorder"
    )
    val shape = RoundedCornerShape(15.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (focused) ChampagneGold else TextSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                .shadow(
                    elevation = if (focused) 12.dp else 0.dp,
                    shape = shape,
                    ambientColor = GoldAmbientGlow,
                    spotColor = GoldAmbientGlow
                )
                .clip(shape)
                .background(GlassInput, shape)
                .border(if (focused) 1.5.dp else 1.dp, borderColor, shape)
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (focused) ChampagneGold else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary.copy(alpha = 0.6f)
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                        cursorBrush = SolidColor(ImperialGold),
                        keyboardOptions = keyboardOptions,
                        interactionSource = interactionSource,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val context = LocalContext.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val containerShape = RoundedCornerShape(999.dp)
    val pillShape = RoundedCornerShape(999.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(Color(0xFF0C0C10), containerShape)
            .border(1.dp, SpecularRimBrush, containerShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = 430f
            ),
            label = "appleSegmentedSlide"
        )

        // Fluid Apple Control Center sliding pill with specular sheen
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(42.dp)
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(ImperialGold.copy(alpha = 0.28f), GlassHigh, ImperialGold.copy(alpha = 0.14f))
                    ),
                    shape = pillShape
                )
                .border(1.dp, VipGoldBorderBrush, pillShape)
                .appleSpecularSheen(enabled = true, durationMillis = 3600)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) ChampagneGold else TextSecondary,
                    animationSpec = tween(220, easing = AppleMotionEasing),
                    label = "segTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(pillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            HapticFeedback.tabSwitch(context)
                            onSelect(index)
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GoldSquircleCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Marcar série concluída"
) {
    val shape = RoundedCornerShape(10.dp)
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 460f),
        label = "checkScale"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (checked) 0.50f else 0f,
        animationSpec = tween(260, easing = AppleMotionEasing),
        label = "checkHalo"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(ImperialGold.copy(alpha = haloAlpha * 0.40f))
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .scale(scale)
                .clip(shape)
                .background(
                    brush = if (checked) GoldFlowBrush else Brush.linearGradient(
                        listOf(GlassMedium, GlassLow)
                    ),
                    shape = shape
                )
                .border(
                    width = 1.2.dp,
                    color = if (checked) LightGold else InputBorderIdle,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = contentDescription,
                    tint = OnPrimaryObsidian,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BiometricPerformanceCard(
    label: String,
    value: String,
    unit: String = "",
    badgeText: String? = null,
    badgePositive: Boolean = true,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        fillColor = GlassLow,
        borderBrush = if (badgePositive) VipGoldBorderBrush else SpecularRimBrush,
        contentPadding = PaddingValues(if (compact) 16.dp else 20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (badgePositive) ChampagneGold else CrimsonAlert)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = if (compact) MetricMdStyle else MetricXlStyle,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    modifier = Modifier.padding(bottom = if (compact) 3.dp else 6.dp)
                )
            }
        }
        if (badgeText != null) {
            Spacer(Modifier.height(10.dp))
            PulsatingStatusPill(label = badgeText, isPositive = badgePositive)
        }
    }
}

@Composable
fun ActiveWorkoutTile(
    title: String,
    subtitle: String,
    metaLine: String,
    badge: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource)
            .clip(shape)
            .background(GlassMedium, shape)
            .border(1.dp, SpecularRimBrush, shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(GoldFlowBrush)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    badge()
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuraTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            val backInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = {
                    HapticFeedback.tap(context)
                    onBack()
                },
                interactionSource = backInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .appleSpringPress(backInteraction)
                    .clip(CircleShape)
                    .background(GlassMedium)
                    .border(1.dp, SpecularRimBrush, CircleShape)
                    .testTag("top_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = TextPrimary
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(
                    text = "✦ ${subtitle.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = ChampagneGold
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingAction != null) {
            Spacer(Modifier.width(8.dp))
            trailingAction()
        }
    }
}

data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

/**
 * VisionOS / Apple Dynamic Floating Dock Navigation Bar:
 * Frosted obsidian capsule with top specular refraction edge, magnetic sliding Liquid Gold pill,
 * glowing bottom under-beam, bouncy lifted active icon, and acoustic detent feedback.
 */
@Composable
fun FloatingLiquidBottomBar(
    tabs: List<NavTabItem>,
    currentRoute: String?,
    onSelect: (NavTabItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val context = LocalContext.current
    val normalizedCurrent = currentRoute?.substringBefore("?")
    val selectedIndex = tabs.indexOfFirst { it.route == normalizedCurrent }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = GlassFloatingBar,
            border = BorderStroke(1.dp, SpecularRimBrush),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    // Crisp Apple glass top rim reflection
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
                                LightGold.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.14f, 1.dp.toPx()),
                        end = Offset(size.width * 0.86f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.66f,
                        stiffness = 420f
                    ),
                    label = "appleBottomBarSlide"
                )

                // Sliding Apple Liquid Gold active capsule + glowing bottom beacon
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(ImperialGold.copy(alpha = 0.30f), ImperialGold.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(22.dp))
                        .appleSpecularSheen(enabled = true, durationMillis = 3200),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 3.dp)
                            .width(22.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(GoldFlowBrush)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = normalizedCurrent == tab.route
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.18f else 1f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = 460f),
                            label = "navIconBounce"
                        )
                        val iconLift by animateDpAsState(
                            targetValue = if (selected) (-1.5).dp else 0.dp,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 440f),
                            label = "navIconLift"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) LightGold else TextSecondary,
                            animationSpec = tween(220, easing = AppleMotionEasing),
                            label = "navTint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    HapticFeedback.tabSwitch(context)
                                    onSelect(tab)
                                }
                                .testTag(tab.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.offset(y = iconLift),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .scale(iconScale)
                                )
                                if (tab.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(CrimsonAlert)
                                            .border(1.dp, ObsidianCanvas, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (tab.badgeCount > 9) "9+" else "${tab.badgeCount}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = TextUnit(9f, TextUnitType.Sp),
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuraEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    ctaText: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        fillColor = GlassLow,
        borderBrush = VipGoldBorderBrush,
        specularSheen = true,
        contentPadding = PaddingValues(24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceSecondary)
                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(20.dp))
        GoldFlowButton(
            text = ctaText,
            onClick = onCtaClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun formatBrlCents(cents: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    return formatter.format(cents / 100.0)
}
