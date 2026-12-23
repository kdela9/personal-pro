package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldAmbientGlow
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LightGold
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OnPrimaryObsidian
import com.example.ui.theme.SurfaceMid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VipGoldBorderBrush
import com.example.util.HapticFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

/**
 * Downscales and center-crops a picked gallery Uri to a compact 192x192 JPEG Base64 string
 * so profile photos sync cleanly via Firestore without storage permissions.
 */
suspend fun encodeUriToAvatarData(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / (sample * 2) >= 256) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return@withContext null

        val cropSize = min(decoded.width, decoded.height)
        val startX = (decoded.width - cropSize) / 2
        val startY = (decoded.height - cropSize) / 2
        val squared = Bitmap.createBitmap(decoded, startX, startY, cropSize, cropSize)
        val scaled = Bitmap.createScaledBitmap(squared, 192, 192, true)

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
        val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        if (scaled !== squared) scaled.recycle()
        if (squared !== decoded) squared.recycle()
        decoded.recycle()

        val result = "$DATA_URI_PREFIX$base64"
        if (result.length <= 65_000) result else null
    } catch (_: Throwable) {
        null
    }
}

/**
 * Downscales a Before/After transformation photo to ~340x400 JPEG Base64 (<95KB)
 * so evolution photos persist cleanly in Firestore and sync to the Personal Trainer.
 */
suspend fun encodeUriToEvolutionPhotoData(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / (sample * 2) >= 480) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return@withContext null

        val targetMax = 400
        val scale = minOf(targetMax.toFloat() / decoded.width, targetMax.toFloat() / decoded.height, 1f)
        val outW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val outH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, outW, outH, true)

        var quality = 72
        var result: String? = null
        while (quality >= 38) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val candidate = "$DATA_URI_PREFIX${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
            if (candidate.length <= 95_000) {
                result = candidate
                break
            }
            quality -= 10
        }

        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        result
    } catch (_: Throwable) {
        null
    }
}

fun decodeAvatarBytes(photoData: String?): ByteArray? {
    if (photoData.isNullOrBlank()) return null
    return try {
        val payload = if (photoData.startsWith(DATA_URI_PREFIX)) {
            photoData.removePrefix(DATA_URI_PREFIX)
        } else {
            photoData
        }
        Base64.decode(payload, Base64.DEFAULT)
    } catch (_: Throwable) {
        null
    }
}

private fun extractInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "PP"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

/**
 * Optional Profile Avatar for both Personal Trainer and Student:
 * - Renders chosen photo with Crossfade + Liquid Gold specular border when present.
 * - Renders an Apple-style Dark Luxury Liquid Gold monogram when user opts not to use a photo.
 */
@Composable
fun AuraProfileAvatar(
    photoData: String?,
    displayName: String,
    size: Dp = 52.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val bytes = remember(photoData) { decodeAvatarBytes(photoData) }
    val initials = remember(displayName) { extractInitials(displayName) }

    val clickMod = if (onClick != null) {
        Modifier
            .appleSpringPress(interactionSource, pressedScale = 0.92f)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticFeedback.tap(context)
                onClick()
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = GoldAmbientGlow,
                    spotColor = GoldAmbientGlow
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(SurfaceMid, GraphiteElevated, ObsidianCanvas)
                    )
                )
                .border(1.6.dp, VipGoldBorderBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (bytes != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(bytes)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Foto de perfil de $displayName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.34f).sp
                    ),
                    color = ChampagneGold
                )
            }
        }

        if (showEditBadge) {
            val badgeSize = (size * 0.34f).coerceIn(18.dp, 28.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(ImperialGold)
                    .border(1.5.dp, ObsidianCanvas, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Alterar ou remover foto",
                    tint = OnPrimaryObsidian,
                    modifier = Modifier.size(badgeSize * 0.56f)
                )
            }
        }
    }
}

/**
 * Apple-style Glass Dialog letting Personal or Student optionally set or remove their profile photo.
 * Uses Android's zero-permission Photo Picker (PickVisualMedia).
 */
@Composable
fun ProfilePhotoPickerDialog(
    title: String,
    displayName: String,
    currentPhotoData: String?,
    onDismiss: () -> Unit,
    onPhotoSelected: (String) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeUriToAvatarData(context, uri)
                if (encoded != null) {
                    HapticFeedback.setComplete(context)
                    onPhotoSelected(encoded)
                    onDismiss()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteElevated,
        shape = RoundedCornerShape(26.dp),
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuraProfileAvatar(
                    photoData = currentPhotoData,
                    displayName = displayName,
                    size = 96.dp
                )
                Text(
                    text = if (currentPhotoData.isNullOrBlank()) {
                        "Você pode escolher uma foto da galeria ou continuar usando suas iniciais em Liquid Gold."
                    } else {
                        "Altere sua foto de perfil ou remova quando quiser para voltar às iniciais."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                GoldFlowButton(
                    text = if (currentPhotoData.isNullOrBlank()) "Escolher Foto da Galeria" else "Trocar Foto de Perfil",
                    icon = Icons.Filled.PhotoLibrary,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!currentPhotoData.isNullOrBlank()) {
                    DestructiveGlassButton(
                        text = "Remover Foto (Usar Iniciais)",
                        icon = Icons.Filled.DeleteOutline,
                        onClick = {
                            HapticFeedback.tap(context)
                            onRemovePhoto()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = LightGold, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
