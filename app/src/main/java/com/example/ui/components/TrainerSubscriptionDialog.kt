package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BillingConfig
import com.example.data.TrainerAccessStatus
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback

@Composable
fun TrainerSubscriptionDialog(
    billingConfig: BillingConfig,
    accessStatus: TrainerAccessStatus,
    isLoadingCheckout: Boolean,
    checkoutError: String?,
    onStartAsaasCheckout: (cpfCnpj: String, billingType: String, onUrlReady: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(GraphiteElevated)
                .border(1.2.dp, VipGoldBorderBrush, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            TrainerSubscriptionContent(
                billingConfig = billingConfig,
                accessStatus = accessStatus,
                isLoadingCheckout = isLoadingCheckout,
                checkoutError = checkoutError,
                isBlockingGate = false,
                onStartAsaasCheckout = onStartAsaasCheckout,
                onDismiss = onDismiss,
                onSignOut = null
            )
        }
    }
}

@Composable
fun TrainerSubscriptionPaywallScreen(
    billingConfig: BillingConfig,
    accessStatus: TrainerAccessStatus,
    isLoadingCheckout: Boolean,
    checkoutError: String?,
    onStartAsaasCheckout: (cpfCnpj: String, billingType: String, onUrlReady: (String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    ObsidianCanvasBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                cornerRadius = 28.dp,
                fillColor = GlassLow,
                borderBrush = VipGoldBorderBrush,
                specularSheen = true,
                contentPadding = PaddingValues(22.dp)
            ) {
                TrainerSubscriptionContent(
                    billingConfig = billingConfig,
                    accessStatus = accessStatus,
                    isLoadingCheckout = isLoadingCheckout,
                    checkoutError = checkoutError,
                    isBlockingGate = true,
                    onStartAsaasCheckout = onStartAsaasCheckout,
                    onDismiss = null,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun TrainerSubscriptionContent(
    billingConfig: BillingConfig,
    accessStatus: TrainerAccessStatus,
    isLoadingCheckout: Boolean,
    checkoutError: String?,
    isBlockingGate: Boolean,
    onStartAsaasCheckout: (cpfCnpj: String, billingType: String, onUrlReady: (String) -> Unit) -> Unit,
    onDismiss: (() -> Unit)?,
    onSignOut: (() -> Unit)?
) {
    val context = LocalContext.current
    var cpfCnpj by remember { mutableStateOf("") }
    var methodIndex by remember { mutableIntStateOf(0) }
    val billingType = when (methodIndex) {
        1 -> "PIX"
        2 -> "CREDIT_CARD"
        else -> "UNDEFINED"
    }
    val digitsCount = cpfCnpj.count { it.isDigit() }
    val canPayViaAsaas = billingConfig.billingEnabled && (accessStatus.isBillingRequiredNow || accessStatus.trialDaysRemaining > 0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ImperialGold.copy(alpha = 0.18f))
                        .border(1.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreditCard,
                        contentDescription = null,
                        tint = LightGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "PLANO PERSONAL PRO",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    Text(
                        text = accessStatus.badgeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
            }
            if (!isBlockingGate && onDismiss != null) {
                IconButton(
                    onClick = {
                        HapticFeedback.tap(context)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("subscription_dialog_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = TextSecondary)
                }
            }
        }

        // Status Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (accessStatus.hasFullAccess) EmeraldActive.copy(alpha = 0.10f)
                    else CrimsonAlert.copy(alpha = 0.10f)
                )
                .border(
                    1.dp,
                    if (accessStatus.hasFullAccess) EmeraldActive.copy(alpha = 0.35f) else CrimsonBorder,
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (accessStatus.hasFullAccess) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = if (accessStatus.hasFullAccess) EmeraldActive else ChampagneGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = accessStatus.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }

        if (canPayViaAsaas) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassLow)
                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Assinatura Mensal",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${formatBrlCents(billingConfig.monthlyPriceCents)}/mês",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = LightGold
                    )
                }
                Text(
                    text = "Alunos ilimitados, fichas A/B/C/D/E, evolução física com fotos, vídeos 3D e liberação automática assim que o pagamento no Asaas for confirmado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                ObsidianTextField(
                    value = cpfCnpj,
                    onValueChange = { cpfCnpj = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' || ch == '/' }.take(18) },
                    label = "Seu CPF ou CNPJ (obrigatório Asaas)",
                    placeholder = "000.000.000-00",
                    leadingIcon = Icons.Filled.Badge,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    tag = "asaas_cpf_input"
                )

                GlassSegmentedSwitch(
                    options = listOf("Pix / Cartão", "Pix", "Cartão"),
                    selectedIndex = methodIndex,
                    onSelect = { methodIndex = it }
                )

                if (!checkoutError.isNullOrBlank()) {
                    Text(
                        text = checkoutError,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }

                GoldFlowButton(
                    text = "Assinar Agora via Asaas",
                    icon = Icons.Filled.CreditCard,
                    enabled = (digitsCount == 11 || digitsCount == 14) && !isLoadingCheckout,
                    loading = isLoadingCheckout,
                    onClick = {
                        HapticFeedback.setComplete(context)
                        onStartAsaasCheckout(cpfCnpj, billingType) { invoiceUrl ->
                            if (invoiceUrl.startsWith("https://", ignoreCase = true)) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(invoiceUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "asaas_start_checkout_btn"
                )
            }
        }

        if (isBlockingGate && onSignOut != null) {
            LiquidGlassButton(
                text = "Sair da Conta",
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                onClick = {
                    HapticFeedback.tap(context)
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth(),
                tag = "paywall_sign_out_btn"
            )
        }
    }
}
