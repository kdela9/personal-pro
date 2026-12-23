package com.example.data

/**
 * Curated starter workout template splits & multi-split packs for Personal Trainers.
 * Every exercise name aligns with VISUAL_EXERCISE_LIBRARY so 3D AI motion demos work immediately.
 */
data class CuratedSplitTemplate(
    val splitTab: String,
    val title: String,
    val muscleGroup: String,
    val rpeTarget: Long,
    val estimatedMinutes: Long,
    val exercises: List<ExerciseItem>
)

data class CuratedWorkoutPack(
    val id: String,
    val name: String,
    val subtitle: String,
    val splitLabel: String,
    val goalTag: String,
    val levelTag: String,
    val splits: List<CuratedSplitTemplate>
)

object WorkoutTemplateCatalog {

    val CURATED_PACKS: List<CuratedWorkoutPack> = listOf(
        // 1. ABCDE Avançado (5 fichas — 1 grande foco por sessão)
        CuratedWorkoutPack(
            id = "pack_abcde_pro",
            name = "ABCDE Hipertrofia Avançada",
            subtitle = "Alto volume distribuído em 5 sessões especializadas (Peito, Costas, Pernas, Ombros/Braços e Glúteos/Posterior).",
            splitLabel = "A • B • C • D • E",
            goalTag = "Hipertrofia",
            levelTag = "Avançado • 5x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "ABCDE — Ficha A (Peito Completo)",
                    muscleGroup = "Peito & Core",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem(
                            name = "Supino Reto com Barra Olímpica",
                            sets = 4, reps = "6-8", weightKg = 60.0, restSec = 90, tempo = "3-1-1-0",
                            executionCues = "Escápulas travadas no banco, barra descendo até linha média do peitoral."
                        ),
                        ExerciseItem(
                            name = "Supino Inclinado com Halteres",
                            sets = 4, reps = "8-10", weightKg = 26.0, restSec = 75, tempo = "3-1-1-0",
                            executionCues = "Banco a 30°, foco na porção clavicular com descida controlada."
                        ),
                        ExerciseItem(
                            name = "Crucifixo Inclinado / Peck Deck",
                            sets = 3, reps = "12-15", weightKg = 40.0, restSec = 60, tempo = "3-1-2-0",
                            executionCues = "Alongamento amplo sem dobrar demais os cotovelos; aperte 1s no centro."
                        ),
                        ExerciseItem(
                            name = "Crossover na Polia Alta",
                            sets = 3, reps = "12-15", weightKg = 15.0, restSec = 45, tempo = "2-1-2-0",
                            executionCues = "Cruze à frente do quadril contraindo o peitoral inferior."
                        ),
                        ExerciseItem(
                            name = "Prancha Isométrica & Estabilidade Core",
                            sets = 3, reps = "45s", weightKg = 0.0, restSec = 45, tempo = "ISOMETRIA",
                            executionCues = "Corpo em linha reta, abdômen e glúteos firmes."
                        )
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "ABCDE — Ficha B (Costas & Expansão)",
                    muscleGroup = "Dorsais & Trapézio",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem(
                            name = "Barra Fixa Pronada / Graviton",
                            sets = 4, reps = "8-10", weightKg = 0.0, restSec = 90, tempo = "3-1-1-0",
                            executionCues = "Peito em direção à barra, cotovelos apontando para baixo."
                        ),
                        ExerciseItem(
                            name = "Remada Curvada Biomecânica",
                            sets = 4, reps = "8-10", weightKg = 50.0, restSec = 90, tempo = "2-1-2-0",
                            executionCues = "Coluna neutra a 45°, segure 1s no pico de contração dorsal."
                        ),
                        ExerciseItem(
                            name = "Puxada Alta na Polia (Dorsal)",
                            sets = 3, reps = "10-12", weightKg = 45.0, restSec = 75, tempo = "2-1-2-0",
                            executionCues = "Deprima os ombros antes de puxar a barra até o peitoral superior."
                        ),
                        ExerciseItem(
                            name = "Remada Baixa Triângulo na Polia",
                            sets = 4, reps = "10-12", weightKg = 40.0, restSec = 60, tempo = "2-1-3-0",
                            executionCues = "Traga o triângulo no umbigo fechando completamente as escápulas."
                        )
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "ABCDE — Ficha C (Quadríceps Dominante)",
                    muscleGroup = "Pernas (Quadríceps)",
                    rpeTarget = 9L,
                    estimatedMinutes = 60L,
                    exercises = listOf(
                        ExerciseItem(
                            name = "Agachamento Livre com Barra",
                            sets = 4, reps = "6-8", weightKg = 70.0, restSec = 120, tempo = "3-1-1-0",
                            executionCues = "Profundidade abaixo da paralela, joelhos alinhados aos pés."
                        ),
                        ExerciseItem(
                            name = "Leg Press 45° Biomecânico",
                            sets = 4, reps = "10-12", weightKg = 140.0, restSec = 90, tempo = "3-1-1-0",
                            executionCues = "Sacro colado ao encosto, amplitude segura sem travar joelhos."
                        ),
                        ExerciseItem(
                            name = "Afundo Búlgaro com Halteres",
                            sets = 3, reps = "10-12", weightKg = 16.0, restSec = 75, tempo = "3-1-1-0",
                            executionCues = "Descida vertical com foco no quadríceps e estabilidade pélvica."
                        ),
                        ExerciseItem(
                            name = "Cadeira Extensora (Foco Quadríceps)",
                            sets = 4, reps = "12-15", weightKg = 50.0, restSec = 60, tempo = "2-1-3-0",
                            executionCues = "Pausa isométrica de 1s no topo, descida em 3 segundos."
                        )
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "D",
                    title = "ABCDE — Ficha D (Ombros 3D & Braços)",
                    muscleGroup = "Ombros, Bíceps & Tríceps",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem(
                            name = "Desenvolvimento Militar com Halteres",
                            sets = 4, reps = "8-10", weightKg = 22.0, restSec = 75, tempo = "3-1-1-0",
                            executionCues = "Banco a 80°, empurre vertical sem hiperextender a lombar."
                        ),
                        ExerciseItem(
                            name = "Elevação Lateral no Plano Escapular",
                            sets = 4, reps = "12-15", weightKg = 10.0, restSec = 45, tempo = "2-1-2-0",
                            executionCues = "Tensão contínua no deltoide lateral sem encolher trapézio."
                        ),
                        ExerciseItem(
                            name = "Crucifixo Invertido (Posterior de Ombro)",
                            sets = 3, reps = "12-15", weightKg = 12.0, restSec = 60, tempo = "2-1-2-0",
                            executionCues = "Abra em arco amplo concentrando no deltoide posterior."
                        ),
                        ExerciseItem(
                            name = "Rosca Bíceps Estrita com Halteres",
                            sets = 3, reps = "10-12", weightKg = 14.0, restSec = 60, tempo = "2-1-3-0",
                            executionCues = "Cotovelos fixos, supinação completa e descida em 3 segundos."
                        ),
                        ExerciseItem(
                            name = "Tríceps Francês / Testa na Polia",
                            sets = 3, reps = "10-12", weightKg = 25.0, restSec = 60, tempo = "3-1-1-0",
                            executionCues = "Alongamento profundo da cabeça longa do tríceps."
                        ),
                        ExerciseItem(
                            name = "Rosca Martelo (Braquial e Antebraço)",
                            sets = 3, reps = "12-15", weightKg = 14.0, restSec = 45, tempo = "2-1-2-0",
                            executionCues = "Pegada neutra controlando o retorno sem balançar."
                        )
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "E",
                    title = "ABCDE — Ficha E (Posterior, Glúteos & Core)",
                    muscleGroup = "Glúteos, Isquiotibiais & Core",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem(
                            name = "Elevação Pélvica com Barra (Hip Thrust)",
                            sets = 4, reps = "8-10", weightKg = 80.0, restSec = 90, tempo = "2-2-1-0",
                            executionCues = "Segure 2s no topo com contração máxima de glúteos."
                        ),
                        ExerciseItem(
                            name = "Stiff com Barra / Halteres (Posterior)",
                            sets = 4, reps = "10-12", weightKg = 50.0, restSec = 90, tempo = "3-1-1-0",
                            executionCues = "Quadril para trás, coluna neutra, foco no alongamento sob carga."
                        ),
                        ExerciseItem(
                            name = "Mesa Flexora (Isquiotibiais)",
                            sets = 4, reps = "12-15", weightKg = 40.0, restSec = 60, tempo = "2-1-3-0",
                            executionCues = "Quadril fixo no banco, controle a fase excêntrica em 3s."
                        ),
                        ExerciseItem(
                            name = "Abdominal Infra / Prancha Dinâmica",
                            sets = 4, reps = "15-20", weightKg = 0.0, restSec = 45, tempo = "2-1-2-0",
                            executionCues = "Controle pélvico total, expire durante a contração abdominal."
                        )
                    )
                )
            )
        ),

        // 2. ABCD Upper / Lower + Especialização (4 fichas)
        CuratedWorkoutPack(
            id = "pack_abcd_upper_lower",
            name = "ABCD Upper / Lower Equilibrado",
            subtitle = "Divisão moderna 4x/semana com estímulo 2x por músculo para ganho consistente de massa magra.",
            splitLabel = "A • B • C • D",
            goalTag = "Hipertrofia",
            levelTag = "Intermediário • 4x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "ABCD — Ficha A (Superiores Força)",
                    muscleGroup = "Peito, Costas & Ombros",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Supino Reto com Barra Olímpica", 4, "6-8", 55.0, 90, "3-1-1-0", executionCues = "Pés firmes, controle excêntrico e subida explosiva."),
                        ExerciseItem("Remada Curvada Biomecânica", 4, "8-10", 45.0, 90, "2-1-2-0", executionCues = "Coluna neutra e pausa de 1s no pico dorsal."),
                        ExerciseItem("Desenvolvimento Militar com Halteres", 3, "8-10", 18.0, 75, "3-1-1-0", executionCues = "Core ativado, empurre acima da cabeça."),
                        ExerciseItem("Puxada Alta na Polia (Dorsal)", 3, "10-12", 40.0, 60, "2-1-2-0", executionCues = "Deprima escápulas e conduza até o peitoral superior.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "ABCD — Ficha B (Inferiores Quadríceps)",
                    muscleGroup = "Pernas & Core",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Agachamento Livre com Barra", 4, "8-10", 60.0, 90, "3-1-1-0", executionCues = "Estabilidade articular e profundidade controlada."),
                        ExerciseItem("Leg Press 45° Biomecânico", 4, "10-12", 120.0, 90, "3-1-1-0", executionCues = "Sacro colado ao banco, sem travar joelhos."),
                        ExerciseItem("Cadeira Extensora (Foco Quadríceps)", 3, "12-15", 45.0, 60, "2-1-3-0", executionCues = "1s de isometria no topo de cada repetição."),
                        ExerciseItem("Prancha Isométrica & Estabilidade Core", 3, "45s", 0.0, 45, "ISOMETRIA", executionCues = "Respiração ritmada mantendo coluna alinhada.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "ABCD — Ficha C (Superiores Hipertrofia)",
                    muscleGroup = "Peito, Costas & Braços",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Supino Inclinado com Halteres", 4, "10-12", 22.0, 75, "3-1-1-0", executionCues = "Banco a 30°, amplitude profunda controlada."),
                        ExerciseItem("Remada Baixa Triângulo na Polia", 4, "10-12", 38.0, 60, "2-1-3-0", executionCues = "Retração escapular limpa sem jogar a lombar."),
                        ExerciseItem("Elevação Lateral no Plano Escapular", 4, "12-15", 10.0, 45, "2-1-2-0", executionCues = "Plano escapular a 30°, tensão contínua."),
                        ExerciseItem("Rosca Bíceps Estrita com Halteres", 3, "10-12", 12.0, 60, "2-1-3-0", executionCues = "Sem embalo lombar, supinação completa."),
                        ExerciseItem("Tríceps Pulley / Corda na Polia", 3, "12-15", 20.0, 60, "2-1-2-0", executionCues = "Abra a corda ao final da extensão.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "D",
                    title = "ABCD — Ficha D (Inferiores Glúteo & Posterior)",
                    muscleGroup = "Glúteos, Posterior & Core",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Elevação Pélvica com Barra (Hip Thrust)", 4, "10-12", 70.0, 90, "2-2-1-0", executionCues = "Pausa de 2s no topo com glúteo contraído."),
                        ExerciseItem("Stiff com Barra / Halteres (Posterior)", 4, "10-12", 40.0, 75, "3-1-1-0", executionCues = "Quadril para trás mantendo coluna neutra."),
                        ExerciseItem("Afundo Búlgaro com Halteres", 3, "10-12", 14.0, 75, "3-1-1-0", executionCues = "Incline levemente o tronco à frente."),
                        ExerciseItem("Mesa Flexora (Isquiotibiais)", 3, "12-15", 35.0, 60, "2-1-3-0", executionCues = "Quadril firme no banco, descida em 3s.")
                    )
                )
            )
        ),

        // 3. ABC Hipertrofia Clássico (Push / Pull / Legs)
        CuratedWorkoutPack(
            id = "pack_abc_ppl",
            name = "ABC Push / Pull / Legs Clássico",
            subtitle = "O protocolo mais versátil para alunos 3x a 6x/semana: Empurrar, Puxar e Pernas completas.",
            splitLabel = "A • B • C",
            goalTag = "Hipertrofia",
            levelTag = "Todos os níveis • 3-6x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "ABC — Ficha A (Empurrar)",
                    muscleGroup = "Peito, Ombros & Tríceps",
                    rpeTarget = 8L,
                    estimatedMinutes = 50L,
                    exercises = listOf(
                        ExerciseItem("Supino Inclinado com Halteres", 4, "10-12", 24.0, 75, "3-1-1-0", executionCues = "Banco a 30°, cotovelos a 45° do tronco."),
                        ExerciseItem("Crucifixo Inclinado / Peck Deck", 3, "12-15", 35.0, 60, "3-1-2-0", executionCues = "Adução máxima sem perder postura escapular."),
                        ExerciseItem("Desenvolvimento Militar com Halteres", 3, "10-12", 16.0, 75, "3-1-1-0", executionCues = "Subida controlada sem bater halteres no topo."),
                        ExerciseItem("Elevação Lateral no Plano Escapular", 3, "12-15", 8.0, 45, "2-1-2-0", executionCues = "Sem encolher trapézio."),
                        ExerciseItem("Tríceps Pulley / Corda na Polia", 3, "12-15", 20.0, 60, "2-1-2-0", executionCues = "Cotovelos travados junto às costelas.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "ABC — Ficha B (Puxar)",
                    muscleGroup = "Costas, Posterior Ombro & Bíceps",
                    rpeTarget = 8L,
                    estimatedMinutes = 50L,
                    exercises = listOf(
                        ExerciseItem("Puxada Alta na Polia (Dorsal)", 4, "10-12", 45.0, 75, "2-1-2-0", executionCues = "Amplitude máxima alongando dorsal no retorno."),
                        ExerciseItem("Remada Curvada Biomecânica", 4, "8-10", 40.0, 90, "2-1-2-0", executionCues = "Puxe com os cotovelos rentes ao tronco."),
                        ExerciseItem("Crucifixo Invertido (Posterior de Ombro)", 3, "12-15", 10.0, 60, "2-1-2-0", executionCues = "Foco no deltoide posterior e postura."),
                        ExerciseItem("Rosca Bíceps Estrita com Halteres", 3, "10-12", 12.0, 60, "2-1-3-0", executionCues = "Excêntrica lenta de 3s."),
                        ExerciseItem("Rosca Martelo (Braquial e Antebraço)", 3, "12-15", 12.0, 45, "2-1-2-0", executionCues = "Pegada neutra controlada.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "ABC — Ficha C (Inferiores & Core)",
                    muscleGroup = "Pernas, Glúteos & Core",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Agachamento Livre com Barra", 4, "8-10", 60.0, 90, "3-1-1-0", executionCues = "Lombar neutra e joelhos alinhados."),
                        ExerciseItem("Leg Press 45° Biomecânico", 4, "10-12", 120.0, 90, "3-1-1-0", executionCues = "Calcanhares firmes na plataforma."),
                        ExerciseItem("Stiff com Barra / Halteres (Posterior)", 3, "10-12", 40.0, 75, "3-1-1-0", executionCues = "Quadril para trás mantendo barra próxima às pernas."),
                        ExerciseItem("Mesa Flexora (Isquiotibiais)", 3, "12-15", 35.0, 60, "2-1-3-0", executionCues = "Controle a descida sem tirar o quadril do banco."),
                        ExerciseItem("Prancha Isométrica & Estabilidade Core", 3, "45s", 0.0, 45, "ISOMETRIA", executionCues = "Abdômen travado e respiração ativa.")
                    )
                )
            )
        ),

        // 4. ABCD Feminino — Glúteos, Pernas & Definição
        CuratedWorkoutPack(
            id = "pack_abcd_gluteos_feminino",
            name = "ABCD Glúteos & Definição Feminina",
            subtitle = "Foco em construção de glúteos, definição de posteriores/quadríceps e postura elegante de superiores.",
            splitLabel = "A • B • C • D",
            goalTag = "Glúteos & Definição",
            levelTag = "Intermediário • 4x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "Feminino — Ficha A (Glúteos & Posterior)",
                    muscleGroup = "Glúteos & Isquiotibiais",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Elevação Pélvica com Barra (Hip Thrust)", 4, "10-12", 60.0, 90, "2-2-1-0", executionCues = "Segure 2s no topo com máxima contração glútea."),
                        ExerciseItem("Stiff com Barra / Halteres (Posterior)", 4, "10-12", 30.0, 75, "3-1-1-0", executionCues = "Coluna neutra e alongamento profundo dos isquiotibiais."),
                        ExerciseItem("Afundo Búlgaro com Halteres", 3, "10-12", 12.0, 75, "3-1-1-0", executionCues = "Tronco levemente inclinado para priorizar glúteo máximo."),
                        ExerciseItem("Mesa Flexora (Isquiotibiais)", 4, "12-15", 30.0, 60, "2-1-3-0", executionCues = "Quadril pressionado contra o banco durante toda a série.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "Feminino — Ficha B (Costas, Ombros & Core)",
                    muscleGroup = "Postura, Superiores & Core",
                    rpeTarget = 7L,
                    estimatedMinutes = 45L,
                    exercises = listOf(
                        ExerciseItem("Puxada Alta na Polia (Dorsal)", 4, "12-15", 30.0, 60, "2-1-2-0", executionCues = "Deprima escápulas e abra o peito."),
                        ExerciseItem("Remada Baixa Triângulo na Polia", 3, "12-15", 25.0, 60, "2-1-3-0", executionCues = "Feche bem as escápulas sem balançar a lombar."),
                        ExerciseItem("Elevação Lateral no Plano Escapular", 4, "12-15", 6.0, 45, "2-1-2-0", executionCues = "Desenho de ombro sem sobrecarregar trapézio."),
                        ExerciseItem("Crucifixo Invertido (Posterior de Ombro)", 3, "15", 8.0, 45, "2-1-2-0", executionCues = "Fortalece postura e posterior de ombro."),
                        ExerciseItem("Prancha Isométrica & Estabilidade Core", 3, "45s", 0.0, 45, "ISOMETRIA", executionCues = "Cintura escapular firme e abdômen contraído.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "Feminino — Ficha C (Quadríceps & Glúteo)",
                    muscleGroup = "Pernas (Quadríceps) & Glúteos",
                    rpeTarget = 8L,
                    estimatedMinutes = 55L,
                    exercises = listOf(
                        ExerciseItem("Agachamento Livre com Barra", 4, "8-10", 40.0, 90, "3-1-1-0", executionCues = "Descida profunda mantendo calcanhares firmes."),
                        ExerciseItem("Leg Press 45° Biomecânico", 4, "12-15", 100.0, 90, "3-1-1-0", executionCues = "Pés alinhados, não trave os joelhos no topo."),
                        ExerciseItem("Cadeira Extensora (Foco Quadríceps)", 4, "12-15", 35.0, 60, "2-1-3-0", executionCues = "1s de contração máxima no topo."),
                        ExerciseItem("Elevação Pélvica com Barra (Hip Thrust)", 3, "12-15", 50.0, 75, "2-2-1-0", executionCues = "Estímulo metabólico finalizador para glúteos.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "D",
                    title = "Feminino — Ficha D (Superiores & Abdômen)",
                    muscleGroup = "Peito, Braços & Core",
                    rpeTarget = 7L,
                    estimatedMinutes = 45L,
                    exercises = listOf(
                        ExerciseItem("Supino Inclinado com Halteres", 3, "12-15", 10.0, 60, "3-1-1-0", executionCues = "Controle a descida com cotovelos a 45°."),
                        ExerciseItem("Desenvolvimento Militar com Halteres", 3, "12-15", 8.0, 60, "3-1-1-0", executionCues = "Abdômen travado e postura firme."),
                        ExerciseItem("Tríceps Pulley / Corda na Polia", 3, "12-15", 15.0, 45, "2-1-2-0", executionCues = "Tonicidade de tríceps sem abrir os cotovelos."),
                        ExerciseItem("Rosca Bíceps Estrita com Halteres", 3, "12-15", 6.0, 45, "2-1-3-0", executionCues = "Movimento limpo e controlado."),
                        ExerciseItem("Abdominal Infra / Prancha Dinâmica", 4, "15-20", 0.0, 45, "2-1-2-0", executionCues = "Ativação profunda de abdômen inferior.")
                    )
                )
            )
        ),

        // 5. ABC Emagrecimento & Condicionamento Metabólico
        CuratedWorkoutPack(
            id = "pack_abc_emagrecimento",
            name = "ABC Emagrecimento & Metabólico",
            subtitle = "Intervalos curtos (45-60s) e exercícios multiarticulares para máximo gasto calórico preservando massa magra.",
            splitLabel = "A • B • C",
            goalTag = "Emagrecimento",
            levelTag = "Iniciante / Intermediário • 3-5x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "Metabólico — Ficha A (Full Empurrar + Core)",
                    muscleGroup = "Peito, Ombros, Tríceps & Core",
                    rpeTarget = 7L,
                    estimatedMinutes = 45L,
                    exercises = listOf(
                        ExerciseItem("Supino Inclinado com Halteres", 3, "12-15", 16.0, 50, "2-1-1-0", executionCues = "Ritmo dinâmico mantendo controle articular."),
                        ExerciseItem("Desenvolvimento Militar com Halteres", 3, "12-15", 12.0, 50, "2-1-1-0", executionCues = "Respiração ritmada, abdômen travado."),
                        ExerciseItem("Crossover na Polia Alta", 3, "15", 12.0, 45, "2-1-2-0", executionCues = "Tensão contínua com descanso curto."),
                        ExerciseItem("Tríceps Pulley / Corda na Polia", 3, "15", 15.0, 45, "2-1-2-0", executionCues = "Extensão completa sem balançar tronco."),
                        ExerciseItem("Prancha Isométrica & Estabilidade Core", 3, "45s", 0.0, 30, "ISOMETRIA", executionCues = "Mantenha respiração ativa sem perder o alinhamento.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "Metabólico — Ficha B (Full Puxar + Postura)",
                    muscleGroup = "Costas, Bíceps & Core",
                    rpeTarget = 7L,
                    estimatedMinutes = 45L,
                    exercises = listOf(
                        ExerciseItem("Puxada Alta na Polia (Dorsal)", 3, "12-15", 35.0, 50, "2-1-2-0", executionCues = "Amplitude ampla e ritmo constante."),
                        ExerciseItem("Remada Baixa Triângulo na Polia", 3, "12-15", 30.0, 50, "2-1-2-0", executionCues = "Feche as escápulas em cada repetição."),
                        ExerciseItem("Crucifixo Invertido (Posterior de Ombro)", 3, "15", 8.0, 45, "2-1-2-0", executionCues = "Foco na postura e resistência muscular."),
                        ExerciseItem("Rosca Martelo (Braquial e Antebraço)", 3, "15", 10.0, 45, "2-1-2-0", executionCues = "Pegada neutra sem pausa no fundo."),
                        ExerciseItem("Abdominal Infra / Prancha Dinâmica", 3, "20", 0.0, 35, "2-1-2-0", executionCues = "Controle pélvico acelerando o gasto calórico.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "Metabólico — Ficha C (Inferiores Metabólico)",
                    muscleGroup = "Pernas & Glúteos",
                    rpeTarget = 8L,
                    estimatedMinutes = 45L,
                    exercises = listOf(
                        ExerciseItem("Leg Press 45° Biomecânico", 4, "15", 90.0, 60, "2-1-1-0", executionCues = "Cadência firme sem travar joelhos."),
                        ExerciseItem("Afundo Búlgaro com Halteres", 3, "12", 10.0, 50, "2-1-1-0", executionCues = "Alto gasto calórico unilateral."),
                        ExerciseItem("Elevação Pélvica com Barra (Hip Thrust)", 3, "15", 45.0, 60, "2-1-1-0", executionCues = "Contração forte no topo."),
                        ExerciseItem("Mesa Flexora (Isquiotibiais)", 3, "15", 25.0, 45, "2-1-2-0", executionCues = "Sem intervalo prolongado para manter FC elevada.")
                    )
                )
            )
        ),

        // 6. ABC Força & Base Composta
        CuratedWorkoutPack(
            id = "pack_abc_forca",
            name = "ABC Força & Progressão de Carga",
            subtitle = "Baixas repetições (5-8) em movimentos compostos para bater PRs de 1RM com segurança.",
            splitLabel = "A • B • C",
            goalTag = "Força & PR",
            levelTag = "Intermediário / Avançado • 3-4x/sem",
            splits = listOf(
                CuratedSplitTemplate(
                    splitTab = "A",
                    title = "Força — Ficha A (Supino & Empurrar)",
                    muscleGroup = "Peito, Ombros & Tríceps",
                    rpeTarget = 9L,
                    estimatedMinutes = 60L,
                    exercises = listOf(
                        ExerciseItem("Supino Reto com Barra Olímpica", 5, "5", 75.0, 120, "3-1-1-0", executionCues = "Foco em progressão de carga e pausa limpa no peito."),
                        ExerciseItem("Desenvolvimento Militar com Halteres", 4, "6-8", 24.0, 105, "3-1-1-0", executionCues = "Estabilidade de tronco e força vertical."),
                        ExerciseItem("Supino Inclinado com Halteres", 3, "8-10", 28.0, 90, "3-1-1-0", executionCues = "Acessório de força para porção superior."),
                        ExerciseItem("Tríceps Francês / Testa na Polia", 3, "8-10", 28.0, 75, "3-1-1-0", executionCues = "Fortalecimento do lockout do supino.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "B",
                    title = "Força — Ficha B (Remada & Puxar)",
                    muscleGroup = "Costas & Bíceps",
                    rpeTarget = 9L,
                    estimatedMinutes = 60L,
                    exercises = listOf(
                        ExerciseItem("Remada Curvada Biomecânica", 5, "5-6", 65.0, 120, "2-1-2-0", executionCues = "Puxada explosiva com coluna absolutamente neutra."),
                        ExerciseItem("Barra Fixa Pronada / Graviton", 4, "6-8", 0.0, 105, "3-1-1-0", executionCues = "Força relativa de tração vertical."),
                        ExerciseItem("Remada Baixa Triângulo na Polia", 3, "8-10", 50.0, 90, "2-1-2-0", executionCues = "Retração escapular forte sob carga."),
                        ExerciseItem("Rosca Bíceps Estrita com Halteres", 3, "8-10", 16.0, 75, "2-1-3-0", executionCues = "Controle máximo sem roubar com a lombar.")
                    )
                ),
                CuratedSplitTemplate(
                    splitTab = "C",
                    title = "Força — Ficha C (Agachamento & Posterior)",
                    muscleGroup = "Pernas & Cadeia Posterior",
                    rpeTarget = 9L,
                    estimatedMinutes = 65L,
                    exercises = listOf(
                        ExerciseItem("Agachamento Livre com Barra", 5, "5", 85.0, 150, "3-1-1-0", executionCues = "Bracing abdominal forte antes de cada descida."),
                        ExerciseItem("Stiff com Barra / Halteres (Posterior)", 4, "6-8", 65.0, 120, "3-1-1-0", executionCues = "Cadeia posterior forte com coluna neutra."),
                        ExerciseItem("Leg Press 45° Biomecânico", 3, "8-10", 160.0, 105, "3-1-1-0", executionCues = "Sobrecarga controlada nos quadríceps."),
                        ExerciseItem("Prancha Isométrica & Estabilidade Core", 3, "60s", 0.0, 60, "ISOMETRIA", executionCues = "Blindagem de core para cargas altas.")
                    )
                )
            )
        )
    )
}
