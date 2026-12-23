package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Multi-device Cloud Sync for Personal Trainer exercise demonstration videos.
 *
 * Stores short MP4 clips (up to 6 MB) in chunked Firestore documents under:
 *   /users/{trainerUid}/exerciseVideos/{videoId}
 *   /users/{trainerUid}/exerciseVideos/{videoId}/chunks/chunk_000 ...
 *
 * Uses URI scheme: `cloudvideo://{trainerUid}/{videoId}`
 * Local files are cached in `filesDir/trainer_videos/cloud_{videoId}.mp4` so both the Personal
 * and linked Students on any other phone get instant replay after first download.
 */
class CloudVideoRepository(private val db: FirebaseFirestore) {

    companion object {
        const val CLOUD_VIDEO_SCHEME = "cloudvideo://"
        const val MAX_VIDEO_BYTES = 6L * 1024L * 1024L // 6 MB raw (~15 chunks)
        private const val RAW_CHUNK_SIZE = 390 * 1024 // ~520 KB Base64 (< 620 KB rule cap)
        private const val TAG = "CloudVideoRepository"

        fun isCloudVideoUri(uri: String): Boolean =
            uri.startsWith(CLOUD_VIDEO_SCHEME, ignoreCase = true)

        fun parseCloudUri(uri: String): Pair<String, String>? {
            if (!isCloudVideoUri(uri)) return null
            val path = uri.removePrefix(CLOUD_VIDEO_SCHEME).trim('/')
            val parts = path.split("/")
            if (parts.size != 2) return null
            val trainerUid = parts[0].trim()
            val videoId = parts[1].trim()
            if (trainerUid.isBlank() || videoId.isBlank()) return null
            return trainerUid to videoId
        }

        fun localCacheFile(context: Context, videoId: String): File {
            val dir = File(context.filesDir, "trainer_videos").apply { mkdirs() }
            val safeId = videoId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            return File(dir, "cloud_$safeId.mp4")
        }
    }

    /**
     * Uploads a local MP4 file recorded/picked by the Personal Trainer to Firestore chunks
     * so every linked student can stream & watch it on their own phone.
     */
    suspend fun uploadTrainerVideo(
        context: Context,
        trainerUid: String,
        localFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(trainerUid.isNotBlank()) { "Usuário não autenticado." }
            require(localFile.exists() && localFile.length() > 0L) { "Arquivo de vídeo inválido ou vazio." }
            val sizeBytes = localFile.length()
            require(sizeBytes <= MAX_VIDEO_BYTES) {
                val mb = "%.1f".format(sizeBytes / (1024.0 * 1024.0))
                "Vídeo muito grande (${mb} MB). Grave ou escolha um clipe curto de até 6 MB (5 a 15s) para enviar aos alunos."
            }

            val videoId = "vid_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val allBytes = localFile.readBytes()
            val totalChunks = ((allBytes.size + RAW_CHUNK_SIZE - 1) / RAW_CHUNK_SIZE).coerceAtLeast(1)

            // Cache immediately for the Personal Trainer so local preview is instantaneous
            val cachedFile = localCacheFile(context, videoId)
            runCatching {
                localFile.copyTo(cachedFile, overwrite = true)
            }

            val videoRef = db.collection("users")
                .document(trainerUid)
                .collection("exerciseVideos")
                .document(videoId)

            val meta = hashMapOf(
                "userId" to trainerUid,
                "videoId" to videoId,
                "totalChunks" to totalChunks.toLong(),
                "fileSizeBytes" to sizeBytes,
                "mimeType" to "video/mp4",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            videoRef.set(meta).await()
            onProgress(0.10f)

            for (chunkIdx in 0 until totalChunks) {
                val start = chunkIdx * RAW_CHUNK_SIZE
                val end = minOf(start + RAW_CHUNK_SIZE, allBytes.size)
                val slice = allBytes.copyOfRange(start, end)
                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)

                val chunkDocId = "chunk_%03d".format(chunkIdx)
                val chunkPayload = hashMapOf(
                    "userId" to trainerUid,
                    "chunkIndex" to chunkIdx.toLong(),
                    "data" to b64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                videoRef.collection("chunks").document(chunkDocId).set(chunkPayload).await()
                onProgress(0.10f + 0.90f * ((chunkIdx + 1).toFloat() / totalChunks.toFloat()))
            }

            "$CLOUD_VIDEO_SCHEME$trainerUid/$videoId"
        }
    }

    /**
     * Resolves any videoUri (`cloudvideo://...` or local `file://...`) into a playable Android Uri.
     * For cloud videos, downloads & caches the MP4 locally on first play.
     */
    suspend fun resolvePlayableVideoUri(
        context: Context,
        videoUri: String,
        onProgress: (Float) -> Unit = {}
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isCloudVideoUri(videoUri)) {
                val parsed = Uri.parse(videoUri)
                if (parsed.scheme.equals("file", ignoreCase = true)) {
                    val f = File(parsed.path.orEmpty())
                    require(f.exists() && f.length() > 0L) {
                        "Este vídeo foi salvo apenas no celular do Personal antes da sincronização na nuvem. Peça ao Personal para reenviar o vídeo."
                    }
                }
                return@runCatching parsed
            }

            val (trainerUid, videoId) = parseCloudUri(videoUri)
                ?: throw IllegalArgumentException("Link de vídeo na nuvem inválido.")

            val cacheFile = localCacheFile(context, videoId)
            if (cacheFile.exists() && cacheFile.length() > 0L) {
                onProgress(1f)
                return@runCatching Uri.fromFile(cacheFile)
            }

            onProgress(0.08f)
            val videoRef = db.collection("users")
                .document(trainerUid)
                .collection("exerciseVideos")
                .document(videoId)

            val metaSnap = videoRef.get().await()
            require(metaSnap.exists()) { "Vídeo não encontrado na nuvem." }
            val totalChunks = (metaSnap.getLong("totalChunks") ?: 0L).toInt().coerceIn(1, 20)

            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            try {
                FileOutputStream(tempFile).use { fos ->
                    for (chunkIdx in 0 until totalChunks) {
                        val chunkDocId = "chunk_%03d".format(chunkIdx)
                        val chunkSnap = videoRef.collection("chunks").document(chunkDocId).get().await()
                        val b64 = chunkSnap.getString("data")
                            ?: throw IllegalStateException("Parte ${chunkIdx + 1} do vídeo indisponível.")
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        fos.write(bytes)
                        onProgress(0.10f + 0.88f * ((chunkIdx + 1).toFloat() / totalChunks.toFloat()))
                    }
                    fos.flush()
                }
                if (cacheFile.exists()) cacheFile.delete()
                if (!tempFile.renameTo(cacheFile)) {
                    tempFile.copyTo(cacheFile, overwrite = true)
                    tempFile.delete()
                }
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                Log.e(TAG, "Failed downloading cloud video $videoId", e)
                throw e
            }

            onProgress(1f)
            Uri.fromFile(cacheFile)
        }
    }
}
