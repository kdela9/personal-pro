package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class RoleMode(val label: String) {
    TRAINER("Personal"),
    STUDENT("Aluno"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String?): RoleMode =
            entries.firstOrNull { it.name == raw } ?: TRAINER
    }
}

enum class SubscriptionStatus(val label: String) {
    TRIAL_7D("Acesso Liberado"),
    ACTIVE_PRO("Plano Pro (Asaas)"),
    FREE_VIP("Cortesia VIP"),
    PAST_DUE("Pagamento Pendente"),
    EXPIRED("Plano Expirado");

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: TRIAL_7D
    }
}

enum class PlanTier(val label: String) {
    VIP_BLACK("Consultoria"),
    GOLD("Personal"),
    ESSENTIAL("Padrão");

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class PixKeyType(val label: String) {
    CPF("CPF"),
    CNPJ("CNPJ"),
    EMAIL("E-mail"),
    TELEFONE("Telefone"),
    ALEATORIA("Aleatória");

    companion object {
        fun fromRaw(raw: String?): PixKeyType =
            entries.firstOrNull { it.name == raw } ?: CPF
    }
}

enum class StudentStatus(val label: String) {
    ACTIVE("Ativo"),
    PENDING("Aguardando"),
    PAUSED("Pausado");

    companion object {
        fun fromRaw(raw: String?): StudentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class SessionStatus(val label: String) {
    SCHEDULED("Confirmado"),
    COMPLETED("Concluído"),
    MISSED("Pendente");

    companion object {
        fun fromRaw(raw: String?): SessionStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Pago"),
    PENDING("Pendente"),
    OVERDUE("Em Atraso");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationType(val label: String) {
    CHECKIN("Check-in"),
    WORKOUT_STARTED("Treino Iniciado"),
    WORKOUT_COMPLETED("Treino Concluído"),
    PIX_RECEIVED("Pix Recebido"),
    INVITE_ACTIVATED("Convite Ativado"),
    WORKOUT_RELEASED("Ficha Liberada"),
    AI_ASSESSMENT("Avaliação IA"),
    BIOMETRIC_ASSESSMENT("Avaliação Física"),
    DIRECT_MESSAGE("Mensagem no Chat"),
    MEAL_PLAN_RELEASED("Plano Alimentar");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: CHECKIN
    }
}

enum class SleepQuality(val label: String) {
    OTIMO("Ótimo"),
    BOM("Bom"),
    REGULAR("Regular"),
    BAIXO("Baixo");

    companion object {
        fun fromRaw(raw: String?): SleepQuality =
            entries.firstOrNull { it.name == raw } ?: BOM
    }
}

@Keep
@IgnoreExtraProperties
data class TrainerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val specialty: String = "Alta Performance & Hipertrofia",
    val cref: String = "CREF 091234-G/SP",
    val studioName: String = "PERSONAL PRO Studio",
    val roleMode: String = RoleMode.TRAINER.name,
    val subscriptionStatus: String = SubscriptionStatus.TRIAL_7D.name,
    val withdrawnCents: Long = 0L,
    val photoData: String = "",
    val pixKey: String = "",
    val pixKeyType: String = PixKeyType.CPF.name,
    val pixRecipientName: String = "",
    val defaultMonthlyFeeCents: Long = 35000L,
    val freeAccessGranted: Boolean = false,
    val freeAccessNote: String = "",
    val asaasCustomerId: String = "",
    val asaasSubscriptionId: String = "",
    val subscriptionValidUntilMs: Long = 0L,
    val onboardingDone: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "displayName" to displayName.trim().take(80).ifBlank { "Personal Trainer" },
            "email" to email?.trim()?.take(120),
            "specialty" to specialty.trim().take(80),
            "cref" to cref.trim().take(40),
            "studioName" to studioName.trim().take(80),
            "roleMode" to RoleMode.fromRaw(roleMode).name,
            "subscriptionStatus" to SubscriptionStatus.fromRaw(subscriptionStatus).name,
            "withdrawnCents" to withdrawnCents.coerceIn(0L, 1_000_000_000L),
            "photoData" to photoData.take(65_000),
            "pixKey" to pixKey.trim().take(120),
            "pixKeyType" to PixKeyType.fromRaw(pixKeyType).name,
            "pixRecipientName" to pixRecipientName.trim().take(80),
            "defaultMonthlyFeeCents" to defaultMonthlyFeeCents.coerceIn(0L, 100_000_000L),
            "onboardingDone" to onboardingDone,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val goal: String = "Hipertrofia",
    val planTier: String = PlanTier.VIP_BLACK.name,
    val status: String = StudentStatus.PENDING.name,
    val monthlyFeeCents: Long = 45000L,
    val adherencePercent: Long = 90L,
    val weightKg: Double = 0.0,
    val bodyFatPercent: Double = 0.0,
    val weeklyFrequency: Long = 4L,
    val trainingDays: String = "",
    val injuryAlerts: String = "",
    val inviteToken: String = "",
    val inviteActivated: Boolean = false,
    val workoutReleased: Boolean = false,
    val photoData: String = "",
    val beforePhotoData: String = "",
    val afterPhotoData: String = "",
    val studentAuthUid: String = "",
    val aiPhysiqueProfile: String = "",
    val aiStrengths: String = "",
    val aiImprovements: String = "",
    val aiCoachGuidance: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName.trim().take(100),
        "goal" to goal.trim().take(80),
        "planTier" to PlanTier.fromRaw(planTier).name,
        "status" to StudentStatus.fromRaw(status).name,
        "monthlyFeeCents" to monthlyFeeCents.coerceIn(0L, 100_000_000L),
        "adherencePercent" to adherencePercent.coerceIn(0L, 100L),
        "weightKg" to weightKg.coerceIn(0.0, 300.0),
        "bodyFatPercent" to bodyFatPercent.coerceIn(0.0, 70.0),
        "weeklyFrequency" to weeklyFrequency.coerceIn(1L, 14L),
        "trainingDays" to trainingDays.trim().take(32),
        "injuryAlerts" to injuryAlerts.trim().take(300),
        "inviteToken" to inviteToken.trim().take(64),
        "inviteActivated" to inviteActivated,
        "workoutReleased" to workoutReleased,
        "photoData" to photoData.take(65_000),
        "beforePhotoData" to beforePhotoData.take(95_000),
        "afterPhotoData" to afterPhotoData.take(95_000),
        "studentAuthUid" to studentAuthUid.trim().take(128),
        "aiPhysiqueProfile" to aiPhysiqueProfile.trim().take(700),
        "aiStrengths" to aiStrengths.trim().take(450),
        "aiImprovements" to aiImprovements.trim().take(450),
        "aiCoachGuidance" to aiCoachGuidance.trim().take(700),
        "notes" to notes.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ExerciseItem(
    val name: String = "",
    val sets: Long = 4L,
    val reps: String = "10-12",
    val weightKg: Double = 20.0,
    val restSec: Long = 60L,
    val tempo: String = "3-1-1-0",
    val demoVideoUri: String = "",
    val customByTrainer: Boolean = false,
    val executionCues: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(80),
        "sets" to sets.coerceIn(1L, 20L),
        "reps" to reps.trim().take(20),
        "weightKg" to weightKg.coerceIn(0.0, 1000.0),
        "restSec" to restSec.coerceIn(10L, 600L),
        "tempo" to tempo.trim().take(20),
        "demoVideoUri" to demoVideoUri.trim().take(500),
        "customByTrainer" to customByTrainer,
        "executionCues" to executionCues.trim().take(300)
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): ExerciseItem = ExerciseItem(
            name = (raw["name"] as? String).orEmpty(),
            sets = (raw["sets"] as? Number)?.toLong() ?: 4L,
            reps = (raw["reps"] as? String) ?: "10-12",
            weightKg = (raw["weightKg"] as? Number)?.toDouble() ?: 0.0,
            restSec = (raw["restSec"] as? Number)?.toLong() ?: 60L,
            tempo = (raw["tempo"] as? String) ?: "3-1-1-0",
            demoVideoUri = (raw["demoVideoUri"] as? String).orEmpty(),
            customByTrainer = (raw["customByTrainer"] as? Boolean) ?: false,
            executionCues = (raw["executionCues"] as? String).orEmpty()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val splitTab: String = "A",
    val muscleGroup: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val estimatedMinutes: Long = 50L,
    val rpeTarget: Long = 8L,
    val templateFlag: Boolean = false,
    val released: Boolean = false,
    val completedCount: Long = 0L,
    val exercises: List<Map<String, Any>> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun parsedExercises(): List<ExerciseItem> = exercises.map { ExerciseItem.fromRawMap(it) }

    fun toCreateMap(uid: String, items: List<ExerciseItem>): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(100),
        "splitTab" to (if (splitTab in listOf("A", "B", "C", "D", "E")) splitTab else "A"),
        "muscleGroup" to muscleGroup.trim().take(60),
        "studentId" to studentId.trim().take(128),
        "studentName" to studentName.trim().take(100),
        "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 240L),
        "rpeTarget" to rpeTarget.coerceIn(1L, 10L),
        "templateFlag" to templateFlag,
        "released" to released,
        "completedCount" to completedCount.coerceIn(0L, 100_000L),
        "exercises" to items.take(30).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ExerciseLogEntry(
    val name: String = "",
    val weightKg: Double = 0.0,
    val reps: Long = 10L,
    val setsCompleted: Long = 1L,
    val estimated1RmKg: Double = 0.0,
    val volumeKg: Double = 0.0,
    val prAchieved: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(80),
        "weightKg" to weightKg.coerceIn(0.0, 1000.0),
        "reps" to reps.coerceIn(1L, 200L),
        "setsCompleted" to setsCompleted.coerceIn(0L, 30L),
        "estimated1RmKg" to estimated1RmKg.coerceIn(0.0, 2000.0),
        "volumeKg" to volumeKg.coerceIn(0.0, 500_000.0),
        "prAchieved" to prAchieved
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>): ExerciseLogEntry = ExerciseLogEntry(
            name = (raw["name"] as? String).orEmpty(),
            weightKg = (raw["weightKg"] as? Number)?.toDouble() ?: 0.0,
            reps = (raw["reps"] as? Number)?.toLong() ?: 10L,
            setsCompleted = (raw["setsCompleted"] as? Number)?.toLong() ?: 1L,
            estimated1RmKg = (raw["estimated1RmKg"] as? Number)?.toDouble() ?: 0.0,
            volumeKg = (raw["volumeKg"] as? Number)?.toDouble() ?: 0.0,
            prAchieved = (raw["prAchieved"] as? Boolean) ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workoutId: String = "",
    val workoutTitle: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val durationMinutes: Long = 45L,
    val totalVolumeKg: Double = 0.0,
    val completedSets: Long = 0L,
    val rpeAchieved: Long = 8L,
    val studentFeedback: String = "",
    val exerciseLogs: List<Map<String, Any>> = emptyList(),
    val prCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun parsedExerciseLogs(): List<ExerciseLogEntry> = exerciseLogs.map { ExerciseLogEntry.fromRawMap(it) }

    fun toCreateMap(uid: String, entries: List<ExerciseLogEntry> = parsedExerciseLogs()): Map<String, Any> {
        val cleanEntries = entries.take(30)
        val computedPrCount = if (prCount > 0L) prCount else cleanEntries.count { it.prAchieved }.toLong()
        return mapOf(
            "userId" to uid,
            "workoutId" to workoutId.trim().take(128).ifBlank { "manual" },
            "workoutTitle" to workoutTitle.trim().take(100),
            "studentId" to studentId.trim().take(128),
            "studentName" to studentName.trim().take(100),
            "durationMinutes" to durationMinutes.coerceIn(1L, 360L),
            "totalVolumeKg" to totalVolumeKg.coerceIn(0.0, 500_000.0),
            "completedSets" to completedSets.coerceIn(0L, 500L),
            "rpeAchieved" to rpeAchieved.coerceIn(1L, 10L),
            "studentFeedback" to studentFeedback.trim().take(500),
            "exerciseLogs" to cleanEntries.map { it.toMap() },
            "prCount" to computedPrCount.coerceIn(0L, 30L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TrainingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val title: String = "",
    val dayKey: String = "",
    val timeSlot: String = "08:00",
    val location: String = "Studio Aura",
    val status: String = SessionStatus.SCHEDULED.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentName" to studentName.trim().take(100),
        "studentId" to studentId.trim().take(128),
        "title" to title.trim().take(100),
        "dayKey" to dayKey.trim().take(16),
        "timeSlot" to timeSlot.trim().take(16),
        "location" to location.trim().take(80),
        "status" to SessionStatus.fromRaw(status).name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BiometricAssessment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val weightKg: Double = 0.0,
    val bodyFatPercent: Double = 0.0,
    val leanMassKg: Double = 0.0,
    val restingHr: Long = 0L,
    val vo2Max: Double = 0.0,
    val chestCm: Double = 0.0,
    val waistCm: Double = 0.0,
    val hipCm: Double = 0.0,
    val armCm: Double = 0.0,
    val thighCm: Double = 0.0,
    val source: String = "MANUAL",
    val aiSummary: String = "",
    val aiGainsAndLosses: String = "",
    val aiCoachNotes: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentName" to studentName.trim().take(100),
        "studentId" to studentId.trim().take(128),
        "weightKg" to weightKg.coerceIn(0.0, 300.0),
        "bodyFatPercent" to bodyFatPercent.coerceIn(0.0, 70.0),
        "leanMassKg" to leanMassKg.coerceIn(0.0, 200.0),
        "restingHr" to restingHr.coerceIn(0L, 220L),
        "vo2Max" to vo2Max.coerceIn(0.0, 100.0),
        "chestCm" to chestCm.coerceIn(0.0, 250.0),
        "waistCm" to waistCm.coerceIn(0.0, 250.0),
        "hipCm" to hipCm.coerceIn(0.0, 250.0),
        "armCm" to armCm.coerceIn(0.0, 100.0),
        "thighCm" to thighCm.coerceIn(0.0, 150.0),
        "source" to (if (source == "AI_VISION") "AI_VISION" else "MANUAL"),
        "aiSummary" to aiSummary.trim().take(800),
        "aiGainsAndLosses" to aiGainsAndLosses.trim().take(600),
        "aiCoachNotes" to aiCoachNotes.trim().take(700),
        "notes" to notes.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentId: String = "",
    val planTier: String = PlanTier.GOLD.name,
    val amountCents: Long = 45000L,
    val dueDateLabel: String = "05/12/2026",
    val status: String = PaymentStatus.PENDING.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentName" to studentName.trim().take(100),
        "studentId" to studentId.trim().take(128),
        "planTier" to PlanTier.fromRaw(planTier).name,
        "amountCents" to amountCents.coerceIn(0L, 100_000_000L),
        "dueDateLabel" to dueDateLabel.trim().take(30),
        "status" to PaymentStatus.fromRaw(status).name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CoachNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.CHECKIN.name,
    val readFlag: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentName" to studentName.trim().take(100).ifBlank { "Sistema" },
        "title" to title.trim().take(100),
        "body" to body.trim().take(500),
        "type" to NotificationType.fromRaw(type).name,
        "readFlag" to readFlag,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class HabitDailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val dayKey: String = "",
    val waterMl: Long = 0L,
    val waterGoalMl: Long = 3000L,
    val sleepHours: Double = 7.5,
    val sleepQuality: String = SleepQuality.BOM.name,
    val completedMealIds: List<String> = emptyList(),
    val consumedCalories: Long = 0L,
    val consumedProteinG: Long = 0L,
    val consumedCarbsG: Long = 0L,
    val consumedFatG: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.trim().take(128),
        "dayKey" to dayKey.trim().take(16),
        "waterMl" to waterMl.coerceIn(0L, 15000L),
        "waterGoalMl" to waterGoalMl.coerceIn(500L, 10000L),
        "sleepHours" to sleepHours.coerceIn(0.0, 24.0),
        "sleepQuality" to SleepQuality.fromRaw(sleepQuality).name,
        "completedMealIds" to completedMealIds.distinct().take(12),
        "consumedCalories" to consumedCalories.coerceIn(0L, 20000L),
        "consumedProteinG" to consumedProteinG.coerceIn(0L, 1000L),
        "consumedCarbsG" to consumedCarbsG.coerceIn(0L, 2000L),
        "consumedFatG" to consumedFatG.coerceIn(0L, 600L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MealEntry(
    val id: String = "",
    val name: String = "",
    val timeLabel: String = "08:00",
    val foods: String = "",
    val calories: Long = 0L,
    val proteinG: Long = 0L,
    val carbsG: Long = 0L,
    val fatG: Long = 0L,
    val substitutions: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.trim().ifBlank { "meal_${System.currentTimeMillis()}" }.take(40),
        "name" to name.trim().take(80),
        "timeLabel" to timeLabel.trim().take(20),
        "foods" to foods.trim().take(600),
        "calories" to calories.coerceIn(0L, 5000L),
        "proteinG" to proteinG.coerceIn(0L, 300L),
        "carbsG" to carbsG.coerceIn(0L, 500L),
        "fatG" to fatG.coerceIn(0L, 200L),
        "substitutions" to substitutions.trim().take(400)
    )

    companion object {
        fun fromRawMap(raw: Map<String, Any?>, fallbackIndex: Int = 0): MealEntry = MealEntry(
            id = (raw["id"] as? String).orEmpty().ifBlank { "meal_${fallbackIndex + 1}" },
            name = (raw["name"] as? String).orEmpty(),
            timeLabel = (raw["timeLabel"] as? String).orEmpty().ifBlank { "08:00" },
            foods = (raw["foods"] as? String).orEmpty(),
            calories = (raw["calories"] as? Number)?.toLong() ?: 0L,
            proteinG = (raw["proteinG"] as? Number)?.toLong() ?: 0L,
            carbsG = (raw["carbsG"] as? Number)?.toLong() ?: 0L,
            fatG = (raw["fatG"] as? Number)?.toLong() ?: 0L,
            substitutions = (raw["substitutions"] as? String).orEmpty()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class MealPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val title: String = "",
    val caloriesTarget: Long = 2200L,
    val proteinGrams: Long = 160L,
    val carbsGrams: Long = 240L,
    val fatGrams: Long = 65L,
    val waterGoalMl: Long = 3000L,
    val meals: List<Map<String, Any>> = emptyList(),
    val coachNotes: String = "",
    val released: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun parsedMeals(): List<MealEntry> = meals.mapIndexed { idx, raw -> MealEntry.fromRawMap(raw, idx) }

    fun toCreateMap(uid: String, entries: List<MealEntry>): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.trim().take(128),
        "studentName" to studentName.trim().take(100).ifBlank { "Aluno" },
        "title" to title.trim().take(100).ifBlank { "Plano Alimentar" },
        "caloriesTarget" to caloriesTarget.coerceIn(800L, 10000L),
        "proteinGrams" to proteinGrams.coerceIn(20L, 600L),
        "carbsGrams" to carbsGrams.coerceIn(0L, 1200L),
        "fatGrams" to fatGrams.coerceIn(10L, 400L),
        "waterGoalMl" to waterGoalMl.coerceIn(500L, 10000L),
        "meals" to entries.take(12).map { it.toMap() },
        "coachNotes" to coachNotes.trim().take(1000),
        "released" to released,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/** Top-level invite ticket at /invites/{token} so a student on another phone can claim their link */
@Keep
@IgnoreExtraProperties
data class InviteTicket(
    @DocumentId val id: String = "",
    val token: String = "",
    val trainerUid: String = "",
    val trainerName: String = "",
    val trainerSpecialty: String = "",
    val trainerStudioName: String = "",
    val trainerCref: String = "",
    val trainerPhotoData: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val goal: String = "Hipertrofia",
    val claimed: Boolean = false,
    val claimedByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "token" to token.trim().take(64),
        "trainerUid" to trainerUid.trim().take(128),
        "trainerName" to trainerName.trim().take(80).ifBlank { "Personal Trainer" },
        "trainerSpecialty" to trainerSpecialty.trim().take(80),
        "trainerStudioName" to trainerStudioName.trim().take(80),
        "trainerCref" to trainerCref.trim().take(40),
        "trainerPhotoData" to trainerPhotoData.take(65_000),
        "studentId" to studentId.trim().take(128),
        "studentName" to studentName.trim().take(100),
        "goal" to goal.trim().take(80),
        "claimed" to claimed,
        "claimedByUid" to claimedByUid.trim().take(128),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/** Top-level account link at /studentLinks/{studentAuthUid} binding a real student account to their trainer & studentId */
@Keep
@IgnoreExtraProperties
data class StudentLink(
    @DocumentId val id: String = "",
    val studentAuthUid: String = "",
    val trainerUid: String = "",
    val studentId: String = "",
    val inviteToken: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "studentAuthUid" to studentAuthUid.trim().take(128),
        "trainerUid" to trainerUid.trim().take(128),
        "studentId" to studentId.trim().take(128),
        "inviteToken" to inviteToken.trim().take(64),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

/** Real-time 1-on-1 direct chat message between Personal Trainer and an isolated Student */
@Keep
@IgnoreExtraProperties
data class DirectChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val senderRole: String = "TRAINER",
    val senderName: String = "",
    val text: String = "",
    val photoData: String = "",
    val readByTrainer: Boolean = false,
    val readByStudent: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(trainerUid: String): Map<String, Any> {
        val cleanRole = if (senderRole == "STUDENT") "STUDENT" else "TRAINER"
        return mapOf(
            "userId" to trainerUid,
            "studentId" to studentId.trim().take(128),
            "studentName" to studentName.trim().take(100).ifBlank { "Aluno" },
            "senderRole" to cleanRole,
            "senderName" to senderName.trim().take(100).ifBlank {
                if (cleanRole == "STUDENT") "Aluno" else "Personal Trainer"
            },
            "text" to text.trim().take(1000),
            "photoData" to photoData.take(95_000),
            "readByTrainer" to (cleanRole == "TRAINER"),
            "readByStudent" to (cleanRole == "STUDENT"),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

/** Transient handoff payload from Screen 05 (Active Workout) -> Screen 14 (Workout Summary) */
data class PendingWorkoutSummary(
    val workout: WorkoutPlan,
    val durationMinutes: Long,
    val totalVolumeKg: Double,
    val completedSets: Long,
    val exerciseLogs: List<ExerciseLogEntry> = emptyList(),
    val previousBestWeights: Map<String, Double> = emptyMap()
)
