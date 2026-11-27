package com.stickerforge.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickerforge.app.domain.AnimatedWebpEncoder
import com.stickerforge.app.model.VideoDurationMode
import com.stickerforge.app.model.VideoSpeedConfig
import com.stickerforge.app.ui.theme.CardDark
import com.stickerforge.app.ui.theme.EmeraldLight
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary
import com.stickerforge.app.util.tr
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VideoSpeedSelectorContent(
    durationMode: VideoDurationMode,
    onDurationModeChange: (VideoDurationMode) -> Unit,
    customSpeed: Float,
    onCustomSpeedChange: (Float) -> Unit,
    targetDurationSec: Float,
    onTargetDurationSecChange: (Float) -> Unit,
    packMaxDurationMs: Long = VideoSpeedConfig.MAX_WHATSAPP_DURATION_MS,
    totalSourceMs: Long? = null
) {
    val whatsappMaxSec = (VideoSpeedConfig.MAX_WHATSAPP_DURATION_MS / 1000f)
    val sourceTotalSec = if (totalSourceMs != null && totalSourceMs > 0L) (totalSourceMs / 1000f) else null
    val maxAllowedSpeed = if (sourceTotalSec != null) {
        (sourceTotalSec / 0.5f).coerceIn(VideoSpeedConfig.MIN_SPEED, VideoSpeedConfig.MAX_SPEED)
    } else {
        VideoSpeedConfig.MAX_SPEED
    }
    val clampedSpeed = customSpeed.coerceIn(VideoSpeedConfig.MIN_SPEED, maxAllowedSpeed)

    val effectiveSpeedForDisplay = when (durationMode) {
        VideoDurationMode.TRUNCATE_AT_MAX -> 1.0f
        VideoDurationMode.CUSTOM_SPEED -> clampedSpeed
        VideoDurationMode.FIT_FULL_VIDEO -> if (sourceTotalSec != null) {
            (sourceTotalSec / whatsappMaxSec).coerceIn(1.0f, 3.0f)
        } else {
            3.0f
        }
    }
    val maxReachableOutSec = if (sourceTotalSec != null) {
        minOf(whatsappMaxSec, sourceTotalSec / effectiveSpeedForDisplay).coerceIn(0.5f, whatsappMaxSec)
    } else {
        whatsappMaxSec
    }
    val clampedTargetSec = targetDurationSec.coerceIn(0.5f, maxReachableOutSec)
    val sourceSec = if (sourceTotalSec != null) {
        minOf(sourceTotalSec, clampedTargetSec * effectiveSpeedForDisplay)
    } else {
        clampedTargetSec * effectiveSpeedForDisplay
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = tr("Modo de velocidad:", "Speed mode:"),
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = durationMode == VideoDurationMode.TRUNCATE_AT_MAX,
                onClick = {
                    onDurationModeChange(VideoDurationMode.TRUNCATE_AT_MAX)
                    onCustomSpeedChange(1.0f)
                },
                label = { Text(tr("Normal 1.0x", "Normal 1.0x"), fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )
            FilterChip(
                selected = durationMode == VideoDurationMode.FIT_FULL_VIDEO,
                onClick = { onDurationModeChange(VideoDurationMode.FIT_FULL_VIDEO) },
                label = { Text(tr("Completo (hasta 3x)", "Full video (up to 3x)"), fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tr(
                "Velocidad exacta (0.5x - 3.0x): ${String.format(Locale.US, "%.2fx", clampedSpeed)}",
                "Exact speed (0.5x - 3.0x): ${String.format(Locale.US, "%.2fx", clampedSpeed)}"
            ),
            fontWeight = FontWeight.SemiBold,
            color = if (durationMode == VideoDurationMode.CUSTOM_SPEED) EmeraldLight else TextPrimary,
            fontSize = 12.sp
        )
        Slider(
            value = clampedSpeed,
            onValueChange = { raw ->
                val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(VideoSpeedConfig.MIN_SPEED, maxAllowedSpeed)
                onCustomSpeedChange(snapped)
                onDurationModeChange(VideoDurationMode.CUSTOM_SPEED)
                if (sourceTotalSec != null) {
                    val newMaxOut = minOf(whatsappMaxSec, sourceTotalSec / snapped).coerceIn(0.5f, whatsappMaxSec)
                    if (targetDurationSec > newMaxOut) {
                        onTargetDurationSecChange((newMaxOut * 10f).roundToInt() / 10f)
                    }
                }
            },
            valueRange = VideoSpeedConfig.MIN_SPEED..maxAllowedSpeed.coerceAtLeast(VideoSpeedConfig.MIN_SPEED + 0.05f),
            enabled = maxAllowedSpeed > VideoSpeedConfig.MIN_SPEED + 0.05f,
            colors = SliderDefaults.colors(
                thumbColor = EmeraldPrimary,
                activeTrackColor = EmeraldPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { speed ->
                val isSelected = durationMode == VideoDurationMode.CUSTOM_SPEED && kotlin.math.abs(clampedSpeed - speed) < 0.03f
                val chipEnabled = speed <= maxAllowedSpeed + 0.01f
                FilterChip(
                    selected = isSelected,
                    enabled = chipEnabled,
                    onClick = {
                        onCustomSpeedChange(speed)
                        onDurationModeChange(
                            if (speed == 1.0f && durationMode == VideoDurationMode.TRUNCATE_AT_MAX) {
                                VideoDurationMode.TRUNCATE_AT_MAX
                            } else {
                                VideoDurationMode.CUSTOM_SPEED
                            }
                        )
                        if (sourceTotalSec != null) {
                            val newMaxOut = minOf(whatsappMaxSec, sourceTotalSec / speed).coerceIn(0.5f, whatsappMaxSec)
                            if (targetDurationSec > newMaxOut) {
                                onTargetDurationSecChange((newMaxOut * 10f).roundToInt() / 10f)
                            }
                        }
                    },
                    label = { Text("${speed}x", fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldPrimary.copy(alpha = 0.25f),
                        selectedLabelColor = EmeraldPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = tr(
                "Duracion maxima del sticker: ${String.format(Locale.US, "%.1fs", clampedTargetSec)} (max. posible: ${String.format(Locale.US, "%.1fs", maxReachableOutSec)})",
                "Sticker max duration: ${String.format(Locale.US, "%.1fs", clampedTargetSec)} (max possible: ${String.format(Locale.US, "%.1fs", maxReachableOutSec)})"
            ),
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            fontSize = 12.sp
        )
        Slider(
            value = clampedTargetSec,
            onValueChange = { raw ->
                val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.5f, maxReachableOutSec)
                onTargetDurationSecChange(snapped)
            },
            valueRange = 0.5f..maxReachableOutSec.coerceAtLeast(0.55f),
            enabled = maxReachableOutSec > 0.55f,
            colors = SliderDefaults.colors(
                thumbColor = EmeraldLight,
                activeTrackColor = EmeraldLight
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CardDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                val conversionText = when (durationMode) {
                    VideoDurationMode.TRUNCATE_AT_MAX ->
                        tr(
                            "Sticker resultante: hasta ${String.format(Locale.US, "%.1fs", clampedTargetSec)} a 1.0x -> captura hasta ${String.format(Locale.US, "%.1fs", clampedTargetSec)} del video/GIF original.",
                            "Resulting sticker: up to ${String.format(Locale.US, "%.1fs", clampedTargetSec)} at 1.0x -> captures up to ${String.format(Locale.US, "%.1fs", clampedTargetSec)} of the source video/GIF."
                        )
                    VideoDurationMode.CUSTOM_SPEED -> {
                        val paceLabel = if (clampedSpeed < 1.0f) {
                            tr("camara lenta", "slow motion")
                        } else if (clampedSpeed > 1.0f) {
                            tr("acelerado", "sped up")
                        } else {
                            tr("velocidad normal", "normal speed")
                        }
                        tr(
                            "Sticker resultante: hasta ${String.format(Locale.US, "%.1fs", clampedTargetSec)} a ${String.format(Locale.US, "%.2fx", clampedSpeed)} ($paceLabel) -> captura hasta ${String.format(Locale.US, "%.1fs", sourceSec)} del original.",
                            "Resulting sticker: up to ${String.format(Locale.US, "%.1fs", clampedTargetSec)} at ${String.format(Locale.US, "%.2fx", clampedSpeed)} ($paceLabel) -> captures up to ${String.format(Locale.US, "%.1fs", sourceSec)} of source."
                        )
                    }
                    VideoDurationMode.FIT_FULL_VIDEO ->
                        tr(
                            "Sticker resultante: hasta ${String.format(Locale.US, "%.1fs", clampedTargetSec)} (acelera hasta 3.0x segun largo) -> captura hasta ${String.format(Locale.US, "%.1fs", sourceSec)} del original.",
                            "Resulting sticker: up to ${String.format(Locale.US, "%.1fs", clampedTargetSec)} (speeds up to 3.0x by length) -> captures up to ${String.format(Locale.US, "%.1fs", sourceSec)} of source."
                        )
                }
                Text(
                    text = conversionText,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    lineHeight = 15.sp
                )
                if (sourceTotalSec != null && maxReachableOutSec < whatsappMaxSec - 0.1f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "Origen disponible: ${String.format(Locale.US, "%.1fs", sourceTotalSec)}. Para lograr mas duracion, reduce la velocidad.",
                            "Available source: ${String.format(Locale.US, "%.1fs", sourceTotalSec)}. Lower speed to reach a longer duration."
                        ),
                        fontSize = 10.sp,
                        color = EmeraldLight,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun VideoSpeedConfigDialog(
    packName: String,
    packMaxDurationMs: Long = VideoSpeedConfig.MAX_WHATSAPP_DURATION_MS,
    initialConfig: VideoSpeedConfig = VideoSpeedConfig(),
    previewFrames: List<Bitmap> = emptyList(),
    baseFrameDurationMs: Int = 66,
    isLoadingExtendedSource: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (VideoSpeedConfig) -> Unit
) {
    val maxSec = (packMaxDurationMs.coerceIn(1000L, VideoSpeedConfig.MAX_WHATSAPP_DURATION_MS) / 1000f)
    var durationMode by remember { mutableStateOf(initialConfig.mode) }
    var customSpeed by remember {
        mutableFloatStateOf(initialConfig.speedMultiplier.coerceIn(VideoSpeedConfig.MIN_SPEED, VideoSpeedConfig.MAX_SPEED))
    }
    var targetDurationSec by remember {
        mutableFloatStateOf(((initialConfig.targetDurationMs ?: packMaxDurationMs) / 1000f).coerceIn(0.5f, maxSec))
    }

    val liveConfig = remember(durationMode, customSpeed, targetDurationSec, packMaxDurationMs) {
        val targetMs = (targetDurationSec * 1000f).roundToInt().toLong().coerceIn(500L, packMaxDurationMs)
        VideoSpeedConfig(
            mode = durationMode,
            speedMultiplier = if (durationMode == VideoDurationMode.CUSTOM_SPEED) customSpeed else 1.0f,
            targetDurationMs = if (targetMs < packMaxDurationMs) targetMs else null
        )
    }

    val playbackPlan = remember(previewFrames, baseFrameDurationMs, liveConfig, packMaxDurationMs) {
        AnimatedWebpEncoder.computePlaybackPlan(
            totalFrames = previewFrames.size,
            baseFrameDurationMs = baseFrameDurationMs,
            speedConfig = liveConfig,
            packMaxDurationMs = packMaxDurationMs
        )
    }
    var previewPos by remember { mutableIntStateOf(0) }
    LaunchedEffect(playbackPlan) {
        previewPos = 0
        if (playbackPlan.frameIndices.size > 1) {
            while (true) {
                delay(playbackPlan.frameDurationMs.toLong())
                previewPos = (previewPos + 1) % playbackPlan.frameIndices.size
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Ajustes de velocidad", "Speed settings"),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (isLoadingExtendedSource) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = EmeraldLight,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tr("Cargando fuente extendida (hasta ~30s)...", "Loading extended source (up to ~30s)..."),
                            fontSize = 11.sp,
                            color = EmeraldLight
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (previewFrames.isNotEmpty() && playbackPlan.frameIndices.isNotEmpty()) {
                    val frameIndex = playbackPlan.frameIndices[previewPos.coerceIn(0, playbackPlan.frameIndices.size - 1)]
                    val currentBmp = previewFrames.getOrNull(frameIndex)
                    val totalPreviewSec = (playbackPlan.frameIndices.size * playbackPlan.frameDurationMs) / 1000f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardDark, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            TransparencyGrid()
                            if (currentBmp != null && !currentBmp.isRecycled) {
                                Image(
                                    bitmap = currentBmp.asImageBitmap(),
                                    contentDescription = "Vista previa en tiempo real",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Vista previa en vivo", "Live preview"),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldLight,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tr(
                                    "Duracion real: ${String.format(Locale.US, "%.1fs", totalPreviewSec)} (${playbackPlan.frameIndices.size} cuadros)",
                                    "Actual duration: ${String.format(Locale.US, "%.1fs", totalPreviewSec)} (${playbackPlan.frameIndices.size} frames)"
                                ),
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = tr(
                                    "Cadencia: ${playbackPlan.frameDurationMs} ms/cuadro",
                                    "Frame rate: ${playbackPlan.frameDurationMs} ms/frame"
                                ),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Text(
                        text = tr("Paquete: $packName", "Pack: $packName"),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                VideoSpeedSelectorContent(
                    durationMode = durationMode,
                    onDurationModeChange = { durationMode = it },
                    customSpeed = customSpeed,
                    onCustomSpeedChange = { customSpeed = it },
                    targetDurationSec = targetDurationSec,
                    onTargetDurationSecChange = { targetDurationSec = it },
                    packMaxDurationMs = packMaxDurationMs,
                    totalSourceMs = if (previewFrames.isNotEmpty()) previewFrames.size * baseFrameDurationMs.toLong() else null
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(liveConfig) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(tr("Aplicar", "Apply"), color = SurfaceDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar", "Cancel"), color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

fun VideoSpeedConfig.formatSummary(packMaxDurationMs: Long = VideoSpeedConfig.MAX_WHATSAPP_DURATION_MS): String {
    val maxOutSec = effectiveMaxOutputMs(packMaxDurationMs) / 1000f
    return when (mode) {
        VideoDurationMode.TRUNCATE_AT_MAX -> tr(
            "1.0x • Hasta ${String.format(Locale.US, "%.1fs", maxOutSec)}",
            "1.0x • Up to ${String.format(Locale.US, "%.1fs", maxOutSec)}"
        )
        VideoDurationMode.FIT_FULL_VIDEO -> tr(
            "Completo <=3x • Hasta ${String.format(Locale.US, "%.1fs", maxOutSec)}",
            "Full <=3x • Up to ${String.format(Locale.US, "%.1fs", maxOutSec)}"
        )
        VideoDurationMode.CUSTOM_SPEED -> tr(
            "${String.format(Locale.US, "%.2fx", speedMultiplier)} • Hasta ${String.format(Locale.US, "%.1fs", maxOutSec)}",
            "${String.format(Locale.US, "%.2fx", speedMultiplier)} • Up to ${String.format(Locale.US, "%.1fs", maxOutSec)}"
        )
    }
}
