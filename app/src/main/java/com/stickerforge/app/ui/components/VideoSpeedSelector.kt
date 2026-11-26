package com.stickerforge.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stickerforge.app.model.VideoDurationMode
import com.stickerforge.app.model.VideoSpeedConfig
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary

@Composable
fun VideoSpeedSelectorContent(
    durationMode: VideoDurationMode,
    onDurationModeChange: (VideoDurationMode) -> Unit,
    customSpeed: Float,
    onCustomSpeedChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Velocidad y duracion del sticker:",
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
                onClick = { onDurationModeChange(VideoDurationMode.TRUNCATE_AT_MAX) },
                label = { Text("1.0x (Hasta 9.6s)", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )
            FilterChip(
                selected = durationMode == VideoDurationMode.FIT_FULL_VIDEO,
                onClick = { onDurationModeChange(VideoDurationMode.FIT_FULL_VIDEO) },
                label = { Text("Completo (hasta 3x)", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = durationMode == VideoDurationMode.CUSTOM_SPEED,
                onClick = { onDurationModeChange(VideoDurationMode.CUSTOM_SPEED) },
                label = { Text("Velocidad manual", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )
        }

        if (durationMode == VideoDurationMode.CUSTOM_SPEED) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { speed ->
                    FilterChip(
                        selected = customSpeed == speed,
                        onClick = { onCustomSpeedChange(speed) },
                        label = { Text("${speed}x", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.25f),
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        val speedExplanation = when (durationMode) {
            VideoDurationMode.TRUNCATE_AT_MAX -> "Velocidad normal (1.0x). Corta a 9.6s con descarga rapida optimizada."
            VideoDurationMode.FIT_FULL_VIDEO -> "Acelera automaticamente el video hasta 3.0x para encajar el video completo en 9.6s."
            VideoDurationMode.CUSTOM_SPEED -> "Velocidad fija a ${customSpeed}x. Accion acelerada en el sticker."
        }
        Text(
            text = speedExplanation,
            fontSize = 10.sp,
            color = TextSecondary,
            lineHeight = 13.sp
        )
    }
}

@Composable
fun VideoSpeedConfigDialog(
    packName: String,
    onDismiss: () -> Unit,
    onConfirm: (VideoSpeedConfig) -> Unit
) {
    var durationMode by remember { mutableStateOf(VideoDurationMode.TRUNCATE_AT_MAX) }
    var customSpeed by remember { mutableFloatStateOf(2.0f) }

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
                    text = "Configurar video",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Paquete destino: $packName",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                VideoSpeedSelectorContent(
                    durationMode = durationMode,
                    onDurationModeChange = { durationMode = it },
                    customSpeed = customSpeed,
                    onCustomSpeedChange = { customSpeed = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val config = VideoSpeedConfig(
                        mode = durationMode,
                        speedMultiplier = if (durationMode == VideoDurationMode.CUSTOM_SPEED) customSpeed else 1.0f
                    )
                    onConfirm(config)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Importar", color = SurfaceDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}
