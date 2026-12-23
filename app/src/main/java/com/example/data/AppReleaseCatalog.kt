package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class AppReleaseEntry(
    val versionCode: Int,
    val versionName: String,
    val releaseDate: String,
    val headline: String,
    val highlights: List<String>
)

data class AppUpdateStatus(
    val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    val installedVersionName: String = BuildConfig.VERSION_NAME,
    val latestVersionCode: Int = AppReleaseCatalog.CURRENT_RELEASE.versionCode,
    val latestVersionName: String = AppReleaseCatalog.CURRENT_RELEASE.versionName,
    val releaseDate: String = AppReleaseCatalog.CURRENT_RELEASE.releaseDate,
    val headline: String = AppReleaseCatalog.CURRENT_RELEASE.headline,
    val highlights: List<String> = AppReleaseCatalog.CURRENT_RELEASE.highlights,
    val storeUrl: String = AppReleaseCatalog.OFFICIAL_SITE_DOWNLOAD_URL,
    val checkedFromCloud: Boolean = false,
    val isChecking: Boolean = false,
    val errorMessage: String? = null
) {
    val isUpdateAvailable: Boolean
        get() = latestVersionCode > installedVersionCode
}

/**
 * Single source of truth for PERSONAL PRO release versions and changelog.
 * Automatically synchronized with both the In-App Update Center and the bundled websites
 * (personal_site.html & student_invite_site.html) whenever the app updates.
 */
object AppReleaseCatalog {
    const val OFFICIAL_SITE_DOWNLOAD_URL = "https://gen-lang-client-0440452948.web.app/#baixar-apk"

    val CURRENT_RELEASE = AppReleaseEntry(
        versionCode = BuildConfig.VERSION_CODE,
        versionName = BuildConfig.VERSION_NAME,
        releaseDate = "Dezembro 2026",
        headline = "Lançamento Oficial pelo Site • Download Direto APK Android & App iPhone Completo",
        highlights = listOf(
            "Distribuição direta pelo site oficial (gen-lang-client-0440452948.web.app): download direto do APK para Android com guia rápido de instalação e App Web/PWA completo para iPhone (Safari) com ícones PNG.",
            "App iPhone/Web evoluído: criação real de convites no Firestore com compartilhamento no WhatsApp, exibição de fotos com zoom no Chat, cobrança Pix Direto, histórico de treinos concluídos e evolução física.",
            "Links exclusivos por Personal atualizados para o domínio oficial de lançamento, validação reforçada de segurança nos convites e acesso gratuito de lançamento."
        )
    )

