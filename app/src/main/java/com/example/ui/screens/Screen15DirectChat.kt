package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DirectChatMessage
import com.example.data.Student
import com.example.data.TrainerProfile
import com.example.ui.components.AuraEmptyStateCard
import com.example.ui.components.AuraProfileAvatar
import com.example.ui.components.AuraTopBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.VipGoldBadge
import com.example.ui.components.appleEntrance
import com.example.ui.components.appleSpringPress
import com.example.ui.components.decodeAvatarBytes
import com.example.ui.components.encodeUriToEvolutionPhotoData
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tela 15A — Caixa de Entrada de Chat Direto do Personal Trainer
 * Lista todos os alunos ordenados por mensagens não lidas e atividade mais recente.
 */
@Composable
fun Screen15CoachChatInbox(
    students: List<Student>,
    allMessages: List<DirectChatMessage>,
    onOpenStudentChat: (studentId: String) -> Unit,
    onOpenNewStudent: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }
    val dateFormat = remember { SimpleDateFormat("dd/MM", Locale("pt", "BR")) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val messagesByStudent = remember(allMessages) {
        allMessages.groupBy { it.studentId }
    }
    val totalUnread = remember(allMessages) {
        allMessages.count { it.senderRole == "STUDENT" && !it.readByTrainer }
    }
    val sortedStudents = remember(students, messagesByStudent) {
        students.sortedWith(
            compareByDescending<Student> { st ->
                messagesByStudent[st.id].orEmpty().count { it.senderRole == "STUDENT" && !it.readByTrainer } > 0
            }.thenByDescending { st ->
                messagesByStudent[st.id].orEmpty().maxOfOrNull { it.createdAt?.seconds ?: 0L } ?: 0L
            }.thenBy { it.fullName.lowercase() }
        )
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
                title = "Chat Direto",
                subtitle = if (totalUnread > 0) "$totalUnread mensagens não lidas" else "Conversas privadas com alunos",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleEntrance(0),
                        cornerRadius = 18.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Canal privado por aluno — tire dúvidas de execução e dieta sem misturar no WhatsApp.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (totalUnread > 0) {
                                Spacer(Modifier.width(8.dp))
                                VipGoldBadge(label = "$totalUnread NOVAS")
                            }
                        }
                    }
                }

                if (sortedStudents.isEmpty()) {
                    item {
                        AuraEmptyStateCard(
                            icon = Icons.Filled.PersonAdd,
                            title = "Nenhum aluno conectado ainda",
                            description = "Assim que seu primeiro aluno aceitar seu link exclusivo, o chat direto em tempo real ficará liberado aqui.",
                            ctaText = "Gerar Link de Convite",
                            onCtaClick = onOpenNewStudent
                        )
                    }
                } else {
                    items(sortedStudents, key = { it.id }) { student ->
                        val thread = messagesByStudent[student.id].orEmpty()
                        val latest = thread.maxByOrNull { it.createdAt?.seconds ?: 0L }
                        val unreadCount = thread.count { it.senderRole == "STUDENT" && !it.readByTrainer }
                        val timeLabel = latest?.createdAt?.toDate()?.let { date ->
                            val dayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
                            if (dayStr == todayKey) timeFormat.format(date) else dateFormat.format(date)
                        }.orEmpty()
                        val previewText = when {
                            latest == null -> "Toque para iniciar conversa direta com ${student.fullName.substringBefore(" ")}"
                            latest.photoData.isNotBlank() && latest.text.isBlank() ->
                                if (latest.senderRole == "TRAINER") "Você enviou uma foto 📷" else "📷 Foto enviada"
                            latest.photoData.isNotBlank() ->
                                (if (latest.senderRole == "TRAINER") "Você: 📷 " else "📷 ") + latest.text
                            latest.senderRole == "TRAINER" -> "Você: ${latest.text}"
                            else -> latest.text
                        }

                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleEntrance(1)
                                .testTag("chat_inbox_row_${student.id}"),
                            cornerRadius = 20.dp,
                            fillColor = if (unreadCount > 0) ImperialGold.copy(alpha = 0.09f) else GlassLow,
                            borderBrush = if (unreadCount > 0) VipGoldBorderBrush else SpecularRimBrush,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                HapticFeedback.tap(context)
                                onOpenStudentChat(student.id)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AuraProfileAvatar(
                                    photoData = student.photoData,
                                    displayName = student.fullName,
                                    size = 50.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = student.fullName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (timeLabel.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = timeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unreadCount > 0) ChampagneGold else TextSecondary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = previewText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (unreadCount > 0) TextPrimary else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (unreadCount > 0) {
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(ImperialGold),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = OnPrimaryObsidian
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tela 15B — Conversa Direta 1-para-1 em Tempo Real (Personal <-> Aluno)
 * Suporta envio instantâneo de texto, anexo de fotos (execução/refeição via Photo Picker sem permissão),
 * respostas rápidas de academia, zoom de foto em tela cheia e recibos de leitura (✓✓).
 */
@Composable
fun Screen15DirectChatThread(
    isStudentPerspective: Boolean,
    trainerProfile: TrainerProfile?,
    student: Student?,
    messages: List<DirectChatMessage>,
    onSendMessage: (text: String, photoData: String) -> Unit,
    onMarkMessagesRead: (List<String>) -> Unit,
    onBack: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }

    var draftText by remember { mutableStateOf("") }
    var pendingPhotoData by remember { mutableStateOf("") }
    var encodingPhoto by remember { mutableStateOf(false) }
    var zoomPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }

    val myRole = if (isStudentPerspective) "STUDENT" else "TRAINER"
    val peerName = if (isStudentPerspective) {
        trainerProfile?.displayName?.ifBlank { "Seu Personal Trainer" } ?: "Seu Personal Trainer"
    } else {
        student?.fullName?.ifBlank { "Aluno" } ?: "Aluno"
    }
    val peerSubtitle = if (isStudentPerspective) {
        trainerProfile?.specialty?.ifBlank { "Personal Trainer • Canal Direto" } ?: "Personal Trainer • Canal Direto"
    } else {
        student?.let { "${it.goal} • ${it.weeklyFrequency}x/sem" } ?: "Aluno Conectado"
    }
    val peerPhoto = if (isStudentPerspective) trainerProfile?.photoData else student?.photoData

    val sortedMessages = remember(messages) {
        messages.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    // Automatically mark incoming messages as read while thread is open
    LaunchedEffect(sortedMessages, myRole) {
        val unreadIncomingIds = sortedMessages.filter { msg ->
            if (myRole == "STUDENT") msg.senderRole == "TRAINER" && !msg.readByStudent
            else msg.senderRole == "STUDENT" && !msg.readByTrainer
        }.map { it.id }.filter { it.isNotBlank() }

        if (unreadIncomingIds.isNotEmpty()) {
            onMarkMessagesRead(unreadIncomingIds)
        }
    }

    // Smooth auto-scroll to latest message
    LaunchedEffect(sortedMessages.size) {
        if (sortedMessages.isNotEmpty()) {
            listState.animateScrollToItem(sortedMessages.lastIndex)
        }
    }

    // Zero-permission Android Photo Picker for execution/meal photos
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                encodingPhoto = true
                val encoded = encodeUriToEvolutionPhotoData(context, uri)
                encodingPhoto = false
                if (encoded != null) {
                    HapticFeedback.setComplete(context)
                    pendingPhotoData = encoded
                }
            }
        }
    }

    val quickReplies = remember(isStudentPerspective) {
        if (isStudentPerspective) {
            listOf(
                "Dúvida na execução de um exercício",
                "Senti um leve desconforto hoje",
                "Concluí o treino! Posso subir a carga?",
                "Segue foto da minha refeição"
            )
        } else {
            listOf(
                "Boa execução! Pode manter a progressão",
                "Me manda uma foto da postura na próxima série",
                "Como você se sentiu no treino de hoje?",
                "Ajuste o descanso para 75s hoje"
            )
        }
    }

    val canSend = (draftText.trim().isNotEmpty() || pendingPhotoData.isNotBlank()) && !encodingPhoto && student != null

    val bottomInsetModifier = if (onBack != null) {
        Modifier.navigationBarsPadding().imePadding()
    } else {
        Modifier.imePadding()
    }

    ObsidianCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (onBack == null) contentPadding.calculateTopPadding() else 0.dp)
                .then(if (onBack != null) Modifier.statusBarsPadding() else Modifier)
                .then(bottomInsetModifier),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Luxury Glass Chat Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .background(GlassLow)
                    .border(width = 0.5.dp, brush = SpecularRimBrush, shape = RoundedCornerShape(0.dp))
                    .padding(horizontal = if (onBack != null) 8.dp else 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("direct_chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Fechar chat",
                            tint = TextPrimary
                        )
                    }
                }
                AuraProfileAvatar(
                    photoData = peerPhoto,
                    displayName = peerName,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldActive)
                        )
                    }
                    Text(
                        text = peerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VipGoldBadge(label = "DIRETO")
            }

            if (student == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp),
                        cornerRadius = 22.dp,
                        fillColor = GlassLow,
                        borderBrush = VipGoldBorderBrush,
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Chat Direto com seu Personal",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Conecte-se pelo convite exclusivo do seu Personal Trainer para conversar em tempo real aqui.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                return@ObsidianCanvasBackground
            }

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sortedMessages.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp)
                                .appleEntrance(0),
                            cornerRadius = 22.dp,
                            fillColor = GlassLow,
                            borderBrush = VipGoldBorderBrush,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forum,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (isStudentPerspective) {
                                        "Fale direto com ${peerName.substringBefore(" ")}"
                                    } else {
                                        "Inicie a conversa com ${peerName.substringBefore(" ")}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Envie mensagens ou fotos de execução e refeições em tempo real — tudo salvo com privacidade total.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(sortedMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderRole == myRole
                        val isReadByPeer = if (myRole == "STUDENT") msg.readByTrainer else msg.readByStudent
                        val formattedTime = msg.createdAt?.toDate()?.let { timeFormat.format(it) } ?: "Agora"
                        DirectChatBubble(
                            message = msg,
                            isMine = isMine,
                            isReadByPeer = isReadByPeer,
                            timeLabel = formattedTime,
                            onPhotoClick = { bytes -> zoomPhotoBytes = bytes }
                        )
                    }
                }
            }

            // Quick Replies Strip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickReplies) { chipText ->
                    val chipInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .appleSpringPress(chipInteraction)
                            .clip(RoundedCornerShape(999.dp))
                            .background(GlassMedium)
                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                            .clickable(interactionSource = chipInteraction, indication = null) {
                                HapticFeedback.tap(context)
                                draftText = chipText
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelSmall,
                            color = LightGold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Pending Photo Preview Bar
            AnimatedVisibility(
                visible = pendingPhotoData.isNotBlank() || encodingPhoto,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut()
            ) {
                val previewBytes = remember(pendingPhotoData) { decodeAvatarBytes(pendingPhotoData) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassMedium)
                        .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (encodingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = ImperialGold,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Otimizando foto para envio...", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                    } else if (previewBytes != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(previewBytes).crossfade(true).build(),
                            contentDescription = "Foto pronta para envio",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Foto anexada", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                            Text("Adicione uma legenda ou toque em enviar", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(
                            onClick = {
                                HapticFeedback.tap(context)
                                pendingPhotoData = ""
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remover foto", tint = TextSecondary)
                        }
                    }
                }
            }

            // Apple Glass Message Composer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = if (onBack == null) 98.dp else 12.dp
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(GraphiteElevated.copy(alpha = 0.94f))
                    .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(26.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        HapticFeedback.tap(context)
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("direct_chat_attach_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Anexar foto de execução ou refeição",
                        tint = ChampagneGold
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draftText.isEmpty()) {
                        Text(
                            text = "Mensagem para ${peerName.substringBefore(" ")}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 1000) draftText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(ChampagneGold),
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_chat_input")
                    )
                }

                val sendInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .appleSpringPress(sendInteraction)
                        .clip(CircleShape)
                        .background(
                            if (canSend) {
                                Brush.linearGradient(listOf(LightGold, ImperialGold))
                            } else {
                                SolidColor(GlassMedium)
                            }
                        )
                        .clickable(
                            enabled = canSend,
                            interactionSource = sendInteraction,
                            indication = null
                        ) {
                            HapticFeedback.setComplete(context)
                            val textToSend = draftText.trim()
                            val photoToSend = pendingPhotoData
                            draftText = ""
                            pendingPhotoData = ""
                            onSendMessage(textToSend, photoToSend)
                        }
                        .testTag("direct_chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensagem",
                        tint = if (canSend) OnPrimaryObsidian else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Full-screen Photo Lightbox Dialog
    if (zoomPhotoBytes != null) {
        Dialog(
            onDismissRequest = { zoomPhotoBytes = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { zoomPhotoBytes = null }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(zoomPhotoBytes).crossfade(true).build(),
                    contentDescription = "Foto ampliada do chat",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                )
                IconButton(
                    onClick = { zoomPhotoBytes = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GraphiteElevated.copy(alpha = 0.8f))
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar foto", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun DirectChatBubble(
    message: DirectChatMessage,
    isMine: Boolean,
    isReadByPeer: Boolean,
    timeLabel: String,
    onPhotoClick: (ByteArray) -> Unit
) {
    val context = LocalContext.current
    val photoBytes = remember(message.photoData) { decodeAvatarBytes(message.photoData) }

    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 92.dp, max = 300.dp)
                .clip(bubbleShape)
                .background(
                    brush = if (isMine) {
                        Brush.linearGradient(
                            listOf(
                                ImperialGold.copy(alpha = 0.24f),
                                ChampagneGold.copy(alpha = 0.14f)
                            )
                        )
                    } else {
                        SolidColor(GlassLow)
                    }
                )
                .border(
                    width = 1.dp,
                    brush = if (isMine) VipGoldBorderBrush else SpecularRimBrush,
                    shape = bubbleShape
                )
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isMine) {
                Text(
                    text = message.senderName.ifBlank { if (message.senderRole == "TRAINER") "Personal" else "Aluno" },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChampagneGold
                )
            }

            if (photoBytes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianCanvas)
                        .clickable {
                            HapticFeedback.tap(context)
                            onPhotoClick(photoBytes)
                        }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(photoBytes).crossfade(true).build(),
                        contentDescription = "Foto enviada no chat",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Ampliar", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }

            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isMine) LightGold.copy(alpha = 0.85f) else TextSecondary
                )
                if (isMine) {
                    Icon(
                        imageVector = if (isReadByPeer) Icons.Filled.DoneAll else Icons.Filled.Done,
                        contentDescription = if (isReadByPeer) "Lida" else "Enviada",
                        tint = if (isReadByPeer) EmeraldActive else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
