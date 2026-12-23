package com.example.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.AdminBillingRepository
import com.example.data.AppReleaseRepository
import com.example.data.AppUpdateStatus
import com.example.data.CloudVideoRepository
import com.example.data.PaymentStatus
import com.example.data.PersonalProRepository
import com.example.data.RoleMode
import com.example.data.evaluateTrainerAccess
import com.example.ui.components.AppUpdateCenterDialog
import com.example.ui.components.AppleDecelEasing
import com.example.ui.components.AppleMotionEasing
import com.example.ui.components.AuraGymLoadingScreen
import com.example.ui.components.FloatingLiquidBottomBar
import com.example.ui.components.NavTabItem
import com.example.ui.components.ObsidianCanvasBackground
import com.example.ui.components.TrainerSubscriptionDialog
import com.example.ui.components.TrainerSubscriptionPaywallScreen
import com.example.messaging.FcmTokenManager
import com.example.util.HapticFeedback
import com.example.util.PersonalProNotifications
import com.example.util.PushNotificationPayload
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.screens.Screen01Auth
import com.example.ui.screens.Screen02CoachDashboard
import com.example.ui.screens.Screen03StudentProfile
import com.example.ui.screens.Screen04WorkoutBuilder
import com.example.ui.screens.Screen05ActiveWorkout
import com.example.ui.screens.Screen06Evolution
import com.example.ui.screens.Screen07Copilot
import com.example.ui.screens.Screen08StudentWaiting
import com.example.ui.screens.Screen09Financial
import com.example.ui.screens.Screen10Notifications
import com.example.ui.screens.Screen11Invite
import com.example.ui.screens.Screen12NewStudentInvite
import com.example.ui.screens.Screen13StudentWelcome
import com.example.ui.screens.Screen14WorkoutSummary
import com.example.ui.screens.Screen15CoachChatInbox
import com.example.ui.screens.Screen15DirectChatThread
import com.example.ui.screens.Screen16MealPlanEditor
import com.example.ui.screens.Screen17CompletedWorkoutDetail
import com.example.ui.screens.Screen18AdminPanel
import com.example.ui.screens.ScreenWebPortal
import com.example.ui.screens.WebPortalMode
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.PersonalProViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Official 14-Screen Route Map for PERSONAL PRO
 */
object PersonalProRoutes {
    // [FLUXO GERAL & ONBOARDING]
    const val INVITE = "invite/{token}"                        // Tela 11 — /invite/[token]
    const val STUDENT_WELCOME = "student/welcome/{studentName}" // Tela 13 — /student/welcome

    // [PAINEL & GESTÃO DO PERSONAL TRAINER]
    const val COACH_DASHBOARD = "coach/dashboard"              // Tela 02 — /coach/dashboard
    const val COACH_STUDENT = "coach/student/{studentId}"      // Tela 03 — /coach/student/[id]
    const val COACH_WORKOUT_BUILDER = "coach/workout/builder?workoutId={workoutId}&studentId={studentId}&splitTab={splitTab}" // Tela 04 (pushed)
    const val COACH_WORKOUT_TAB = "coach/workout/tab"          // Tela 04 (aba fixa da barra inferior)
    const val COACH_FINANCIAL = "coach/financial"              // Tela 09 — /coach/financial
    const val COACH_NOTIFICATIONS = "coach/notifications"      // Tela 10 — /coach/notifications
    const val COACH_NEW_STUDENT = "coach/students/new"         // Tela 12 — /coach/students/new
    const val COACH_CHAT_INBOX = "coach/chat"                  // Tela 15A — Caixa de Entrada do Personal
    const val COACH_CHAT_THREAD = "coach/chat/{studentId}"     // Tela 15B — Conversa Direta com Aluno
    const val COACH_NUTRITION = "coach/nutrition/{studentId}"  // Tela 16 — Plano Alimentar & Metas de Macros

    // [ÁREA DO ALUNO & EXECUÇÃO DE TREINO]
    const val STUDENT_ACTIVE_WORKOUT = "student/workout/active" // Tela 05 — /student/workout/active
    const val STUDENT_EVOLUTION = "student/evolution"           // Tela 06 — /student/evolution
    const val STUDENT_CHAT = "student/chat"                     // Tela 15 — Chat Direto com Personal
    const val STUDENT_COPILOT = "student/copilot"               // Tela 07 — /student/copilot
    const val STUDENT_WAITING = "student/waiting"               // Tela 08 — /student/waiting
    const val STUDENT_SUMMARY = "student/workout/summary"       // Tela 14 — /student/workout/summary
    const val STUDENT_COMPLETED_WORKOUT = "student/workout/completed?logId={logId}&workoutId={workoutId}&splitTab={splitTab}" // Tela 17 — Treino Concluído (Push FCM)

    // [PORTAIS WEB SEPARADOS — SITE DO PERSONAL vs SITE DE CONVITE DO ALUNO]
    const val WEB_PERSONAL_SITE = "web/personal"
    const val WEB_STUDENT_SITE = "web/student/{coachCode}/{token}?trainer={trainer}"

    // [PAINEL ADMIN MASTER — EXCLUSIVO DO DONO DO APP]
    const val ADMIN_PANEL = "admin/panel"

    fun invite(token: String) = "invite/${token.ifBlank { "CONVITE-ALUNO" }}"
    fun studentWelcome(name: String) = "student/welcome/${name.ifBlank { "Atleta" }}"
    fun coachStudent(id: String) = "coach/student/$id"
    fun coachChatThread(studentId: String) = "coach/chat/$studentId"
    fun coachNutrition(studentId: String) = "coach/nutrition/$studentId"
    fun studentCompletedWorkout(
        logId: String? = null,
        workoutId: String? = null,
        splitTab: String? = null
    ): String {
        val params = buildList {
            if (!logId.isNullOrBlank()) add("logId=${Uri.encode(logId.trim())}")
            if (!workoutId.isNullOrBlank()) add("workoutId=${Uri.encode(workoutId.trim())}")
            if (!splitTab.isNullOrBlank()) add("splitTab=${Uri.encode(splitTab.trim().uppercase())}")
        }
        return if (params.isEmpty()) "student/workout/completed" else "student/workout/completed?${params.joinToString("&")}"
    }
    fun webStudentSite(coachCode: String, token: String, trainerName: String): String {
        return "web/student/${Uri.encode(coachCode.ifBlank { "PERSONAL" })}/${Uri.encode(token)}?trainer=${Uri.encode(trainerName.ifBlank { "Seu Personal Trainer" })}"
    }
    fun coachWorkoutBuilder(
        workoutId: String? = null,
        studentId: String? = null,
        splitTab: String? = null
    ): String {
        val params = buildList {
            if (!workoutId.isNullOrBlank()) add("workoutId=$workoutId")
            if (!studentId.isNullOrBlank()) add("studentId=$studentId")
            if (!splitTab.isNullOrBlank()) add("splitTab=${splitTab.uppercase()}")
        }
        return if (params.isEmpty()) "coach/workout/builder" else "coach/workout/builder?${params.joinToString("&")}"
    }
}

