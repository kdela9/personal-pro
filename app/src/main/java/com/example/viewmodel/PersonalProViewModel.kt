package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminBillingRepository
import com.example.data.AdminConfig
import com.example.data.AppReleaseRepository
import com.example.data.AppUpdateStatus
import com.example.data.BillingConfig
import com.example.data.BiometricAssessment
import com.example.data.CloudVideoRepository
import com.example.data.CoachNotification
import com.example.data.ExerciseItem
import com.example.data.HabitDailyLog
import com.example.data.InviteTicket
import com.example.data.NotificationType
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.PendingWorkoutSummary
import com.example.data.PersonalProRepository
import com.example.data.PixKeyType
import com.example.data.RoleMode
import com.example.data.SessionStatus
import com.example.data.SleepQuality
import com.example.data.Student
import com.example.data.StudentLink
import java.io.File
import com.example.data.TrainerProfile
import com.example.data.TrainingSession
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface InviteLookupState {
    data object Idle : InviteLookupState
    data object Loading : InviteLookupState
    data class Found(val ticket: InviteTicket) : InviteLookupState
    data object NotFound : InviteLookupState
    data class Error(val message: String) : InviteLookupState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PersonalProViewModel(
    private val repository: PersonalProRepository,
    val currentUserId: String,
    private val releaseRepository: AppReleaseRepository? = null,
    private val cloudVideoRepository: CloudVideoRepository? = null,
    private val adminBillingRepository: AdminBillingRepository? = null,
    val currentUserEmail: String? = null
) : ViewModel() {

    val isSuperAdmin: Boolean = AdminConfig.isSuperAdminEmail(currentUserEmail)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _appUpdateStatus = MutableStateFlow(AppUpdateStatus())
    val appUpdateStatus: StateFlow<AppUpdateStatus> = _appUpdateStatus.asStateFlow()

    init {
        releaseRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeLatestRelease().collect { latest ->
                    _appUpdateStatus.value = latest.copy(isChecking = false)
                }
            }
        }
    }

    private val _adminBusy = MutableStateFlow(false)
    val adminBusy: StateFlow<Boolean> = _adminBusy.asStateFlow()

    private val _asaasCheckoutLoading = MutableStateFlow(false)
    val asaasCheckoutLoading: StateFlow<Boolean> = _asaasCheckoutLoading.asStateFlow()

    private val _asaasCheckoutError = MutableStateFlow<String?>(null)
    val asaasCheckoutError: StateFlow<String?> = _asaasCheckoutError.asStateFlow()

    val billingConfig: StateFlow<BillingConfig> =
        (adminBillingRepository?.observeBillingConfig(currentUserId) ?: flowOf(BillingConfig()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BillingConfig())

    val adminTrainersState: StateFlow<UiState<List<TrainerProfile>>> =
        if (isSuperAdmin && adminBillingRepository != null) {
            adminBillingRepository.observeAllTrainers(currentUserId).toSafeUiState("personais")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    private val _pendingSummary = MutableStateFlow<PendingWorkoutSummary?>(null)
    val pendingSummary: StateFlow<PendingWorkoutSummary?> = _pendingSummary.asStateFlow()

    private val _inviteLookupState = MutableStateFlow<InviteLookupState>(InviteLookupState.Idle)
    val inviteLookupState: StateFlow<InviteLookupState> = _inviteLookupState.asStateFlow()

    private val _activeHabitStudentId = MutableStateFlow("")
    val activeHabitStudentId: StateFlow<String> = _activeHabitStudentId.asStateFlow()

    // Check if the signed-in Google account is linked as a real external Student on their own phone
    val studentLinkState: StateFlow<UiState<StudentLink?>> =
        repository.observeStudentLink(currentUserId).toSafeUiState("vínculo de aluno")

    private val resolvedLinkFlow: Flow<StudentLink?> =
        studentLinkState.map { (it as? UiState.Success)?.data }

    private fun currentTrainerUidOverride(): String? =
        (studentLinkState.value as? UiState.Success)?.data?.trainerUid?.takeIf { it.isNotBlank() }

    val profileState: StateFlow<UiState<TrainerProfile?>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeProfile(currentUserId, currentUserId).toSafeFlow("perfil")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeProfile(link.trainerUid, currentUserId).toSafeFlow("perfil do personal")
                    } else {
                        repository.observeProfile(currentUserId, currentUserId).toSafeFlow("perfil")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val studentsState: StateFlow<UiState<List<Student>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeStudents(currentUserId).toSafeFlow("alunos")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeSingleStudent(link.trainerUid, link.studentId, currentUserId)
                            .map { listOfNotNull(it) }
                            .toSafeFlow("perfil do aluno")
                    } else {
                        repository.observeStudents(currentUserId).toSafeFlow("alunos")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val workoutsState: StateFlow<UiState<List<WorkoutPlan>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeWorkouts(currentUserId).toSafeFlow("treinos")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeStudentReleasedWorkouts(link.trainerUid, link.studentId, currentUserId)
                            .toSafeFlow("meus treinos")
                    } else {
                        repository.observeWorkouts(currentUserId).toSafeFlow("treinos")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val workoutLogsState: StateFlow<UiState<List<WorkoutLog>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeWorkoutLogs(currentUserId).toSafeFlow("histórico")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeStudentWorkoutLogs(link.trainerUid, link.studentId, currentUserId)
                            .toSafeFlow("meu histórico")
                    } else {
                        repository.observeWorkoutLogs(currentUserId).toSafeFlow("histórico")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeSessions(currentUserId).toSafeFlow("agenda")
                is UiState.Success -> {
                    if (linkUi.data != null) flowOf(UiState.Success(emptyList()))
                    else repository.observeSessions(currentUserId).toSafeFlow("agenda")
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val assessmentsState: StateFlow<UiState<List<BiometricAssessment>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeAssessments(currentUserId).toSafeFlow("avaliações")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeStudentAssessments(link.trainerUid, link.studentId, currentUserId)
                            .toSafeFlow("minhas avaliações")
                    } else {
                        repository.observeAssessments(currentUserId).toSafeFlow("avaliações")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observePayments(currentUserId).toSafeFlow("financeiro")
                is UiState.Success -> {
                    val link = linkUi.data
                    if (link != null) {
                        repository.observeStudentPayments(link.trainerUid, link.studentId, currentUserId)
                            .toSafeFlow("minhas mensalidades")
                    } else {
                        repository.observePayments(currentUserId).toSafeFlow("financeiro")
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<CoachNotification>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeNotifications(currentUserId).toSafeFlow("notificações")
                is UiState.Success -> {
                    if (linkUi.data != null) flowOf(UiState.Success(emptyList()))
                    else repository.observeNotifications(currentUserId).toSafeFlow("notificações")
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // All habits across students (for Coach's Evolução & O Que Fez view)
    val allHabitsState: StateFlow<UiState<List<HabitDailyLog>>> =
        studentLinkState.flatMapLatest { linkUi ->
            when (linkUi) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> repository.observeAllHabits(currentUserId).toSafeFlow("hábitos")
                is UiState.Success -> {
                    if (linkUi.data != null) flowOf(UiState.Success(emptyList()))
                    else repository.observeAllHabits(currentUserId).toSafeFlow("hábitos")
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Today's habit isolated strictly for the active student (works for both External Student and Coach preview)
    val todayHabitState: StateFlow<UiState<HabitDailyLog?>> =
        combine(studentLinkState, _activeHabitStudentId) { linkUi, selectedStId -> linkUi to selectedStId }
            .flatMapLatest { (linkUi, selectedStId) ->
                when (linkUi) {
                    is UiState.Loading -> flowOf(UiState.Loading)
                    is UiState.Error -> repository.observeStudentTodayHabit(currentUserId, selectedStId, currentUserId)
                        .toSafeFlow("hábitos diários")
                    is UiState.Success -> {
                        val link = linkUi.data
                        if (link != null) {
                            repository.observeStudentTodayHabit(link.trainerUid, link.studentId, currentUserId)
                                .toSafeFlow("hábitos diários")
                        } else {
                            repository.observeStudentTodayHabit(currentUserId, selectedStId, currentUserId)
                                .toSafeFlow("hábitos diários")
                        }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private fun <T> Flow<T>.toSafeFlow(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Erro ao observar $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Falha ao carregar $label."))
            }

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.toSafeFlow(label)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun setActiveHabitStudentId(studentId: String) {
        if (_activeHabitStudentId.value != studentId) {
            _activeHabitStudentId.value = studentId
        }
    }

    fun ensureProfile(displayName: String, email: String?, roleMode: RoleMode) {
        viewModelScope.launch {
            // Only ensure TrainerProfile if this user is NOT an external linked student
            val link = (studentLinkState.value as? UiState.Success)?.data
            if (link == null) {
                repository.ensureProfileExists(displayName, email, roleMode)
            }
        }
    }

    fun lookupInviteTicket(token: String) {
        val clean = token.trim()
        if (clean.length < 4) {
            _inviteLookupState.value = InviteLookupState.NotFound
            return
        }
        viewModelScope.launch {
            _inviteLookupState.value = InviteLookupState.Loading
            repository.fetchInviteTicket(clean).fold(
                onSuccess = { ticket ->
                    _inviteLookupState.value = if (ticket != null) {
                        InviteLookupState.Found(ticket)
                    } else {
                        InviteLookupState.NotFound
                    }
                },
                onFailure = { err ->
                    _inviteLookupState.value = InviteLookupState.Error(
                        err.localizedMessage ?: "Não foi possível validar o convite."
                    )
                }
            )
        }
    }

    fun clearInviteLookup() {
        _inviteLookupState.value = InviteLookupState.Idle
    }

    fun ensureInvitePublished(student: Student, trainerProfile: TrainerProfile?) {
        viewModelScope.launch {
            repository.ensureInviteTicketPublished(student, trainerProfile)
        }
    }

    fun createStandaloneInvite(
        token: String,
        trainerProfile: TrainerProfile?,
        onSuccess: (InviteTicket) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createStandaloneInviteTicket(token, trainerProfile).fold(
                onSuccess = { ticket ->
                    _events.tryEmit("Convite exclusivo ativado! Envie o código ou link ao aluno.")
                    onSuccess(ticket)
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao gerar convite.")
                }
            )
        }
    }

    fun redeemExternalInvite(
        ticket: InviteTicket,
        studentName: String,
        goal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        photoData: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.redeemExternalStudentInvite(
                ticket = ticket,
                studentName = studentName,
                goal = goal,
                weeklyFrequency = weeklyFrequency,
                injuryAlerts = injuryAlerts,
                photoData = photoData
            ).fold(
                onSuccess = {
                    _events.tryEmit("Conta conectada com ${ticket.trainerName}!")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao conectar conta do aluno.")
                }
            )
        }
    }

    fun switchRoleMode(mode: RoleMode) {
        if (currentTrainerUidOverride() != null) return // External students stay locked in Student mode
        viewModelScope.launch {
            repository.toggleRoleMode(mode).fold(
                onSuccess = { _events.tryEmit("Perfil alterado para ${mode.label}.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao alterar perfil.") }
            )
        }
    }

    fun withdrawPix(amountCents: Long, pixKey: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.recordPixWithdrawal(amountCents, pixKey).fold(
                onSuccess = {
                    _events.tryEmit("Saque Pix instantâneo confirmado!")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro no saque Pix.") }
            )
        }
    }

    fun updateTrainerPhoto(photoData: String) {
        viewModelScope.launch {
            repository.updateTrainerPhoto(photoData).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (photoData.isBlank()) "Foto de perfil removida (usando iniciais)."
                        else "Foto de perfil do Personal atualizada!"
                    )
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar foto.") }
            )
        }
    }

    fun updateStudentPhoto(studentId: String, photoData: String) {
        viewModelScope.launch {
            repository.updateStudentPhoto(studentId, photoData, currentTrainerUidOverride()).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (photoData.isBlank()) "Foto de perfil removida (usando iniciais)."
                        else "Foto de perfil atualizada!"
                    )
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar foto.") }
            )
        }
    }

    fun updateStudentEvolutionPhotos(
        studentId: String,
        beforePhotoData: String? = null,
        afterPhotoData: String? = null
    ) {
        if (studentId.isBlank()) return
        viewModelScope.launch {
            repository.updateStudentEvolutionPhotos(
                studentId = studentId,
                beforePhotoData = beforePhotoData,
                afterPhotoData = afterPhotoData,
                trainerUidOverride = currentTrainerUidOverride()
            ).fold(
                onSuccess = { _events.tryEmit("Foto de evolução salva na nuvem!") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar foto de evolução.") }
            )
        }
    }

    fun updateTrainerPixConfig(
        pixKey: String,
        pixKeyType: PixKeyType,
        recipientName: String,
        defaultMonthlyFeeCents: Long
    ) {
        viewModelScope.launch {
            repository.updateTrainerPixConfig(pixKey, pixKeyType, recipientName, defaultMonthlyFeeCents).fold(
                onSuccess = { _events.tryEmit("Chave Pix e preço padrão salvos com sucesso!") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar chave Pix.") }
            )
        }
    }

    fun updateStudentMonthlyFee(
        studentId: String,
        monthlyFeeCents: Long,
        studentName: String = "",
        createPendingCharge: Boolean = false
    ) {
        viewModelScope.launch {
            repository.updateStudentMonthlyFee(studentId, monthlyFeeCents, studentName, createPendingCharge).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (createPendingCharge && monthlyFeeCents > 0L) {
                            "Mensalidade definida e cobrança Pix pendente gerada!"
                        } else {
                            "Mensalidade do aluno atualizada!"
                        }
                    )
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar valor.") }
            )
        }
    }

    fun applyFixedFeeToAllStudents(monthlyFeeCents: Long, studentIds: List<String>) {
        viewModelScope.launch {
            repository.applyFixedFeeToAllStudents(monthlyFeeCents, studentIds).fold(
                onSuccess = { _events.tryEmit("Preço fixo aplicado para todos os alunos!") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao aplicar preço fixo.") }
            )
        }
    }

    fun saveStudentWithInvite(
        student: Student,
        createInitialBilling: Boolean,
        trainerProfile: TrainerProfile? = null,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveStudent(student, createInitialBilling, trainerProfile).fold(
                onSuccess = { id ->
                    _events.tryEmit("Aluno cadastrado e link de convite ativo!")
                    onSuccess(id)
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar aluno.") }
            )
        }
    }

    fun activateInvite(
        token: String,
        studentName: String,
        goal: String,
        weeklyFrequency: Long = 4L,
        injuryAlerts: String = "",
        existingStudentId: String? = null,
        photoData: String = "",
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.activateStudentInvite(
                token = token,
                studentName = studentName,
                goal = goal,
                weeklyFrequency = weeklyFrequency,
                injuryAlerts = injuryAlerts,
                existingStudentId = existingStudentId,
                photoData = photoData
            ).fold(
                onSuccess = { studentId ->
                    _events.tryEmit("Cadastro do aluno ativado gratuitamente!")
                    onSuccess(studentId)
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao ativar convite.") }
            )
        }
    }

    fun updateInjuryAlerts(studentId: String, alerts: String) {
        viewModelScope.launch {
            repository.updateStudentInjuryAlerts(studentId, alerts).fold(
                onSuccess = { _events.tryEmit("Prontuário clínico atualizado.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar prontuário.") }
            )
        }
    }

    fun updateStudentTrainingDays(studentId: String, trainingDays: String, weeklyFrequency: Long) {
        if (studentId.isBlank()) return
        viewModelScope.launch {
            repository.updateStudentTrainingDays(studentId, trainingDays, weeklyFrequency).fold(
                onSuccess = { _events.tryEmit("Dias de treino do aluno atualizados!") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar dias de treino.") }
            )
        }
    }

    fun deleteStudent(studentId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteStudent(studentId).fold(
                onSuccess = {
                    _events.tryEmit("Aluno removido.")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao remover aluno.") }
            )
        }
    }

    fun saveWorkout(
        workout: WorkoutPlan,
        exercises: List<ExerciseItem>,
        releaseToStudent: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveWorkout(workout, exercises, releaseToStudent).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (releaseToStudent) "Treino liberado oficialmente para o aluno!"
                        else "Rascunho de ficha salvo."
                    )
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar treino.") }
            )
        }
    }

    fun saveWorkoutTemplate(
        title: String,
        splitTab: String,
        muscleGroup: String,
        rpeTarget: Long,
        estimatedMinutes: Long,
        exercises: List<ExerciseItem>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveWorkoutTemplate(
                title = title,
                splitTab = splitTab,
                muscleGroup = muscleGroup,
                rpeTarget = rpeTarget,
                estimatedMinutes = estimatedMinutes,
                exercises = exercises
            ).fold(
                onSuccess = {
                    _events.tryEmit("Modelo salvo em 'Meus Modelos' na nuvem!")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar modelo.") }
            )
        }
    }

    fun deleteWorkoutTemplate(workoutId: String) {
        if (workoutId.isBlank()) return
        viewModelScope.launch {
            repository.deleteWorkout(workoutId).fold(
                onSuccess = { _events.tryEmit("Modelo removido da sua biblioteca.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao remover modelo.") }
            )
        }
    }

    fun deleteWorkoutPlan(workoutId: String) {
        if (workoutId.isBlank()) return
        viewModelScope.launch {
            repository.deleteWorkout(workoutId).fold(
                onSuccess = { _events.tryEmit("Ficha removida do aluno.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao remover ficha.") }
            )
        }
    }

    fun applyCuratedPackToStudent(
        student: Student,
        pack: com.example.data.CuratedWorkoutPack,
        releaseImmediately: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.applyCuratedPackToStudent(student, pack, releaseImmediately).fold(
                onSuccess = {
                    val msg = if (releaseImmediately) {
                        "Pacote ${pack.splitLabel} liberado para ${student.fullName}!"
                    } else {
                        "Pacote ${pack.splitLabel} salvo como rascunho para ${student.fullName}!"
                    }
                    _events.tryEmit(msg)
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao aplicar pacote de treinos.") }
            )
        }
    }

    fun setPendingSummary(summary: PendingWorkoutSummary) {
        _pendingSummary.value = summary
    }

    fun finishWorkoutWithSummary(
        summary: PendingWorkoutSummary,
        rpeAchieved: Long,
        studentFeedback: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.completeLiveWorkout(
                workout = summary.workout,
                durationMinutes = summary.durationMinutes,
                totalVolumeKg = summary.totalVolumeKg,
                completedSets = summary.completedSets,
                rpeAchieved = rpeAchieved,
                studentFeedback = studentFeedback,
                exerciseLogs = summary.exerciseLogs,
                trainerUidOverride = currentTrainerUidOverride()
            ).fold(
                onSuccess = {
                    val prs = summary.exerciseLogs.count { it.prAchieved }
                    _pendingSummary.value = null
                    _events.tryEmit(
                        if (prs > 0) "Treino salvo com $prs novo(s) Recorde(s) Pessoal(is)! 🏆"
                        else "Sessão finalizada e enviada ao Personal!"
                    )
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao finalizar sessão.") }
            )
        }
    }

    fun notifyWorkoutStarted(workout: WorkoutPlan) {
        viewModelScope.launch {
            repository.createNotification(
                studentName = workout.studentName.ifBlank { "Aluno" },
                title = "Treino Iniciado no App",
                body = "${workout.studentName.ifBlank { "Aluno" }} iniciou ${workout.title} (Ficha ${workout.splitTab}).",
                type = NotificationType.WORKOUT_STARTED,
                trainerUidOverride = currentTrainerUidOverride()
            )
        }
    }

    fun addSession(session: TrainingSession, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addSession(session).fold(
                onSuccess = {
                    _events.tryEmit("Sessão adicionada à agenda do dia.")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao agendar.") }
            )
        }
    }

    fun updateSessionStatus(sessionId: String, status: SessionStatus) {
        viewModelScope.launch {
            repository.updateSessionStatus(sessionId, status)
        }
    }

    fun addAssessment(assessment: BiometricAssessment, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addAssessment(assessment, currentTrainerUidOverride()).fold(
                onSuccess = {
                    _events.tryEmit("Avaliação física registrada.")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar avaliação.") }
            )
        }
    }

    fun addPayment(payment: PaymentRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addPayment(payment).fold(
                onSuccess = {
                    _events.tryEmit("Mensalidade registrada.")
                    onSuccess()
                },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao registrar cobrança.") }
            )
        }
    }

    fun markPaymentStatus(payment: PaymentRecord, status: PaymentStatus) {
        viewModelScope.launch {
            repository.updatePaymentStatus(payment, status).fold(
                onSuccess = { _events.tryEmit("Status financeiro: ${status.label}.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar pagamento.") }
            )
        }
    }

    fun deletePayment(paymentId: String) {
        if (paymentId.isBlank()) return
        viewModelScope.launch {
            repository.deletePayment(paymentId).fold(
                onSuccess = { _events.tryEmit("Cobrança removida.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao remover cobrança.") }
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id, true)
        }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(ids).fold(
                onSuccess = { _events.tryEmit("Todas as notificações marcadas como lidas.") },
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao atualizar notificações.") }
            )
        }
    }

    fun updateTodayHabit(
        studentId: String,
        waterMl: Long,
        waterGoalMl: Long,
        sleepHours: Double,
        sleepQuality: SleepQuality
    ) {
        val effectiveStudentId = (studentLinkState.value as? UiState.Success)?.data?.studentId
            ?: studentId
        viewModelScope.launch {
            repository.upsertStudentTodayHabit(
                studentId = effectiveStudentId,
                waterMl = waterMl,
                waterGoalMl = waterGoalMl,
                sleepHours = sleepHours,
                sleepQuality = sleepQuality,
                trainerUidOverride = currentTrainerUidOverride()
            ).fold(
                onSuccess = {},
                onFailure = { _events.tryEmit(it.localizedMessage ?: "Erro ao salvar hábito.") }
            )
        }
    }

    fun checkForAppUpdates(userInitiated: Boolean = false) {
        val repo = releaseRepository ?: return
        if (_appUpdateStatus.value.isChecking) return
        viewModelScope.launch {
            _appUpdateStatus.value = _appUpdateStatus.value.copy(isChecking = true, errorMessage = null)
            val result = repo.checkLatestRelease()
            _appUpdateStatus.value = result.copy(isChecking = false)
            if (userInitiated) {
                if (result.isUpdateAvailable) {
                    _events.tryEmit("Nova versão v${result.latestVersionName} disponível no site oficial!")
                } else {
                    _events.tryEmit("Você já está na versão mais recente (v${result.installedVersionName}) ✓")
                }
            }
        }
    }

    fun publishAppUpdate(versionCode: Int, versionName: String, headline: String) {
        val repo = releaseRepository ?: return
        if (!isSuperAdmin || _adminBusy.value) return
        viewModelScope.launch {
            _adminBusy.value = true
            repo.publishLatestRelease(
                versionCode = versionCode,
                versionName = versionName,
                headline = headline
            ).fold(
                onSuccess = {
                    _events.tryEmit("Aviso de atualização v$versionName enviado! Todos os apps serão notificados.")
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao publicar aviso de atualização.")
                }
            )
            _adminBusy.value = false
        }
    }

    suspend fun uploadTrainerDemoVideo(
        context: Context,
        localFile: File,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val repo = cloudVideoRepository
            ?: return Result.failure(IllegalStateException("Serviço de nuvem não inicializado."))
        return repo.uploadTrainerVideo(
            context = context,
            trainerUid = currentUserId,
            localFile = localFile,
            onProgress = onProgress
        ).also { res ->
            res.onSuccess {
                _events.tryEmit("Vídeo demonstrativo enviado para a nuvem dos seus alunos!")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao enviar vídeo para a nuvem.")
            }
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun saveBillingConfig(
        billingEnabled: Boolean,
        monthlyPriceCents: Long,
        trialDays: Int,
        asaasEnvironment: String
    ) {
        val repo = adminBillingRepository ?: return
        if (!isSuperAdmin || _adminBusy.value) return
        viewModelScope.launch {
            _adminBusy.value = true
            repo.saveBillingConfig(
                billingEnabled = billingEnabled,
                monthlyPriceCents = monthlyPriceCents,
                trialDays = trialDays,
                asaasEnvironment = asaasEnvironment
            ).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (billingEnabled) "Cobrança automática Asaas ATIVADA!"
                        else "Acesso gratuito liberado salvo!"
                    )
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao salvar configuração Asaas.")
                }
            )
            _adminBusy.value = false
        }
    }

    fun setTrainerFreeAccess(targetUid: String, granted: Boolean, note: String) {
        val repo = adminBillingRepository ?: return
        if (!isSuperAdmin || _adminBusy.value) return
        viewModelScope.launch {
            _adminBusy.value = true
            repo.setTrainerFreeAccess(targetUid, granted, note).fold(
                onSuccess = {
                    _events.tryEmit(
                        if (granted) "Personal liberado sem plano (Cortesia VIP)!"
                        else "Cortesia VIP removida."
                    )
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao atualizar acesso do Personal.")
                }
            )
            _adminBusy.value = false
        }
    }

    fun deleteTestAccount(targetUid: String) {
        val repo = adminBillingRepository ?: return
        if (!isSuperAdmin || _adminBusy.value) return
        viewModelScope.launch {
            _adminBusy.value = true
            repo.deleteAccountFirestoreData(targetUid).fold(
                onSuccess = { count ->
                    _events.tryEmit("Conta removida ($count registro(s) limpo(s)).")
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao excluir conta.")
                }
            )
            _adminBusy.value = false
        }
    }

    fun wipeAllTestAccounts(alsoCleanAdminTestData: Boolean) {
        val repo = adminBillingRepository ?: return
        if (!isSuperAdmin || _adminBusy.value) return
        viewModelScope.launch {
            _adminBusy.value = true
            repo.wipeAllTestAccounts(alsoCleanAdminTestData).fold(
                onSuccess = { summary ->
                    _events.tryEmit(
                        "Limpeza concluída! ${summary.deletedAccountsCount} conta(s) e ${summary.deletedDocsCount} registro(s) removidos."
                    )
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao limpar contas.")
                }
            )
            _adminBusy.value = false
        }
    }

    fun startAsaasCheckout(
        cpfCnpj: String,
        billingType: String,
        onUrlReady: (String) -> Unit
    ) {
        val repo = adminBillingRepository ?: return
        if (_asaasCheckoutLoading.value) return
        viewModelScope.launch {
            _asaasCheckoutLoading.value = true
            _asaasCheckoutError.value = null
            repo.createAsaasCheckout(cpfCnpj, billingType).fold(
                onSuccess = { res ->
                    _events.tryEmit("Abrindo checkout seguro do Asaas...")
                    onUrlReady(res.invoiceUrl)
                },
                onFailure = { err ->
                    _asaasCheckoutError.value = err.localizedMessage ?: "Erro ao iniciar assinatura no Asaas."
                }
            )
            _asaasCheckoutLoading.value = false
        }
    }

    fun clearAsaasCheckoutError() {
        _asaasCheckoutError.value = null
    }

    private companion object {
        const val TAG = "PersonalProVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
