package com.example.data

import com.example.util.NutritionCalculatorEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PersonalProRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário deve estar autenticado com Google.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Sessão alterada; operação recusada.")
        }
        return uid
    }

    private fun <T> observeQuery(
        path: String,
        query: Query,
        clazz: Class<T>,
        expectedAuthUid: String,
        timestampSelector: (T) -> Timestamp?
    ): Flow<List<T>> = flow {
        requireUserId(expectedAuthUid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { timestampSelector(it) ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == expectedAuthUid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun <T> observeUserCollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>,
        timestampSelector: (T) -> Timestamp?
    ): Flow<List<T>> = observeQuery(
        path = "users/$userId/$subcollection",
        query = db.collection("users").document(userId).collection(subcollection),
        clazz = clazz,
        expectedAuthUid = userId,
        timestampSelector = timestampSelector
    )

    // --- Cross-Device Student Account Link & Invite Tickets ---
    fun observeStudentLink(authUid: String): Flow<StudentLink?> = flow {
        val uid = requireUserId(authUid)
        val path = "studentLinks/$uid"
        emitAll(
            db.collection("studentLinks").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentLink::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchInviteTicket(token: String): Result<InviteTicket?> {
        val cleanToken = token.trim().take(64)
        if (cleanToken.length < 4) return Result.success(null)
        val path = "invites/$cleanToken"
        return try {
            requireUserId()
            val snap = db.collection("invites").document(cleanToken).get().await()
            if (snap.exists()) {
                Result.success(snap.toObject(InviteTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ensureInviteTicketPublished(
        student: Student,
        trainerProfile: TrainerProfile?
    ): Result<Unit> {
        val cleanToken = student.inviteToken.trim().take(64)
        if (cleanToken.length < 4 || student.id.isBlank()) return Result.success(Unit)
        val path = "invites/$cleanToken"
        return try {
            val uid = requireUserId()
            val ref = db.collection("invites").document(cleanToken)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val ticket = InviteTicket(
                    token = cleanToken,
                    trainerUid = uid,
                    trainerName = trainerProfile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
                    trainerSpecialty = trainerProfile?.specialty.orEmpty(),
                    trainerStudioName = trainerProfile?.studioName.orEmpty(),
                    trainerCref = trainerProfile?.cref.orEmpty(),
                    trainerPhotoData = trainerProfile?.photoData.orEmpty(),
                    studentId = student.id,
                    studentName = student.fullName,
                    goal = student.goal.ifBlank { "Hipertrofia" },
                    claimed = student.inviteActivated && student.studentAuthUid.isNotBlank(),
                    claimedByUid = student.studentAuthUid
                )
                ref.set(ticket.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createStandaloneInviteTicket(
        token: String,
        trainerProfile: TrainerProfile?
    ): Result<InviteTicket> {
        val cleanToken = token.trim().take(64)
        var path = "invites/$cleanToken"
        return try {
            val uid = requireUserId()
            require(cleanToken.length >= 4) { "Código de convite inválido." }
            val reservedStudentId = db.collection("users").document(uid)
                .collection("students").document().id
            val ticket = InviteTicket(
                id = cleanToken,
                token = cleanToken,
                trainerUid = uid,
                trainerName = trainerProfile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
                trainerSpecialty = trainerProfile?.specialty.orEmpty(),
                trainerStudioName = trainerProfile?.studioName.orEmpty(),
                trainerCref = trainerProfile?.cref.orEmpty(),
                trainerPhotoData = trainerProfile?.photoData.orEmpty(),
                studentId = reservedStudentId,
                studentName = "",
                goal = "",
                claimed = false,
                claimedByUid = ""
            )
            val ref = db.collection("invites").document(cleanToken)
            path = ref.path
            ref.set(ticket.toCreateMap()).await()
            Result.success(ticket)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemExternalStudentInvite(
        ticket: InviteTicket,
        studentName: String,
        goal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        photoData: String
    ): Result<StudentLink> {
        var path = "studentLinks"
        return try {
            val myUid = requireUserId()
            val cleanName = studentName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Informe seu nome para ativar seu acesso." }
            val cleanGoal = goal.trim().ifBlank { "Hipertrofia" }.take(80)
            val safeFreq = weeklyFrequency.coerceIn(1L, 7L)
            val cleanInjuries = injuryAlerts.trim().take(300)
            val cleanPhoto = photoData.take(65_000)

            // 1. Create verified /studentLinks/{myUid} (verified against /invites/{token} by security rules)
            val link = StudentLink(
                studentAuthUid = myUid,
                trainerUid = ticket.trainerUid,
                studentId = ticket.studentId,
                inviteToken = ticket.token
            )
            val linkRef = db.collection("studentLinks").document(myUid)
            path = linkRef.path
            val existingLink = linkRef.get().await()
            if (!existingLink.exists()) {
                linkRef.set(link.toCreateMap()).await()
            }

            // 2. Mark invite as claimed by this student account
            val inviteRef = db.collection("invites").document(ticket.token)
            path = inviteRef.path
            inviteRef.update(
                mapOf(
                    "claimed" to true,
                    "claimedByUid" to myUid,
                    "studentName" to cleanName,
                    "goal" to cleanGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 3. Create or update student record under trainer with student's own details (monthlyFeeCents = 0 until trainer sets it!)
            val studentRef = db.collection("users").document(ticket.trainerUid)
                .collection("students").document(ticket.studentId)
            path = studentRef.path
            val studentSnap = studentRef.get().await()
            if (studentSnap.exists()) {
                studentRef.update(
                    mapOf(
                        "inviteActivated" to true,
                        "status" to StudentStatus.ACTIVE.name,
                        "fullName" to cleanName,
                        "goal" to cleanGoal,
                        "weeklyFrequency" to safeFreq,
                        "injuryAlerts" to cleanInjuries,
                        "photoData" to cleanPhoto,
                        "studentAuthUid" to myUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val created = Student(
                    fullName = cleanName,
                    goal = cleanGoal,
                    planTier = PlanTier.GOLD.name,
                    status = StudentStatus.ACTIVE.name,
                    monthlyFeeCents = 0L,
                    adherencePercent = 100L,
                    weeklyFrequency = safeFreq,
                    injuryAlerts = cleanInjuries,
                    inviteToken = ticket.token.trim().take(64),
                    inviteActivated = true,
                    workoutReleased = false,
                    photoData = cleanPhoto,
                    studentAuthUid = myUid
                )
                studentRef.set(created.toCreateMap(ticket.trainerUid)).await()
            }

            // 4. Notify trainer in real time
            addNotificationInternal(
                uid = ticket.trainerUid,
                studentName = cleanName,
                title = "Novo Aluno Cadastrado",
                body = "$cleanName completou o cadastro pelo seu convite ($cleanGoal • ${safeFreq}x/sem). Defina a mensalidade e monte a ficha.",
                type = NotificationType.INVITE_ACTIVATED
            )

            Result.success(link)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Trainer & Linked Student Observations ---
    fun observeProfile(targetUserId: String, expectedAuthUid: String = targetUserId): Flow<TrainerProfile?> = flow {
        requireUserId(expectedAuthUid)
        val path = "users/$targetUserId"
        emitAll(
            db.collection("users").document(targetUserId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            TrainerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == expectedAuthUid) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSingleStudent(trainerUid: String, studentId: String, expectedAuthUid: String): Flow<Student?> = flow {
        requireUserId(expectedAuthUid)
        val path = "users/$trainerUid/students/$studentId"
        emitAll(
            db.collection("users").document(trainerUid).collection("students").document(studentId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == expectedAuthUid) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudentReleasedWorkouts(trainerUid: String, studentId: String, expectedAuthUid: String): Flow<List<WorkoutPlan>> =
        observeQuery(
            path = "users/$trainerUid/workouts",
            query = db.collection("users").document(trainerUid).collection("workouts")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("released", true),
            clazz = WorkoutPlan::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.updatedAt ?: it.createdAt }

    fun observeStudentWorkoutLogs(trainerUid: String, studentId: String, expectedAuthUid: String): Flow<List<WorkoutLog>> =
        observeQuery(
            path = "users/$trainerUid/workoutLogs",
            query = db.collection("users").document(trainerUid).collection("workoutLogs")
                .whereEqualTo("studentId", studentId),
            clazz = WorkoutLog::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.createdAt }

    fun observeStudentAssessments(trainerUid: String, studentId: String, expectedAuthUid: String): Flow<List<BiometricAssessment>> =
        observeQuery(
            path = "users/$trainerUid/assessments",
            query = db.collection("users").document(trainerUid).collection("assessments")
                .whereEqualTo("studentId", studentId),
            clazz = BiometricAssessment::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.createdAt }

    fun observeStudentPayments(trainerUid: String, studentId: String, expectedAuthUid: String): Flow<List<PaymentRecord>> =
        observeQuery(
            path = "users/$trainerUid/payments",
            query = db.collection("users").document(trainerUid).collection("payments")
                .whereEqualTo("studentId", studentId),
            clazz = PaymentRecord::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.createdAt }

    fun observeStudents(userId: String): Flow<List<Student>> =
        observeUserCollection(userId, "students", Student::class.java) { it.updatedAt ?: it.createdAt }

    fun observeWorkouts(userId: String): Flow<List<WorkoutPlan>> =
        observeUserCollection(userId, "workouts", WorkoutPlan::class.java) { it.updatedAt ?: it.createdAt }

    fun observeWorkoutLogs(userId: String): Flow<List<WorkoutLog>> =
        observeUserCollection(userId, "workoutLogs", WorkoutLog::class.java) { it.createdAt }

    fun observeSessions(userId: String): Flow<List<TrainingSession>> =
        observeUserCollection(userId, "sessions", TrainingSession::class.java) { it.createdAt }

    fun observeAssessments(userId: String): Flow<List<BiometricAssessment>> =
        observeUserCollection(userId, "assessments", BiometricAssessment::class.java) { it.createdAt }

    fun observePayments(userId: String): Flow<List<PaymentRecord>> =
        observeUserCollection(userId, "payments", PaymentRecord::class.java) { it.createdAt }

    fun observeNotifications(userId: String): Flow<List<CoachNotification>> =
        observeUserCollection(userId, "notifications", CoachNotification::class.java) { it.createdAt }

    fun observeAllHabits(userId: String): Flow<List<HabitDailyLog>> =
        observeUserCollection(userId, "habits", HabitDailyLog::class.java) { it.updatedAt ?: it.createdAt }

    fun observeAllChatMessages(userId: String): Flow<List<DirectChatMessage>> =
        observeUserCollection(userId, "chatMessages", DirectChatMessage::class.java) { it.createdAt }

    fun observeStudentChatMessages(
        trainerUid: String,
        studentId: String,
        expectedAuthUid: String
    ): Flow<List<DirectChatMessage>> =
        observeQuery(
            path = "users/$trainerUid/chatMessages",
            query = db.collection("users").document(trainerUid).collection("chatMessages")
                .whereEqualTo("studentId", studentId),
            clazz = DirectChatMessage::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.createdAt }

    fun observeMealPlans(userId: String): Flow<List<MealPlan>> =
        observeUserCollection(userId, "mealPlans", MealPlan::class.java) { it.updatedAt ?: it.createdAt }

    fun observeStudentReleasedMealPlan(
        trainerUid: String,
        studentId: String,
        expectedAuthUid: String
    ): Flow<List<MealPlan>> =
        observeQuery(
            path = "users/$trainerUid/mealPlans",
            query = db.collection("users").document(trainerUid).collection("mealPlans")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("released", true),
            clazz = MealPlan::class.java,
            expectedAuthUid = expectedAuthUid
        ) { it.updatedAt ?: it.createdAt }

    fun observeStudentTodayHabit(
        trainerUid: String,
        studentId: String,
        expectedAuthUid: String
    ): Flow<HabitDailyLog?> = flow {
        requireUserId(expectedAuthUid)
        val docId = habitDocId(studentId, todayDayKey())
        val path = "users/$trainerUid/habits/$docId"
        emitAll(
            db.collection("users").document(trainerUid).collection("habits").document(docId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            HabitDailyLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == expectedAuthUid) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile & Pix Mutations ---
    suspend fun ensureProfileExists(
        displayName: String,
        email: String?,
        initialRole: RoleMode
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = TrainerProfile(
                    displayName = displayName.ifBlank { "Personal Trainer" },
                    email = email,
                    roleMode = initialRole.name,
                    subscriptionStatus = SubscriptionStatus.TRIAL_7D.name,
                    withdrawnCents = 0L,
                    onboardingDone = true
                )
                docRef.set(profile.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "roleMode" to initialRole.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoleMode(newMode: RoleMode): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "roleMode" to newMode.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPixWithdrawal(amountCents: Long, pixKey: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(amountCents > 0L) { "Saldo indisponível para saque." }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "withdrawnCents" to FieldValue.increment(amountCents),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(
                uid = uid,
                studentName = "Financeiro Pix",
                title = "Saque Pix Instantâneo",
                body = "Transferência de R$ ${String.format(Locale("pt", "BR"), "%.2f", amountCents / 100.0)} para chave $pixKey concluída.",
                type = NotificationType.PIX_RECEIVED
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrainerPhoto(photoData: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "photoData" to photoData.take(65_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrainerPixConfig(
        pixKey: String,
        pixKeyType: PixKeyType,
        recipientName: String,
        defaultMonthlyFeeCents: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "pixKey" to pixKey.trim().take(120),
                    "pixKeyType" to pixKeyType.name,
                    "pixRecipientName" to recipientName.trim().take(80),
                    "defaultMonthlyFeeCents" to defaultMonthlyFeeCents.coerceIn(0L, 100_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentMonthlyFee(
        studentId: String,
        monthlyFeeCents: Long,
        studentName: String = "",
        createPendingCharge: Boolean = false
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            val safeFee = monthlyFeeCents.coerceIn(0L, 100_000_000L)
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "monthlyFeeCents" to safeFee,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (createPendingCharge && safeFee > 0L && studentName.isNotBlank()) {
                val payRef = db.collection("users").document(uid).collection("payments").document()
                path = payRef.path
                val payment = PaymentRecord(
                    studentName = studentName.trim(),
                    studentId = studentId,
                    planTier = PlanTier.GOLD.name,
                    amountCents = safeFee,
                    dueDateLabel = "Dia 05",
                    status = PaymentStatus.PENDING.name
                )
                payRef.set(payment.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyFixedFeeToAllStudents(monthlyFeeCents: Long, studentIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val safeFee = monthlyFeeCents.coerceIn(0L, 100_000_000L)
            val col = db.collection("users").document(uid).collection("students")
            studentIds.forEach { stId ->
                if (stId.isNotBlank()) {
                    val ref = col.document(stId)
                    path = ref.path
                    ref.update(
                        mapOf(
                            "monthlyFeeCents" to safeFee,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Students & Invite Publishing ---
    suspend fun saveStudent(
        student: Student,
        createInitialBilling: Boolean = false,
        trainerProfile: TrainerProfile? = null
    ): Result<String> {
        val isUpdate = student.id.isNotBlank()
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            require(student.fullName.trim().isNotEmpty()) { "Informe o nome completo do aluno." }
            require(student.goal.trim().isNotEmpty()) { "Informe o objetivo do aluno." }
            val col = db.collection("users").document(uid).collection("students")
            val docId = if (isUpdate) {
                val docRef = col.document(student.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "fullName" to student.fullName.trim().take(100),
                        "goal" to student.goal.trim().take(80),
                        "planTier" to PlanTier.fromRaw(student.planTier).name,
                        "status" to StudentStatus.fromRaw(student.status).name,
                        "monthlyFeeCents" to student.monthlyFeeCents.coerceIn(0L, 100_000_000L),
                        "adherencePercent" to student.adherencePercent.coerceIn(0L, 100L),
                        "weightKg" to student.weightKg.coerceIn(0.0, 300.0),
                        "bodyFatPercent" to student.bodyFatPercent.coerceIn(0.0, 70.0),
                        "weeklyFrequency" to student.weeklyFrequency.coerceIn(1L, 14L),
                        "injuryAlerts" to student.injuryAlerts.trim().take(300),
                        "inviteToken" to student.inviteToken.trim().take(64),
                        "inviteActivated" to student.inviteActivated,
                        "workoutReleased" to student.workoutReleased,
                        "photoData" to student.photoData.take(65_000),
                        "beforePhotoData" to student.beforePhotoData.take(95_000),
                        "afterPhotoData" to student.afterPhotoData.take(95_000),
                        "studentAuthUid" to student.studentAuthUid.trim().take(128),
                        "aiPhysiqueProfile" to student.aiPhysiqueProfile.trim().take(700),
                        "aiStrengths" to student.aiStrengths.trim().take(450),
                        "aiImprovements" to student.aiImprovements.trim().take(450),
                        "aiCoachGuidance" to student.aiCoachGuidance.trim().take(700),
                        "notes" to student.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                student.id
            } else {
                val docRef = col.document()
                path = docRef.path
                docRef.set(student.toCreateMap(uid)).await()

                // Publish top-level /invites/{token} so student can claim on their own phone
                val cleanToken = student.inviteToken.trim().take(64)
                if (cleanToken.length >= 4) {
                    val ticket = InviteTicket(
                        token = cleanToken,
                        trainerUid = uid,
                        trainerName = trainerProfile?.displayName?.ifBlank { "Personal Trainer" } ?: "Personal Trainer",
                        trainerSpecialty = trainerProfile?.specialty.orEmpty(),
                        trainerStudioName = trainerProfile?.studioName.orEmpty(),
                        trainerCref = trainerProfile?.cref.orEmpty(),
                        trainerPhotoData = trainerProfile?.photoData.orEmpty(),
                        studentId = docRef.id,
                        studentName = student.fullName.trim(),
                        goal = student.goal.trim().ifBlank { "Hipertrofia" },
                        claimed = false,
                        claimedByUid = ""
                    )
                    val inviteRef = db.collection("invites").document(cleanToken)
                    path = inviteRef.path
                    inviteRef.set(ticket.toCreateMap()).await()
                }

                if (createInitialBilling && student.monthlyFeeCents > 0L) {
                    val payRef = db.collection("users").document(uid).collection("payments").document()
                    path = payRef.path
                    val payment = PaymentRecord(
                        studentName = student.fullName.trim(),
                        studentId = docRef.id,
                        planTier = student.planTier,
                        amountCents = student.monthlyFeeCents,
                        dueDateLabel = "Dia 05",
                        status = PaymentStatus.PENDING.name
                    )
                    payRef.set(payment.toCreateMap(uid)).await()
                }
                docRef.id
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun activateStudentInvite(
        token: String,
        studentName: String,
        goal: String,
        weeklyFrequency: Long = 4L,
        injuryAlerts: String = "",
        existingStudentId: String? = null,
        photoData: String = ""
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val cleanName = studentName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Informe seu nome para ativar seu acesso." }
            val cleanGoal = goal.trim().ifBlank { "Hipertrofia" }.take(80)
            val safeFreq = weeklyFrequency.coerceIn(1L, 7L)
            val cleanInjuries = injuryAlerts.trim().take(300)
            val cleanPhoto = photoData.take(65_000)
            val col = db.collection("users").document(uid).collection("students")
            val docRef = if (!existingStudentId.isNullOrBlank()) col.document(existingStudentId) else col.document()
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updateMap = mapOf(
                    "inviteActivated" to true,
                    "status" to StudentStatus.ACTIVE.name,
                    "fullName" to cleanName,
                    "goal" to cleanGoal,
                    "weeklyFrequency" to safeFreq,
                    "injuryAlerts" to cleanInjuries,
                    "photoData" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val created = Student(
                    fullName = cleanName,
                    goal = cleanGoal,
                    planTier = PlanTier.GOLD.name,
                    status = StudentStatus.ACTIVE.name,
                    monthlyFeeCents = 0L,
                    adherencePercent = 100L,
                    weeklyFrequency = safeFreq,
                    injuryAlerts = cleanInjuries,
                    inviteToken = token.trim().take(64),
                    inviteActivated = true,
                    workoutReleased = false,
                    photoData = cleanPhoto
                )
                docRef.set(created.toCreateMap(uid)).await()
            }

            // Mark top-level invite ticket as claimed if present
            val cleanToken = token.trim().take(64)
            if (cleanToken.length >= 4) {
                try {
                    val inviteRef = db.collection("invites").document(cleanToken)
                    if (inviteRef.get().await().exists()) {
                        inviteRef.update(
                            mapOf(
                                "claimed" to true,
                                "claimedByUid" to uid,
                                "studentName" to cleanName,
                                "goal" to cleanGoal,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } catch (_: Exception) { /* Ignore if preview token wasn't published */ }
            }

            addNotificationInternal(
                uid = uid,
                studentName = cleanName,
                title = "Novo Aluno Cadastrado",
                body = "$cleanName concluiu o cadastro ($cleanGoal • ${safeFreq}x/sem). Defina o valor da mensalidade e monte a ficha.",
                type = NotificationType.INVITE_ACTIVATED
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentPhoto(
        studentId: String,
        photoData: String,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/students/$studentId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(targetTrainerUid).collection("students").document(studentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "photoData" to photoData.take(65_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentEvolutionPhotos(
        studentId: String,
        beforePhotoData: String? = null,
        afterPhotoData: String? = null,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/students/$studentId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (beforePhotoData != null) updates["beforePhotoData"] = beforePhotoData.take(95_000)
            if (afterPhotoData != null) updates["afterPhotoData"] = afterPhotoData.take(95_000)
            if (updates.size <= 1) return Result.success(Unit)

            val docRef = db.collection("users").document(targetTrainerUid).collection("students").document(studentId)
            path = docRef.path
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentInjuryAlerts(studentId: String, injuryAlerts: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "injuryAlerts" to injuryAlerts.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentTrainingDays(studentId: String, trainingDays: String, weeklyFrequency: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "trainingDays" to trainingDays.trim().take(32),
                    "weeklyFrequency" to weeklyFrequency.coerceIn(1L, 7L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Workouts CRUD + Official Release + Reusable Trainer Templates ---
    suspend fun saveWorkout(
        workout: WorkoutPlan,
        exercises: List<ExerciseItem>,
        releaseToStudent: Boolean
    ): Result<Unit> {
        var isUpdate = workout.id.isNotBlank()
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            require(workout.title.trim().isNotEmpty()) { "Informe o título da ficha." }
            require(workout.muscleGroup.trim().isNotEmpty()) { "Informe o grupamento muscular." }
            val col = db.collection("users").document(uid).collection("workouts")
            val isTemplate = workout.templateFlag
            val finalPlan = if (isTemplate) {
                workout.copy(
                    templateFlag = true,
                    released = false,
                    studentId = "",
                    studentName = ""
                )
            } else {
                workout.copy(released = releaseToStudent)
            }
            var resolvedDocId = workout.id.trim()
            if (!isTemplate && resolvedDocId.isBlank() && finalPlan.studentId.isNotBlank()) {
                val existingSameSplit = col
                    .whereEqualTo("studentId", finalPlan.studentId.trim())
                    .whereEqualTo("splitTab", finalPlan.splitTab)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { (it.getBoolean("templateFlag") ?: false) == false }
                if (existingSameSplit != null) {
                    resolvedDocId = existingSameSplit.id
                    isUpdate = true
                }
            }
            if (resolvedDocId.isNotBlank()) {
                val docRef = col.document(resolvedDocId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to finalPlan.title.trim().take(100),
                        "splitTab" to finalPlan.splitTab,
                        "muscleGroup" to finalPlan.muscleGroup.trim().take(60),
                        "studentId" to finalPlan.studentId.trim().take(128),
                        "studentName" to finalPlan.studentName.trim().take(100),
                        "estimatedMinutes" to finalPlan.estimatedMinutes.coerceIn(5L, 240L),
                        "rpeTarget" to finalPlan.rpeTarget.coerceIn(1L, 10L),
                        "templateFlag" to finalPlan.templateFlag,
                        "released" to finalPlan.released,
                        "exercises" to exercises.take(30).map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document()
                path = docRef.path
                docRef.set(finalPlan.toCreateMap(uid, exercises)).await()
            }

            if (!isTemplate && releaseToStudent) {
                if (finalPlan.studentId.isNotBlank()) {
                    val stRef = db.collection("users").document(uid)
                        .collection("students").document(finalPlan.studentId)
                    try {
                        stRef.update(
                            mapOf(
                                "workoutReleased" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (_: Exception) { /* Student may have been typed manually */ }
                }
                addNotificationInternal(
                    uid = uid,
                    studentName = finalPlan.studentName.ifBlank { "Aluno" },
                    title = "Ficha ${finalPlan.splitTab} Liberada",
                    body = "${finalPlan.title} foi liberada oficialmente para execução no app do aluno.",
                    type = NotificationType.WORKOUT_RELEASED
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Salva um modelo reutilizável privado do Personal em /users/{uid}/workouts com templateFlag = true.
     * Sempre cria um novo documento independente (nunca sobrescreve a ficha do aluno nem aparece para alunos).
     */
    suspend fun saveWorkoutTemplate(
        title: String,
        splitTab: String,
        muscleGroup: String,
        rpeTarget: Long,
        estimatedMinutes: Long,
        exercises: List<ExerciseItem>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty()) { "Informe o nome do modelo." }
            require(muscleGroup.trim().isNotEmpty()) { "Informe o grupamento muscular." }
            val safeSplit = if (splitTab.uppercase() in listOf("A", "B", "C", "D", "E")) splitTab.uppercase() else "A"
            val templatePlan = WorkoutPlan(
                userId = uid,
                title = title.trim().take(100),
                splitTab = safeSplit,
                muscleGroup = muscleGroup.trim().take(60),
                studentId = "",
                studentName = "",
                estimatedMinutes = estimatedMinutes.coerceIn(5L, 240L),
                rpeTarget = rpeTarget.coerceIn(1L, 10L),
                templateFlag = true,
                released = false,
                completedCount = 0L
            )
            val docRef = db.collection("users").document(uid).collection("workouts").document()
            path = docRef.path
            docRef.set(templatePlan.toCreateMap(uid, exercises)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Aplica um pacote completo (ex: ABC, ABCD ou ABCDE) para um aluno em 1 toque,
     * atualizando fichas existentes do mesmo split ou criando novas, com liberação imediata opcional.
     */
    suspend fun applyCuratedPackToStudent(
        student: Student,
        pack: CuratedWorkoutPack,
        releaseImmediately: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Selecione um aluno para aplicar o pacote." }
            require(pack.splits.isNotEmpty()) { "Pacote sem fichas configuradas." }
            val col = db.collection("users").document(uid).collection("workouts")

            val existingDocs = col
                .whereEqualTo("studentId", student.id)
                .get()
                .await()
                .documents
                .filter { (it.getBoolean("templateFlag") ?: false) == false }

            val existingBySplit = existingDocs.associateBy { (it.getString("splitTab") ?: "").uppercase() }

            for (split in pack.splits) {
                val safeSplit = split.splitTab.uppercase()
                val plan = WorkoutPlan(
                    userId = uid,
                    title = split.title.trim().take(100),
                    splitTab = safeSplit,
                    muscleGroup = split.muscleGroup.trim().take(60),
                    studentId = student.id,
                    studentName = student.fullName,
                    estimatedMinutes = split.estimatedMinutes.coerceIn(5L, 240L),
                    rpeTarget = split.rpeTarget.coerceIn(1L, 10L),
                    templateFlag = false,
                    released = releaseImmediately,
                    completedCount = 0L
                )
                val existingDoc = existingBySplit[safeSplit]
                if (existingDoc != null) {
                    val docRef = col.document(existingDoc.id)
                    path = docRef.path
                    docRef.update(
                        mapOf(
                            "title" to plan.title,
                            "splitTab" to plan.splitTab,
                            "muscleGroup" to plan.muscleGroup,
                            "studentId" to plan.studentId,
                            "studentName" to plan.studentName,
                            "estimatedMinutes" to plan.estimatedMinutes,
                            "rpeTarget" to plan.rpeTarget,
                            "templateFlag" to false,
                            "released" to releaseImmediately,
                            "exercises" to split.exercises.take(30).map { it.toMap() },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val docRef = col.document()
                    path = docRef.path
                    docRef.set(plan.toCreateMap(uid, split.exercises)).await()
                }
            }

            if (releaseImmediately) {
                val stRef = db.collection("users").document(uid)
                    .collection("students").document(student.id)
                try {
                    stRef.update(
                        mapOf(
                            "workoutReleased" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) { }

                val splitNames = pack.splits.joinToString(", ") { it.splitTab.uppercase() }
                addNotificationInternal(
                    uid = uid,
                    studentName = student.fullName.ifBlank { "Aluno" },
                    title = "Pacote ${pack.splits.size} Fichas Liberado",
                    body = "${pack.name} (Fichas $splitNames) liberado oficialmente para ${student.fullName}.",
                    type = NotificationType.WORKOUT_RELEASED
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(workoutId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun completeLiveWorkout(
        workout: WorkoutPlan,
        durationMinutes: Long,
        totalVolumeKg: Double,
        completedSets: Long,
        rpeAchieved: Long,
        studentFeedback: String,
        exerciseLogs: List<ExerciseLogEntry> = emptyList(),
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/workoutLogs"
        return try {
            requireUserId()
            val logRef = db.collection("users").document(targetTrainerUid).collection("workoutLogs").document()
            path = logRef.path
            val cleanEntries = exerciseLogs.take(30)
            val prCount = cleanEntries.count { it.prAchieved }.toLong().coerceIn(0L, 30L)
            val log = WorkoutLog(
                workoutId = workout.id.ifBlank { "manual" },
                workoutTitle = workout.title.ifBlank { "Treino ${workout.splitTab}" },
                studentId = workout.studentId,
                studentName = workout.studentName.ifBlank { "Aluno" },
                durationMinutes = durationMinutes.coerceIn(1L, 360L),
                totalVolumeKg = totalVolumeKg.coerceIn(0.0, 500_000.0),
                completedSets = completedSets.coerceIn(0L, 500L),
                rpeAchieved = rpeAchieved.coerceIn(1L, 10L),
                studentFeedback = studentFeedback.trim().take(500),
                prCount = prCount
            )
            logRef.set(log.toCreateMap(targetTrainerUid, cleanEntries)).await()

            if (workout.id.isNotBlank()) {
                val wkRef = db.collection("users").document(targetTrainerUid).collection("workouts").document(workout.id)
                path = wkRef.path
                wkRef.update(
                    mapOf(
                        "completedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val prBanner = if (prCount > 0L) " • 🏆 $prCount NOVO(S) PR!" else ""
            addNotificationInternal(
                uid = targetTrainerUid,
                studentName = log.studentName,
                title = "Treino Concluído • RPE ${log.rpeAchieved}/10$prBanner".take(100),
                body = buildString {
                    append("${log.workoutTitle} (${String.format("%.0f", log.totalVolumeKg)} kg • ${log.durationMinutes} min)")
                    if (prCount > 0L) {
                        val prNames = cleanEntries.filter { it.prAchieved }.take(2).joinToString(", ") {
                            "${it.name} (${String.format("%.0f", it.weightKg)}kg)"
                        }
                        if (prNames.isNotBlank()) append(" • PRs: $prNames")
                    }
                    if (log.studentFeedback.isNotBlank()) append(" — \"${log.studentFeedback}\"")
                }.take(500),
                type = NotificationType.WORKOUT_COMPLETED
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Sessions ---
    suspend fun addSession(session: TrainingSession): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            require(session.studentName.trim().isNotEmpty()) { "Informe o aluno." }
            val docRef = db.collection("users").document(uid).collection("sessions").document()
            path = docRef.path
            docRef.set(session.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSessionStatus(sessionId: String, status: SessionStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Biometric Assessments & AI Vision Physique Sync ---
    suspend fun addAssessment(
        assessment: BiometricAssessment,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/assessments"
        return try {
            requireUserId()
            require(assessment.studentName.trim().isNotEmpty()) { "Informe o nome do aluno." }
            val docRef = db.collection("users").document(targetTrainerUid).collection("assessments").document()
            path = docRef.path
            docRef.set(assessment.toCreateMap(targetTrainerUid)).await()

            // Keep student's summary biometrics synced when student/trainer logs weight or BF
            if (assessment.studentId.isNotBlank() && (assessment.weightKg > 0.0 || assessment.bodyFatPercent > 0.0)) {
                try {
                    val stRef = db.collection("users").document(targetTrainerUid)
                        .collection("students").document(assessment.studentId)
                    stRef.update(
                        mapOf(
                            "weightKg" to assessment.weightKg.coerceIn(0.0, 300.0),
                            "bodyFatPercent" to assessment.bodyFatPercent.coerceIn(0.0, 70.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) { /* Non-fatal if student doc not found */ }
            }

            // Notify Personal Trainer (feeds real-time radar + FCM push trigger)
            val studentLabel = assessment.studentName.trim().ifBlank { "Aluno" }
            val metricsSummary = buildList {
                if (assessment.weightKg > 0.0) add("${"%.1f".format(assessment.weightKg)} kg")
                if (assessment.bodyFatPercent > 0.0) add("${"%.1f".format(assessment.bodyFatPercent)}% gord.")
                if (assessment.leanMassKg > 0.0) add("${"%.1f".format(assessment.leanMassKg)} kg massa magra")
            }.joinToString(" • ")
            addNotificationInternal(
                uid = targetTrainerUid,
                studentName = studentLabel,
                title = "Nova Avaliação Física Enviada",
                body = buildString {
                    append("$studentLabel registrou uma nova avaliação física")
                    if (metricsSummary.isNotBlank()) append(": $metricsSummary")
                    if (assessment.notes.isNotBlank()) append(" — \"${assessment.notes.take(120)}\"")
                }.take(500),
                type = NotificationType.BIOMETRIC_ASSESSMENT
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiPhysiqueEvaluation(
        studentId: String,
        studentName: String,
        assessment: BiometricAssessment,
        aiPhysiqueProfile: String,
        aiStrengths: String,
        aiImprovements: String,
        aiCoachGuidance: String,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/assessments"
        return try {
            requireUserId()
            // 1. Save AI Vision BiometricAssessment record
            val docRef = db.collection("users").document(targetTrainerUid).collection("assessments").document()
            path = docRef.path
            docRef.set(assessment.toCreateMap(targetTrainerUid)).await()

            // 2. Sync AI physique profile & characteristics directly onto the Student doc (visible to Personal & Coach AI)
            if (studentId.isNotBlank()) {
                val stRef = db.collection("users").document(targetTrainerUid)
                    .collection("students").document(studentId)
                path = stRef.path
                stRef.update(
                    mapOf(
                        "weightKg" to assessment.weightKg.coerceIn(0.0, 300.0),
                        "bodyFatPercent" to assessment.bodyFatPercent.coerceIn(0.0, 70.0),
                        "aiPhysiqueProfile" to aiPhysiqueProfile.trim().take(700),
                        "aiStrengths" to aiStrengths.trim().take(450),
                        "aiImprovements" to aiImprovements.trim().take(450),
                        "aiCoachGuidance" to aiCoachGuidance.trim().take(700),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Notify the Personal Trainer immediately with the AI's findings!
            path = "users/$targetTrainerUid/notifications"
            addNotificationInternal(
                uid = targetTrainerUid,
                studentName = studentName.ifBlank { "Aluno" },
                title = "Nova Avaliação Física por IA",
                body = buildString {
                    append("${studentName.ifBlank { "Aluno" }} avaliou o físico por foto com IA")
                    if (assessment.bodyFatPercent > 0) append(" (~${"%.1f".format(assessment.bodyFatPercent)}% gord.)")
                    if (aiCoachGuidance.isNotBlank()) append(". Foco sugerido: ${aiCoachGuidance.take(180)}")
                }.take(500),
                type = NotificationType.AI_ASSESSMENT
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Payments ---
    suspend fun addPayment(payment: PaymentRecord): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
        return try {
            val uid = requireUserId()
            require(payment.studentName.trim().isNotEmpty()) { "Informe o nome do aluno." }
            val docRef = db.collection("users").document(uid).collection("payments").document()
            path = docRef.path
            docRef.set(payment.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePaymentStatus(payment: PaymentRecord, status: PaymentStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/${payment.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("payments").document(payment.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (status == PaymentStatus.PAID) {
                addNotificationInternal(
                    uid = uid,
                    studentName = payment.studentName,
                    title = "Pix Recebido",
                    body = "Mensalidade de ${payment.studentName} confirmada via Pix.",
                    type = NotificationType.PIX_RECEIVED
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("payments").document(paymentId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    suspend fun createNotification(
        studentName: String,
        title: String,
        body: String,
        type: NotificationType,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/notifications"
        return try {
            requireUserId()
            path = "users/$targetTrainerUid/notifications"
            addNotificationInternal(targetTrainerUid, studentName, title, body, type)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String, read: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document(notificationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "readFlag" to read,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("notifications")
            notificationIds.forEach { id ->
                if (id.isNotBlank()) {
                    val ref = col.document(id)
                    path = ref.path
                    ref.update(
                        mapOf(
                            "readFlag" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Daily Habits (Water + Sleep) — Isolated per Student ---
    suspend fun upsertStudentTodayHabit(
        studentId: String,
        waterMl: Long,
        waterGoalMl: Long,
        sleepHours: Double,
        sleepQuality: SleepQuality,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        val todayKey = todayDayKey()
        val docId = habitDocId(studentId, todayKey)
        var path = "users/$targetTrainerUid/habits/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(targetTrainerUid).collection("habits").document(docId)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "waterMl" to waterMl.coerceIn(0L, 15000L),
                        "waterGoalMl" to waterGoalMl.coerceIn(500L, 10000L),
                        "sleepHours" to sleepHours.coerceIn(0.0, 24.0),
                        "sleepQuality" to sleepQuality.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val habit = HabitDailyLog(
                    studentId = studentId,
                    dayKey = todayKey,
                    waterMl = waterMl,
                    waterGoalMl = waterGoalMl,
                    sleepHours = sleepHours,
                    sleepQuality = sleepQuality.name
                )
                docRef.set(habit.toCreateMap(targetTrainerUid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Real-Time Direct Chat (Personal Trainer <-> Linked Student) ---
    suspend fun sendDirectChatMessage(
        studentId: String,
        studentName: String,
        senderRole: String,
        senderName: String,
        text: String,
        photoData: String = "",
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/chatMessages"
        return try {
            requireUserId()
            val cleanStudentId = studentId.trim().take(128)
            require(cleanStudentId.isNotEmpty()) { "Selecione um aluno para enviar a mensagem." }
            val cleanText = text.trim().take(1000)
            val cleanPhoto = photoData.take(95_000)
            require(cleanText.isNotEmpty() || cleanPhoto.isNotEmpty()) { "Digite uma mensagem ou anexe uma foto." }

            val cleanRole = if (senderRole == "STUDENT") "STUDENT" else "TRAINER"
            val docRef = db.collection("users").document(targetTrainerUid).collection("chatMessages").document()
            path = docRef.path
            val msg = DirectChatMessage(
                studentId = cleanStudentId,
                studentName = studentName.trim().ifBlank { "Aluno" },
                senderRole = cleanRole,
                senderName = senderName.trim().ifBlank { if (cleanRole == "STUDENT") "Aluno" else "Personal Trainer" },
                text = cleanText,
                photoData = cleanPhoto,
                readByTrainer = cleanRole == "TRAINER",
                readByStudent = cleanRole == "STUDENT"
            )
            docRef.set(msg.toCreateMap(targetTrainerUid)).await()

            // Alert trainer in real time when the student sends a direct message
            if (cleanRole == "STUDENT") {
                path = "users/$targetTrainerUid/notifications"
                val preview = when {
                    cleanText.isNotBlank() && cleanPhoto.isNotBlank() -> "📷 Foto • ${cleanText.take(220)}"
                    cleanPhoto.isNotBlank() -> "📷 Enviou uma foto no Chat Direto."
                    else -> cleanText.take(260)
                }
                addNotificationInternal(
                    uid = targetTrainerUid,
                    studentName = studentName.trim().ifBlank { "Aluno" },
                    title = "Nova Mensagem no Chat",
                    body = preview,
                    type = NotificationType.DIRECT_MESSAGE
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markChatMessagesRead(
        messageIds: List<String>,
        byRole: String,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        var path = "users/$targetTrainerUid/chatMessages"
        return try {
            requireUserId()
            val fieldName = if (byRole == "STUDENT") "readByStudent" else "readByTrainer"
            val col = db.collection("users").document(targetTrainerUid).collection("chatMessages")
            messageIds.distinct().take(40).forEach { msgId ->
                if (msgId.isNotBlank()) {
                    val ref = col.document(msgId)
                    path = ref.path
                    ref.update(
                        mapOf(
                            fieldName to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Personalized Meal Plans & Macro Targets ---
    suspend fun saveMealPlan(
        plan: MealPlan,
        meals: List<MealEntry>,
        releaseToStudent: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mealPlans"
        return try {
            val uid = requireUserId()
            val cleanStudentId = plan.studentId.trim().take(128)
            require(cleanStudentId.isNotEmpty()) { "Selecione um aluno para o plano alimentar." }
            val cleanTitle = plan.title.trim().take(100).ifBlank { "Plano Alimentar" }
            val cleanStudentName = plan.studentName.trim().take(100).ifBlank { "Aluno" }
            val cleanMeals = meals.take(12).mapIndexed { idx, entry ->
                entry.copy(id = entry.id.trim().ifBlank { "meal_${idx + 1}" })
            }
            val finalPlan = plan.copy(
                studentId = cleanStudentId,
                studentName = cleanStudentName,
                title = cleanTitle,
                caloriesTarget = plan.caloriesTarget.coerceIn(800L, 10000L),
                proteinGrams = plan.proteinGrams.coerceIn(20L, 600L),
                carbsGrams = plan.carbsGrams.coerceIn(0L, 1200L),
                fatGrams = plan.fatGrams.coerceIn(10L, 400L),
                waterGoalMl = plan.waterGoalMl.coerceIn(500L, 10000L),
                coachNotes = plan.coachNotes.trim().take(1000),
                released = releaseToStudent
            )
            val docRef = db.collection("users").document(uid).collection("mealPlans").document(cleanStudentId)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to finalPlan.studentName,
                        "title" to finalPlan.title,
                        "caloriesTarget" to finalPlan.caloriesTarget,
                        "proteinGrams" to finalPlan.proteinGrams,
                        "carbsGrams" to finalPlan.carbsGrams,
                        "fatGrams" to finalPlan.fatGrams,
                        "waterGoalMl" to finalPlan.waterGoalMl,
                        "meals" to cleanMeals.map { it.toMap() },
                        "coachNotes" to finalPlan.coachNotes,
                        "released" to finalPlan.released,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(finalPlan.toCreateMap(uid, cleanMeals)).await()
            }

            if (releaseToStudent) {
                addNotificationInternal(
                    uid = uid,
                    studentName = finalPlan.studentName,
                    title = "Plano Alimentar Liberado",
                    body = "${finalPlan.title} (${finalPlan.caloriesTarget} kcal • P:${finalPlan.proteinGrams}g C:${finalPlan.carbsGrams}g G:${finalPlan.fatGrams}g) liberado no app do aluno.",
                    type = NotificationType.MEAL_PLAN_RELEASED
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMealPlan(studentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mealPlans/$studentId"
        return try {
            val uid = requireUserId()
            val cleanStudentId = studentId.trim().take(128)
            if (cleanStudentId.isEmpty()) return Result.success(Unit)
            val docRef = db.collection("users").document(uid).collection("mealPlans").document(cleanStudentId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStudentMealCheckIn(
        studentId: String,
        mealPlan: MealPlan,
        mealId: String,
        currentHabit: HabitDailyLog?,
        trainerUidOverride: String? = null
    ): Result<Unit> {
        val targetTrainerUid = trainerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
        val todayKey = todayDayKey()
        val cleanStudentId = studentId.trim().take(128).ifBlank { mealPlan.studentId }
        val docId = habitDocId(cleanStudentId, todayKey)
        var path = "users/$targetTrainerUid/habits/$docId"
        return try {
            requireUserId()
            val currentCompleted = currentHabit?.completedMealIds.orEmpty().toMutableList()
            if (mealId in currentCompleted) {
                currentCompleted.remove(mealId)
            } else {
                currentCompleted.add(mealId)
            }
            val cleanedIds = currentCompleted.distinct().take(12)
            val progress = NutritionCalculatorEngine.computeDailyProgress(mealPlan, cleanedIds)

            val docRef = db.collection("users").document(targetTrainerUid).collection("habits").document(docId)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completedMealIds" to cleanedIds,
                        "consumedCalories" to progress.consumedCalories.coerceIn(0L, 20000L),
                        "consumedProteinG" to progress.consumedProteinG.coerceIn(0L, 1000L),
                        "consumedCarbsG" to progress.consumedCarbsG.coerceIn(0L, 2000L),
                        "consumedFatG" to progress.consumedFatG.coerceIn(0L, 600L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val habit = HabitDailyLog(
                    studentId = cleanStudentId,
                    dayKey = todayKey,
                    waterMl = currentHabit?.waterMl ?: 0L,
                    waterGoalMl = mealPlan.waterGoalMl.coerceIn(500L, 10000L),
                    sleepHours = currentHabit?.sleepHours ?: 7.5,
                    sleepQuality = currentHabit?.sleepQuality ?: SleepQuality.BOM.name,
                    completedMealIds = cleanedIds,
                    consumedCalories = progress.consumedCalories,
                    consumedProteinG = progress.consumedProteinG,
                    consumedCarbsG = progress.consumedCarbsG,
                    consumedFatG = progress.consumedFatG
                )
                docRef.set(habit.toCreateMap(targetTrainerUid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun addNotificationInternal(
        uid: String,
        studentName: String,
        title: String,
        body: String,
        type: NotificationType
    ) {
        val ref = db.collection("users").document(uid).collection("notifications").document()
        val n = CoachNotification(
            studentName = studentName,
            title = title,
            body = body,
            type = type.name,
            readFlag = false
        )
        ref.set(n.toCreateMap(uid)).await()
    }

    companion object {
        fun todayDayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun habitDocId(studentId: String, dayKey: String): String =
            if (studentId.isNotBlank()) "${studentId}_$dayKey" else dayKey
    }
}
