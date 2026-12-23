package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.formatBrlCents
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.InviteLinkUtil

/**
 * Tela 12 — /coach/students/new (Gerar Convite Exclusivo do Aluno)
 * - O Personal NÃO preenche nome, objetivo, treinos, lesões nem preço adiantado!
 * - Apenas gera o link/código exclusivo (100% gratuito para o aluno).
 * - O próprio aluno preenche nome, foto, objetivo, frequência e lesões ao se cadastrar.
 * - Depois que o aluno entra na carteira, o Personal define o valor da mensalidade dele.
 */
@Composable
fun Screen12NewStudentInvite(
    trainerUid: String,
    trainerName: String,
    defaultMonthlyFeeCents: Long = 35000L,
    onBack: () -> Unit,
    onCreateStandaloneInvite: (token: String, onCreated: () -> Unit) -> Unit,
    onOpenStudentWebPortal: (coachCode: String, token: String, trainerName: String) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coachCode = remember(trainerUid, trainerName) {
        InviteLinkUtil.trainerCodeFor(trainerUid, trainerName)
    }

    var token by remember(trainerUid, trainerName) {
        mutableStateOf(InviteLinkUtil.generateStudentToken(trainerUid, trainerName))
    }
    var isCreating by remember { mutableStateOf(false) }
    var publishedToken by remember { mutableStateOf<String?>(null) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    val activeToken = publishedToken ?: token
    val inviteUrl = remember(activeToken, trainerUid, trainerName) {
        InviteLinkUtil.buildInviteUrl(activeToken, trainerUid, trainerName)
    }
    val isPublished = publishedToken == token

    fun publishIfNeeded(afterPublished: () -> Unit = {}) {
        if (isPublished) {
            afterPublished()
            return
        }
        if (isCreating) return
        isCreating = true
        onCreateStandaloneInvite(token) {
            isCreating = false
            publishedToken = token
            afterPublished()
        }
    }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuraTopBar(
                title = "Convidar Novo Aluno",
                subtitle = "Acesso 100% Gratuito • Código $coachCode",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Step-by-step explanation card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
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
                        VipGoldBadge(label = "SEM CADASTRO MANUAL")
                        PulsatingStatusPill(
                            label = if (isPublished) "CONVITE ATIVO" else "PRONTO P/ GERAR",
                            isPositive = isPublished
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "O aluno preenche tudo sozinho",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Você não precisa digitar nome, objetivo, treinos ou lesões agora. Envie o convite e, assim que o aluno se cadastrar, você escolhe o valor da mensalidade dele (preço fixo de ${formatBrlCents(defaultMonthlyFeeCents)} ou valor personalizado) e monta a ficha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InviteStepRow(number = "1", text = "Envie o link exclusivo abaixo — o endereço muda de Personal para Personal (ID $coachCode).")
                        InviteStepRow(number = "2", text = "O link abre o site exclusivo do aluno para baixar o app de graça e preencher nome, foto, objetivo e lesões.")
                        InviteStepRow(number = "3", text = "Você recebe o alerta, escolhe o preço da consultoria e libera o treino individual.")
                    }
                }

                // Exclusive Invite Code & Future Web Link Card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(1),
                    cornerRadius = 24.dp,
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
                        Text(
                            text = "SEU CONVITE EXCLUSIVO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        IconButton(
                            onClick = {
                                HapticFeedback.tap(context)
                                token = InviteLinkUtil.generateStudentToken(trainerUid, trainerName)
                                publishedToken = null
                                copiedLabel = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Gerar novo código",
                                tint = ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Prominent Direct Invite Code Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ImperialGold.copy(alpha = 0.14f))
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(16.dp))
                            .clickable {
                                publishIfNeeded {
                                    clipboard.setText(AnnotatedString(activeToken))
                                    HapticFeedback.setComplete(context)
                                    copiedLabel = "Código $activeToken copiado!"
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("new_student_invite_code_box"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CÓDIGO PARA COLAR NO APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = activeToken,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = TextPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copiar código",
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Per-Personal Student Website Link (clickable to open the live Student Invite Website!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassMedium)
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(14.dp))
                            .clickable {
                                HapticFeedback.tap(context)
                                publishIfNeeded {
                                    onOpenStudentWebPortal(coachCode, activeToken, trainerName)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("new_student_open_web_url_box"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Abrir site do aluno",
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inviteUrl,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChampagneGold
                            )
                            Text(
                                text = "Site exclusivo do aluno (isolado no seu ID $coachCode). Toque para visualizar.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                publishIfNeeded {
                                    clipboard.setText(AnnotatedString(inviteUrl))
                                    HapticFeedback.setComplete(context)
                                    copiedLabel = "Link exclusivo copiado!"
                                }
                            },
                            modifier = Modifier.testTag("new_student_copy_link")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copiar link",
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = copiedLabel != null) {
                        Row(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldActive,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = copiedLabel.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldActive
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    GoldFlowButton(
                        text = if (isPublished) "Compartilhar Convite com Aluno" else "Gerar & Ativar Link de Convite",
                        icon = if (isPublished) Icons.Filled.Share else Icons.Filled.PersonAdd,
                        loading = isCreating,
                        onClick = {
                            HapticFeedback.workoutComplete(context)
                            if (isPublished) {
                                InviteLinkUtil.shareInviteLink(
                                    context = context,
                                    trainerName = trainerName,
                                    token = activeToken,
                                    trainerUid = trainerUid
                                )
                            } else {
                                publishIfNeeded {
                                    copiedLabel = "Convite $token ativo na nuvem! Pronto para enviar."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "new_student_save_button"
                    )

                    Spacer(Modifier.height(10.dp))

                    LiquidGlassButton(
                        text = "Visualizar Site de Convite do Aluno",
                        icon = Icons.Filled.Language,
                        onClick = {
                            HapticFeedback.tap(context)
                            publishIfNeeded {
                                onOpenStudentWebPortal(coachCode, activeToken, trainerName)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "new_student_open_student_site"
                    )
                }

                // Pricing reminder pill
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(2),
                    cornerRadius = 18.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.16f))
                                .border(1.dp, VipGoldBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AttachMoney,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preço escolhido após o cadastro",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Assim que o aluno aceitar o convite, ele aparecerá no seu Painel com o botão \"Definir Preço\" para você escolher a mensalidade.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InviteStepRow(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(ImperialGold.copy(alpha = 0.2f))
                .border(1.dp, VipGoldBorderBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ChampagneGold
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
