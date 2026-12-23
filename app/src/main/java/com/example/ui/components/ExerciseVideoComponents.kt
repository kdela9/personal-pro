package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.util.Base64
import android.widget.VideoView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.CloudVideoRepository
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassLow
import com.example.ui.theme.GlassMedium
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SpecularRimBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.AiVideoVoiceCoach
import com.example.util.HapticFeedback
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.io.FileOutputStream

/**
 * Copies a picked or captured video URI into private app storage so playback persists reliably.
 */
fun copyVideoToInternalStorage(context: Context, sourceUri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "trainer_videos").apply { mkdirs() }
        val outFile = File(dir, "demo_${System.currentTimeMillis()}.mp4")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        if (outFile.length() <= 0L) {
            outFile.delete()
            return null
        }
        Uri.fromFile(outFile).toString()
    } catch (_: Exception) {
        null
    }
}

/**
 * Creates a FileProvider content:// URI for direct video capture via ActivityResultContracts.CaptureVideo.
 */
fun createTrainerVideoCaptureUri(context: Context): Pair<Uri, File>? {
    return try {
        val dir = File(context.filesDir, "trainer_videos").apply { mkdirs() }
        val outFile = File(dir, "rec_${System.currentTimeMillis()}.mp4")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        uri to outFile
    } catch (_: Exception) {
        null
    }
}

/**
 * Decodes a Bitmap from a picked Uri, downscaled safely for fast multimodal Gemini Vision calls.
 */
