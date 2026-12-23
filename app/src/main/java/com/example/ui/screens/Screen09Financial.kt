package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BillingConfig
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.PixKeyType
import com.example.data.PlanTier
import com.example.data.Student
import com.example.data.TrainerAccessStatus
import com.example.data.TrainerProfile
import com.example.ui.components.AuraTopBar
import com.example.ui.components.GlassSegmentedSwitch
import com.example.ui.components.GoldFlowButton
import com.example.ui.components.GoldVolumeBarChart
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.PulsatingStatusPill
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.formatBrlCents
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MetricXlStyle
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import com.example.util.PixPayloadGenerator
import com.example.util.PixQrCodeCard
import java.util.Calendar

/**
 * Tela 09 — /coach/financial (Financeiro & Chave Pix do Personal)
 * - Configuração da Chave Pix própria do Personal Trainer (CPF/CNPJ/E-mail/Telefone/Aleatória)
 * - Definição de preço fixo padrão ou mensalidade personalizada por aluno
 * - Geração de código Pix Copia e Cola (BR Code EMVCo com CRC-16) para cobrança direta
 * - Gestão completa de mensalidades (Pago / Pendente / Em Atraso) com gráficos dinâmicos
 */
@Composable
fun Screen09Financial(
    profile: TrainerProfile?,
    students: List<Student>,
    payments: List<PaymentRecord>,
    onSavePixConfig: (pixKey: String, pixKeyType: PixKeyType, recipientName: String, defaultMonthlyFeeCents: Long) -> Unit,
    onApplyFixedFeeToAll: (monthlyFeeCents: Long, studentIds: List<String>) -> Unit,
    onAddPayment: (PaymentRecord) -> Unit,
    onMarkPaymentStatus: (PaymentRecord, PaymentStatus) -> Unit,
    onDeletePayment: (String) -> Unit = {},
    billingConfig: BillingConfig = BillingConfig(),
    accessStatus: TrainerAccessStatus? = null,
    onOpenSubscriptionPlan: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var filterIndex by remember { mutableIntStateOf(0) }
    var showNewChargeDialog by remember { mutableStateOf(false) }
    var pixChargeDialogPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var pendingDeletePayment by remember { mutableStateOf<PaymentRecord?>(null) }

    // Personal's own Pix Key & Fixed Price State
    var selectedPixType by remember(profile?.pixKeyType) {
        mutableStateOf(PixKeyType.fromRaw(profile?.pixKeyType))
    }
    var pixKeyInput by remember(profile?.pixKey) {
        mutableStateOf(profile?.pixKey.orEmpty())
    }
    var recipientNameInput by remember(profile?.pixRecipientName, profile?.displayName) {
        mutableStateOf(profile?.pixRecipientName?.ifBlank { profile.displayName } ?: "")
    }
    var defaultFeeReais by remember(profile?.defaultMonthlyFeeCents) {
        val cents = profile?.defaultMonthlyFeeCents ?: 35000L
        mutableStateOf("%.0f".format(cents / 100.0))
    }

    val paidCents = payments.filter { it.status == PaymentStatus.PAID.name }.sumOf { it.amountCents }
    val pendingCents = payments.filter { it.status == PaymentStatus.PENDING.name }.sumOf { it.amountCents }
    val overdueCents = payments.filter { it.status == PaymentStatus.OVERDUE.name }.sumOf { it.amountCents }
    val expectedMonthlyCents = students.sumOf { it.monthlyFeeCents }

    val filteredPayments = when (filterIndex) {
        1 -> payments.filter { it.status == PaymentStatus.PAID.name }
        2 -> payments.filter { it.status == PaymentStatus.PENDING.name }
        3 -> payments.filter { it.status == PaymentStatus.OVERDUE.name }
        else -> payments
    }

    // Dynamic last-5-months revenue calculation using real Firestore payment timestamps
    val revenueBars = remember(payments) {
        val monthNames = arrayOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")
        val nowCal = Calendar.getInstance()
        val paidPayments = payments.filter { it.status == PaymentStatus.PAID.name }
        (4 downTo 0).map { offset ->
            val targetCal = (nowCal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
            val targetYear = targetCal.get(Calendar.YEAR)
            val targetMonth = targetCal.get(Calendar.MONTH)
            val monthSumCents = paidPayments.sumOf { pay ->
                val ts = pay.updatedAt ?: pay.createdAt
                if (ts != null) {
                    val pCal = Calendar.getInstance().apply { time = ts.toDate() }
                    if (pCal.get(Calendar.YEAR) == targetYear && pCal.get(Calendar.MONTH) == targetMonth) {
                        pay.amountCents
                    } else 0L
                } else if (offset == 0) {
                    pay.amountCents
                } else 0L
            }
            monthNames[targetMonth] to (monthSumCents / 100f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AuraTopBar(
                    title = "Financeiro & Pix",
                    subtitle = "Recebimentos do Personal"
                )
            }

            // Personal Trainer's Own App Subscription / Plan Status Card
            if (accessStatus != null) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("financial_plan_status_card"),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        borderBrush = if (accessStatus.hasFullAccess) SpecularRimBrush else VipGoldBorderBrush,
                        contentPadding = PaddingValues(16.dp),
                        onClick = {
                            HapticFeedback.tap(context)
                            onOpenSubscriptionPlan()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SEU PLANO NO APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            PulsatingStatusPill(
                                label = accessStatus.badgeLabel,
                                isPositive = accessStatus.hasFullAccess
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = accessStatus.summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (billingConfig.billingEnabled) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Toque para gerenciar assinatura automática Asaas (${formatBrlCents(billingConfig.monthlyPriceCents)}/mês).",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChampagneGold
                            )
                        }
                    }
                }
            }

            // Summary KPI Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(0),
                    cornerRadius = 24.dp,
                    fillColor = GlassLow,
                    borderBrush = VipGoldBorderBrush,
                    specularSheen = true,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("RECEBIDO VIA PIX", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        PulsatingStatusPill(
                            label = if (profile?.pixKey.isNullOrBlank()) "CONFIGURE SEU PIX" else "PIX ATIVO",
                            isPositive = !profile?.pixKey.isNullOrBlank()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = formatBrlCents(paidCents),
                        style = MetricXlStyle,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Previsto/mês: ${formatBrlCents(expectedMonthlyCents)} • Pendente: ${formatBrlCents(pendingCents)} • Atraso: ${formatBrlCents(overdueCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    GoldFlowButton(
                        text = "+ Nova Cobrança Pix para Aluno",
                        icon = Icons.Filled.Add,
                        onClick = { showNewChargeDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "financial_add_charge_button"
                    )
                }
            }

            // Personal Trainer's Own Pix Key & Fixed Default Fee Config Card
            item {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("SUA CHAVE PIX & PREÇO PADRÃO", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        VipGoldBadge(label = "DIRETO NA SUA CONTA")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cadastre sua chave Pix para gerar códigos Copia e Cola reais nas mensalidades. Defina um preço fixo ou personalize por aluno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    // Pix Key Type Selector Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PixKeyType.entries) { keyType ->
                            val selected = keyType == selectedPixType
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) ImperialGold.copy(alpha = 0.22f) else GlassMedium)
                                    .border(
                                        1.dp,
                                        if (selected) VipGoldBorderBrush else SpecularRimBrush,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        HapticFeedback.tap(context)
                                        selectedPixType = keyType
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = keyType.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ChampagneGold else TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    ObsidianTextField(
                        value = pixKeyInput,
                        onValueChange = { pixKeyInput = it },
                        label = "Sua Chave Pix (${selectedPixType.label})",
                        placeholder = when (selectedPixType) {
                            PixKeyType.CPF -> "000.000.000-00"
                            PixKeyType.CNPJ -> "00.000.000/0001-00"
                            PixKeyType.EMAIL -> "personal@email.com"
                            PixKeyType.TELEFONE -> "+5511999999999"
                            PixKeyType.ALEATORIA -> "Chave aleatória EVP"
                        },
                        leadingIcon = Icons.Filled.Key,
                        tag = "financial_pix_key_input"
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ObsidianTextField(
                            value = recipientNameInput,
                            onValueChange = { recipientNameInput = it },
                            label = "Nome do Recebedor",
                            placeholder = "Seu nome ou estúdio",
                            leadingIcon = Icons.Filled.Person,
                            modifier = Modifier.weight(1.3f),
                            tag = "financial_pix_recipient_input"
                        )
                        ObsidianTextField(
                            value = defaultFeeReais,
                            onValueChange = { defaultFeeReais = it.filter { c -> c.isDigit() || c == '.' } },
                            label = "Preço Fixo (R$)",
                            placeholder = "350",
                            leadingIcon = Icons.Filled.AttachMoney,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.9f),
                            tag = "financial_fixed_fee_input"
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GoldFlowButton(
                        text = "Salvar Chave Pix & Preço Padrão",
                        icon = Icons.Filled.Save,
                        enabled = pixKeyInput.isNotBlank() || defaultFeeReais.isNotBlank(),
                        onClick = {
                            HapticFeedback.setComplete(context)
                            val feeCents = ((defaultFeeReais.toDoubleOrNull() ?: 350.0) * 100).toLong().coerceAtLeast(0L)
                            onSavePixConfig(
                                pixKeyInput.trim(),
                                selectedPixType,
                                recipientNameInput.trim().ifBlank { profile?.displayName ?: "Personal Trainer" },
                                feeCents
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "financial_save_pix_button"
                    )

                    if (students.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LiquidGlassButton(
                            text = "Aplicar Preço Fixo (R$ ${defaultFeeReais.ifBlank { "350" }}) a Todos os Alunos",
                            icon = Icons.Filled.CheckCircle,
                            onClick = {
                                HapticFeedback.tap(context)
                                val feeCents = ((defaultFeeReais.toDoubleOrNull() ?: 350.0) * 100).toLong().coerceAtLeast(0L)
                                onApplyFixedFeeToAll(feeCents, students.map { it.id })
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "financial_apply_fixed_fee_all"
                        )
                    }
                }
            }

            // Revenue Bar Chart
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleEntrance(2),
                    cornerRadius = 22.dp,
                    fillColor = GlassLow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text("RECEITA MENSAL DE CONSULTORIA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (paidCents == 0L) "R$ 0,00 recebidos neste mês" else "${formatBrlCents(paidCents)} confirmados via Pix",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(14.dp))
                    GoldVolumeBarChart(bars = revenueBars, height = 132.dp)
                    if (paidCents == 0L) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Sua receita começa zerada. Assim que confirmar um pagamento Pix abaixo, o gráfico e o saldo atualizam em tempo real.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Payment Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MENSALIDADES & COBRANÇAS (${filteredPayments.size})", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    GlassSegmentedSwitch(
                        options = listOf("Todos", "Pagos", "Pendentes", "Atraso"),
                        selectedIndex = filterIndex,
                        onSelect = {
                            HapticFeedback.tap(context)
                            filterIndex = it
                        },
                        modifier = Modifier.testTag("financial_filter_switch")
                    )
                }
            }

            if (filteredPayments.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = ChampagneGold)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Nenhuma mensalidade neste filtro", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = "Cadastre um aluno ou clique em \"+ Nova Cobrança Pix\" para acompanhar e cobrar via Pix.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredPayments, key = { it.id }) { pay ->
                    val status = PaymentStatus.fromRaw(pay.status)
                    val badgeColor = when (status) {
                        PaymentStatus.PAID -> EmeraldActive
                        PaymentStatus.PENDING -> AmberWarning
                        PaymentStatus.OVERDUE -> CrimsonAlert
                    }
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(3),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.studentName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = "Vencimento: ${pay.dueDateLabel} • ${formatBrlCents(pay.amountCents)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .clickable {
                                        val next = when (status) {
                                            PaymentStatus.PENDING -> PaymentStatus.PAID
                                            PaymentStatus.OVERDUE -> PaymentStatus.PAID
                                            PaymentStatus.PAID -> PaymentStatus.PENDING
                                        }
                                        HapticFeedback.setComplete(context)
                                        onMarkPaymentStatus(pay, next)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(status.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = badgeColor)
                            }
                            IconButton(
                                onClick = {
                                    HapticFeedback.tap(context)
                                    pendingDeletePayment = pay
                                },
                                modifier = Modifier.testTag("payment_delete_${pay.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remover cobrança",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (status != PaymentStatus.PAID) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassButton(
                                    text = "Gerar Pix",
                                    icon = Icons.Filled.QrCode2,
                                    onClick = {
                                        HapticFeedback.tap(context)
                                        pixChargeDialogPayment = pay
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "payment_generate_pix_${pay.id}"
                                )
                                if (status == PaymentStatus.PENDING) {
                                    LiquidGlassButton(
                                        text = "Atrasado",
                                        icon = Icons.Filled.Warning,
                                        onClick = {
                                            HapticFeedback.tap(context)
                                            onMarkPaymentStatus(pay, PaymentStatus.OVERDUE)
                                        },
                                        modifier = Modifier.weight(1f),
                                        tag = "payment_mark_overdue_${pay.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeletePayment?.let { payToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeletePayment = null },
            containerColor = GraphiteElevated,
            titleContentColor = TextPrimary,
            title = { Text("Remover Cobrança?") },
            text = {
                Text(
                    "Remover o lançamento de ${payToDelete.studentName} (${formatBrlCents(payToDelete.amountCents)}) do histórico financeiro?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePayment(payToDelete.id)
                        pendingDeletePayment = null
                    }
                ) {
                    Text("Remover", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePayment = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showNewChargeDialog) {
        NewPaymentChargeDialog(
            students = students,
            defaultFeeCents = profile?.defaultMonthlyFeeCents ?: 35000L,
            onDismiss = { showNewChargeDialog = false },
            onCreate = { payment ->
                onAddPayment(payment)
                showNewChargeDialog = false
            }
        )
    }

    pixChargeDialogPayment?.let { payment ->
        val activePixKey = pixKeyInput.trim().ifBlank { profile?.pixKey.orEmpty() }
        val activeRecipient = recipientNameInput.trim().ifBlank { profile?.pixRecipientName ?: profile?.displayName ?: "Personal Trainer" }
        val brCode = remember(payment, activePixKey, activeRecipient) {
            PixPayloadGenerator.generateBrCode(
                pixKey = activePixKey,
                recipientName = activeRecipient,
                amountCents = payment.amountCents,
                txId = "PP${payment.id.take(10).uppercase()}"
            )
        }
        var copiedCode by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { pixChargeDialogPayment = null },
            containerColor = GraphiteElevated,
            titleContentColor = TextPrimary,
            title = { Text("Cobrança Pix — ${payment.studentName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (activePixKey.isBlank()) {
                        Text(
                            text = "Cadastre primeiro a sua Chave Pix no card acima para gerar o QR Code e código Pix Copia e Cola automaticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning
                        )
                    } else {
                        Text(
                            text = "Valor: ${formatBrlCents(payment.amountCents)} • Chave: $activePixKey",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PixQrCodeCard(
                            payload = brCode,
                            size = 196.dp,
                            modifier = Modifier.testTag("financial_pix_qr_code")
                        )
                        Text(
                            text = "Aponte a câmera do app do banco ou use o Pix Copia e Cola abaixo:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassMedium)
                                .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = brCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        if (copiedCode) {
                            Text("Pix Copia e Cola copiado!", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                text = "Copiar",
                                icon = Icons.Filled.ContentCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(brCode))
                                    HapticFeedback.setComplete(context)
                                    copiedCode = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassButton(
                                text = "Enviar",
                                icon = Icons.Filled.Share,
                                onClick = {
                                    val msg = "Olá ${payment.studentName}! Segue o Pix Copia e Cola da sua mensalidade (${formatBrlCents(payment.amountCents)}):\n\n$brCode"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Enviar cobrança Pix"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onMarkPaymentStatus(payment, PaymentStatus.PAID)
                        pixChargeDialogPayment = null
                    }
                ) {
                    Text("Marcar como Pago", color = EmeraldActive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pixChargeDialogPayment = null }) {
                    Text("Fechar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun NewPaymentChargeDialog(
    students: List<Student>,
    defaultFeeCents: Long,
    onDismiss: () -> Unit,
    onCreate: (PaymentRecord) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var studentName by remember { mutableStateOf(selectedStudent?.fullName.orEmpty()) }
    var amountText by remember {
        val initialCents = selectedStudent?.monthlyFeeCents?.takeIf { it > 0L } ?: defaultFeeCents
        mutableStateOf("%.0f".format(initialCents / 100.0))
    }
    var dueDate by remember { mutableStateOf("Dia 05") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        titleContentColor = TextPrimary,
        title = { Text("Nova Cobrança de Mensalidade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (students.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(students, key = { it.id }) { st ->
                            val active = selectedStudent?.id == st.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) ImperialGold.copy(alpha = 0.22f) else GlassMedium)
                                    .border(1.dp, if (active) VipGoldBorderBrush else SpecularRimBrush, RoundedCornerShape(999.dp))
                                    .clickable {
                                        selectedStudent = st
                                        studentName = st.fullName
                                        val fee = st.monthlyFeeCents.takeIf { it > 0L } ?: defaultFeeCents
                                        amountText = "%.0f".format(fee / 100.0)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(st.fullName, style = MaterialTheme.typography.labelSmall, color = if (active) ChampagneGold else TextSecondary)
                            }
                        }
                    }
                }
                ObsidianTextField(value = studentName, onValueChange = { studentName = it }, label = "Aluno", placeholder = "Nome do aluno")
                ObsidianTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "Valor da Consultoria (R$)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                ObsidianTextField(value = dueDate, onValueChange = { dueDate = it }, label = "Vencimento", placeholder = "Ex: 05/12/2026")
            }
        },
        confirmButton = {
            TextButton(
                enabled = studentName.isNotBlank(),
                onClick = {
                    val cents = ((amountText.toDoubleOrNull() ?: (defaultFeeCents / 100.0)) * 100).toLong().coerceAtLeast(0L)
                    onCreate(
                        PaymentRecord(
                            studentName = studentName.trim(),
                            studentId = selectedStudent?.id.orEmpty(),
                            planTier = PlanTier.GOLD.name,
                            amountCents = cents,
                            dueDateLabel = dueDate.trim().ifBlank { "Dia 05" },
                            status = PaymentStatus.PENDING.name
                        )
                    )
                }
            ) {
                Text("Criar Cobrança", color = ChampagneGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
