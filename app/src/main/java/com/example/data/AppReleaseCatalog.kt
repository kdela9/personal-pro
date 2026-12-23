package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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

object AppReleaseCatalog {
    const val OFFICIAL_SITE_DOWNLOAD_URL = "https://gen-lang-client-0440452948.web.app"

    val CURRENT_RELEASE = AppReleaseEntry(
        versionCode = BuildConfig.VERSION_CODE,
        versionName = BuildConfig.VERSION_NAME,
        releaseDate = "Dezembro 2026",
        headline = "Experiência Direta & Notificações de Atualização em Tempo Real",
        highlights = listOf(
            "App focado no essencial para Personal e Aluno: fichas individuais A/B/C/D/E, biblioteca de vídeos 3D e na nuvem, evolução física com medidas e fotos Antes/Depois, progressão de cargas (PRs) e financeiro Pix Direto.",
            "Notificação automática de novas versões: assim que uma atualização é publicada, um alerta aparece no app e transfere direto para o site oficial de download.",
            "Links exclusivos de convite por Personal e suporte completo em Android e iPhone."
        )
    )

    val CHANGELOG_HISTORY: List<AppReleaseEntry> = listOf(
        CURRENT_RELEASE,
        AppReleaseEntry(
            versionCode = 36,
            versionName = "2.16.0",
            releaseDate = "Dezembro 2026",
            headline = "Isolamento Personal vs Aluno & Notificações Push FCM",
            highlights = listOf(
                "Separação definitiva de contas Personal Trainer vs Aluno com links exclusivos por treinador.",
                "Notificações Push FCM em segundo plano para o Personal (treino concluído e avaliação física) e abertura direta do treino concluído no lado do aluno."
            )
        ),
        AppReleaseEntry(
            versionCode = 33,
            versionName = "2.13.0",
            releaseDate = "Novembro 2026",
            headline = "Fichas A/B/C/D/E, Pacotes Prontos & Modelos Privados",
            highlights = listOf(
                "Prescritor completo até 5 fichas independentes por aluno (A, B, C, D e E), com rotação inteligente adaptada aos dias da semana.",
                "Biblioteca de 6 Pacotes Prontos PRO e Meus Modelos na nuvem para montar fichas em segundos.",
                "Progressão de cargas, Recordes Pessoais (PRs) e Calculadora Visual de Anilhas."
            )
        )
    )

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
     * Opens the official HTTPS download site directly in the external browser
     * whenever the user taps an update notification or update banner.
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

    private fun parseSnapshot(
        remoteCode: Int,
        remoteName: String,
        remoteDate: String,
        remoteHeadline: String,
        remoteStoreUrl: String,
        remoteHighlights: List<String>
    ): AppUpdateStatus {
        val fallback = AppUpdateStatus(checkedFromCloud = true)
        val safeUrl = remoteStoreUrl
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: AppReleaseCatalog.OFFICIAL_SITE_DOWNLOAD_URL
        return if (remoteCode > BuildConfig.VERSION_CODE && remoteName.isNotBlank()) {
            AppUpdateStatus(
                installedVersionCode = BuildConfig.VERSION_CODE,
                installedVersionName = BuildConfig.VERSION_NAME,
                latestVersionCode = remoteCode,
                latestVersionName = remoteName,
                releaseDate = remoteDate.ifBlank { AppReleaseCatalog.CURRENT_RELEASE.releaseDate },
                headline = remoteHeadline.ifBlank { "Nova versão v$remoteName disponível" },
                highlights = remoteHighlights.ifEmpty { listOf("Toque para abrir o site oficial e baixar a versão mais recente.") },
                storeUrl = safeUrl,
                checkedFromCloud = true
            )
        } else {
            fallback.copy(storeUrl = safeUrl, checkedFromCloud = true)
        }
    }

    /**
     * Real-time Firestore listener on `/appMeta/latestRelease`.
     * Whenever a newer version is published, all connected apps receive the update
     * notification immediately and redirect to the official site when tapped.
     */
    fun observeLatestRelease(): Flow<AppUpdateStatus> = callbackFlow {
        val docRef = db.collection("appMeta").document("latestRelease")
        val registration = docRef.addSnapshotListener { snap, error ->
            if (error != null) {
                Log.w("AppReleaseRepository", "Remote release listener fallback", error)
                trySend(AppUpdateStatus(checkedFromCloud = true))
                return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                trySend(AppUpdateStatus(checkedFromCloud = true))
                return@addSnapshotListener
            }
            val remoteCode = (snap.getLong("versionCode") ?: 0L).toInt()
            val remoteName = snap.getString("versionName")?.trim().orEmpty()
            val remoteDate = snap.getString("releaseDate")?.trim().orEmpty()
            val remoteHeadline = snap.getString("headline")?.trim().orEmpty()
            val remoteStoreUrl = snap.getString("storeUrl")?.trim().orEmpty()
            val remoteHighlights = (snap.get("highlights") as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            trySend(
                parseSnapshot(
                    remoteCode = remoteCode,
                    remoteName = remoteName,
                    remoteDate = remoteDate,
                    remoteHeadline = remoteHeadline,
                    remoteStoreUrl = remoteStoreUrl,
                    remoteHighlights = remoteHighlights
                )
            )
        }
        awaitClose { registration.remove() }
    }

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
            val remoteHighlights = (snap.get("highlights") as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .orEmpty()
            parseSnapshot(
                remoteCode = remoteCode,
                remoteName = remoteName,
                remoteDate = remoteDate,
                remoteHeadline = remoteHeadline,
                remoteStoreUrl = remoteStoreUrl,
                remoteHighlights = remoteHighlights
            )
        } catch (e: Exception) {
            Log.w("AppReleaseRepository", "Remote release check fallback to local catalog", e)
            fallback
        }
    }

    /**
     * SuperAdmin-only action: publishes a new version announcement to `/appMeta/latestRelease`
     * so all users receive the update notification and tap straight to the official site.
     */
    suspend fun publishLatestRelease(
        versionCode: Int,
        versionName: String,
        headline: String,
        highlights: List<String> = emptyList(),
        storeUrl: String = AppReleaseCatalog.OFFICIAL_SITE_DOWNLOAD_URL
    ): Result<Unit> {
        return try {
            val cleanName = versionName.trim().take(24)
            require(versionCode >= 1 && cleanName.isNotBlank()) { "Informe a versão corretamente." }
            val cleanUrl = storeUrl.trim().takeIf { it.startsWith("https://") }
                ?: AppReleaseCatalog.OFFICIAL_SITE_DOWNLOAD_URL
            val payload = mapOf(
                "versionCode" to versionCode.toLong(),
                "versionName" to cleanName,
                "releaseDate" to "Atualização Oficial",
                "headline" to headline.trim().ifBlank { "Nova versão v$cleanName disponível!" }.take(140),
                "highlights" to highlights.map { it.trim().take(180) }.filter { it.isNotBlank() }.take(5),
                "storeUrl" to cleanUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appMeta").document("latestRelease")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
