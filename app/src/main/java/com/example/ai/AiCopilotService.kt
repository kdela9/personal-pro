package com.example.ai

import android.graphics.Bitmap
import com.example.data.BiometricAssessment
import com.example.data.ExerciseItem
import com.example.data.MealEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiPhysiqueEvaluation(
    val estimatedWeightKg: Double,
    val estimatedBodyFatPercent: Double,
    val estimatedLeanMassKg: Double,
    val estimatedChestCm: Double,
    val estimatedWaistCm: Double,
    val estimatedHipCm: Double,
    val estimatedArmCm: Double,
    val estimatedThighCm: Double,
    val physiqueProfile: String,
    val strengths: String,
    val improvements: String,
    val gainsAndLosses: String,
    val coachTrainingGuidance: String
)

data class AiMealPlanDraft(
    val title: String,
    val caloriesTarget: Long,
    val proteinGrams: Long,
    val carbsGrams: Long,
    val fatGrams: Long,
    val waterGoalMl: Long,
    val meals: List<MealEntry>,
    val coachNotes: String
)

/**
 * Firebase AI Logic service:
 * 1. Expanded Student Copilot AI (diet, macros, meal ideas, sleep, hydration, recovery, physique evolution —
 *    STRICTLY NEVER prescribes workouts or exercises, which belongs exclusively to the Personal Trainer).
 * 2. Multimodal Gemini Vision Physique Evaluator (gemini-3.8-flash) — evaluates single photo OR Before/After
 *    comparison, auto-fills characteristics & estimated metrics, detects gains/losses, and sends actionable
 *    training guidance to the Personal Trainer.
 * 3. Coach Assisted Workout Prescriber — tailors individualized workouts using student goal, injuries, RPE,
 *    AND the AI Vision physique characteristics/guidance.
 */
class AiCopilotService {

    private val fastModelName = "gemini-3.5-flash-lite"
    private val visionModelName = "gemini-3.8-flash"