fun decodeBitmapForVision(context: Context, uri: Uri, maxSidePx: Int = 1024): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sample = 1
        while (boundsOpts.outWidth / sample > maxSidePx * 2 || boundsOpts.outHeight / sample > maxSidePx * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val maxDim = maxOf(decoded.width, decoded.height)
        if (maxDim <= maxSidePx) {
            decoded
        } else {
            val ratio = maxSidePx.toFloat() / maxDim.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
            if (scaled != decoded) decoded.recycle()
            scaled
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Decodes a Bitmap from a persisted base64 data URI string (e.g., beforePhotoData / afterPhotoData).
 */
fun decodeBitmapFromBase64Data(photoData: String): Bitmap? {
    if (photoData.isBlank()) return null
    return try {
        val raw = photoData.substringAfter("base64,", photoData)
        val bytes = Base64.decode(raw, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

@DrawableRes
fun matchExerciseImageRes(name: String, muscleGroup: String = ""): Int {
    val combined = "$name $muscleGroup".lowercase()
    return when {
        combined.contains("prancha") || combined.contains("abdom") || combined.contains("core") ->
            R.drawable.img_exercise_core_plank_1795685147406
        combined.contains("rosca") || combined.contains("bícep") || combined.contains("bicep") || combined.contains("trícep") || combined.contains("tricep") || combined.contains("braço") || combined.contains("braco") || combined.contains("corda") ->
            R.drawable.img_exercise_arm_curl_1795685147289
        combined.contains("eleva") || combined.contains("ombro") || combined.contains("delto") || combined.contains("desenvolv") || combined.contains("arnold") ->
            R.drawable.img_exercise_shoulder_raise_1795685145210
        combined.contains("supino") || combined.contains("peit") || combined.contains("crucifix") || combined.contains("flex") ->
            R.drawable.img_exercise_chest_press_1795543616719
        combined.contains("remada") || combined.contains("puxada") || combined.contains("costas") || combined.contains("dorsal") || combined.contains("barra fixa") ->
            R.drawable.img_exercise_back_row_1795543617717
        combined.contains("agach") || combined.contains("leg") || combined.contains("perna") || combined.contains("quad") || combined.contains("stiff") || combined.contains("glút") || combined.contains("glut") || combined.contains("pantur") ->
            R.drawable.img_exercise_legs_squat_1795543617347
        else -> R.drawable.img_gym_hero_banner_1795541406216
    }
}

/**
 * Next-Gen Cinema 3D AI Exercise Video Player:
 * - Sculpted 3D-shaded volumetric anatomical motion (60 FPS, 8 exercise engines)
 * - Dynamic Ken Burns cinema backdrop zoom & parallax synced to repetition peak
 * - 3 View Modes: ESTÚDIO IA (studio + AI hologram), RAIO-X 3D (pure biomechanical lab), FOCO (muscle close-up)
 * - Optional pt-BR AI Voice Coach narration synced to eccentric / isometric / concentric phases
 * - Real-time EMG Muscle Tension meter, Joint Angle telemetry, Breathing indicator & Tempo Metronome pills
 * - Smooth drag-to-scrub & tap-to-seek timeline with repetition tick markers and speed selector (0.5x–1.5x)
 */
@Composable
fun ExerciseMotionVideoViewport(
    title: String,
    muscleGroup: String,
    tempoLabel: String,
    @DrawableRes imageResId: Int,
    autoPlay: Boolean = false,
    onOpenFullscreen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val motionType = remember(title, muscleGroup) { matchExerciseMotionType(title, muscleGroup) }
    val clipDurationSec = 12.0f

    var isPlaying by remember(title, autoPlay) { mutableStateOf(autoPlay) }
    var currentTimeSec by remember(title) { mutableFloatStateOf(0f) }
    val speeds = remember { listOf(0.5f, 1.0f, 1.25f, 1.5f) }
    var speedIndex by remember { mutableIntStateOf(1) }
    val playbackSpeed = speeds[speedIndex]

    val viewModes = remember { VideoRenderMode.entries }
    var viewModeIndex by remember { mutableIntStateOf(0) }
    val renderMode = viewModes[viewModeIndex]

    var voiceEnabled by remember(title) { mutableStateOf(false) }
    var lastSpokenPhaseKey by remember(title) { mutableStateOf("") }
    val voiceCoach = remember(context) { AiVideoVoiceCoach(context) }

    DisposableEffect(voiceCoach) {
        onDispose {
            voiceCoach.release()
        }
    }

    LaunchedEffect(isPlaying, playbackSpeed) {
        if (!isPlaying) {
            voiceCoach.stop()
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    currentTimeSec = (currentTimeSec + dt * playbackSpeed) % clipDurationSec
                }
                lastNanos = frameNanos
            }
        }
    }

    val telemetry = computeRepTelemetry(currentTimeSec, motionType)
    val progressFraction = (currentTimeSec / clipDurationSec).coerceIn(0f, 1f)
    val curSecInt = currentTimeSec.toInt().coerceIn(0, 12)

    // Synchronize pt-BR AI Voice Coach with phase changes when audio is active
    LaunchedEffect(voiceEnabled, isPlaying, telemetry.repNumber, telemetry.phaseIndex) {
        if (voiceEnabled && isPlaying) {
            val phaseKey = "${telemetry.repNumber}_${telemetry.phaseIndex}"
            if (phaseKey != lastSpokenPhaseKey) {
                lastSpokenPhaseKey = phaseKey
                voiceCoach.speakCue(telemetry.voiceCue)
            }
        } else if (!voiceEnabled) {
            voiceCoach.stop()
        }
    }

    // Dynamic cinema camera zoom & subtle parallax synced to muscle contraction peak
    val backdropScale = when (renderMode) {
        VideoRenderMode.STUDIO_AI -> 1.04f + 0.07f * telemetry.repFactor
        VideoRenderMode.XRAY_3D -> 1.02f
        VideoRenderMode.MUSCLE_FOCUS -> 1.24f + 0.08f * telemetry.repFactor
    }
    val canvasScale = when (renderMode) {
        VideoRenderMode.MUSCLE_FOCUS -> 1.22f
        else -> 1.0f
    }
    val backdropAlpha = when (renderMode) {
        VideoRenderMode.STUDIO_AI -> 0.56f
        VideoRenderMode.XRAY_3D -> 0.14f
        VideoRenderMode.MUSCLE_FOCUS -> 0.44f
    }
    val parallaxX = (telemetry.repFactor - 0.5f) * 14f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10.2f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianCanvas)
            .border(1.2.dp, if (isPlaying) VipGoldBorderBrush else SpecularRimBrush, RoundedCornerShape(20.dp))
            .clickable {
                HapticFeedback.tap(context)
                isPlaying = !isPlaying
            }
    ) {
        // 1. Dynamic Ken Burns Photorealistic Luxury Gym Backdrop
        Image(
            painter = painterResource(id = imageResId),
            contentDescription = "Vídeo IA demonstração de $title",
            contentScale = ContentScale.Crop,
            alpha = backdropAlpha,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale
                    scaleY = backdropScale
                    translationX = parallaxX
                }
        )

        // 2. Cinema Color Grading & Depth Vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (renderMode == VideoRenderMode.XRAY_3D) {
                            listOf(Color(0xE807080D), Color(0xCC0A0C14), Color(0xF507080D))
                        } else {
                            listOf(Color(0xAE08080C), Color(0x550A0A10), Color(0xEC07070B))
                        }
                    )
                )
        )

        // 3. Sculpted 3D Volumetric Biomechanical Athlete Canvas (60 FPS)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = canvasScale
                    scaleY = canvasScale
                }
        ) {
            drawProBiomechanicalScene(
                motionType = motionType,
                telemetry = telemetry,
                timeSec = currentTimeSec,
                renderMode = renderMode
            )
        }

        // 4. Top Cinema Video HUD: AI Live Badge + Rep Counter | Audio Coach + View Mode + Speed + Fullscreen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ObsidianCanvas.copy(alpha = 0.84f))
                        .border(1.dp, if (isPlaying) VipGoldBorderBrush else SpecularRimBrush, RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isPlaying) EmeraldActive else ChampagneGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isPlaying) "IA 3D • 60FPS" else "VÍDEO IA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPlaying) EmeraldActive else ChampagneGold
                    )
                }

                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ImperialGold.copy(alpha = 0.22f))
                            .border(1.dp, VipGoldBorderBrush, RoundedCornerShape(999.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "REP ${telemetry.repNumber}/3",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LightGold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                // View Mode Toggle (ESTÚDIO IA / RAIO-X 3D / FOCO)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ObsidianCanvas.copy(alpha = 0.84f))
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                        .clickable {
                            HapticFeedback.tap(context)
                            viewModeIndex = (viewModeIndex + 1) % viewModes.size
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .testTag("ai_video_mode_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = "Modo de visualização", tint = ChampagneGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = renderMode.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                // AI Voice Coach Audio Toggle
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (voiceEnabled) ImperialGold.copy(alpha = 0.28f) else ObsidianCanvas.copy(alpha = 0.84f))
                        .border(1.dp, if (voiceEnabled) VipGoldBorderBrush else SpecularRimBrush, CircleShape)
                        .clickable {
                            HapticFeedback.tap(context)
                            voiceEnabled = !voiceEnabled
                            if (voiceEnabled && !isPlaying) {
                                isPlaying = true
                            }
                        }
                        .testTag("ai_video_voice_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (voiceEnabled) "Silenciar narrador IA" else "Ativar narrador IA",
                        tint = if (voiceEnabled) LightGold else TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                // Speed selector (0.5x / 1x / 1.25x / 1.5x)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ObsidianCanvas.copy(alpha = 0.84f))
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(999.dp))
                        .clickable {
                            HapticFeedback.tap(context)
                            speedIndex = (speedIndex + 1) % speeds.size
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = "Velocidade", tint = ChampagneGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = "${playbackSpeed}x",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                if (onOpenFullscreen != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(ObsidianCanvas.copy(alpha = 0.84f))
                            .border(1.dp, VipGoldBorderBrush, CircleShape)
                            .clickable {
                                HapticFeedback.tap(context)
                                onOpenFullscreen()
                            }
                            .testTag("ai_video_fullscreen_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = "Abrir vídeo em tela cheia",
                            tint = LightGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 5. Floating Left Biomechanical Telemetry Pill (Live Joint Angle + EMG Tension + Breathing)
        if (isPlaying) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp, bottom = 36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCanvas.copy(alpha = 0.72f))
                    .border(1.dp, SpecularRimBrush, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = telemetry.breathLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (telemetry.phaseIndex == 2) EmeraldActive else LightGold
                )
                Text(
                    text = "ÂNGULO ${telemetry.jointAngleDeg}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "EMG ${telemetry.tensionPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((telemetry.tensionPercent / 100f).coerceIn(0.15f, 1f))
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when (telemetry.phaseIndex) {
                                        1 -> CrimsonAlert
                                        2 -> EmeraldActive
                                        else -> ImperialGold
                                    }
                                )
                        )
                    }
                }
            }
        }

        // 6. Center Play Overlay (when paused)
        if (!isPlaying) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(ObsidianCanvas.copy(alpha = 0.85f))
                        .border(2.dp, VipGoldBorderBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Reproduzir vídeo IA",
                        tint = LightGold,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "ASSISTIR SIMULAÇÃO 3D IA",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LightGold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ObsidianCanvas.copy(alpha = 0.78f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        // 7. Bottom Cinema Controls: Phase Cue + Tempo Metronome Pills + Drag Scrubber + Transport
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianCanvas.copy(alpha = 0.94f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPlaying) telemetry.phaseSubtitle else "Toque para iniciar • Cadência $tempoLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isPlaying) LightGold else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isPlaying) {
                    Spacer(Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("EXC", "PICO", "CONC").forEachIndexed { idx, label ->
                            val active = telemetry.phaseIndex == idx
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianCanvas else TextSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            !active -> Color.White.copy(alpha = 0.08f)
                                            idx == 1 -> CrimsonAlert
                                            idx == 2 -> EmeraldActive
                                            else -> LightGold
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            // Interactive Drag + Tap Timeline Scrubber with Rep Boundary Ticks & Playhead Dot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .pointerInput(clipDurationSec) {
                        detectTapGestures { tapOffset ->
                            val frac = (tapOffset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            currentTimeSec = frac * clipDurationSec
                            HapticFeedback.tap(context)
                        }
                    }
                    .pointerInput(clipDurationSec) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            currentTimeSec = frac * clipDurationSec
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Background track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                )
                // Active luminous progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceAtLeast(0.02f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(ImperialGold, LightGold, EmeraldActive)))
                )
                // Rep markers at 33% and 66%
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(Modifier.width(1.5.dp).height(7.dp).background(Color.White.copy(alpha = 0.45f)))
                    Box(Modifier.width(1.5.dp).height(7.dp).background(Color.White.copy(alpha = 0.45f)))
                }
            }

            // Transport bar: Play/Pause | Restart | Timecode | Muscle Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar vídeo IA" else "Reproduzir vídeo IA",
                        tint = LightGold,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                HapticFeedback.tap(context)
                                isPlaying = !isPlaying
                            }
                    )
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = "Reiniciar vídeo IA",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                HapticFeedback.tap(context)
                                currentTimeSec = 0f
                                lastSpokenPhaseKey = ""
                                isPlaying = true
                            }
                    )
                    Text(
                        text = "00:%02d / 00:12".format(curSecInt),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }

                Text(
                    text = "${muscleGroup.uppercase()} • ${if (voiceEnabled) "VOZ IA" else "LOOP 3D"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
        }
    }
}