@Composable
fun PersonalProRoot(
    deepLinkInviteToken: String = "",
    onConsumeDeepLinkToken: () -> Unit = {},
    pendingPushPayload: PushNotificationPayload? = null,
    onConsumePushPayload: () -> Unit = {}
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    var requestedRole by remember { mutableStateOf(RoleMode.TRAINER) }
    var manualInviteToken by remember { mutableStateOf("") }
    var showPersonalSite by remember { mutableStateOf(false) }
    var showGuestUpdateDialog by remember { mutableStateOf(false) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    val effectiveInviteToken = deepLinkInviteToken.ifBlank { manualInviteToken }

    LaunchedEffect(Unit) {
        delay(1050L)
        showLaunchSplash = false
    }

    AnimatedContent(
        targetState = showLaunchSplash,
        transitionSpec = {
            (fadeIn(tween(420, easing = AppleDecelEasing)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(420, easing = AppleDecelEasing)
            )) togetherWith (fadeOut(tween(320, easing = AppleMotionEasing)) + scaleOut(
                targetScale = 1.04f,
                animationSpec = tween(320, easing = AppleMotionEasing)
            ))
        },
        label = "launchSplashTransition"
    ) { splashActive ->
        if (splashActive) {
            AuraGymLoadingScreen(playChime = true)
        } else if (user == null) {
            if (showPersonalSite) {
                ScreenWebPortal(
                    mode = WebPortalMode.PersonalSite,
                    onBack = { showPersonalSite = false },
                    onOpenAppUpdates = { showGuestUpdateDialog = true }
                )
                if (showGuestUpdateDialog) {
                    AppUpdateCenterDialog(
                        updateStatus = AppUpdateStatus(),
                        onCheckNow = {},
                        onDismiss = { showGuestUpdateDialog = false }
                    )
                }
            } else {
                // Tela 01 — /auth (Personal Trainer + entrada de Aluno com código/link de convite)
                Screen01Auth(
                    inviteLinkToken = effectiveInviteToken,
                    onManualInviteToken = { token ->
                        manualInviteToken = token
                    },
                    onOpenPersonalSite = { showPersonalSite = true },
                    onAuthSuccess = { role ->
                        requestedRole = role
                    }
                )
            }
        } else {
            key(user.uid) {
                PersonalProAuthenticatedApp(
                    currentUserId = user.uid,
                    defaultName = user.displayName ?: "Personal Trainer",
                    defaultEmail = user.email,
                    initialRole = requestedRole,
                    initialInviteToken = effectiveInviteToken,
                    onConsumeInviteToken = {
                        manualInviteToken = ""
                        onConsumeDeepLinkToken()
                    },
                    pendingPushPayload = pendingPushPayload,
                    onConsumePushPayload = onConsumePushPayload
                )
            }
        }
    }
}

@Composable
private fun PersonalProAuthenticatedApp(
    currentUserId: String,
    defaultName: String,
    defaultEmail: String?,
    initialRole: RoleMode,
    initialInviteToken: String,
    onConsumeInviteToken: () -> Unit,
    pendingPushPayload: PushNotificationPayload? = null,
    onConsumePushPayload: () -> Unit = {}
) {
    val viewModel: PersonalProViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PersonalProViewModel(
                    repository = PersonalProRepository(db),
                    currentUserId = currentUserId,
                    releaseRepository = AppReleaseRepository(db),
                    cloudVideoRepository = CloudVideoRepository(db),
                    adminBillingRepository = AdminBillingRepository(db),
                    currentUserEmail = defaultEmail
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firestoreDb = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    var fcmPushSynced by remember(currentUserId) {
        mutableStateOf(FcmTokenManager.isTokenSyncedForUser(context, currentUserId))
    }
    val handleSignOut: () -> Unit = {
        scope.launch {
            withContext(NonCancellable) {
                FcmTokenManager.unregisterCurrentToken(context, firestoreDb, currentUserId)
            }
            fcmPushSynced = false
            signOutUser(credentialManager, scope)
        }
    }

    val studentLinkState by viewModel.studentLinkState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val logsState by viewModel.workoutLogsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val mealPlansState by viewModel.mealPlansState.collectAsStateWithLifecycle()
    val mealPlanAiState by viewModel.mealPlanAiState.collectAsStateWithLifecycle()
    val allHabitsState by viewModel.allHabitsState.collectAsStateWithLifecycle()
    val todayHabitState by viewModel.todayHabitState.collectAsStateWithLifecycle()
    val inviteLookupState by viewModel.inviteLookupState.collectAsStateWithLifecycle()
    val pendingSummary by viewModel.pendingSummary.collectAsStateWithLifecycle()
    val aiSuggestionState by viewModel.aiSuggestionState.collectAsStateWithLifecycle()
    val copilotMessages by viewModel.copilotMessages.collectAsStateWithLifecycle()
    val copilotStreaming by viewModel.copilotStreaming.collectAsStateWithLifecycle()
    val coachBriefingState by viewModel.coachBriefingState.collectAsStateWithLifecycle()
    val studentClinicalInsightState by viewModel.studentClinicalInsightState.collectAsStateWithLifecycle()
    val evolutionInsightState by viewModel.evolutionInsightState.collectAsStateWithLifecycle()
    val recoveryInsightState by viewModel.recoveryInsightState.collectAsStateWithLifecycle()
    val physiqueVisionState by viewModel.physiqueVisionState.collectAsStateWithLifecycle()
    val appUpdateStatus by viewModel.appUpdateStatus.collectAsStateWithLifecycle()
    val billingConfig by viewModel.billingConfig.collectAsStateWithLifecycle()
    val adminTrainersState by viewModel.adminTrainersState.collectAsStateWithLifecycle()
    val adminBusy by viewModel.adminBusy.collectAsStateWithLifecycle()
    val asaasCheckoutLoading by viewModel.asaasCheckoutLoading.collectAsStateWithLifecycle()
    val asaasCheckoutError by viewModel.asaasCheckoutError.collectAsStateWithLifecycle()
    var showAppUpdateDialog by remember { mutableStateOf(false) }
    var showSubscriptionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        PersonalProNotifications.ensureChannels(context)
        viewModel.checkForAppUpdates(userInitiated = false)
    }

    LaunchedEffect(currentUserId, studentLinkState, initialInviteToken) {
        val linkUi = studentLinkState
        if (linkUi is UiState.Success && linkUi.data == null && initialInviteToken.isBlank()) {
            viewModel.ensureProfile(defaultName, defaultEmail, initialRole)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (studentLinkState is UiState.Loading || (profileState is UiState.Loading && initialInviteToken.isBlank())) {
        AuraGymLoadingScreen(statusHeadline = "SINCRONIZANDO STUDIO & FICHAS...")
        return
    }

    val studentLink = (studentLinkState as? UiState.Success)?.data
    val isExternalStudent = studentLink != null

    val profile = (profileState as? UiState.Success)?.data
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
    val activeStudent = if (isExternalStudent) {
        students.firstOrNull { it.id == studentLink?.studentId } ?: students.firstOrNull()
    } else {
        null
    }
    LaunchedEffect(activeStudent?.id) {
        viewModel.setActiveHabitStudentId(activeStudent?.id.orEmpty())
    }

    val workoutLogs = (logsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val assessments = (assessmentsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val chatMessages = (chatMessagesState as? UiState.Success)?.data.orEmpty()
    val mealPlans = (mealPlansState as? UiState.Success)?.data.orEmpty()
    val allHabits = (allHabitsState as? UiState.Success)?.data.orEmpty()
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.readFlag } }
    val unreadCoachChatCount = remember(chatMessages) {
        chatMessages.count { it.senderRole == "STUDENT" && !it.readByTrainer }
    }
    val unreadChatByStudent = remember(chatMessages) {
        chatMessages
            .filter { it.senderRole == "STUDENT" && !it.readByTrainer }
            .groupingBy { it.studentId }
            .eachCount()
    }
    val unreadStudentChatCount = remember(chatMessages, activeStudent?.id) {
        val stId = activeStudent?.id.orEmpty()
        if (stId.isBlank()) 0
        else chatMessages.count { it.studentId == stId && it.senderRole == "TRAINER" && !it.readByStudent }
    }
    val todayHabit = (todayHabitState as? UiState.Success)?.data

    val pendingStudentPayment = remember(payments, activeStudent?.id) {
        val stId = activeStudent?.id.orEmpty()
        if (stId.isBlank()) null
        else payments.firstOrNull {
            it.studentId == stId &&
                (it.status == PaymentStatus.PENDING.name || it.status == PaymentStatus.OVERDUE.name)
        }
    }

    val activeRole = if (isExternalStudent) RoleMode.STUDENT else RoleMode.TRAINER
    val isStudentMode = isExternalStudent
    val trainerAccessStatus = remember(profile, billingConfig, defaultEmail) {
        evaluateTrainerAccess(profile, billingConfig, defaultEmail)
    }

    // Paywall activates ONLY when SuperAdmin turns on Asaas billing AND trainer is not VIP/Active/Trial
    if (!isStudentMode && !viewModel.isSuperAdmin && trainerAccessStatus.isBillingRequiredNow) {
        TrainerSubscriptionPaywallScreen(
            billingConfig = billingConfig,
            accessStatus = trainerAccessStatus,
            isLoadingCheckout = asaasCheckoutLoading,
            checkoutError = asaasCheckoutError,
            onStartAsaasCheckout = { cpf, type, onUrl ->
                viewModel.startAsaasCheckout(cpf, type, onUrl)
            },
            onSignOut = handleSignOut
        )
        return
    }

    // Auto-heal any trainer account whose profile still had roleMode = "STUDENT" from earlier testing
    LaunchedEffect(isExternalStudent, profile?.roleMode) {
        if (!isExternalStudent && profile?.roleMode == RoleMode.STUDENT.name) {
            viewModel.switchRoleMode(RoleMode.TRAINER)
        }
    }

    // Keep this device's FCM registration token synced in Firestore for background push notifications
    LaunchedEffect(currentUserId, activeRole) {
        FcmTokenManager.syncTokenToFirestore(
            context = context,
            db = firestoreDb,
            userId = currentUserId,
            roleMode = activeRole
        ).onSuccess {
            fcmPushSynced = true
        }
    }

    // Real-time Android OS Notifications for Personal Trainer (new student activity, completed workouts, assessments)
    val seenCoachNotifIds = remember(currentUserId) { mutableSetOf<String>() }
    var coachNotifsInitialized by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(notifications, isStudentMode) {
        if (isStudentMode) return@LaunchedEffect
        if (!coachNotifsInitialized) {
            seenCoachNotifIds.addAll(notifications.map { it.id })
            coachNotifsInitialized = true
            return@LaunchedEffect
        }
        val brandNewUnread = notifications.filter { !it.readFlag && it.id !in seenCoachNotifIds }
        brandNewUnread.forEach { n ->
            seenCoachNotifIds.add(n.id)
            PersonalProNotifications.showSystemNotification(
                context = context,
                channelId = PersonalProNotifications.CHANNEL_TRAINER,
                notificationId = n.id.hashCode(),
                title = "${n.title} • ${n.studentName}",
                body = n.body,
                route = PersonalProRoutes.COACH_NOTIFICATIONS
            )
        }
    }

    // Real-time Android OS Notifications for Student when Personal Trainer releases a new workout!
    val seenReleasedWorkoutIds = remember(currentUserId, activeStudent?.id) { mutableSetOf<String>() }
    var studentWorkoutsInitialized by remember(currentUserId, activeStudent?.id) { mutableStateOf(false) }
    LaunchedEffect(workouts, isStudentMode, activeStudent?.id) {
        if (!isStudentMode || activeStudent == null) return@LaunchedEffect
        val releasedForMe = workouts.filter { !it.templateFlag && it.released && it.studentId == activeStudent.id }
        if (!studentWorkoutsInitialized) {
            seenReleasedWorkoutIds.addAll(releasedForMe.map { it.id })
            studentWorkoutsInitialized = true
            return@LaunchedEffect
        }
        val newlyReleased = releasedForMe.filter { it.id !in seenReleasedWorkoutIds }
        newlyReleased.forEach { wk ->
            seenReleasedWorkoutIds.add(wk.id)
            PersonalProNotifications.showSystemNotification(
                context = context,
                channelId = PersonalProNotifications.CHANNEL_STUDENT,
                notificationId = wk.id.hashCode(),
                title = "Novo Treino Liberado! • Ficha ${wk.splitTab}",
                body = "Seu Personal liberou ${wk.title} (${wk.muscleGroup}). Abra o PERSONAL PRO para conferir!",
                route = PersonalProRoutes.STUDENT_ACTIVE_WORKOUT,
                notificationType = "WORKOUT_RELEASED",
                workoutId = wk.id,
                studentId = activeStudent.id,
                splitTab = wk.splitTab
            )
        }
    }

    // Real-time Android OS Notifications for Student when Personal Trainer sends a Direct Chat message!
    val seenStudentChatIds = remember(currentUserId, activeStudent?.id) { mutableSetOf<String>() }
    var studentChatInitialized by remember(currentUserId, activeStudent?.id) { mutableStateOf(false) }
    LaunchedEffect(chatMessages, isStudentMode, activeStudent?.id) {
        if (!isStudentMode || activeStudent == null) return@LaunchedEffect
        val incomingFromCoach = chatMessages.filter {
            it.studentId == activeStudent.id && it.senderRole == "TRAINER" && !it.readByStudent
        }
        if (!studentChatInitialized) {
            seenStudentChatIds.addAll(incomingFromCoach.map { it.id })
            studentChatInitialized = true
            return@LaunchedEffect
        }
        val brandNew = incomingFromCoach.filter { it.id !in seenStudentChatIds }
        brandNew.forEach { msg ->
            seenStudentChatIds.add(msg.id)
            val previewBody = when {
                msg.text.isNotBlank() && msg.photoData.isNotBlank() -> "📷 ${msg.text}"
                msg.photoData.isNotBlank() -> "📷 Enviou uma foto no Chat Direto"
                else -> msg.text
            }
            PersonalProNotifications.showSystemNotification(
                context = context,
                channelId = PersonalProNotifications.CHANNEL_STUDENT,
                notificationId = msg.id.hashCode(),
                title = "Mensagem de ${msg.senderName.ifBlank { "Seu Personal" }}",
                body = previewBody,
                route = PersonalProRoutes.STUDENT_CHAT,
                notificationType = "DIRECT_MESSAGE_STUDENT",
                studentId = activeStudent.id
            )
        }
    }

    // Real-time Android OS Notifications for Student when Personal Trainer releases/updates a Meal Plan!
    val seenMealPlanStamp = remember(currentUserId, activeStudent?.id) { mutableMapOf<String, Long>() }
    var studentMealPlanInitialized by remember(currentUserId, activeStudent?.id) { mutableStateOf(false) }
    LaunchedEffect(mealPlans, isStudentMode, activeStudent?.id) {
        if (!isStudentMode || activeStudent == null) return@LaunchedEffect
        val releasedPlan = mealPlans.firstOrNull { it.released && it.studentId == activeStudent.id }
        val stamp = releasedPlan?.updatedAt?.seconds ?: releasedPlan?.createdAt?.seconds ?: 0L
        if (!studentMealPlanInitialized) {
            if (releasedPlan != null) seenMealPlanStamp[releasedPlan.id] = stamp
            studentMealPlanInitialized = true
            return@LaunchedEffect
        }
        if (releasedPlan != null) {
            val prevStamp = seenMealPlanStamp[releasedPlan.id]
            if (prevStamp == null || stamp > prevStamp) {
                seenMealPlanStamp[releasedPlan.id] = stamp
                PersonalProNotifications.showSystemNotification(
                    context = context,
                    channelId = PersonalProNotifications.CHANNEL_STUDENT,
                    notificationId = ("meal_${releasedPlan.id}").hashCode(),
                    title = "Plano Alimentar Liberado!",
                    body = "${releasedPlan.title} (${releasedPlan.caloriesTarget} kcal • P:${releasedPlan.proteinGrams}g C:${releasedPlan.carbsGrams}g G:${releasedPlan.fatGrams}g) disponível na aba Copilot.",
                    route = PersonalProRoutes.STUDENT_COPILOT,
                    notificationType = "MEAL_PLAN_RELEASED",
                    studentId = activeStudent.id
                )
            }
        }
    }

    val coachTabs = remember(unreadNotificationsCount) {
        listOf(
            NavTabItem(PersonalProRoutes.COACH_DASHBOARD, "Painel", Icons.Filled.Dashboard, "nav_coach_dashboard"),
            NavTabItem(PersonalProRoutes.COACH_WORKOUT_TAB, "Treinos", Icons.Filled.FitnessCenter, "nav_coach_builder"),
            NavTabItem(PersonalProRoutes.COACH_FINANCIAL, "Financeiro", Icons.Filled.AccountBalanceWallet, "nav_coach_financial"),
            NavTabItem(
                route = PersonalProRoutes.COACH_NOTIFICATIONS,
                label = "Notificações",
                icon = Icons.Filled.NotificationsActive,
                testTag = "nav_coach_notifications",
                badgeCount = unreadNotificationsCount
            )
        )
    }
    val studentTabs = remember(unreadStudentChatCount) {
        listOf(
            NavTabItem(PersonalProRoutes.STUDENT_ACTIVE_WORKOUT, "Treino", Icons.Filled.FitnessCenter, "nav_student_workout"),
            NavTabItem(PersonalProRoutes.STUDENT_EVOLUTION, "Evolução", Icons.Filled.ShowChart, "nav_student_evolution"),
            NavTabItem(
                route = PersonalProRoutes.STUDENT_CHAT,
                label = "Chat",
                icon = Icons.Filled.Forum,
                testTag = "nav_student_chat",
                badgeCount = unreadStudentChatCount
            ),
            NavTabItem(PersonalProRoutes.STUDENT_COPILOT, "Copilot", Icons.Filled.AutoAwesome, "nav_student_copilot")
        )
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentBaseRoute = currentRoute?.substringBefore("?")

    // Jump straight to Screen 11 (/invite/[token]) if user supplied a token via link
    LaunchedEffect(initialInviteToken) {
        if (initialInviteToken.isNotBlank()) {
            navController.navigate(PersonalProRoutes.invite(initialInviteToken))
            onConsumeInviteToken()
        }
    }

    // Keep start area synced when switching between Coach and Student modes
    LaunchedEffect(isStudentMode) {
        val route = navController.currentDestination?.route
        if (isStudentMode && (route == null || route.startsWith("coach/"))) {
            navController.navigate(PersonalProRoutes.STUDENT_ACTIVE_WORKOUT) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        } else if (!isStudentMode && route != null && route.startsWith("student/")) {
            navController.navigate(PersonalProRoutes.COACH_DASHBOARD) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val activeTabs = if (isStudentMode) studentTabs else coachTabs
    val activeTabRoutes = remember(activeTabs) { activeTabs.map { it.route }.toSet() }
    val showTopLevelNav = currentBaseRoute in activeTabRoutes || currentBaseRoute == PersonalProRoutes.STUDENT_WAITING

    val navigateTab: (NavTabItem) -> Unit = { tab ->
        if (currentBaseRoute != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
    }

    var focusedWorkoutIdFromPush by remember { mutableStateOf<String?>(null) }
    var focusedSplitTabFromPush by remember { mutableStateOf<String?>(null) }

    val workoutsDataReady = workoutsState is UiState.Success && logsState is UiState.Success

    // Deep-link routing when user taps an FCM or system push notification (both Coach and Student sides)
    LaunchedEffect(pendingPushPayload, isStudentMode, workoutsDataReady) {
        val payload = pendingPushPayload ?: return@LaunchedEffect

        // Wait for Firestore workouts/logs hydration on cold-start before opening a specific workout screen
        val needsWorkoutData = payload.isCompletedWorkoutTarget ||
            payload.workoutId.isNotBlank() ||
            payload.workoutLogId.isNotBlank()
        if (needsWorkoutData && !workoutsDataReady) return@LaunchedEffect

        if (isStudentMode) {
            when {
                payload.isCompletedWorkoutTarget -> {
                    navController.navigate(
                        PersonalProRoutes.studentCompletedWorkout(
                            logId = payload.workoutLogId,
                            workoutId = payload.workoutId,
                            splitTab = payload.splitTab
                        )
                    ) {
                        launchSingleTop = true
                    }
                }
                payload.route == PersonalProRoutes.STUDENT_CHAT ||
                    payload.notificationType.startsWith("DIRECT_MESSAGE", ignoreCase = true) -> {
                    navigateTab(studentTabs[2])
                }
                payload.route == PersonalProRoutes.STUDENT_COPILOT ||
                    payload.notificationType.equals("MEAL_PLAN_RELEASED", ignoreCase = true) -> {
                    navigateTab(studentTabs[3])
                }
                payload.route == PersonalProRoutes.STUDENT_EVOLUTION -> {
                    navigateTab(studentTabs[1])
                }
                else -> {
                    if (payload.workoutId.isNotBlank()) focusedWorkoutIdFromPush = payload.workoutId
                    if (payload.splitTab.isNotBlank()) focusedSplitTabFromPush = payload.splitTab
                    navigateTab(studentTabs[0])
                }
            }
        } else {
            if (payload.route == PersonalProRoutes.COACH_NOTIFICATIONS ||
                payload.route.startsWith("coach/", ignoreCase = true) ||
                payload.notificationType.isNotBlank()
            ) {
                navigateTab(coachTabs[3])
            }
        }
        onConsumePushPayload()
    }

    val startDest = if (isStudentMode) PersonalProRoutes.STUDENT_ACTIVE_WORKOUT else PersonalProRoutes.COACH_DASHBOARD

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        ObsidianCanvasBackground {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && showTopLevelNav) {
                    NavigationRail(
                        containerColor = GraphiteElevated,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        activeTabs.forEach { tab ->
                            val selected = currentBaseRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = ChampagneGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = ImperialGold.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (showTopLevelNav && !useRail) 86.dp else 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = GraphiteElevated,
                                contentColor = TextPrimary,
                                actionColor = ChampagneGold
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail && showTopLevelNav) {
                            FloatingLiquidBottomBar(
                                tabs = activeTabs,
                                currentRoute = if (currentBaseRoute == PersonalProRoutes.STUDENT_WAITING) {
                                    PersonalProRoutes.STUDENT_ACTIVE_WORKOUT
                                } else {
                                    currentBaseRoute
                                },
                                onSelect = navigateTab
                            )
                        }
                    }
                ) { innerPadding ->
                    // Subtle Apple acoustic glide on detail screen transitions
                    var previousBaseRoute by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(currentBaseRoute) {
                        val prev = previousBaseRoute
                        if (prev != null && currentBaseRoute != null && prev != currentBaseRoute && currentBaseRoute !in activeTabRoutes) {
                            HapticFeedback.navigate(context)
                        }
                        previousBaseRoute = currentBaseRoute
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDest,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { (it * 0.22f).toInt() },
                                animationSpec = tween(420, easing = AppleDecelEasing)
                            ) + fadeIn(tween(300, easing = AppleMotionEasing)) + scaleIn(
                                initialScale = 0.935f,
                                animationSpec = tween(420, easing = AppleDecelEasing)
                            )
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -(it * 0.12f).toInt() },
                                animationSpec = tween(360, easing = AppleMotionEasing)
                            ) + fadeOut(tween(240, easing = AppleMotionEasing)) + scaleOut(
                                targetScale = 0.95f,
                                animationSpec = tween(360, easing = AppleMotionEasing)
                            )
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -(it * 0.16f).toInt() },
                                animationSpec = tween(380, easing = AppleDecelEasing)
                            ) + fadeIn(tween(280, easing = AppleMotionEasing)) + scaleIn(
                                initialScale = 0.945f,
                                animationSpec = tween(380, easing = AppleDecelEasing)
                            )
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { (it * 0.24f).toInt() },
                                animationSpec = tween(360, easing = AppleMotionEasing)
                            ) + fadeOut(tween(240, easing = AppleMotionEasing)) + scaleOut(
                                targetScale = 0.96f,
                                animationSpec = tween(360, easing = AppleMotionEasing)
                            )
                        }
                    ) {
                        // Tela 02 — /coach/dashboard
                        composable(PersonalProRoutes.COACH_DASHBOARD) {
                            Screen02CoachDashboard(
                                trainerUid = currentUserId,
                                profile = profile,
                                students = students,
                                workouts = workouts,
                                sessions = sessions,
                                payments = payments,
                                unreadNotificationsCount = notifications.count { !it.readFlag },
                                coachBriefingState = coachBriefingState,
                                onRequestCoachBriefing = {
                                    viewModel.requestCoachBriefing(
                                        trainerName = profile?.displayName?.ifBlank { defaultName } ?: defaultName,
                                        students = students,
                                        sessionsCount = sessions.size,
                                        payments = payments
                                    )
                                },
                                onOpenNewStudent = { navController.navigate(PersonalProRoutes.COACH_NEW_STUDENT) },
                                onOpenStudentProfile = { stId ->
                                    viewModel.clearStudentClinicalInsight()
                                    navController.navigate(PersonalProRoutes.coachStudent(stId))
                                },
                                onOpenWorkoutBuilder = { stId ->
                                    navController.navigate(PersonalProRoutes.coachWorkoutBuilder(studentId = stId))
                                },
                                onOpenFinancial = { navigateTab(coachTabs[2]) },
                                onOpenNotifications = { navigateTab(coachTabs[3]) },
                                onAddSession = { viewModel.addSession(it) },
                                onToggleSessionStatus = { id, status -> viewModel.updateSessionStatus(id, status) },
                                onUpdateTrainerPhoto = { photoData -> viewModel.updateTrainerPhoto(photoData) },
                                onOpenPersonalSite = { navController.navigate(PersonalProRoutes.WEB_PERSONAL_SITE) },
                                unreadChatCount = unreadCoachChatCount,
                                unreadChatByStudent = unreadChatByStudent,
                                onOpenChatInbox = { navController.navigate(PersonalProRoutes.COACH_CHAT_INBOX) },
                                onOpenStudentChat = { stId ->
                                    navController.navigate(PersonalProRoutes.coachChatThread(stId))
                                },
                                updateStatus = appUpdateStatus,
                                onOpenAppUpdates = {
                                    showAppUpdateDialog = true
                                    viewModel.checkForAppUpdates(userInitiated = false)
                                },
                                isSuperAdmin = viewModel.isSuperAdmin,
                                onOpenAdminPanel = { navController.navigate(PersonalProRoutes.ADMIN_PANEL) },
                                onSignOut = handleSignOut,
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 03 — /coach/student/[id]
                        composable(
                            route = PersonalProRoutes.COACH_STUDENT,
                            arguments = listOf(navArgument("studentId") { type = NavType.StringType })
                        ) { entry ->
                            val stId = entry.arguments?.getString("studentId").orEmpty()
                            val student = students.firstOrNull { it.id == stId }
                            Screen03StudentProfile(
                                trainerUid = currentUserId,
                                trainerName = profile?.displayName?.ifBlank { defaultName } ?: defaultName,
                                defaultMonthlyFeeCents = profile?.defaultMonthlyFeeCents ?: 35000L,
                                student = student,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                assessments = assessments,
                                habits = allHabits,
                                clinicalInsightState = studentClinicalInsightState,
                                onRequestClinicalInsight = { st, logs ->
                                    viewModel.requestStudentClinicalInsight(st, logs)
                                },
                                onEnsureInvitePublished = { st ->
                                    viewModel.ensureInvitePublished(st, profile)
                                },
                                onBack = { navController.popBackStack() },
                                onPrescribeWorkout = { id, split ->
                                    navController.navigate(PersonalProRoutes.coachWorkoutBuilder(studentId = id, splitTab = split))
                                },
                                onEditWorkout = { wkId, id ->
                                    navController.navigate(PersonalProRoutes.coachWorkoutBuilder(workoutId = wkId, studentId = id))
                                },
                                onOpenStudentWebPortal = { coachCode, token, tName ->
                                    navController.navigate(PersonalProRoutes.webStudentSite(coachCode, token, tName))
                                },
                                onUpdateInjuryAlerts = { id, alerts -> viewModel.updateInjuryAlerts(id, alerts) },
                                onUpdateStudentFee = { id, feeCents, name, createCharge ->
                                    viewModel.updateStudentMonthlyFee(id, feeCents, name, createCharge)
                                },
                                unreadChatCount = unreadChatByStudent[stId] ?: 0,
                                onOpenDirectChat = { id ->
                                    navController.navigate(PersonalProRoutes.coachChatThread(id))
                                },
                                mealPlan = mealPlans.firstOrNull { it.studentId == stId },
                                onOpenMealPlanEditor = { id ->
                                    viewModel.clearMealPlanAiState()
                                    navController.navigate(PersonalProRoutes.coachNutrition(id))
                                },
                                onDeleteStudent = { id ->
                                    viewModel.deleteStudent(id) { navController.popBackStack() }
                                }
                            )
                        }

                        // Tela 16 — /coach/nutrition/{studentId} (Plano Alimentar & Metas de Macros)
                        composable(
                            route = PersonalProRoutes.COACH_NUTRITION,
                            arguments = listOf(navArgument("studentId") { type = NavType.StringType })
                        ) { entry ->
                            val stId = entry.arguments?.getString("studentId").orEmpty()
                            val student = students.firstOrNull { it.id == stId }
                            val existingPlan = mealPlans.firstOrNull { it.studentId == stId }
                            Screen16MealPlanEditor(
                                student = student,
                                existingPlan = existingPlan,
                                aiState = mealPlanAiState,
                                onRequestAiDraft = { stName, goal, weight, freq, kcal, p, c, f, water, notes ->
                                    viewModel.requestAiMealPlanDraft(
                                        studentName = stName,
                                        goal = goal,
                                        weightKg = weight,
                                        weeklyFrequency = freq,
                                        caloriesTarget = kcal,
                                        proteinGrams = p,
                                        carbsGrams = c,
                                        fatGrams = f,
                                        waterGoalMl = water,
                                        restrictionsOrNotes = notes
                                    )
                                },
                                onClearAiState = { viewModel.clearMealPlanAiState() },
                                onSavePlan = { plan, mealsList, release ->
                                    viewModel.saveMealPlan(plan, mealsList, release) {
                                        navController.popBackStack()
                                    }
                                },
                                onDeletePlan = { id ->
                                    viewModel.deleteMealPlan(id) { navController.popBackStack() }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Tela 15A — Caixa de Entrada de Chat Direto do Personal
                        composable(PersonalProRoutes.COACH_CHAT_INBOX) {
                            Screen15CoachChatInbox(
                                students = students,
                                allMessages = chatMessages,
                                onOpenStudentChat = { stId ->
                                    navController.navigate(PersonalProRoutes.coachChatThread(stId))
                                },
                                onOpenNewStudent = { navController.navigate(PersonalProRoutes.COACH_NEW_STUDENT) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Tela 15B — Conversa Direta 1-para-1 (Perspectiva do Personal)
                        composable(
                            route = PersonalProRoutes.COACH_CHAT_THREAD,
                            arguments = listOf(navArgument("studentId") { type = NavType.StringType })
                        ) { entry ->
                            val stId = entry.arguments?.getString("studentId").orEmpty()
                            val student = students.firstOrNull { it.id == stId }
                            val threadMessages = remember(chatMessages, stId) {
                                chatMessages.filter { it.studentId == stId }
                            }
                            Screen15DirectChatThread(
                                isStudentPerspective = false,
                                trainerProfile = profile,
                                student = student,
                                messages = threadMessages,
                                onSendMessage = { text, photoData ->
                                    if (student != null) {
                                        viewModel.sendDirectChatMessage(
                                            studentId = student.id,
                                            studentName = student.fullName,
                                            senderRole = "TRAINER",
                                            senderName = profile?.displayName?.ifBlank { defaultName } ?: defaultName,
                                            text = text,
                                            photoData = photoData
                                        )
                                    }
                                },
                                onMarkMessagesRead = { ids ->
                                    viewModel.markChatMessagesRead(ids, byRole = "TRAINER")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Tela 04 (Aba fixa da barra inferior — barra NUNCA some!)
                        composable(PersonalProRoutes.COACH_WORKOUT_TAB) {
                            Screen04WorkoutBuilder(
                                existingWorkout = null,
                                preselectedStudentId = null,
                                students = students,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                aiSuggestionState = aiSuggestionState,
                                onRequestAiSuggestion = { stName, split, group, goal, freq, injuries, rpeAvg, notes, physiqueCtx ->
                                    viewModel.requestCoachAiWorkoutSuggestion(
                                        studentName = stName,
                                        splitTab = split,
                                        muscleGroup = group,
                                        studentGoal = goal,
                                        weeklyFrequency = freq,
                                        injuryAlerts = injuries,
                                        recentRpeAvg = rpeAvg,
                                        coachNotes = notes,
                                        aiPhysiqueContext = physiqueCtx
                                    )
                                },
                                onClearAiSuggestion = { viewModel.clearAiSuggestion() },
                                onUpdateStudentTrainingDays = { id, days, freq ->
                                    viewModel.updateStudentTrainingDays(id, days, freq)
                                },
                                onUploadDemoVideo = { localFile, onProgress ->
                                    viewModel.uploadTrainerDemoVideo(context, localFile, onProgress)
                                },
                                onSaveAsTemplate = { tplTitle, split, group, rpe, mins, exList ->
                                    viewModel.saveWorkoutTemplate(tplTitle, split, group, rpe, mins, exList)
                                },
                                onDeleteTemplate = { tplId ->
                                    viewModel.deleteWorkoutTemplate(tplId)
                                },
                                onDeleteWorkout = { wkId ->
                                    viewModel.deleteWorkoutPlan(wkId)
                                },
                                onApplyCuratedPack = { student, pack, releaseNow ->
                                    viewModel.applyCuratedPackToStudent(student, pack, releaseNow) {}
                                },
                                onBack = null,
                                onSaveWorkout = { plan, exList, release ->
                                    viewModel.saveWorkout(plan, exList, release) {}
                                },
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 04 — /coach/workout/builder (Tela empilhada ao editar/prescrever de um aluno)
                        composable(
                            route = PersonalProRoutes.COACH_WORKOUT_BUILDER,
                            arguments = listOf(
                                navArgument("workoutId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("studentId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("splitTab") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val wkId = entry.arguments?.getString("workoutId")
                            val stId = entry.arguments?.getString("studentId")
                            val splitArg = entry.arguments?.getString("splitTab")
                            val existing = workouts.firstOrNull { it.id == wkId }
                            Screen04WorkoutBuilder(
                                existingWorkout = existing,
                                preselectedStudentId = stId,
                                initialSplitTab = splitArg,
                                students = students,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                aiSuggestionState = aiSuggestionState,
                                onRequestAiSuggestion = { stName, split, group, goal, freq, injuries, rpeAvg, notes, physiqueCtx ->
                                    viewModel.requestCoachAiWorkoutSuggestion(
                                        studentName = stName,
                                        splitTab = split,
                                        muscleGroup = group,
                                        studentGoal = goal,
                                        weeklyFrequency = freq,
                                        injuryAlerts = injuries,
                                        recentRpeAvg = rpeAvg,
                                        coachNotes = notes,
                                        aiPhysiqueContext = physiqueCtx
                                    )
                                },
                                onClearAiSuggestion = { viewModel.clearAiSuggestion() },
                                onUpdateStudentTrainingDays = { id, days, freq ->
                                    viewModel.updateStudentTrainingDays(id, days, freq)
                                },
                                onUploadDemoVideo = { localFile, onProgress ->
                                    viewModel.uploadTrainerDemoVideo(context, localFile, onProgress)
                                },
                                onSaveAsTemplate = { tplTitle, split, group, rpe, mins, exList ->
                                    viewModel.saveWorkoutTemplate(tplTitle, split, group, rpe, mins, exList)
                                },
                                onDeleteTemplate = { tplId ->
                                    viewModel.deleteWorkoutTemplate(tplId)
                                },
                                onDeleteWorkout = { wkId ->
                                    viewModel.deleteWorkoutPlan(wkId)
                                },
                                onApplyCuratedPack = { student, pack, releaseNow ->
                                    viewModel.applyCuratedPackToStudent(student, pack, releaseNow) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() },
                                onSaveWorkout = { plan, exList, release ->
                                    viewModel.saveWorkout(plan, exList, release) {
                                        navController.popBackStack()
                                    }
                                },
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 09 — /coach/financial
                        composable(PersonalProRoutes.COACH_FINANCIAL) {
                            Screen09Financial(
                                profile = profile,
                                students = students,
                                payments = payments,
                                onSavePixConfig = { pixKey, pixKeyType, recipientName, defaultFeeCents ->
                                    viewModel.updateTrainerPixConfig(pixKey, pixKeyType, recipientName, defaultFeeCents)
                                },
                                onApplyFixedFeeToAll = { feeCents, studentIds ->
                                    viewModel.applyFixedFeeToAllStudents(feeCents, studentIds)
                                },
                                onAddPayment = { viewModel.addPayment(it) },
                                onMarkPaymentStatus = { payment, status -> viewModel.markPaymentStatus(payment, status) },
                                onDeletePayment = { payId -> viewModel.deletePayment(payId) },
                                billingConfig = billingConfig,
                                accessStatus = trainerAccessStatus,
                                onOpenSubscriptionPlan = {
                                    viewModel.clearAsaasCheckoutError()
                                    showSubscriptionDialog = true
                                },
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 18 — Painel Admin Master (exclusivo fpsdog166@gmail.com)
                        composable(PersonalProRoutes.ADMIN_PANEL) {
                            if (viewModel.isSuperAdmin) {
                                val allTrainers = (adminTrainersState as? UiState.Success)?.data.orEmpty()
                                Screen18AdminPanel(
                                    currentAdminUid = currentUserId,
                                    billingConfig = billingConfig,
                                    trainers = allTrainers,
                                    isBusy = adminBusy,
                                    onSaveBillingConfig = { enabled, cents, days, env ->
                                        viewModel.saveBillingConfig(enabled, cents, days, env)
                                    },
                                    onSetTrainerFreeAccess = { uid, granted, note ->
                                        viewModel.setTrainerFreeAccess(uid, granted, note)
                                    },
                                    onDeleteAccount = { uid ->
                                        viewModel.deleteTestAccount(uid)
                                    },
                                    onWipeAllTestAccounts = { alsoAdmin ->
                                        viewModel.wipeAllTestAccounts(alsoAdmin)
                                    },
                                    onCopyMessage = { msg -> viewModel.emitMessage(msg) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        // Tela 10 — /coach/notifications (Central de Notificações + Push FCM)
                        composable(PersonalProRoutes.COACH_NOTIFICATIONS) {
                            Screen10Notifications(
                                notifications = notifications,
                                onMarkRead = { id -> viewModel.markNotificationRead(id) },
                                onMarkAllRead = { ids -> viewModel.markAllNotificationsRead(ids) },
                                contentPadding = innerPadding,
                                fcmPushSynced = fcmPushSynced,
                                onResyncFcmToken = {
                                    scope.launch {
                                        FcmTokenManager.syncTokenToFirestore(
                                            context = context,
                                            db = firestoreDb,
                                            userId = currentUserId,
                                            roleMode = activeRole
                                        ).onSuccess {
                                            fcmPushSynced = true
                                            snackbarHostState.showSnackbar("Push FCM sincronizado neste aparelho!")
                                        }.onFailure {
                                            snackbarHostState.showSnackbar("Não foi possível sincronizar o Push FCM agora.")
                                        }
                                    }
                                }
                            )
                        }

                        // Tela 12 — /coach/students/new (Gera apenas o convite exclusivo — aluno preenche seus próprios dados!)
                        composable(PersonalProRoutes.COACH_NEW_STUDENT) {
                            Screen12NewStudentInvite(
                                trainerUid = currentUserId,
                                trainerName = profile?.displayName?.ifBlank { defaultName } ?: defaultName,
                                defaultMonthlyFeeCents = profile?.defaultMonthlyFeeCents ?: 35000L,
                                onBack = { navController.popBackStack() },
                                onCreateStandaloneInvite = { tk, onCreated ->
                                    viewModel.createStandaloneInvite(tk, profile) { onCreated() }
                                },
                                onOpenStudentWebPortal = { coachCode, token, tName ->
                                    navController.navigate(PersonalProRoutes.webStudentSite(coachCode, token, tName))
                                }
                            )
                        }

                        // Site Oficial do Personal Trainer (Atualizações & Acesso Gratuito de Lançamento)
                        composable(PersonalProRoutes.WEB_PERSONAL_SITE) {
                            ScreenWebPortal(
                                mode = WebPortalMode.PersonalSite,
                                updateStatus = appUpdateStatus,
                                onBack = { navController.popBackStack() },
                                onOpenAppUpdates = {
                                    showAppUpdateDialog = true
                                    viewModel.checkForAppUpdates(userInitiated = false)
                                }
                            )
                        }

                        // Site Exclusivo de Convite do Aluno (Separado — URL única por Personal Trainer)
                        composable(
                            route = PersonalProRoutes.WEB_STUDENT_SITE,
                            arguments = listOf(
                                navArgument("coachCode") { type = NavType.StringType },
                                navArgument("token") { type = NavType.StringType },
                                navArgument("trainer") {
                                    type = NavType.StringType
                                    defaultValue = "Seu Personal Trainer"
                                }
                            )
                        ) { entry ->
                            val coachCode = Uri.decode(entry.arguments?.getString("coachCode").orEmpty())
                            val token = Uri.decode(entry.arguments?.getString("token").orEmpty())
                            val trainerName = Uri.decode(entry.arguments?.getString("trainer").orEmpty())
                            ScreenWebPortal(
                                mode = WebPortalMode.StudentInviteSite(
                                    coachCode = coachCode,
                                    token = token,
                                    trainerName = trainerName
                                ),
                                updateStatus = appUpdateStatus,
                                onBack = { navController.popBackStack() },
                                onOpenInviteInApp = { extractedToken ->
                                    if (isExternalStudent) {
                                        navController.navigate(PersonalProRoutes.invite(extractedToken)) {
                                            popUpTo(PersonalProRoutes.WEB_STUDENT_SITE) { inclusive = true }
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Envie este link para o seu aluno abrir na conta Google dele.")
                                        }
                                    }
                                },
                                onOpenAppUpdates = {
                                    showAppUpdateDialog = true
                                    viewModel.checkForAppUpdates(userInitiated = false)
                                }
                            )
                        }

                        // Tela 11 — /invite/[token]
                        composable(
                            route = PersonalProRoutes.INVITE,
                            arguments = listOf(navArgument("token") { type = NavType.StringType })
                        ) { entry ->
                            val token = entry.arguments?.getString("token").orEmpty()
                            LaunchedEffect(token) {
                                viewModel.lookupInviteTicket(token)
                            }
                            val matched = students.firstOrNull { it.inviteToken.equals(token, ignoreCase = true) }
                            Screen11Invite(
                                token = token,
                                currentUserId = currentUserId,
                                trainerProfile = profile,
                                matchedStudent = matched,
                                inviteLookupState = inviteLookupState,
                                onBack = {
                                    viewModel.clearInviteLookup()
                                    if (!navController.popBackStack() && !isExternalStudent) {
                                        viewModel.ensureProfile(defaultName, defaultEmail, initialRole)
                                    }
                                },
                                onActivate = { tk, name, goal, weeklyFreq, injuries, existingId, photoData ->
                                    viewModel.activateInvite(
                                        token = tk,
                                        studentName = name,
                                        goal = goal,
                                        weeklyFrequency = weeklyFreq,
                                        injuryAlerts = injuries,
                                        existingStudentId = existingId,
                                        photoData = photoData
                                    ) { _ ->
                                        navController.navigate(PersonalProRoutes.studentWelcome(name)) {
                                            popUpTo(PersonalProRoutes.INVITE) { inclusive = true }
                                        }
                                    }
                                },
                                onRedeemExternalInvite = { ticket, name, goal, weeklyFreq, injuries, photoData ->
                                    viewModel.redeemExternalInvite(
                                        ticket = ticket,
                                        studentName = name,
                                        goal = goal,
                                        weeklyFrequency = weeklyFreq,
                                        injuryAlerts = injuries,
                                        photoData = photoData
                                    ) {
                                        navController.navigate(PersonalProRoutes.studentWelcome(name)) {
                                            popUpTo(PersonalProRoutes.INVITE) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        // Tela 13 — /student/welcome
                        composable(
                            route = PersonalProRoutes.STUDENT_WELCOME,
                            arguments = listOf(navArgument("studentName") { type = NavType.StringType })
                        ) { entry ->
                            val name = entry.arguments?.getString("studentName").orEmpty()
                            val hasReleased = activeStudent != null && workouts.any { it.released && it.studentId == activeStudent.id }
                            Screen13StudentWelcome(
                                studentName = name,
                                trainerProfile = profile,
                                hasReleasedWorkout = hasReleased,
                                onEnterApp = {
                                    // Always enter STUDENT_ACTIVE_WORKOUT: it shows Screen08StudentWaiting when locked
                                    // and flips INSTANTLY to the active workout the second Firestore delivers a released plan!
                                    navController.navigate(PersonalProRoutes.STUDENT_ACTIVE_WORKOUT) {
                                        popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // Tela 08 — /student/waiting (auto-reage a treinos liberados em tempo real!)
                        composable(PersonalProRoutes.STUDENT_WAITING) {
                            Screen05ActiveWorkout(
                                trainerProfile = profile,
                                activeStudent = activeStudent,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                onUpdateStudentPhoto = { id, photoData -> viewModel.updateStudentPhoto(id, photoData) },
                                onNotifyWorkoutStarted = { wk -> viewModel.notifyWorkoutStarted(wk) },
                                onFinishToSummary = { summary ->
                                    viewModel.setPendingSummary(summary)
                                    navController.navigate(PersonalProRoutes.STUDENT_SUMMARY)
                                },
                                onOpenCopilot = { navigateTab(studentTabs[3]) },
                                onOpenEvolution = { navigateTab(studentTabs[1]) },
                                pendingPayment = pendingStudentPayment,
                                preferredWorkoutId = focusedWorkoutIdFromPush,
                                preferredSplitTab = focusedSplitTabFromPush,
                                onConsumePreferredWorkout = {
                                    focusedWorkoutIdFromPush = null
                                    focusedSplitTabFromPush = null
                                },
                                onOpenCompletedWorkout = { logId, wkId ->
                                    navController.navigate(
                                        PersonalProRoutes.studentCompletedWorkout(
                                            logId = logId,
                                            workoutId = wkId
                                        )
                                    )
                                },
                                onSignOut = handleSignOut,
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 05 — /student/workout/active (isolado por studentId; delega para Tela 08 se não houver ficha liberada)
                        composable(PersonalProRoutes.STUDENT_ACTIVE_WORKOUT) {
                            Screen05ActiveWorkout(
                                trainerProfile = profile,
                                activeStudent = activeStudent,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                onUpdateStudentPhoto = { id, photoData -> viewModel.updateStudentPhoto(id, photoData) },
                                onNotifyWorkoutStarted = { wk -> viewModel.notifyWorkoutStarted(wk) },
                                onFinishToSummary = { summary ->
                                    viewModel.setPendingSummary(summary)
                                    navController.navigate(PersonalProRoutes.STUDENT_SUMMARY)
                                },
                                onOpenCopilot = { navigateTab(studentTabs[3]) },
                                onOpenEvolution = { navigateTab(studentTabs[1]) },
                                pendingPayment = pendingStudentPayment,
                                preferredWorkoutId = focusedWorkoutIdFromPush,
                                preferredSplitTab = focusedSplitTabFromPush,
                                onConsumePreferredWorkout = {
                                    focusedWorkoutIdFromPush = null
                                    focusedSplitTabFromPush = null
                                },
                                onOpenCompletedWorkout = { logId, wkId ->
                                    navController.navigate(
                                        PersonalProRoutes.studentCompletedWorkout(
                                            logId = logId,
                                            workoutId = wkId
                                        )
                                    )
                                },
                                onSignOut = handleSignOut,
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 17 — /student/workout/completed (Treino específico concluído aberto via Push FCM)
                        composable(
                            route = PersonalProRoutes.STUDENT_COMPLETED_WORKOUT,
                            arguments = listOf(
                                navArgument("logId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("workoutId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("splitTab") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val logIdArg = entry.arguments?.getString("logId")?.let { Uri.decode(it) }
                            val workoutIdArg = entry.arguments?.getString("workoutId")?.let { Uri.decode(it) }
                            val splitTabArg = entry.arguments?.getString("splitTab")?.let { Uri.decode(it) }
                            Screen17CompletedWorkoutDetail(
                                logId = logIdArg,
                                workoutId = workoutIdArg,
                                splitTab = splitTabArg,
                                activeStudent = activeStudent,
                                workouts = workouts,
                                workoutLogs = workoutLogs,
                                onOpenEvolution = {
                                    navigateTab(studentTabs[1])
                                },
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        if (isStudentMode) {
                                            navigateTab(studentTabs[0])
                                        } else {
                                            navigateTab(coachTabs[0])
                                        }
                                    }
                                }
                            )
                        }

                        // Tela 14 — /student/workout/summary
                        composable(PersonalProRoutes.STUDENT_SUMMARY) {
                            Screen14WorkoutSummary(
                                summary = pendingSummary,
                                recoveryInsightState = recoveryInsightState,
                                onRequestRecoveryInsight = { sum, rpe ->
                                    viewModel.requestPostWorkoutRecovery(sum, rpe)
                                },
                                onBack = {
                                    viewModel.clearPostWorkoutRecovery()
                                    navController.popBackStack()
                                },
                                onFinalize = { sum, rpe, feedback ->
                                    viewModel.clearPostWorkoutRecovery()
                                    viewModel.finishWorkoutWithSummary(sum, rpe, feedback) {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        // Tela 06 — /student/evolution
                        composable(PersonalProRoutes.STUDENT_EVOLUTION) {
                            val studentOnlyAssessments = remember(assessments, activeStudent?.id, activeStudent?.fullName) {
                                if (activeStudent == null) emptyList()
                                else assessments.filter {
                                    it.studentId == activeStudent.id ||
                                        (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
                                }
                            }
                            Screen06Evolution(
                                activeStudent = activeStudent,
                                assessments = assessments,
                                workoutLogs = workoutLogs,
                                students = students,
                                evolutionInsightState = evolutionInsightState,
                                physiqueVisionState = physiqueVisionState,
                                onRequestEvolutionInsight = {
                                    viewModel.requestEvolutionInsight(
                                        studentName = activeStudent?.fullName ?: "Atleta",
                                        goal = activeStudent?.goal ?: "Hipertrofia",
                                        assessments = studentOnlyAssessments,
                                        aiPhysiqueProfile = activeStudent?.aiPhysiqueProfile.orEmpty()
                                    )
                                },
                                onAnalyzePhysiqueWithAi = { student, currentBmp, beforeBmp, existingList, knownWeight ->
                                    viewModel.analyzePhysiqueWithVision(
                                        student = student,
                                        currentPhoto = currentBmp,
                                        beforePhoto = beforeBmp,
                                        existingAssessments = existingList,
                                        knownWeightKg = knownWeight
                                    )
                                },
                                onClearPhysiqueVision = { viewModel.clearPhysiqueVisionState() },
                                onUpdateStudentPhoto = { id, photoData -> viewModel.updateStudentPhoto(id, photoData) },
                                onUpdateEvolutionPhotos = { id, before, after ->
                                    viewModel.updateStudentEvolutionPhotos(id, before, after)
                                },
                                onAddAssessment = { viewModel.addAssessment(it) },
                                onSignOut = handleSignOut,
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 15 — /student/chat (Chat Direto 1-para-1 com o Personal Trainer)
                        composable(PersonalProRoutes.STUDENT_CHAT) {
                            val stId = activeStudent?.id.orEmpty()
                            val threadMessages = remember(chatMessages, stId) {
                                if (stId.isBlank()) emptyList()
                                else chatMessages.filter { it.studentId == stId }
                            }
                            Screen15DirectChatThread(
                                isStudentPerspective = true,
                                trainerProfile = profile,
                                student = activeStudent,
                                messages = threadMessages,
                                onSendMessage = { text, photoData ->
                                    val st = activeStudent
                                    if (st != null) {
                                        viewModel.sendDirectChatMessage(
                                            studentId = st.id,
                                            studentName = st.fullName,
                                            senderRole = "STUDENT",
                                            senderName = st.fullName.ifBlank { defaultName },
                                            text = text,
                                            photoData = photoData
                                        )
                                    }
                                },
                                onMarkMessagesRead = { ids ->
                                    viewModel.markChatMessagesRead(ids, byRole = "STUDENT")
                                },
                                onBack = null,
                                contentPadding = innerPadding
                            )
                        }

                        // Tela 07 — /student/copilot
                        composable(PersonalProRoutes.STUDENT_COPILOT) {
                            val studentOnlyAssessments = remember(assessments, activeStudent?.id, activeStudent?.fullName) {
                                if (activeStudent == null) emptyList()
                                else assessments.filter {
                                    it.studentId == activeStudent.id ||
                                        (it.studentId.isBlank() && it.studentName.equals(activeStudent.fullName, ignoreCase = true))
                                }
                            }
                            val releasedStudentWorkouts = remember(workouts, activeStudent?.id) {
                                val stId = activeStudent?.id.orEmpty()
                                if (stId.isBlank()) emptyList()
                                else workouts.filter { it.released && it.studentId == stId }
                            }
                            val releasedStudentMealPlan = remember(mealPlans, activeStudent?.id) {
                                val stId = activeStudent?.id.orEmpty()
                                if (stId.isBlank()) null
                                else mealPlans.firstOrNull { it.released && it.studentId == stId }
                            }
                            Screen07Copilot(
                                activeStudent = activeStudent,
                                todayHabit = todayHabit,
                                mealPlan = releasedStudentMealPlan,
                                studentAssessments = studentOnlyAssessments,
                                studentWorkouts = releasedStudentWorkouts,
                                chatMessages = copilotMessages,
                                isStreaming = copilotStreaming,
                                onUpdateStudentPhoto = { id, photoData -> viewModel.updateStudentPhoto(id, photoData) },
                                onUpdateHabit = { water, goal, sleep, qual ->
                                    viewModel.updateTodayHabit(
                                        studentId = activeStudent?.id.orEmpty(),
                                        waterMl = water,
                                        waterGoalMl = goal,
                                        sleepHours = sleep,
                                        sleepQuality = qual
                                    )
                                },
                                onToggleMealCheckIn = { plan, mealId ->
                                    viewModel.toggleMealCheckIn(
                                        studentId = activeStudent?.id.orEmpty(),
                                        mealPlan = plan,
                                        mealId = mealId,
                                        currentHabit = todayHabit
                                    )
                                },
                                onSendQuestion = { q, water, goal, sleep ->
                                    viewModel.sendCopilotQuestion(
                                        question = q,
                                        student = activeStudent,
                                        assessments = studentOnlyAssessments,
                                        waterMl = water,
                                        waterGoalMl = goal,
                                        sleepHours = sleep
                                    )
                                },
                                onOpenEvolutionForPhotoAi = { navigateTab(studentTabs[1]) },
                                updateStatus = appUpdateStatus,
                                onOpenAppUpdates = {
                                    showAppUpdateDialog = true
                                    viewModel.checkForAppUpdates(userInitiated = false)
                                },
                                onSignOut = handleSignOut,
                                contentPadding = innerPadding
                            )
                        }
                    }
                }
            }

            if (showAppUpdateDialog) {
                AppUpdateCenterDialog(
                    updateStatus = appUpdateStatus,
                    onCheckNow = { viewModel.checkForAppUpdates(userInitiated = true) },
                    onOpenOfficialSite = if (!isStudentMode) {
                        { navController.navigate(PersonalProRoutes.WEB_PERSONAL_SITE) }
                    } else null,
                    onDismiss = { showAppUpdateDialog = false }
                )
            }

            if (showSubscriptionDialog) {
                TrainerSubscriptionDialog(
                    billingConfig = billingConfig,
                    accessStatus = trainerAccessStatus,
                    isLoadingCheckout = asaasCheckoutLoading,
                    checkoutError = asaasCheckoutError,
                    onStartAsaasCheckout = { cpf, type, onUrl ->
                        viewModel.startAsaasCheckout(cpf, type, onUrl)
                    },
                    onDismiss = { showSubscriptionDialog = false }
                )
            }
        }
    }
}
