package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TrainerProfile
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleBreathingPulse
import com.example.ui.components.appleEntrance
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import kotlin.math.sin

private data class GoldConfettiParticle(
    val xFraction: Float,
    val startOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val drift: Float
)

/**
 * Tela 13 — /student/welcome (Boas-Vindas Pós-Ativação)
 * Celebração pós-cadastro com confetes dourados animados, card com foto do treinador
 * informando que o perfil está conectado e CTA principal para entrar no app.
 */
@Composable
fun Screen13StudentWelcome(
    studentName: String,
    trainerProfile: TrainerProfile?,
    hasReleasedWorkout: Boolean,
    onEnterApp: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        HapticFeedback.workoutComplete(context)
    }

    val particles = remember {
        val palette = listOf(ImperialGold, ChampagneGold, LightGold, Color(0xFFFFFFFF), EmeraldActive)
        List(34) { i ->
            GoldConfettiParticle(
                xFraction = ((i * 29 + 7) % 100) / 100f,
                startOffset = ((i * 37) % 100) / 100f,
                speed = 0.55f + ((i % 5) * 0.14f),
                sizeDp = 5f + (i % 4) * 2.5f,
                color = palette[i % palette.size],
                drift = if (i % 2 == 0) 18f else -18f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "goldConfetti")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiFall"
    )

    ObsidianCanvasBackground {
        // Animated golden confetti overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEach { p ->
                val yFrac = (p.startOffset + progress * p.speed) % 1f
                val x = size.width * p.xFraction + sin(yFrac * 10.0).toFloat() * p.drift
                val y = size.height * yFrac
                val alpha = (1f - yFrac).coerceIn(0.15f, 0.9f)
                val sz = p.sizeDp.dp.toPx()
                rotate(degrees = yFrac * 360f, pivot = Offset(x, y)) {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - sz / 2f, y - sz / 2f),
                        size = Size(sz, sz * 0.55f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .appleEntrance(0)
                        .appleBreathingPulse()
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.18f))
                        .border(2.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = LightGold,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))
                VipGoldBadge(label = "ACESSO ATIVADO", modifier = Modifier.appleEntrance(1))
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Bem-vindo, ${studentName.ifBlank { "Atleta" }}!",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.appleEntrance(1)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Seu perfil foi conectado com sucesso ao protocolo de alta performance do seu Personal Trainer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.appleEntrance(2)
                )

                Spacer(Modifier.height(26.dp))

                // Connected Trainer Card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(3),
                    cornerRadius = 24.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuraProfileAvatar(
                            photoData = trainerProfile?.photoData,
                            displayName = trainerProfile?.displayName?.ifBlank { "Coach Personal Pro" } ?: "Coach Personal Pro",
                            size = 64.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            PulsatingStatusPill(label = "PERFIL CONECTADO", isPositive = true)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = trainerProfile?.displayName?.ifBlank { "Coach Personal Pro" } ?: "Coach Personal Pro",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = trainerProfile?.studioName?.ifBlank { "PERSONAL PRO Studio" } ?: "PERSONAL PRO Studio",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldActive.copy(alpha = 0.10f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldActive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (hasReleasedWorkout) {
                                "Sua ficha oficial já foi liberada! Você já pode iniciar seu primeiro treino."
                            } else {
                                "Seu Personal já foi notificado e está finalizando a liberação da sua periodização."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                GoldFlowButton(
                    text = if (hasReleasedWorkout) "Entrar no Meu Treino" else "Entrar no App PERSONAL PRO",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onEnterApp,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "welcome_enter_app_button"
                )
            }
        }
    }
}