    private val studentCopilotModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = fastModelName,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 380
            },
            systemInstruction = content {
                text(
                    "Você é o Copilot Inteligente do aluno no app PERSONAL PRO (em PT-BR). " +
                        "Você pode ajudar o aluno com: DIETA (cálculo aproximado de proteínas/calorias, ideias de refeições, " +
                        "pré/pós-treino alimentar, organização nutricional, suplementação básica como creatina/whey), " +
                        "HIDRATAÇÃO, SONO, RECUPERAÇÃO MUSCULAR, POSTURA NO DIA A DIA e ANÁLISE DO FÍSICO E EVOLUÇÃO " +
                        "(explicando ganhos, perdas, composição corporal e o que melhorou ou precisa evoluir com base nos dados do aluno). " +
                        "REGRA ABSOLUTA E INEGOCIÁVEL: NUNCA prescreva treinos, fichas, exercícios, séries, repetições ou divisões de treino. " +
                        "Se o aluno pedir treino ou exercícios, recuse com educação e diga que a prescrição de treinos é trabalho exclusivo do Personal Trainer dele no app. " +
                        "Seja direto, acolhedor, prático e bem estruturado em no máximo 4 parágrafos curtos ou bullets."
                )
            }
        )
    }

    private val coachInsightsModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = fastModelName,
            generationConfig = generationConfig {
                temperature = 0.45f
                maxOutputTokens = 260
            },
            systemInstruction = content {
                text(
                    "Copilot Técnico para Personal Trainers no PERSONAL PRO (PT-BR). " +
                        "Direto ao ponto, prático, em até 3 bullets curtos. Nunca substitui o Personal."
                )
            }
        )
    }

    private val studentEvolutionModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = fastModelName,
            generationConfig = generationConfig {
                temperature = 0.45f
                maxOutputTokens = 280
            },
            systemInstruction = content {
                text(
                    "Assistente de acompanhamento corporal do PERSONAL PRO (PT-BR). " +
                        "Resuma ganhos, perdas, composição corporal, nutrição de apoio e recuperação em até 4 frases curtas e claras. " +
                        "Nunca prescreva treinos (reforce que o Personal ajusta a ficha)."
                )
            }
        )
    }

    private val physiqueEvaluationSchema = Schema.obj(
        mapOf(
            "estimatedWeightKg" to Schema.double("Peso corporal estimado visualmente em kg (ex: 72.5)"),
            "estimatedBodyFatPercent" to Schema.double("Percentual de gordura corporal estimado visualmente em % (ex: 16.5)"),
            "estimatedLeanMassKg" to Schema.double("Massa magra estimada em kg (ex: 60.5)"),
            "estimatedChestCm" to Schema.double("Circunferência estimada de tórax/peitoral em cm"),
            "estimatedWaistCm" to Schema.double("Circunferência estimada de cintura em cm"),
            "estimatedHipCm" to Schema.double("Circunferência estimada de quadril em cm"),
            "estimatedArmCm" to Schema.double("Circunferência estimada de braço em cm"),
            "estimatedThighCm" to Schema.double("Circunferência estimada de coxa em cm"),
            "physiqueProfile" to Schema.string("Análise visual concisa do físico, biotipo aparente, proporções, postura e definição atual em português (2-3 frases)"),
            "strengths" to Schema.string("Principais pontos fortes e grupamentos que mais se destacam ou evoluíram (1-2 frases)"),
            "improvements" to Schema.string("Pontos de melhoria e grupamentos com oportunidade de maior desenvolvimento ou definição (1-2 frases)"),
            "gainsAndLosses" to Schema.string("Comparativo objetivo de ganhos/perdas e o que melhorou ou precisa ajustar entre o antes/depois ou referência anterior (2 frases)"),
            "coachTrainingGuidance" to Schema.string("Recomendações técnicas objetivas para o Personal Trainer considerar ao montar/ajustar os treinos deste aluno (2-3 frases)")
        )
    )

    private val physiqueVisionModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = visionModelName,
            generationConfig = generationConfig {
                temperature = 0.35f
                maxOutputTokens = 760
                responseMimeType = "application/json"
                responseSchema = physiqueEvaluationSchema
            },
            systemInstruction = content {
                text(
                    "Você é um avaliador físico esportivo multimodal de elite no app PERSONAL PRO (PT-BR). " +
                        "Analise cuidadosamente a(s) foto(s) corporal(is) enviada(s) pelo aluno com respeito, rigor técnico e clareza. " +
                        "Se houver foto ANTES e foto DEPOIS, compare detalhadamente o que melhorou, ganhos de volume/definição e perdas de gordura. " +
                        "Se houver apenas uma foto atual, faça uma avaliação visual completa do biotipo, composição estimada, simetria, pontos fortes e pontos a desenvolver. " +
                        "Estime medidas plausíveis com base nas proporções visuais (e peso/referência anterior se fornecidos). " +
                        "Preencha 'coachTrainingGuidance' com foco em ajudar o Personal Trainer a prescrever treinos ideais para este físico. " +
                        "Retorne estritamente o JSON do schema."
                )
            }
        )
    }

    private val workoutSuggestionSchema = Schema.obj(
        mapOf(
            "rationale" to Schema.string("Resumo técnico curto (1-2 frases) explicando a seleção para este aluno e físico."),
            "exercises" to Schema.array(
                Schema.obj(
                    mapOf(
                        "name" to Schema.string("Nome do exercício em português"),
                        "sets" to Schema.integer("Número de séries entre 2 e 6"),
                        "reps" to Schema.string("Faixa de repetições, ex: 8-10 ou 10-12"),
                        "weightKg" to Schema.double("Carga inicial sugerida em kg"),
                        "restSec" to Schema.integer("Descanso em segundos entre 30 e 180"),
                        "tempo" to Schema.string("Cadência, ex: 3-1-1-0"),
                        "executionCues" to Schema.string("Dica curta de biomecânica/execução em 1 frase")
                    )
                )
            )
        )
    )

    private val coachPrescriberModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = fastModelName,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 680
                responseMimeType = "application/json"
                responseSchema = workoutSuggestionSchema
            },
            systemInstruction = content {
                text(
                    "Especialista em biomecânica auxiliando um Personal Trainer (PT-BR). " +
                        "Adapte exatamente ao objetivo do aluno (Hipertrofia, Ganho de Massa/Força, Emagrecimento ou Performance), " +
                        "respeitando lesões articulares e priorizando os pontos de melhoria detectados na avaliação física por IA do aluno quando presentes. " +
                        "Retorne 5 exercícios precisos em JSON."
                )
            }
        )
    }

    private val mealPlanDraftSchema = Schema.obj(
        mapOf(
            "title" to Schema.string("Título objetivo do plano alimentar em português, ex: Hipertrofia Limpa 2600 kcal"),
            "caloriesTarget" to Schema.integer("Meta calórica diária total em kcal (entre 1100 e 5500)"),
            "proteinGrams" to Schema.integer("Meta diária de proteínas em gramas"),
            "carbsGrams" to Schema.integer("Meta diária de carboidratos em gramas"),
            "fatGrams" to Schema.integer("Meta diária de gorduras em gramas"),
            "waterGoalMl" to Schema.integer("Meta diária de água em ml (ex: 3000)"),
            "coachNotes" to Schema.string("Orientações práticas gerais de hidratação, timing pré/pós-treino e constância (2-3 frases)"),
            "meals" to Schema.array(
                Schema.obj(
                    mapOf(
                        "name" to Schema.string("Nome da refeição, ex: Café da Manhã, Almoço, Pré-Treino, Jantar"),
                        "timeLabel" to Schema.string("Horário sugerido, ex: 07:30"),
                        "foods" to Schema.string("Alimentos com porções práticas em gramas ou medidas caseiras"),
                        "calories" to Schema.integer("Calorias aproximadas desta refeição"),
                        "proteinG" to Schema.integer("Proteínas em gramas desta refeição"),
                        "carbsG" to Schema.integer("Carboidratos em gramas desta refeição"),
                        "fatG" to Schema.integer("Gorduras em gramas desta refeição"),
                        "substitutions" to Schema.string("1 ou 2 opções práticas de troca equivalente para esta refeição")
                    )
                )
            )
        )
    )

    private val coachNutritionModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = fastModelName,
            generationConfig = generationConfig {
                temperature = 0.45f
                maxOutputTokens = 1100
                responseMimeType = "application/json"
                responseSchema = mealPlanDraftSchema
            },
            systemInstruction = content {
                text(
                    "Você é um assistente de organização alimentar esportiva ajudando um Personal Trainer no app PERSONAL PRO (PT-BR). " +
                        "Monte um rascunho prático de 5 refeições brasileiras acessíveis (arroz, feijão, ovos, frango, patinho, aveia, frutas, pão, iogurte, whey) " +
                        "alinhado às metas de calorias, proteína, carboidrato e gordura informadas, com substituições fáceis. " +
                        "Respeite restrições alimentares informadas. Este é um rascunho para revisão e edição do profissional. " +
                        "Retorne estritamente o JSON do schema."
                )
            }
        )
    }

    private fun streamTextPrompt(
        model: com.google.firebase.ai.GenerativeModel,
        prompt: String
    ): Flow<String> = flow {
        val acc = StringBuilder()
        withTimeout(45_000L) {
            model.generateContentStream(prompt).collect { chunk ->
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    acc.append(piece)
                    emit(acc.toString())
                }
            }
        }
    }

    fun streamStudentCopilotAdvice(
        question: String,
        studentName: String,
        goal: String,
        waterMl: Long,
        waterGoalMl: Long,
        sleepHours: Double,
        latestAssessment: BiometricAssessment?,
        previousAssessment: BiometricAssessment?,
        aiPhysiqueProfile: String,
        aiStrengths: String,
        aiImprovements: String
    ): Flow<String> {
        val bioContext = if (latestAssessment != null && (latestAssessment.weightKg > 0 || latestAssessment.bodyFatPercent > 0)) {
            val prevDelta = if (previousAssessment != null && previousAssessment.weightKg > 0 && latestAssessment.weightKg > 0) {
                val dw = latestAssessment.weightKg - previousAssessment.weightKg
                val dbf = latestAssessment.bodyFatPercent - previousAssessment.bodyFatPercent
                " | Variação vs anterior: peso ${"%+.1f".format(dw)}kg, gordura ${"%+.1f".format(dbf)}%"
            } else ""
            "Última avaliação (${latestAssessment.source}): Peso ${"%.1f".format(latestAssessment.weightKg)}kg, " +
                "Gordura ${"%.1f".format(latestAssessment.bodyFatPercent)}%, Massa Magra ${"%.1f".format(latestAssessment.leanMassKg)}kg, " +
                "Cintura ${"%.1f".format(latestAssessment.waistCm)}cm, Braço ${"%.1f".format(latestAssessment.armCm)}cm$prevDelta."
        } else {
            "Sem avaliação corporal registrada ainda (pode sugerir que faça a Avaliação por Foto IA na aba Evolução)."
        }

        val physiqueContext = buildString {
            if (aiPhysiqueProfile.isNotBlank()) append(" Perfil físico IA: $aiPhysiqueProfile.")
            if (aiStrengths.isNotBlank()) append(" Pontos fortes: $aiStrengths.")
            if (aiImprovements.isNotBlank()) append(" Pontos a evoluir: $aiImprovements.")
        }

        val prompt = "Aluno: ${studentName.ifBlank { "Atleta" }} | Objetivo: ${goal.ifBlank { "Hipertrofia" }} | " +
            "Água hoje: ${waterMl}ml/${waterGoalMl}ml | Sono: ${"%.1f".format(sleepHours)}h | " +
            "$bioContext$physiqueContext\n" +
            "Pergunta do aluno: ${question.trim()}"

        return streamTextPrompt(model = studentCopilotModel, prompt = prompt)
    }

    suspend fun evaluatePhysiqueFromPhotos(
        currentPhoto: Bitmap,
        beforePhoto: Bitmap?,
        studentName: String,
        goal: String,
        previousAssessment: BiometricAssessment?,
        knownWeightKg: Double?
    ): Result<AiPhysiqueEvaluation> {
        return try {
            val prevText = if (previousAssessment != null && previousAssessment.weightKg > 0) {
                "Avaliação anterior registrada: Peso ${"%.1f".format(previousAssessment.weightKg)}kg, " +
                    "Gordura ${"%.1f".format(previousAssessment.bodyFatPercent)}%, " +
                    "Massa Magra ${"%.1f".format(previousAssessment.leanMassKg)}kg, " +
                    "Cintura ${"%.1f".format(previousAssessment.waistCm)}cm, Braço ${"%.1f".format(previousAssessment.armCm)}cm."
            } else {
                "Nenhuma avaliação anterior cadastrada (esta é a primeira leitura)."
            }
            val weightHint = knownWeightKg?.takeIf { it > 20.0 }?.let {
                " Peso informado pelo aluno: ${"%.1f".format(it)}kg."
            }.orEmpty()

            val inputContent = content {
                if (beforePhoto != null) {
                    text("Foto 1 (ANTES — ponto de partida):")
                    image(beforePhoto)
                    text("Foto 2 (DEPOIS / ATUAL — para comparação de ganhos, perdas e evolução):")
                    image(currentPhoto)
                } else {
                    text("Foto corporal ATUAL do aluno:")
                    image(currentPhoto)
                }
                text(
                    "Aluno: ${studentName.ifBlank { "Atleta" }} | Objetivo: ${goal.ifBlank { "Hipertrofia" }}. " +
                        "$prevText$weightHint " +
                        "Analise o físico, estime composição/medidas coerentes, aponte pontos fortes, pontos a melhorar, " +
                        "ganhos/perdas e orientação prática para o Personal Trainer montar os treinos."
                )
            }

            val response = withTimeout(60_000L) {
                physiqueVisionModel.generateContent(inputContent)
            }
            val raw = response.text?.trim().orEmpty()
            if (raw.isEmpty()) {
                return Result.failure(IllegalStateException("A IA não retornou a avaliação da foto. Tente novamente."))
            }
            val json = JSONObject(raw)
            val estWeight = json.optDouble("estimatedWeightKg", knownWeightKg ?: 0.0).coerceIn(0.0, 260.0)
            val estBf = json.optDouble("estimatedBodyFatPercent", 0.0).coerceIn(0.0, 60.0)
            val computedLean = if (estWeight > 0 && estBf > 0) estWeight * (1.0 - estBf / 100.0) else 0.0
            val estLean = json.optDouble("estimatedLeanMassKg", computedLean).let {
                if (it <= 0.0) computedLean else it
            }.coerceIn(0.0, 200.0)

            Result.success(
                AiPhysiqueEvaluation(
                    estimatedWeightKg = estWeight,
                    estimatedBodyFatPercent = estBf,
                    estimatedLeanMassKg = estLean,
                    estimatedChestCm = json.optDouble("estimatedChestCm", 0.0).coerceIn(0.0, 200.0),
                    estimatedWaistCm = json.optDouble("estimatedWaistCm", 0.0).coerceIn(0.0, 200.0),
                    estimatedHipCm = json.optDouble("estimatedHipCm", 0.0).coerceIn(0.0, 200.0),
                    estimatedArmCm = json.optDouble("estimatedArmCm", 0.0).coerceIn(0.0, 80.0),
                    estimatedThighCm = json.optDouble("estimatedThighCm", 0.0).coerceIn(0.0, 120.0),
                    physiqueProfile = json.optString("physiqueProfile", "Avaliação visual concluída pela IA.").trim().take(700),
                    strengths = json.optString("strengths", "Boa simetria estrutural.").trim().take(450),
                    improvements = json.optString("improvements", "Evolução progressiva de densidade muscular.").trim().take(450),
                    gainsAndLosses = json.optString("gainsAndLosses", "Referência inicial registrada para próximos comparativos.").trim().take(600),
                    coachTrainingGuidance = json.optString("coachTrainingGuidance", "Priorizar sobrecarga progressiva respeitando simetria.").trim().take(700)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamCoachDashboardBriefing(
        trainerName: String,
        totalStudents: Int,
        activeStudents: Int,
        waitingReleaseNames: List<String>,
        todaySessionsCount: Int,
        pendingPaymentsCount: Int,
        overduePaymentsCount: Int
    ): Flow<String> {
        val waitingList = if (waitingReleaseNames.isEmpty()) "nenhum" else waitingReleaseNames.take(5).joinToString(", ")
        return streamTextPrompt(
            model = coachInsightsModel,
            prompt = "Personal: $trainerName | Alunos: $activeStudents/$totalStudents | Aguardando ficha: $waitingList | " +
                "Agenda hoje: $todaySessionsCount | Pix pendentes: $pendingPaymentsCount | Atrasados: $overduePaymentsCount. " +
                "Dê 3 prioridades práticas para hoje."
        )
    }

    fun streamStudentClinicalInsight(
        studentName: String,
        goal: String,
        weeklyFrequency: Long,
        adherencePercent: Long,
        injuryAlerts: String,
        recentRpeAvg: Double?,
        recentVolumeKg: Double?,
        aiPhysiqueSummary: String = ""
    ): Flow<String> {
        val rpeInfo = recentRpeAvg?.let { "${"%.1f".format(it)}/10" } ?: "sem registros"
        val volInfo = recentVolumeKg?.let { "${"%.0f".format(it)} kg" } ?: "sem registros"
        val injuryText = injuryAlerts.ifBlank { "nenhuma" }
        val physiquePart = if (aiPhysiqueSummary.isNotBlank()) " | Análise Física IA: $aiPhysiqueSummary" else ""
        return streamTextPrompt(
            model = coachInsightsModel,
            prompt = "Aluno: $studentName | Objetivo: $goal | ${weeklyFrequency}x/sem | Adesão: $adherencePercent% | " +
                "Lesões: $injuryText | RPE médio: $rpeInfo | Volume: $volInfo$physiquePart. " +
                "Dê 3 recomendações curtas de segurança articular, foco muscular e progressão."
        )
    }

    fun streamEvolutionInsight(
        studentName: String,
        goal: String,
        firstWeightKg: Double,
        latestWeightKg: Double,
        firstBodyFat: Double,
        latestBodyFat: Double,
        firstLeanMass: Double,
        latestLeanMass: Double,
        assessmentsCount: Int,
        aiPhysiqueProfile: String = ""
    ): Flow<String> {
        val extra = if (aiPhysiqueProfile.isNotBlank()) " | Leitura corporal IA: $aiPhysiqueProfile" else ""
        return streamTextPrompt(
            model = studentEvolutionModel,
            prompt = "Aluno: $studentName | Objetivo: $goal | $assessmentsCount avaliações | " +
                "Peso: ${"%.1f".format(firstWeightKg)}->${"%.1f".format(latestWeightKg)}kg | " +
                "Gordura: ${"%.1f".format(firstBodyFat)}->${"%.1f".format(latestBodyFat)}% | " +
                "Massa Magra: ${"%.1f".format(firstLeanMass)}->${"%.1f".format(latestLeanMass)}kg$extra. " +
                "Explique ganhos, perdas, o que melhorou e sugestões práticas de alimentação/rotina (sem prescrever treino)."
        )
    }

    fun streamPostWorkoutRecovery(
        workoutTitle: String,
        muscleGroup: String,
        durationMinutes: Long,
        totalVolumeKg: Double,
        rpeSelected: Int
    ): Flow<String> = streamTextPrompt(
        model = studentEvolutionModel,
        prompt = "Treino: $workoutTitle ($muscleGroup) | ${durationMinutes}min | Volume: ${"%.0f".format(totalVolumeKg)}kg | RPE: $rpeSelected/10. " +
            "Dê 3 dicas curtas de recuperação (alimentação pós-treino, água e sono)."
    )

    suspend fun suggestWorkoutForCoach(
        studentName: String,
        splitTab: String,
        muscleGroup: String,
        studentGoal: String,
        weeklyFrequency: Long,
        injuryAlerts: String,
        recentRpeAvg: Double? = null,
        coachNotes: String = "",
        aiPhysiqueContext: String = ""
    ): Result<Pair<String, List<ExerciseItem>>> {
        return try {
            val injuryContext = injuryAlerts.ifBlank { "Nenhuma" }
            val rpeInfo = recentRpeAvg?.let { "${"%.1f".format(it)}/10" } ?: "sem histórico"
            val extra = if (coachNotes.isNotBlank()) " | Obs Personal: $coachNotes" else ""
            val physiqueBlock = if (aiPhysiqueContext.isNotBlank()) " | Avaliação Física IA do Aluno: $aiPhysiqueContext" else ""
            val prompt = "Aluno: ${studentName.ifBlank { "Aluno" }} | Objetivo: ${studentGoal.ifBlank { "Hipertrofia" }} | " +
                "Frequência: ${weeklyFrequency}x/sem | Ficha $splitTab ($muscleGroup) | Lesões: $injuryContext | RPE: $rpeInfo$physiqueBlock$extra. " +
                "Gere 5 exercícios individualizados em JSON priorizando o físico e objetivo deste aluno."

            val response = withTimeout(45_000L) {
                coachPrescriberModel.generateContent(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            if (raw.isEmpty()) {
                return Result.failure(IllegalStateException("A IA não retornou resposta. Tente novamente."))
            }
            val json = JSONObject(raw)
            val rationale = json.optString("rationale", "Sugestão gerada conforme objetivo, físico e histórico do aluno.")
            val arr = json.optJSONArray("exercises")
            val items = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        if (name.isNotEmpty()) {
                            add(
                                ExerciseItem(
                                    name = name,
                                    sets = obj.optLong("sets", 4L).coerceIn(2L, 6L),
                                    reps = obj.optString("reps", "10-12").ifBlank { "10-12" },
                                    weightKg = obj.optDouble("weightKg", 20.0).coerceIn(0.0, 300.0),
                                    restSec = obj.optLong("restSec", 60L).coerceIn(30L, 180L),
                                    tempo = obj.optString("tempo", "3-1-1-0").ifBlank { "3-1-1-0" },
                                    executionCues = obj.optString("executionCues", "").trim().take(300)
                                )
                            )
                        }
                    }
                }
            }
            if (items.isEmpty()) {
                Result.failure(IllegalStateException("Nenhum exercício válido retornado pela IA."))
            } else {
                Result.success(rationale to items)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateMealPlanDraft(
        studentName: String,
        goal: String,
        weightKg: Double,
        weeklyFrequency: Long,
        caloriesTarget: Long,
        proteinGrams: Long,
        carbsGrams: Long,
        fatGrams: Long,
        waterGoalMl: Long,
        restrictionsOrNotes: String = ""
    ): Result<AiMealPlanDraft> {
        return try {
            val weightText = if (weightKg > 20.0) "${"%.1f".format(weightKg)}kg" else "não informado"
            val extra = if (restrictionsOrNotes.isNotBlank()) " | Restrições/preferências: ${restrictionsOrNotes.trim().take(280)}" else ""
            val prompt = "Aluno: ${studentName.ifBlank { "Aluno" }} | Objetivo: ${goal.ifBlank { "Hipertrofia" }} | " +
                "Peso: $weightText | Treinos: ${weeklyFrequency}x/sem | " +
                "Metas alvo: ${caloriesTarget} kcal, ${proteinGrams}g proteína, ${carbsGrams}g carbo, ${fatGrams}g gordura, ${waterGoalMl}ml água$extra. " +
                "Gere um cardápio diário prático de 5 refeições em JSON cuja soma fique próxima das metas informadas."

            val response = withTimeout(45_000L) {
                coachNutritionModel.generateContent(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            if (raw.isEmpty()) {
                return Result.failure(IllegalStateException("A IA não retornou o cardápio. Tente novamente."))
            }
            val json = JSONObject(raw)
            val arr = json.optJSONArray("meals")
            val parsedMeals = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        val foods = obj.optString("foods").trim()
                        if (name.isNotEmpty() && foods.isNotEmpty()) {
                            val p = obj.optLong("proteinG", 25L).coerceIn(0L, 250L)
                            val c = obj.optLong("carbsG", 45L).coerceIn(0L, 400L)
                            val f = obj.optLong("fatG", 12L).coerceIn(0L, 150L)
                            val rawKcal = obj.optLong("calories", 0L)
                            val safeKcal = if (rawKcal in 50L..3500L) rawKcal else (p * 4L + c * 4L + f * 9L)
                            add(
                                MealEntry(
                                    id = "meal_${System.currentTimeMillis()}_${i + 1}",
                                    name = name.take(80),
                                    timeLabel = obj.optString("timeLabel", "08:00").trim().ifBlank { "08:00" }.take(20),
                                    foods = foods.take(600),
                                    calories = safeKcal.coerceIn(0L, 5000L),
                                    proteinG = p,
                                    carbsG = c,
                                    fatG = f,
                                    substitutions = obj.optString("substitutions", "").trim().take(400)
                                )
                            )
                        }
                    }
                }
            }
            if (parsedMeals.isEmpty()) {
                return Result.failure(IllegalStateException("Nenhuma refeição válida retornada pela IA."))
            }
            Result.success(
                AiMealPlanDraft(
                    title = json.optString("title", "Plano ${goal.ifBlank { "Personalizado" }}")
                        .trim().ifBlank { "Plano Alimentar" }.take(100),
                    caloriesTarget = json.optLong("caloriesTarget", caloriesTarget).coerceIn(800L, 10000L),
                    proteinGrams = json.optLong("proteinGrams", proteinGrams).coerceIn(20L, 600L),
                    carbsGrams = json.optLong("carbsGrams", carbsGrams).coerceIn(0L, 1200L),
                    fatGrams = json.optLong("fatGrams", fatGrams).coerceIn(10L, 400L),
                    waterGoalMl = json.optLong("waterGoalMl", waterGoalMl).coerceIn(500L, 10000L),
                    meals = parsedMeals.take(12),
                    coachNotes = json.optString("coachNotes", "").trim().take(1000)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
