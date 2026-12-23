package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class ExerciseGuideVisual(
    val title: String,
    val group: String,
    val tempoLabel: String,
    val equipment: String,
    @DrawableRes val imageResId: Int,
    val cues: List<String>
)

val EXERCISE_LIBRARY_GROUPS = listOf(
    "Todos",
    "Peito",
    "Costas",
    "Pernas",
    "Glúteos",
    "Ombros",
    "Braços",
    "Core"
)

/**
 * Expanded 24-exercise Cinema 3D AI Library covering all 7 major muscle groups.
 * Every exercise pairs with a bespoke 60 FPS volumetric 3D biomechanical routine in ExerciseMotionVideoViewport.
 */
val VISUAL_EXERCISE_LIBRARY: List<ExerciseGuideVisual> = listOf(
    // ======================== PEITO (4) ========================
    ExerciseGuideVisual(
        title = "Supino Inclinado com Halteres",
        group = "Peito",
        tempoLabel = "3-1-1 (Excêntrica controlada)",
        equipment = "Banco 30° + Halteres",
        imageResId = R.drawable.img_exercise_chest_press_1795543616719,
        cues = listOf(
            "Ajuste o banco entre 30° e 35° e mantenha as escápulas retraídas.",
            "Desça os halteres com cotovelos a 45° do tronco em 3 segundos.",
            "Empurre de forma explosiva sem perder o alinhamento dos punhos."
        )
    ),
    ExerciseGuideVisual(
        title = "Supino Reto com Barra Olímpica",
        group = "Peito",
        tempoLabel = "3-1-1 (Força e hipertrofia)",
        equipment = "Banco Reto + Barra",
        imageResId = R.drawable.img_exercise_chest_press_1795543616719,
        cues = listOf(
            "Apoie pés firmes no chão, leve arco torácico e escápulas travadas no banco.",
            "Conduza a barra até a linha média do peitoral sem quicar.",
            "Suba em trajetória ligeiramente diagonal expirando no topo."
        )
    ),
    ExerciseGuideVisual(
        title = "Crucifixo Inclinado / Peck Deck",
        group = "Peito",
        tempoLabel = "3-1-2 (Adução máxima)",
        equipment = "Halteres / Máquina Peck Deck",
        imageResId = R.drawable.img_exercise_chest_press_1795543616719,
        cues = listOf(
            "Mantenha uma leve flexão fixa nos cotovelos como se abraçasse um tronco.",
            "Abra controladamente até sentir alongamento profundo do peitoral.",
            "Feche concentrando a força na aproximação dos bíceps no centro."
        )
    ),
    ExerciseGuideVisual(
        title = "Crossover na Polia Alta",
        group = "Peito",
        tempoLabel = "2-1-2 (Tensão contínua)",
        equipment = "Polia Dupla",
        imageResId = R.drawable.img_exercise_chest_press_1795543616719,
        cues = listOf(
            "Dê um passo à frente mantendo o tronco firme e inclinado a 20°.",
            "Cruze as mãos à frente do quadril contraindo o peitoral inferior por 1s.",
            "Retorne controladamente sem deixar os ombros girarem para frente."
        )
    ),

    // ======================== COSTAS (4) ========================
    ExerciseGuideVisual(
        title = "Remada Curvada Biomecânica",
        group = "Costas",
        tempoLabel = "2-1-2 (Pico de contração)",
        equipment = "Barra / Halteres",
        imageResId = R.drawable.img_exercise_back_row_1795543617717,
        cues = listOf(
            "Coluna neutra a 45° e abdômen firme durante toda a amplitude.",
            "Inicie o movimento puxando com os cotovelos junto ao tronco.",
            "Segure 1 segundo no pico de contração dorsal antes de retornar."
        )
    ),
    ExerciseGuideVisual(
        title = "Puxada Alta na Polia (Dorsal)",
        group = "Costas",
        tempoLabel = "2-1-2 (Amplitude máxima)",
        equipment = "Polia Alta",
        imageResId = R.drawable.img_exercise_back_row_1795543617717,
        cues = listOf(
            "Deprima os ombros antes de flexionar os cotovelos.",
            "Puxe a barra em direção ao peitoral superior sem jogar o tronco para trás.",
            "Controle totalmente o retorno até alongar completamente o grande dorsal."
        )
    ),
    ExerciseGuideVisual(
        title = "Remada Baixa Triângulo na Polia",
        group = "Costas",
        tempoLabel = "2-1-3 (Retração escapular)",
        equipment = "Polia Baixa + Triângulo",
        imageResId = R.drawable.img_exercise_back_row_1795543617717,
        cues = listOf(
            "Mantenha o peito aberto e evite balançar a lombar para trás.",
            "Traga o triângulo na direção do umbigo fechando as escápulas.",
            "Alongue na fase excêntrica sem perder a postura neutra da coluna."
        )
    ),
    ExerciseGuideVisual(
        title = "Barra Fixa Pronada / Graviton",
        group = "Costas",
        tempoLabel = "3-1-1 (Expansão em V)",
        equipment = "Barra Fixa / Graviton",
        imageResId = R.drawable.img_exercise_back_row_1795543617717,
        cues = listOf(
            "Pegada ligeiramente mais aberta que a largura dos ombros.",
            "Conduza o peito em direção à barra apontando os cotovelos para baixo.",
            "Desça em 3 segundos evitando soltar o peso nos ombros no fundo."
        )
    ),

    // ======================== PERNAS (4) ========================
    ExerciseGuideVisual(
        title = "Agachamento Livre com Barra",
        group = "Pernas",
        tempoLabel = "3-1-1 (Estabilidade articular)",
        equipment = "Rack + Barra Olímpica",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Pés totalmente apoiados no chão, joelhos alinhados à ponta dos pés.",
            "Mantenha a barra sobre o meio do pé e lombar neutra no ponto mais baixo.",
            "Empurre o chão com força expirando na subida sem travar joelhos."
        )
    ),
    ExerciseGuideVisual(
        title = "Leg Press 45° Biomecânico",
        group = "Pernas",
        tempoLabel = "3-1-1 (Hipertrofia quadríceps)",
        equipment = "Leg Press 45°",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Mantenha o quadril e a lombar 100% colados no encosto durante a descida.",
            "Desça controladamente até 90°–100° de flexão sem tirar o calcanhar.",
            "Estenda forte sem hiperextender (travar) os joelhos no topo."
        )
    ),
    ExerciseGuideVisual(
        title = "Afundo Búlgaro com Halteres",
        group = "Pernas",
        tempoLabel = "3-1-1 (Unilateral completo)",
        equipment = "Banco + Halteres",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Apoie o peito do pé traseiro no banco e incline o tronco 15° à frente.",
            "Desça verticalmente mantendo o joelho da frente estável e alinhado.",
            "Suba empurrando pelo calcanhar da perna da frente."
        )
    ),
    ExerciseGuideVisual(
        title = "Cadeira Extensora (Foco Quadríceps)",
        group = "Pernas",
        tempoLabel = "2-1-3 (Pico isométrico)",
        equipment = "Cadeira Extensora",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Alinhe o eixo da máquina exatamente com a articulação do joelho.",
            "Segure 1 segundo com os joelhos estendidos contraindo o reto femoral.",
            "Controle a descida em 3 segundos sem deixar as placas baterem."
        )
    ),

    // ======================== GLÚTEOS (3) ========================
    ExerciseGuideVisual(
        title = "Elevação Pélvica com Barra (Hip Thrust)",
        group = "Glúteos",
        tempoLabel = "2-2-1 (Máxima ativação glútea)",
        equipment = "Banco + Barra + Pad",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Apoie a base das escápulas no banco e queixo levemente recolhido.",
            "Suba o quadril até alinhar joelhos, quadril e ombros com tíbias verticais.",
            "Segure 2 segundos no topo esmagando os glúteos sem arquear a lombar."
        )
    ),
    ExerciseGuideVisual(
        title = "Stiff com Barra / Halteres (Posterior)",
        group = "Glúteos",
        tempoLabel = "3-1-1 (Alongamento sob carga)",
        equipment = "Barra / Halteres",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Joelhos semiflexionados fixos e coluna neutra do início ao fim.",
            "Empurre o quadril para trás mantendo a barra rente às coxas e canelas.",
            "Suba contraindo glúteos e posteriores sem hiperextender a lombar."
        )
    ),
    ExerciseGuideVisual(
        title = "Mesa Flexora (Isquiotibiais)",
        group = "Glúteos",
        tempoLabel = "2-1-3 (Isolamento posterior)",
        equipment = "Mesa Flexora",
        imageResId = R.drawable.img_exercise_legs_squat_1795543617347,
        cues = listOf(
            "Mantenha o quadril pressionado contra o banco durante toda a flexão.",
            "Flexione os joelhos trazendo o rolo próximo aos glúteos com controle.",
            "Retorne lentamente em 3 segundos evitando impulso lombar."
        )
    ),

    // ======================== OMBROS (3) ========================
    ExerciseGuideVisual(
        title = "Elevação Lateral no Plano Escapular",
        group = "Ombros",
        tempoLabel = "2-1-2 (Tensão contínua)",
        equipment = "Halteres / Polia Baixa",
        imageResId = R.drawable.img_exercise_shoulder_raise_1795685145210,
        cues = listOf(
            "Incline os braços levemente à frente do tronco (30° plano escapular).",
            "Eleve até a linha do ombro sem encolher o trapézio.",
            "Controle totalmente a descida mantendo tensão no deltoide lateral."
        )
    ),
    ExerciseGuideVisual(
        title = "Desenvolvimento Militar com Halteres",
        group = "Ombros",
        tempoLabel = "3-1-1 (Força vertical)",
        equipment = "Banco 80° + Halteres",
        imageResId = R.drawable.img_exercise_shoulder_raise_1795685145210,
        cues = listOf(
            "Abdômen contraído e cotovelos levemente à frente da linha dos ombros.",
            "Empurre os halteres acima da cabeça sem bater um no outro no topo.",
            "Desça controladamente até a altura das orelhas mantendo estabilidade."
        )
    ),
    ExerciseGuideVisual(
        title = "Crucifixo Invertido (Posterior de Ombro)",
        group = "Ombros",
        tempoLabel = "2-1-2 (Postura e deltoide posterior)",
        equipment = "Peck Deck Invertido / Halteres",
        imageResId = R.drawable.img_exercise_shoulder_raise_1795685145210,
        cues = listOf(
            "Mantenha o peito apoiado e ombros relaxados longe das orelhas.",
            "Abra os braços em arco amplo focando na parte traseira do ombro.",
            "Segure 1 segundo no ponto final sem fechar excessivamente as escápulas."
        )
    ),

    // ======================== BRAÇOS (4) ========================
    ExerciseGuideVisual(
        title = "Rosca Bíceps Estrita com Halteres",
        group = "Braços",
        tempoLabel = "2-1-3 (Pico de flexão)",
        equipment = "Halteres",
        imageResId = R.drawable.img_exercise_arm_curl_1795685147289,
        cues = listOf(
            "Mantenha cotovelos fixos ao lado do tronco sem balançar a lombar.",
            "Suba girando o punho (supinação) até contração máxima do bíceps.",
            "Desça devagar em 3 segundos alongando completamente as fibras."
        )
    ),
    ExerciseGuideVisual(
        title = "Rosca Martelo (Braquial e Antebraço)",
        group = "Braços",
        tempoLabel = "2-1-2 (Espessura de braço)",
        equipment = "Halteres / Corda",
        imageResId = R.drawable.img_exercise_arm_curl_1795685147289,
        cues = listOf(
            "Pegada neutra (polegares apontando para cima) durante todo o trajeto.",
            "Suba sem avançar o cotovelo para frente, isolando o braquiorradial.",
            "Controle a descida mantendo tensão constante nos flexores."
        )
    ),
    ExerciseGuideVisual(
        title = "Tríceps Pulley / Corda na Polia",
        group = "Braços",
        tempoLabel = "2-1-2 (Extensão total)",
        equipment = "Polia Alta + Corda",
        imageResId = R.drawable.img_exercise_arm_curl_1795685147289,
        cues = listOf(
            "Trave os cotovelos rentes às costelas durante toda a série.",
            "Estenda completamente o antebraço abrindo a corda no final.",
            "Retorne até 90° mantendo tensão constante no tríceps."
        )
    ),
    ExerciseGuideVisual(
        title = "Tríceps Francês / Testa na Polia",
        group = "Braços",
        tempoLabel = "3-1-1 (Cabeça longa do tríceps)",
        equipment = "Polia / Barra W",
        imageResId = R.drawable.img_exercise_arm_curl_1795685147289,
        cues = listOf(
            "Mantenha os braços elevados e cotovelos apontando para frente.",
            "Desça o peso atrás da cabeça em 3 segundos alongando a cabeça longa.",
            "Estenda completamente sem abrir excessivamente os cotovelos."
        )
    ),

    // ======================== CORE (2) ========================
    ExerciseGuideVisual(
        title = "Prancha Isométrica & Estabilidade Core",
        group = "Core",
        tempoLabel = "Isometria • Respiração ativa",
        equipment = "Colchonete",
        imageResId = R.drawable.img_exercise_core_plank_1795685147406,
        cues = listOf(
            "Alinhe tornozelos, quadril e ombros em uma única linha reta.",
            "Contraia abdômen e glúteos para proteger a coluna lombar.",
            "Mantenha respiração ritmada sem prender o ar."
        )
    ),
    ExerciseGuideVisual(
        title = "Abdominal Infra / Prancha Dinâmica",
        group = "Core",
        tempoLabel = "2-1-2 (Controle pélvico)",
        equipment = "Colchonete / Paralela",
        imageResId = R.drawable.img_exercise_core_plank_1795685147406,
        cues = listOf(
            "Mantenha a lombar estabilizada sem compensar com flexores de quadril.",
            "Expire durante a contração abdominal aproximando pelve das costelas.",
            "Retorne de forma lenta e controlada sem perder a ativação do core."
        )
    )
)