    val CHANGELOG_HISTORY: List<AppReleaseEntry> = listOf(
        CURRENT_RELEASE,
        AppReleaseEntry(
            versionCode = 36,
            versionName = "2.16.0",
            releaseDate = "Dezembro 2026",
            headline = "Isolamento Total Personal vs Aluno & Push FCM Completo",
            highlights = listOf(
                "Separação definitiva de contas Personal Trainer vs Aluno (Android & iPhone): removidos todos os botões de alternância de modo, seletores de pré-visualização de aluno e atalhos internos de teste.",
                "Proteção de convites em produção: o link exclusivo do Personal só ativa cadastro na conta Google do aluno, bloqueando autoativação na conta do treinador.",
                "Notificações Push FCM completas nos dois lados — alertas em segundo plano para o Personal (treino concluído e avaliação física) e redirecionamento direto do aluno para a tela do treino específico concluído."
            )
        ),
        AppReleaseEntry(
            versionCode = 35,
            versionName = "2.15.0",
            releaseDate = "Novembro 2026",
            headline = "Notificações Push via Firebase Cloud Messaging (FCM) em Segundo Plano",
            highlights = listOf(
                "Alertas Push FCM em tempo real para o Personal Trainer: receba notificação instantânea no celular mesmo com o app fechado quando qualquer aluno concluir um treino ou enviar uma avaliação física (manual ou por IA Vision).",
                "Redirecionamento inteligente no lado do aluno: toque na notificação push para abrir diretamente a tela detalhada do treino específico concluído.",
                "Sincronização automática e segura do token FCM do aparelho no Firestore com isolamento estrito por conta e limpeza automática ao sair."
            )
        ),
        AppReleaseEntry(
            versionCode = 34,
            versionName = "2.14.0",
            releaseDate = "Novembro 2026",
            headline = "Edição de Exercícios, Financeiro Dinâmico & Paridade Completa no iPhone (iOS PWA)",
            highlights = listOf(
                "Prescritor mais ágil: botão de editar exercício direto na ficha (nome, séries, reps, carga, pausa, cadência e vídeo), formulário rolável sem cortes e abertura direta na ficha A/B/C/D/E tocada no perfil do aluno.",
                "Financeiro real dos últimos 5 meses calculado automaticamente a partir dos lançamentos, com ações rápidas para marcar cobrança como Atrasada ou excluir lançamentos com confirmação.",
                "App iPhone (iOS Web/PWA) reconstruído com 100% de compatibilidade com a nuvem: fichas A/B/C/D/E, cronômetro de descanso, vídeos do Personal, Plano Alimentar & Macros e Chat Direto em tempo real."
            )
        ),
        AppReleaseEntry(
            versionCode = 33,
            versionName = "2.13.0",
            releaseDate = "Novembro 2026",
            headline = "Divisão até A/B/C/D/E & Modelos Prontos (Templates) para o Personal",
            highlights = listOf(
                "Prescritor expandido até 5 fichas independentes por aluno (A, B, C, D e E), com rotação inteligente no app do aluno adaptada à divisão ativa (AB, ABC, ABCD ou ABCDE).",
                "Biblioteca de 6 Pacotes Prontos PRO (ABCDE Avançado, ABCD Upper/Lower, ABC Push/Pull/Legs, ABCD Glúteos Feminino, Emagrecimento e Força) aplicáveis em 1 toque para qualquer aluno.",
                "Meus Modelos na nuvem: o Personal salva qualquer ficha customizada como template reutilizável privado e carrega em outros alunos em segundos."
            )
        ),
        AppReleaseEntry(
            versionCode = 32,
            versionName = "2.12.0",
            releaseDate = "Novembro 2026",
            headline = "Plano Alimentar, Metas de Macros (Kcal/P/C/G) & Cardápio Assistido por IA",
            highlights = listOf(
                "Editor de Plano Alimentar individual por aluno para o Personal Trainer: defina metas diárias de Calorias, Proteína, Carboidratos, Gorduras e Água, com Auto-Cálculo esportivo em 1 toque e geração de cardápio brasileiro editável via IA Gemini.",
                "Painel diário de macros para o aluno (aba Copilot): anel de calorias, barras de Proteína/Carbo/Gordura em tempo real, check-in tátil por refeição e opções de substituição (trocas) expansíveis.",
                "Sincronização instantânea Personal ↔ Aluno: notificação real no celular do aluno quando o plano alimentar é liberado e acompanhamento ao vivo de quantas refeições e calorias o aluno bateu hoje."
            )
        ),
        AppReleaseEntry(
            versionCode = 31,
            versionName = "2.11.0",
            releaseDate = "Novembro 2026",
            headline = "Progressão de Carga, Recordes Pessoais (PR) & Calculadora Visual de Anilhas",
            highlights = listOf(
                "Histórico de carga e Recordes Pessoais (PR) por exercício sincronizados na nuvem: o aluno já inicia o treino com o último peso usado, vê sua meta sugerida de sobrecarga e recebe alerta ao vivo de NOVO PR!",
                "Celebração automática de PRs batidos no resumo pós-treino, mural de troféus e curva de evolução de força visíveis tanto na aba Evolução do aluno quanto no perfil do aluno para o Personal.",
                "Calculadora Visual de Anilhas na Barra Olímpica (20kg/15kg/12kg/10kg/sem barra) com anilhas coloridas padrão IWF lado a lado e Estimador de 1RM (fórmula de Epley) com zonas de treino (100% a 60%)."
            )
        ),
        AppReleaseEntry(
            versionCode = 30,
            versionName = "2.10.0",
            releaseDate = "Novembro 2026",
            headline = "Chat Direto em Tempo Real (Personal ↔ Aluno) com Fotos & Confirmação de Leitura",
            highlights = listOf(
                "Chat Direto 1-para-1 privado e isolado por aluno: o Personal e cada aluno conversam em tempo real sem misturar mensagens no WhatsApp.",
                "Envio instantâneo de fotos de execução de exercícios ou refeições (via seletor seguro sem permissão), com zoom em tela cheia e compressão automática.",
                "Caixa de Entrada do Personal ordenada por mensagens não lidas, recibos de leitura (✓✓), respostas rápidas de academia e notificações reais no Android."
            )
        ),
        AppReleaseEntry(
            versionCode = 29,
            versionName = "2.9.0",
            releaseDate = "Novembro 2026",
            headline = "Versão iPhone (iOS Safari PWA), Pacote Google Play & Domínio Próprio",
            highlights = listOf(
                "App completo para iPhone (iOS Safari PWA): instalável na Tela de Início e conectado ao mesmo banco Firebase em tempo real — login Google, convite automático do Personal, fichas A/B/C, vídeos do Personal na nuvem, 24 exercícios e hábitos.",
                "App Android pronto para publicação oficial na Google Play Store: App Links verificados (autoVerify), regras de release ProGuard/R8 e Política de Privacidade LGPD integrada.",
                "Pacote oficial de hospedagem (Firebase Hosting) com rotas limpas (/p/..., /app/, /privacidade/) e verificação Android Asset Links + Apple Universal Links."
            )
        ),
        AppReleaseEntry(
            versionCode = 28,
            versionName = "2.8.0",
            releaseDate = "Novembro 2026",
            headline = "Videoteca Expandida (24 Exercícios 3D), Busca Instantânea & Portais Android + iPhone",
            highlights = listOf(
                "Biblioteca ampliada para 24 exercícios em 7 grupos musculares (Peito, Costas, Pernas, Glúteos, Ombros, Braços e Core) com 11 motores biomecânicos 3D exclusivos (incluindo Elevação Pélvica, Crucifixo/Crossover e Desenvolvimento Militar).",
                "Busca instantânea por nome do exercício, músculo ou aparelho e contadores por categoria na Videoteca IA 3D.",
                "Portais do Personal e de Convite do Aluno preparados com detecção automática Android & iPhone (iOS Safari / PWA), mantendo o mesmo banco Firebase em tempo real."
            )
        ),
        AppReleaseEntry(
            versionCode = 27,
            versionName = "2.7.0",
            releaseDate = "Novembro 2026",
            headline = "Estúdio de Vídeos IA 3D, Narrador de Voz & Telemetria Biomecânica",
            highlights = listOf(
                "Novo Estúdio Biomecânico IA 3D (60 FPS): modelo anatômico esculpido com iluminação de estúdio, mapa de calor muscular (EMG) em tempo real, equipamentos 3D e trajetória cinética.",
                "3 modos de câmera interativos: Estúdio IA (foto + holograma 3D com zoom dinâmico), Raio-X 3D (laboratório biomecânico) e Foco Muscular aproximado.",
                "Narrador de Voz IA em Português integrado ao vídeo: orienta respiração, fase excêntrica, pico de contração e concêntrica sincronizado com cada repetição.",
                "Telemetria ao vivo no player (ângulo articular em graus, tensão EMG %, contador de repetições, metrônomo de cadência e barra arrastável)."
            )
        ),
        AppReleaseEntry(
            versionCode = 26,
            versionName = "2.6.0",
            releaseDate = "Novembro 2026",
            headline = "Vídeos na Nuvem, Notificações Reais & Central de Atualizações",
            highlights = listOf(
                "Vídeos do Personal sincronizados na nuvem: grave ou envie o vídeo demonstrativo no seu celular e seus alunos assistem no aparelho deles com cache automático.",
                "Notificações reais no sistema Android: alertas na barra de notificações quando alunos treinam ou enviam avaliação física, além de aviso automático no próximo dia de treino mesmo com o app fechado.",
                "Central de Atualizações no próprio app: verifique novas versões, leia o histórico de melhorias e abra a atualização oficial com 1 toque.",
                "Site oficial sincronizado automaticamente com a versão e novidades do aplicativo."
            )
        ),
        AppReleaseEntry(
            versionCode = 25,
            versionName = "2.5.0",
            releaseDate = "Novembro 2026",
            headline = "Videoteca 60 FPS, Fichas A/B/C Independentes, Trava Diária & IA Vision",
            highlights = listOf(
                "Guia visual em vídeo 60 FPS na biblioteca e durante o treino ativo, com controle de velocidade (0.5x / 1x / 1.5x), linha do tempo interativa e tela cheia.",
                "Fichas A, B e C totalmente independentes por aluno — sem duplicação nem mistura de exercícios.",
                "Trava automática de recuperação: ao concluir o treino, a próxima ficha só libera no próximo dia de treino agendado pelo Personal.",
                "Avaliação Física por Foto (IA Vision): aluno envia foto ou preenche medidas zeradas, vê ganhos/perdas e envia o parecer direto para o Personal.",
                "Copilot do Aluno expandido para dieta, macros, sono, água e análise corporal (sem prescrever treinos)."
            )
        ),
        AppReleaseEntry(
            versionCode = 24,
            versionName = "2.4.0",
            releaseDate = "Novembro 2026",
            headline = "Links Isolados por Personal, IA Ultrarrápida & Preço Pós-Cadastro",
            highlights = listOf(
                "Link exclusivo por treinador (convite.personalpro.app/p/SEU-ID/...), impedindo alunos de um Personal entrarem na carteira de outro.",
                "Autocadastro do aluno: o aluno informa nome, objetivo, frequência e lesões, e o Personal escolhe a mensalidade depois.",
                "Receita mensal iniciando em R$ 0,00 com atualização real ao confirmar cada Pix e entrega instantânea de fichas."
            )
        ),
        AppReleaseEntry(
            versionCode = 23,
            versionName = "2.3.0",
            releaseDate = "Outubro 2026",
            headline = "Sistema Pix Direto & Evolução Física na Nuvem",
            highlights = listOf(
                "Cadastro da sua própria Chave Pix (CPF, CNPJ, E-mail, Telefone ou Aleatória) com QR Code e Pix Copia e Cola.",
                "Fotos Antes/Depois persistentes, bioimpedância e histórico completo de RPE na aba Evolução."
            )
        )
    )

