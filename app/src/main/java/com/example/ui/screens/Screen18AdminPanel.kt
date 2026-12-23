package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AdminConfig
import com.example.data.AppUpdateStatus
import com.example.data.BillingConfig
import com.example.data.SubscriptionStatus
import com.example.data.TrainerProfile
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.formatBrlCents
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import java.util.Locale

@Composable
fun Screen18AdminPanel(
    currentAdminUid: String,
    billingConfig: BillingConfig,
    updateStatus: AppUpdateStatus = AppUpdateStatus(),
    trainers: List<TrainerProfile>,
    isBusy: Boolean,
    onSaveBillingConfig: (billingEnabled: Boolean, monthlyPriceCents: Long, trialDays: Int, asaasEnvironment: String) -> Unit,
    onPublishAppUpdate: (versionCode: Int, versionName: String, headline: String) -> Unit = { _, _, _ -> },
    onSetTrainerFreeAccess: (targetUid: String, granted: Boolean, note: String) -> Unit,
    onDeleteAccount: (targetUid: String) -> Unit,
    onWipeAllTestAccounts: (alsoCleanAdminTestData: Boolean) -> Unit,
    onCopyMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var billingEnabled by remember(billingConfig.billingEnabled) { mutableStateOf(billingConfig.billingEnabled) }
    var priceReaisInput by remember(billingConfig.monthlyPriceCents) {
        mutableStateOf(String.format(Locale("pt", "BR"), "%.2f", billingConfig.monthlyPriceCents / 100.0))
    }
    var trialDaysInput by remember(billingConfig.trialDays) { mutableStateOf(billingConfig.trialDays.toString()) }
    var envIndex by remember(billingConfig.asaasEnvironment) {
        mutableIntStateOf(if (billingConfig.asaasEnvironment == "PRODUCTION") 1 else 0)
    }

    val nextSuggestedCode = maxOf(BuildConfig.VERSION_CODE, updateStatus.latestVersionCode) + 1
    var releaseCodeInput by remember(updateStatus.latestVersionCode) { mutableStateOf(nextSuggestedCode.toString()) }
    var releaseNameInput by remember(updateStatus.latestVersionName) { mutableStateOf("2.${nextSuggestedCode - 20}.0") }
    var releaseHeadlineInput by remember { mutableStateOf("Nova versão disponível no site oficial! Toque para baixar.") }

    var searchQuery by remember { mutableStateOf("") }
    var alsoCleanAdminData by remember { mutableStateOf(true) }
    var showWipeAllConfirm by remember { mutableStateOf(false) }
    var pendingDeleteTrainer by remember { mutableStateOf<TrainerProfile?>(null) }
    var vipNoteTrainer by remember { mutableStateOf<TrainerProfile?>(null) }
    var vipNoteDraft by remember { mutableStateOf("") }

    val filteredTrainers = remember(trainers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) trainers
        else trainers.filter {
            it.displayName.lowercase().contains(q) ||
                it.email.orEmpty().lowercase().contains(q) ||
                it.studioName.lowercase().contains(q)
        }
    }

    val vipCount = trainers.count { it.freeAccessGranted || it.subscriptionStatus == SubscriptionStatus.FREE_VIP.name }
    val activeAsaasCount = trainers.count { it.subscriptionStatus == SubscriptionStatus.ACTIVE_PRO.name }
    val otherAccountsCount = trainers.count { it.id != currentAdminUid }

    ObsidianCanvasBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    AuraTopBar(
                        title = "Painel Admin Master",
                        subtitle = AdminConfig.SUPER_ADMIN_EMAIL,
                        onBack = onBack
                    )
                }

                // KPI Summary Banner
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        specularSheen = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VipGoldBadge(label = "DONO DO APP • ACESSO EXCLUSIVO")
                            PulsatingStatusPill(
                                label = if (billingConfig.billingEnabled) "ASAAS ATIVO" else "ACESSO LIBERADO",
                                isPositive = !billingConfig.billingEnabled
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AdminStatTile(value = trainers.size.toString(), label = "Personais")
                            AdminStatTile(value = vipCount.toString(), label = "Sem Plano (VIP)")
                            AdminStatTile(value = activeAsaasCount.toString(), label = "Pro Asaas")
                        }
                    }
                }

                // Card 0 — Publish App Update Notification (notifies all users -> tap opens official website)
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        fillColor = ImperialGold.copy(alpha = 0.08f),
                        borderBrush = VipGoldBorderBrush,
                        specularSheen = true,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ImperialGold.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = "Publicar aviso de atualização",
                                    tint = LightGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notificar Nova Atualização",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Versão atual instalada: v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}). Ao publicar, todos os usuários recebem a notificação e ao tocar vão direto para o site baixar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ObsidianTextField(
                                value = releaseCodeInput,
                                onValueChange = { releaseCodeInput = it.filter(Char::isDigit).take(4) },
                                label = "Código Versão",
                                placeholder = nextSuggestedCode.toString(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.75f),
                                tag = "admin_release_code_input"
                            )
                            ObsidianTextField(
                                value = releaseNameInput,
                                onValueChange = { releaseNameInput = it.take(20) },
                                label = "Nome da Versão",
                                placeholder = "2.19.0",
                                modifier = Modifier.weight(1f),
                                tag = "admin_release_name_input"
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        ObsidianTextField(
                            value = releaseHeadlineInput,
                            onValueChange = { releaseHeadlineInput = it.take(120) },
                            label = "Mensagem da Notificação",
                            placeholder = "Nova versão disponível no site oficial!",
                            tag = "admin_release_headline_input"
                        )

                        Spacer(Modifier.height(12.dp))
                        GoldFlowButton(
                            text = "Enviar Aviso de Atualização a Todos",
                            icon = Icons.Filled.SystemUpdate,
                            loading = isBusy,
                            onClick = {
                                val code = releaseCodeInput.toIntOrNull() ?: nextSuggestedCode
                                val verName = releaseNameInput.trim().ifBlank { "2.${code - 20}.0" }
                                val msg = releaseHeadlineInput.trim()
                                HapticFeedback.setComplete(context)
                                onPublishAppUpdate(code, verName, msg)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "admin_publish_update_btn"
                        )
                    }
                }

                // Card 1 — Account Cleanup Tool
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = Brush.linearGradient(
                            listOf(CrimsonBorder, CrimsonAlert.copy(alpha = 0.22f))
                        ),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonAlert.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CleaningServices,
                                    contentDescription = "Limpar contas cadastradas",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Limpar Contas Cadastradas",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Apaga contas antigas, convites e vínculos no banco para você recomeçar do zero ($otherAccountsCount outra(s) conta(s)).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { alsoCleanAdminData = !alsoCleanAdminData }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alsoCleanAdminData,
                                onCheckedChange = { alsoCleanAdminData = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ImperialGold,
                                    checkmarkColor = OnPrimaryObsidian
                                )
                            )
                            Text(
                                text = "Limpar também alunos e treinos da minha conta Admin",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        LiquidGlassButton(
                            text = if (isBusy) "Limpando banco..." else "Limpar Contas Cadastradas",
                            icon = Icons.Filled.DeleteForever,
                            onClick = {
                                if (!isBusy) {
                                    HapticFeedback.tap(context)
                                    showWipeAllConfirm = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "admin_wipe_all_tests_button"
                        )
                    }
                }

                // Card 2 — Global Billing Config (Free Testing <-> Automatic Asaas)
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cobrança Automática Asaas",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (billingEnabled) {
                                        "ATIVADA: novos Personais têm período inicial gratuito e depois pagam pelo Asaas (exceto VIPs liberados por você)."
                                    } else {
                                        "DESLIGADA (Acesso Gratuito Liberado): todo mundo usa sem cobrança até você ativar."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (billingEnabled) AmberWarning else EmeraldActive
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = billingEnabled,
                                onCheckedChange = {
                                    HapticFeedback.tap(context)
                                    billingEnabled = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnPrimaryObsidian,
                                    checkedTrackColor = ImperialGold
                                ),
                                modifier = Modifier.testTag("admin_billing_enabled_switch")
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ObsidianTextField(
                                value = priceReaisInput,
                                onValueChange = { priceReaisInput = it },
                                label = "Valor Mensal (R$)",
                                placeholder = "49,90",
                                leadingIcon = Icons.Filled.AttachMoney,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                tag = "admin_price_input"
                            )
                            ObsidianTextField(
                                value = trialDaysInput,
                                onValueChange = { trialDaysInput = it.filter { c -> c.isDigit() }.take(2) },
                                label = "Dias Grátis",
                                placeholder = "7",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.75f),
                                tag = "admin_trial_days_input"
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Ambiente Asaas",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassSegmentedSwitch(
                            options = listOf("Homologação (Sandbox)", "Produção (Real)"),
                            selectedIndex = envIndex,
                            onSelect = { envIndex = it }
                        )

                        Spacer(Modifier.height(12.dp))
                        // Webhook URL copy helper for Asaas Dashboard
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassMedium)
                                .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "URL DO WEBHOOK NO PAINEL ASAAS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = AdminConfig.ASAAS_WEBHOOK_URL,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    HapticFeedback.setComplete(context)
                                    clipboard.setText(AnnotatedString(AdminConfig.ASAAS_WEBHOOK_URL))
                                    onCopyMessage("URL do Webhook Asaas copiada!")
                                },
                                modifier = Modifier.testTag("admin_copy_webhook_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar URL do Webhook Asaas",
                                    tint = ChampagneGold
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        GoldFlowButton(
                            text = "Salvar Configuração Asaas",
                            icon = Icons.Filled.Save,
                            loading = isBusy,
                            onClick = {
                                HapticFeedback.setComplete(context)
                                val parsedReais = priceReaisInput.replace(",", ".").toDoubleOrNull() ?: 49.90
                                val cents = (parsedReais * 100.0).toLong().coerceIn(0L, 10_000_000L)
                                val days = trialDaysInput.toIntOrNull()?.coerceIn(0, 90) ?: 7
                                val env = if (envIndex == 1) "PRODUCTION" else "SANDBOX"
                                onSaveBillingConfig(billingEnabled, cents, days, env)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "admin_save_billing_btn"
                        )
                    }
                }

                // Card 3 Header — Trainers List & Free VIP Access Control
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Personais Cadastrados & Liberação Sem Plano",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        ObsidianTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Buscar Personal",
                            placeholder = "Nome, e-mail ou studio...",
                            leadingIcon = Icons.Filled.Search,
                            tag = "admin_search_trainers_input"
                        )
                    }
                }

                if (filteredTrainers.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            fillColor = GlassLow,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text(
                                text = "Nenhum Personal encontrado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(filteredTrainers, key = { it.id }) { trainer ->
                        val isAdminAccount = trainer.id == currentAdminUid || AdminConfig.isSuperAdminEmail(trainer.email)
                        val isVip = trainer.freeAccessGranted || trainer.subscriptionStatus == SubscriptionStatus.FREE_VIP.name
                        val statusBadge = when {
                            isAdminAccount -> "ADMIN MASTER"
                            isVip -> "SEM PLANO (VIP)"
                            trainer.subscriptionStatus == SubscriptionStatus.ACTIVE_PRO.name -> "PRO ASAAS"
                            trainer.subscriptionStatus == SubscriptionStatus.PAST_DUE.name -> "ATRASADO"
                            trainer.subscriptionStatus == SubscriptionStatus.EXPIRED.name -> "EXPIRADO"
                            else -> "PERÍODO INICIAL"
                        }
                        val statusColor = when {
                            isAdminAccount -> LightGold
                            isVip -> EmeraldActive
                            trainer.subscriptionStatus == SubscriptionStatus.ACTIVE_PRO.name -> ChampagneGold
                            trainer.subscriptionStatus == SubscriptionStatus.PAST_DUE.name ||
                                trainer.subscriptionStatus == SubscriptionStatus.EXPIRED.name -> CrimsonAlert
                            else -> TextSecondary
                        }

                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            fillColor = GlassLow,
                            borderBrush = if (isVip || isAdminAccount) VipGoldBorderBrush else SpecularRimBrush,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(statusColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isAdminAccount -> Icons.Filled.AdminPanelSettings
                                            isVip -> Icons.Filled.CardGiftcard
                                            else -> Icons.Filled.VerifiedUser
                                        },
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = trainer.displayName.ifBlank { "Personal sem nome" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = trainer.email?.ifBlank { "UID: ${trainer.id.take(10)}" } ?: "UID: ${trainer.id.take(10)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (trainer.freeAccessNote.isNotBlank()) "$statusBadge • ${trainer.freeAccessNote}" else statusBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isAdminAccount) {
                                    IconButton(
                                        onClick = {
                                            HapticFeedback.tap(context)
                                            pendingDeleteTrainer = trainer
                                        },
                                        modifier = Modifier.testTag("admin_delete_trainer_${trainer.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteForever,
                                            contentDescription = "Excluir conta",
                                            tint = CrimsonAlert
                                        )
                                    }
                                }
                            }

                            if (!isAdminAccount) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GlassMedium)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Liberar sem plano (Grátis VIP)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            HapticFeedback.tap(context)
                                            vipNoteTrainer = trainer
                                            vipNoteDraft = trainer.freeAccessNote
                                        },
                                        modifier = Modifier.testTag("admin_vip_note_${trainer.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EditNote,
                                            contentDescription = "Editar observação de cortesia",
                                            tint = ChampagneGold
                                        )
                                    }
                                    Switch(
                                        checked = isVip,
                                        enabled = !isBusy,
                                        onCheckedChange = { checked ->
                                            HapticFeedback.setComplete(context)
                                            onSetTrainerFreeAccess(
                                                trainer.id,
                                                checked,
                                                if (checked) trainer.freeAccessNote.ifBlank { "Liberado pelo Admin" } else ""
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = OnPrimaryObsidian,
                                            checkedTrackColor = EmeraldActive
                                        ),
                                        modifier = Modifier.testTag("admin_vip_switch_${trainer.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    // Confirm Wipe All Test Accounts Dialog
    if (showWipeAllConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeAllConfirm = false },
            containerColor = GraphiteElevated,
            title = { Text("Limpar Contas Cadastradas?", color = TextPrimary) },
            text = {
                Text(
                    text = if (alsoCleanAdminData) {
                        "Isso vai apagar todas as outras contas, todos os convites, vínculos de alunos e também os alunos/treinos da sua conta Admin para recomeçar limpo."
                    } else {
                        "Isso vai apagar todas as outras contas, convites e vínculos no Firestore, mantendo sua conta Admin intacta."
                    },
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeAllConfirm = false
                        onWipeAllTestAccounts(alsoCleanAdminData)
                    }
                ) {
                    Text("Sim, Limpar Tudo", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeAllConfirm = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    // Confirm Single Account Delete Dialog
    pendingDeleteTrainer?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTrainer = null },
            containerColor = GraphiteElevated,
            title = { Text("Excluir Conta?", color = TextPrimary) },
            text = {
                Text(
                    text = "Remover ${target.displayName.ifBlank { target.email ?: target.id }} e todos os dados (alunos, treinos e convites) dessa conta no banco?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uid = target.id
                        pendingDeleteTrainer = null
                        onDeleteAccount(uid)
                    }
                ) {
                    Text("Excluir", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrainer = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    // Edit VIP Courtesy Note Dialog
    vipNoteTrainer?.let { target ->
        AlertDialog(
            onDismissRequest = { vipNoteTrainer = null },
            containerColor = GraphiteElevated,
            title = { Text("Cortesia Sem Plano (VIP)", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Defina um motivo/observação para liberar ${target.displayName} sem plano (${formatBrlCents(billingConfig.monthlyPriceCents)} isento):",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    ObsidianTextField(
                        value = vipNoteDraft,
                        onValueChange = { vipNoteDraft = it.take(160) },
                        label = "Observação",
                        placeholder = "Ex: Parceiro fundador / Amigo",
                        tag = "admin_vip_note_input"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uid = target.id
                        val note = vipNoteDraft.trim()
                        vipNoteTrainer = null
                        onSetTrainerFreeAccess(uid, true, note)
                    }
                ) {
                    Text("Liberar VIP", color = EmeraldActive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vipNoteTrainer = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminStatTile(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
            color = LightGold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
