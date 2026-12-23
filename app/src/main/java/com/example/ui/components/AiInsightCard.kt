package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback

sealed interface AiTextState {
    data object Idle : AiTextState
    data object Loading : AiTextState
    data class Streaming(val text: String) : AiTextState
    data class Success(val text: String) : AiTextState
    data class Error(val message: String) : AiTextState
}

/**
 * Reusable Aura Liquid Gold Gemini AI Insight Card with live streaming output,
 * Apple specular glass sheen, and explicit error propagation.
 */
@Composable
fun AuraAiInsightCard(
    badgeLabel: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    state: AiTextState,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier,
    buttonTag: String? = null
) {
    val context = LocalContext.current

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        fillColor = GlassLow,
        borderBrush = VipGoldBorderBrush,
        specularSheen = true,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .appleBreathingPulse(minScale = 0.95f, maxScale = 1.06f)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.16f))
                        .border(1.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "IA Gemini",
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(badgeLabel, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
            }
            if (state is AiTextState.Success || state is AiTextState.Error) {
                IconButton(
                    onClick = {
                        HapticFeedback.tap(context)
                        onGenerate()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Atualizar análise da IA",
                        tint = ChampagneGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (state) {
            AiTextState.Idle -> {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                LiquidGlassButton(
                    text = actionLabel,
                    icon = Icons.Filled.AutoAwesome,
                    onClick = {
                        HapticFeedback.tap(context)
                        onGenerate()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = buttonTag
                )
            }

            AiTextState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = ImperialGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Gemini IA analisando dados...", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                }
            }

            is AiTextState.Streaming -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassMedium)
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(state.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Gerando resposta...", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                }
            }

            is AiTextState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassMedium)
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .then(if (buttonTag != null) Modifier.testTag("${buttonTag}_result") else Modifier)
                ) {
                    Text(state.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }

            is AiTextState.Error -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                    LiquidGlassButton(
                        text = "Tentar Novamente com IA",
                        icon = Icons.Filled.AutoAwesome,
                        onClick = {
                            HapticFeedback.tap(context)
                            onGenerate()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = buttonTag
                    )
                }
            }
        }
    }
}