    /**
     * Serializes the live app release metadata + full changelog history to JSON
     * so personal_site.html and student_invite_site.html always display the exact current version.
     */
    fun toWebSyncJson(status: AppUpdateStatus): String {
        val root = JSONObject()
        root.put("installedVersionName", status.installedVersionName)
        root.put("installedVersionCode", status.installedVersionCode)
        root.put("latestVersionName", status.latestVersionName)
        root.put("latestVersionCode", status.latestVersionCode)
        root.put("isUpdateAvailable", status.isUpdateAvailable)
        root.put("releaseDate", status.releaseDate)
        root.put("headline", status.headline)

        val history = JSONArray()
        // If cloud reports an even newer release than bundled catalog, prepend it automatically
        if (status.isUpdateAvailable) {
            history.put(
                JSONObject().apply {
                    put("versionName", status.latestVersionName)
                    put("releaseDate", status.releaseDate)
                    put("headline", status.headline)
                    put("isLatest", true)
                    put("highlights", JSONArray(status.highlights))
                }
            )
        }
        CHANGELOG_HISTORY.forEachIndexed { idx, entry ->
            history.put(
                JSONObject().apply {
                    put("versionName", entry.versionName)
                    put("releaseDate", entry.releaseDate)
                    put("headline", entry.headline)
                    put("isLatest", !status.isUpdateAvailable && idx == 0)
                    put("highlights", JSONArray(entry.highlights))
                }
            )
        }
        root.put("releases", history)
        return root.toString()
    }