/**
 * Interactive Cinema AI Video Guide Card for the Exercise Library.
 * Embeds the live 60 FPS Cinema 3D Biomechanical Player inline + 1-tap fullscreen modal.
 */
@Composable
fun AiExerciseVisualMotionCard(
    title: String,
    muscleGroup: String,
    tempoLabel: String,
    @DrawableRes imageResId: Int,
    cues: List<String>,
    autoPlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showFullscreen by remember { mutableStateOf(false) }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        fillColor = GlassLow,
        borderBrush = VipGoldBorderBrush,
        specularSheen = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        ExerciseMotionVideoViewport(
            title = title,
            muscleGroup = muscleGroup,
            tempoLabel = tempoLabel,
            imageResId = imageResId,
            autoPlay = autoPlay,
            onOpenFullscreen = { showFullscreen = true }
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "Estúdio IA 3D • Cadência: $tempoLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
            VipGoldBadge(label = muscleGroup.uppercase())
        }
        Spacer(Modifier.height(8.dp))
        cues.forEach { cue ->
            Text(
                text = "• $cue",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }

    if (showFullscreen) {
        ExerciseMotionVideoDialog(
            title = title,
            muscleGroup = muscleGroup,
            tempoLabel = tempoLabel,
            imageResId = imageResId,
            cues = cues,
            onDismiss = { showFullscreen = false }
        )
    }
}

/**
 * Fullscreen Auto-Playing Cinema 3D AI Video Guide Dialog (used from Active Workout & Library).
 */
@Composable
fun ExerciseMotionVideoDialog(
    title: String,
    muscleGroup: String,
    tempoLabel: String,
    @DrawableRes imageResId: Int,
    cues: List<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(GraphiteElevated)
                .border(1.2.dp, VipGoldBorderBrush, RoundedCornerShape(26.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ESTÚDIO BIOMECÂNICO IA • 60FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("ai_video_dialog_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar vídeo IA", tint = TextSecondary)
                    }
                }

                ExerciseMotionVideoViewport(
                    title = title,
                    muscleGroup = muscleGroup,
                    tempoLabel = tempoLabel,
                    imageResId = imageResId,
                    autoPlay = true
                )

                // Tempo Cadence Breakdown Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("EXCÊNTRICA", "Descida 3s", ChampagneGold),
                        Triple("ISOMETRIA", "Pico 1s", CrimsonAlert),
                        Triple("CONCÊNTRICA", "Força 1s", EmeraldActive)
                    ).forEach { (phase, desc, accent) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassMedium)
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(phase, style = MaterialTheme.typography.labelSmall, color = accent)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                if (cues.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassMedium)
                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CHECKLIST BIOMECÂNICO DE EXECUÇÃO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        cues.forEach { cue ->
                            Text(
                                text = "• $cue",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-featured modal video player for Personal Trainer recorded/uploaded MP4 demonstration videos.
 * Automatically resolves `cloudvideo://{trainerUid}/{videoId}` links from Firestore with local caching
 * so students on ANY phone can watch videos recorded by their Personal Trainer.
 */
@Composable
fun VideoDemoPlayerDialog(
    exerciseName: String,
    videoUri: String,
    executionCues: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var isResolvingCloud by remember(videoUri) { mutableStateOf(CloudVideoRepository.isCloudVideoUri(videoUri)) }
    var downloadProgress by remember(videoUri) { mutableFloatStateOf(0f) }
    var resolvedUri by remember(videoUri) { mutableStateOf<Uri?>(null) }
    var playbackError by remember(videoUri) { mutableStateOf<String?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(videoUri) {
        playbackError = null
        resolvedUri = null
        val isCloud = CloudVideoRepository.isCloudVideoUri(videoUri)
        isResolvingCloud = isCloud
        downloadProgress = 0f

        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val cloudRepo = CloudVideoRepository(db)
        cloudRepo.resolvePlayableVideoUri(
            context = context,
            videoUri = videoUri,
            onProgress = { p -> downloadProgress = p }
        ).fold(
            onSuccess = { playable ->
                resolvedUri = playable
                isResolvingCloud = false
            },
            onFailure = { err ->
                playbackError = err.localizedMessage ?: "Não foi possível carregar o vídeo neste dispositivo."
                isResolvingCloud = false
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(GraphiteElevated)
                .border(1.2.dp, VipGoldBorderBrush, RoundedCornerShape(26.dp))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (CloudVideoRepository.isCloudVideoUri(videoUri)) {
                                    "VÍDEO NA NUVEM DO PERSONAL"
                                } else {
                                    "VÍDEO DEMONSTRATIVO DO PERSONAL"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            HapticFeedback.tap(context)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("video_player_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar vídeo", tint = TextSecondary)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCanvas)
                        .border(1.dp, SpecularRimBrush, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val playable = resolvedUri
                    when {
                        isResolvingCloud -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ImperialGold,
                                    modifier = Modifier.size(34.dp),
                                    strokeWidth = 3.dp
                                )
                                val pct = (downloadProgress * 100f).toInt().coerceIn(0, 100)
                                Text(
                                    text = if (pct > 0) "Baixando vídeo do Personal ($pct%)..." else "Sincronizando vídeo da nuvem...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold
                                )
                            }
                        }
                        playable != null && playbackError == null -> {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        videoViewRef = this
                                        setVideoURI(playable)
                                        setOnPreparedListener { mp: MediaPlayer ->
                                            mp.isLooping = true
                                            start()
                                            isPlaying = true
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            playbackError = "Não foi possível reproduzir o vídeo neste dispositivo."
                                            true
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = playbackError ?: "Vídeo indisponível neste dispositivo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (executionCues.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassMedium)
                            .border(1.dp, SpecularRimBrush, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Orientação técnica: $executionCues",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        text = if (isPlaying) "Pausar" else "Reproduzir",
                        icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        onClick = {
                            HapticFeedback.tap(context)
                            val vv = videoViewRef
                            if (vv != null && playbackError == null) {
                                if (vv.isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    vv.start()
                                    isPlaying = true
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        tag = "video_player_toggle"
                    )
                    LiquidGlassButton(
                        text = "Reiniciar",
                        icon = Icons.Filled.Replay,
                        onClick = {
                            HapticFeedback.tap(context)
                            val vv = videoViewRef
                            if (vv != null && playbackError == null) {
                                vv.seekTo(0)
                                vv.start()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        tag = "video_player_replay"
                    )
                }
            }
        }
    }
}
