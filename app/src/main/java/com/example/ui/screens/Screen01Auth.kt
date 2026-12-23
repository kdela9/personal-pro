package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleBrowserSignInClicked
import com.example.auth.onGoogleSignInClicked
import com.example.data.RoleMode
import com.example.ui.components.AuraGymLoadingScreen
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GymHeroBannerCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleBreathingPulse
import com.example.ui.components.appleEntrance
import com.example.ui.components.appleFloatingLevitation
import com.example.ui.components.appleSpringPress
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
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
 * Tela 01 — /auth (Autenticação do Personal Trainer & Entrada de Aluno via Convite)
 * - Somente o Personal Trainer pode entrar/cadastrar livremente no app.
 * - O cadastro do Aluno só é liberado quando o aluno possui um link ou código exclusivo
 *   enviado pelo seu Personal Trainer (100% gratuito).
 */
@Composable
fun Screen01Auth(
    inviteLinkToken: String = "",
    onManualInviteToken: (String) -> Unit = {},
    onAuthSuccess: (RoleMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showStudentCodeEntry by remember { mutableStateOf(false) }
    var pastedInviteInput by remember { mutableStateOf("") }
    val extractedPastedToken = remember(pastedInviteInput) { InviteLinkUtil.extractToken(pastedInviteInput) }

    val effectiveToken = inviteLinkToken.ifBlank { extractedPastedToken }
    val hasInviteLink = inviteLinkToken.isNotBlank()
    val targetRole = if (hasInviteLink) RoleMode.STUDENT else RoleMode.TRAINER

    var emailHint by remember { mutableStateOf("") }
    var checkingAuto by remember { mutableStateOf(true) }
    var signingIn by remember { mutableStateOf(false) }
    var faceIdScanning by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                checkingAuto = false
                onAuthSuccess(targetRole)
            },
            onUnauthenticated = {
                checkingAuto = false
            },
            scope = scope
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "faceIdPulse")
    val faceScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "faceScale"
    )

    fun triggerGoogleSignIn(viaFaceId: Boolean, roleOverride: RoleMode? = null, manualToken: String? = null) {
        if (signingIn) return
        HapticFeedback.tap(context)
        errorMessage = null
        if (!manualToken.isNullOrBlank()) {
            onManualInviteToken(manualToken)
        }
        val finalRole = roleOverride ?: targetRole
        signingIn = true
        faceIdScanning = viaFaceId
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                signingIn = false
                faceIdScanning = false
                HapticFeedback.setComplete(context)
                onAuthSuccess(finalRole)
            },
            onAuthError = { msg ->
                signingIn = false
                faceIdScanning = false
                errorMessage = msg
            },
            onAuthCancelled = {
                signingIn = false
                faceIdScanning = false
            },
            scope = scope
        )
    }

    fun triggerGoogleBrowserSignIn(roleOverride: RoleMode? = null, manualToken: String? = null) {
        if (signingIn) return
        HapticFeedback.tap(context)
        errorMessage = null
        if (!manualToken.isNullOrBlank()) {
            onManualInviteToken(manualToken)
        }
        val finalRole = roleOverride ?: targetRole
        signingIn = true
        faceIdScanning = false
        onGoogleBrowserSignInClicked(
            context = context,
            onAuthSuccess = {
                signingIn = false
                HapticFeedback.setComplete(context)
                onAuthSuccess(finalRole)
            },
            onAuthError = { msg ->
                signingIn = false
                errorMessage = msg
            },
            onAuthCancelled = {
                signingIn = false
            },
            scope = scope
        )
    }

    if (checkingAuto) {
        AuraGymLoadingScreen(statusHeadline = "VERIFICANDO CREDENCIAIS...")
        return
    }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))

                // Sculpted 3D Olympic Gym Plate Emblem + Brand Identity
                Box(
                    modifier = Modifier
                        .appleEntrance(0)
                        .appleFloatingLevitation(amplitudeDp = 3.dp)
                        .appleBreathingPulse(minScale = 0.98f, maxScale = 1.035f)
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(GlassLow)
                        .border(1.8.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gym_plate_emblem_1795541406041),
                        contentDescription = "Emblema Olímpico Personal Pro",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(12.dp))
                VipGoldBadge(
                    label = if (hasInviteLink) {
                        "CONVITE DO PERSONAL • ACESSO GRATUITO"
                    } else {
                        "IRON PERFORMANCE • STUDIO PRO"
                    },
                    modifier = Modifier.appleEntrance(1)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "PERSONAL PRO",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.appleEntrance(1)
                )
                Spacer(Modifier.height(14.dp))

                // Luxury Iron Gym Hero Atmosphere Card
                GymHeroBannerCard(
                    eyebrow = if (hasInviteLink) "Convite Validado • 100% Gratuito" else "Plataforma de Alta Performance",
                    title = if (hasInviteLink) {
                        "Seu treinador liberou seu acesso"
                    } else {
                        "Prescrição, Pix & Evolução em um só Studio"
                    },
                    subtitle = if (hasInviteLink) {
                        "Entre com o Google para preencher seu perfil e receber seus treinos individuais em tempo real."
                    } else {
                        "Fichas A/B/C/D/E, pacotes prontos, links isolados por Personal e progressão de cargas."
                    },
                    statusBadge = if (hasInviteLink) "GRATUITO" else "STUDIO PRO",
                    stats = listOf(
                        "A até E" to "Fichas PRO",
                        "Pix 0%" to "Direto",
                        "100%" to "Isolado"
                    ),
                    modifier = Modifier.appleEntrance(2)
                )

                Spacer(Modifier.height(16.dp))

                // Access Model Banner (Personal subscription OR Invite Link confirmed)
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(2),
                    cornerRadius = 18.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_coach_portrait_1795468933749),
                            contentDescription = "Personal Trainer",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.dp, VipGoldBorderBrush, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasInviteLink) {
                                    "Link de Convite Validado • 100% Gratuito"
                                } else {
                                    "Gestão Completa do Personal • Acesso Liberado"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = if (hasInviteLink) {
                                    "Você nunca paga o app. Após entrar, preencha seus dados e aguarde a ficha do seu Personal."
                                } else {
                                    "Cadastre seus alunos, prescreva treinos individuais, configure sua chave Pix e acompanhe evoluções."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Glass Auth Card (Email + Face ID + Google Sign-In — NO studio/VIP key input!)
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(3),
                    cornerRadius = 24.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    ObsidianTextField(
                        value = emailHint,
                        onValueChange = { emailHint = it },
                        label = if (hasInviteLink) "Seu E-mail (Opcional)" else "E-mail do Personal Trainer",
                        placeholder = if (hasInviteLink) "seuemail@exemplo.com" else "personal@studioaura.com.br",
                        leadingIcon = Icons.Filled.AlternateEmail,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        tag = "auth_email_input"
                    )

                    Spacer(Modifier.height(16.dp))

                    // Face ID Biometric Quick Trigger (triggers secure Credential Manager Google auth)
                    val faceInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleSpringPress(faceInteraction)
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassMedium)
                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = faceInteraction,
                                indication = null,
                                enabled = !signingIn
                            ) { triggerGoogleSignIn(viaFaceId = true) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("auth_faceid_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .scale(if (faceIdScanning) faceScale else 1f)
                                .clip(CircleShape)
                                .background(ImperialGold.copy(alpha = 0.16f))
                                .border(1.dp, VipGoldBorderBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Face,
                                contentDescription = "Face ID",
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (faceIdScanning) "Validando Face ID + Google..." else "Entrar com Face ID",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Autenticação biométrica protegida por Google Identity",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = errorMessage != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CrimsonAlert.copy(alpha = 0.12f))
                                    .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonAlert
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ImperialGold.copy(alpha = 0.18f))
                                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !signingIn) {
                                            triggerGoogleBrowserSignIn()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                        .testTag("auth_google_browser_fallback_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = "Entrar com Google pelo Navegador",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Entrar com Google pelo Navegador",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    GoldFlowButton(
                        text = if (hasInviteLink) {
                            "Continuar Cadastro de Aluno (Google)"
                        } else {
                            "Entrar ou Cadastrar Personal (Google)"
                        },
                        icon = Icons.Filled.VerifiedUser,
                        loading = signingIn,
                        onClick = { triggerGoogleSignIn(viaFaceId = false) },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "auth_google_signin_button"
                    )
                }

                // Expandable card for Students who received a Personal's invite link or code
                if (!hasInviteLink) {
                    Spacer(Modifier.height(14.dp))
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(4)
                            .testTag("auth_student_invite_notice"),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        borderBrush = if (showStudentCodeEntry) VipGoldBorderBrush else SpecularRimBrush,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    HapticFeedback.tap(context)
                                    showStudentCodeEntry = !showStudentCodeEntry
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(ImperialGold.copy(alpha = 0.14f))
                                    .border(1.dp, VipGoldBorderBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = "Acesso exclusivo por convite",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "É aluno? Inserir código ou link do Personal",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChampagneGold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Toque aqui para colar o código ou link exclusivo enviado pelo seu Personal Trainer (100% gratuito).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        AnimatedVisibility(visible = showStudentCodeEntry) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ObsidianTextField(
                                    value = pastedInviteInput,
                                    onValueChange = { pastedInviteInput = it },
                                    label = "Código ou Link do Personal",
                                    placeholder = "Ex: JO7X9K2-4F8A ou link de convite do Personal",
                                    leadingIcon = Icons.Filled.CardGiftcard,
                                    tag = "auth_student_code_input"
                                )
                                if (extractedPastedToken.length >= 4) {
                                    Text(
                                        text = "Código detectado: $extractedPastedToken",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldActive
                                    )
                                }
                                AnimatedVisibility(visible = errorMessage != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CrimsonAlert.copy(alpha = 0.12f))
                                            .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonAlert
                                        )
                                    }
                                }
                                GoldFlowButton(
                                    text = "Entrar como Aluno com Convite (Google)",
                                    icon = Icons.Filled.CardGiftcard,
                                    enabled = extractedPastedToken.length >= 4 && !signingIn,
                                    loading = signingIn,
                                    onClick = {
                                        triggerGoogleSignIn(
                                            viaFaceId = false,
                                            roleOverride = RoleMode.STUDENT,
                                            manualToken = extractedPastedToken
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "auth_student_code_submit"
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // End-to-End Encryption Footer Seal
                Row(
                    modifier = Modifier
                        .appleEntrance(5)
                        .clip(RoundedCornerShape(999.dp))
                        .background(EmeraldActive.copy(alpha = 0.08f))
                        .border(1.dp, EmeraldActive.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = EmeraldActive,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "CRIPTOGRAFIA PONTA A PONTA • ZERO-TRUST CLOUD",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldActive
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