    /**
     * Safe external browser update launcher: opens the official HTTPS download page on the site
     * without downloading or executing APKs inside the app process.
     */
    fun openOfficialUpdatePage(context: Context, status: AppUpdateStatus): Boolean {
        val safeWebUrl = status.storeUrl
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: OFFICIAL_SITE_DOWNLOAD_URL
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeWebUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(webIntent) }.isSuccess
    }
}

class AppReleaseRepository(private val db: FirebaseFirestore) {
    /**
     * Checks Firestore `/appMeta/latestRelease` for remote update announcements.
     * Falls back seamlessly to the bundled CURRENT_RELEASE when no newer remote doc exists.
     */
    suspend fun checkLatestRelease(): AppUpdateStatus {
        val fallback = AppUpdateStatus(checkedFromCloud = true)
        return try {
            val snap = db.collection("appMeta").document("latestRelease").get().await()
            if (!snap.exists()) return fallback

            val remoteCode = (snap.getLong("versionCode") ?: 0L).toInt()
            val remoteName = snap.getString("versionName")?.trim().orEmpty()
            val remoteDate = snap.getString("releaseDate")?.trim().orEmpty()
            val remoteHeadline = snap.getString("headline")?.trim().orEmpty()
            val remoteStoreUrl = snap.getString("storeUrl")?.trim().orEmpty()
                .takeIf { it.startsWith("https://", ignoreCase = true) }
                ?: AppReleaseCatalog.OFFICIAL_SITE_DOWNLOAD_URL
            val remoteHighlights = (snap.get("highlights") as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()

            if (remoteCode > BuildConfig.VERSION_CODE && remoteName.isNotBlank()) {
                AppUpdateStatus(
                    installedVersionCode = BuildConfig.VERSION_CODE,
                    installedVersionName = BuildConfig.VERSION_NAME,
                    latestVersionCode = remoteCode,
                    latestVersionName = remoteName,
                    releaseDate = remoteDate.ifBlank { AppReleaseCatalog.CURRENT_RELEASE.releaseDate },
                    headline = remoteHeadline.ifBlank { "Nova versão $remoteName disponível" },
                    highlights = remoteHighlights.ifEmpty { AppReleaseCatalog.CURRENT_RELEASE.highlights },
                    storeUrl = remoteStoreUrl,
                    checkedFromCloud = true
                )
            } else {
                fallback.copy(storeUrl = remoteStoreUrl, checkedFromCloud = true)
            }
        } catch (e: Exception) {
            Log.w("AppReleaseRepository", "Remote release check fallback to local catalog", e)
            fallback
        }
    }
}
