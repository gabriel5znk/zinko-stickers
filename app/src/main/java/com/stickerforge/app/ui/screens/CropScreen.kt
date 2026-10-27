package com.stickerforge.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.stickerforge.app.model.CropParameters
import com.stickerforge.app.model.PackStickerItem
import com.stickerforge.app.ui.components.CropGuideGrid
import com.stickerforge.app.ui.components.TransparencyGrid
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary
import android.graphics.Rect
import android.net.Uri
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import com.stickerforge.app.domain.StickerProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CropAutoFitMode {
    NONE,
    FIT_WIDTH,
    FIT_HEIGHT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropScreen(
    stickerItem: PackStickerItem,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onSaveCrop: (CropParameters) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var scale by remember { mutableFloatStateOf(stickerItem.cropParams.scale) }
    var offsetX by remember { mutableFloatStateOf(stickerItem.cropParams.offsetX) }
    var offsetY by remember { mutableFloatStateOf(stickerItem.cropParams.offsetY) }
    var rotation by remember { mutableFloatStateOf(stickerItem.cropParams.rotationDegrees) }
    var measuredViewportPx by remember { mutableFloatStateOf(512f) }

    var autoFitMode by remember { mutableStateOf(CropAutoFitMode.NONE) }
    var detectedBounds by remember { mutableStateOf<Rect?>(null) }
    var sourceDimensions by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(stickerItem.id) {
        withContext(Dispatchers.IO) {
            try {
                val bmp = if (stickerItem.isAnimated) {
                    val sourceFile = try {
                        if (stickerItem.sourceUri.scheme == "file" && stickerItem.sourceUri.path != null) {
                            java.io.File(stickerItem.sourceUri.path!!)
                        } else null
                    } catch (e: Exception) { null }

                    if (sourceFile != null && sourceFile.exists()) {
                        StickerProcessor.loadSampledBitmap(context, Uri.fromFile(sourceFile), 512)
                    } else {
                        StickerProcessor.loadSampledBitmap(context, Uri.fromFile(stickerItem.processedSticker.file), 512)
                    }
                } else {
                    StickerProcessor.loadSampledBitmap(context, stickerItem.sourceUri, 512)
                        ?: StickerProcessor.loadSampledBitmap(context, Uri.fromFile(stickerItem.processedSticker.file), 512)
                }

                if (bmp != null) {
                    sourceDimensions = Pair(bmp.width, bmp.height)
                    detectedBounds = StickerProcessor.findContentBounds(bmp)
                    bmp.recycle()
                }
            } catch (ignored: Exception) {}
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ajustar Sticker (512x512)",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Puedes desplazar, hacer zoom o rotar. Los bordes transparentes se mantendran en el sticker final.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Lienzo interactivo 1:1
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .border(2.dp, EmeraldPrimary, RoundedCornerShape(12.dp))
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                val boxWidthPx = with(density) { maxWidth.toPx() }
                measuredViewportPx = boxWidthPx

                // Fondo con patron de transparencia visible
                TransparencyGrid()

                // Imagen manipulable
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.4f, 5.0f)
                                offsetX += pan.x
                                offsetY += pan.y
                                autoFitMode = CropAutoFitMode.NONE
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val modelData = if (stickerItem.isAnimated) {
                        val sourceFile = try {
                            if (stickerItem.sourceUri.scheme == "file" && stickerItem.sourceUri.path != null) {
                                java.io.File(stickerItem.sourceUri.path!!)
                            } else null
                        } catch (e: Exception) { null }

                        if (sourceFile != null && sourceFile.exists()) {
                            sourceFile
                        } else {
                            stickerItem.processedSticker.file
                        }
                    } else {
                        stickerItem.sourceUri
                    }

                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(modelData)
                            .decoderFactory(
                                if (Build.VERSION.SDK_INT >= 28) {
                                    ImageDecoderDecoder.Factory()
                                } else {
                                    GifDecoder.Factory()
                                }
                            )
                            .crossfade(true)
                            .build(),
                        contentDescription = "Recorte de sticker",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                                rotationZ = rotation
                            }
                    )
                }

                // Guia visual de rejilla
                CropGuideGrid()
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Boton ciclico de ajuste inteligente de pixeles transparentes (Feature 7)
            FilledTonalButton(
                onClick = {
                    val nextMode = when (autoFitMode) {
                        CropAutoFitMode.NONE -> CropAutoFitMode.FIT_WIDTH
                        CropAutoFitMode.FIT_WIDTH -> CropAutoFitMode.FIT_HEIGHT
                        CropAutoFitMode.FIT_HEIGHT -> CropAutoFitMode.NONE
                    }
                    autoFitMode = nextMode

                    when (nextMode) {
                        CropAutoFitMode.NONE -> {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                            rotation = 0f
                        }
                        CropAutoFitMode.FIT_WIDTH -> {
                            val bounds = detectedBounds
                            val dims = sourceDimensions
                            if (bounds != null && dims != null && bounds.width() > 0 && dims.first > 0 && dims.second > 0) {
                                val srcW = dims.first.toFloat()
                                val srcH = dims.second.toFloat()
                                val baseScale = minOf(512f / srcW, 512f / srcH)
                                val newScale = (512f / (bounds.width().toFloat() * baseScale)).coerceIn(0.4f, 5.0f)
                                val effectiveScale = baseScale * newScale
                                val scaleRatio = if (measuredViewportPx > 0f) 512f / measuredViewportPx else 1f
                                val targetTx = -(bounds.exactCenterX() - srcW / 2f) * effectiveScale
                                val targetTy = -(bounds.exactCenterY() - srcH / 2f) * effectiveScale
                                scale = newScale
                                offsetX = targetTx / scaleRatio
                                offsetY = targetTy / scaleRatio
                                rotation = 0f
                            }
                        }
                        CropAutoFitMode.FIT_HEIGHT -> {
                            val bounds = detectedBounds
                            val dims = sourceDimensions
                            if (bounds != null && dims != null && bounds.height() > 0 && dims.first > 0 && dims.second > 0) {
                                val srcW = dims.first.toFloat()
                                val srcH = dims.second.toFloat()
                                val baseScale = minOf(512f / srcW, 512f / srcH)
                                val newScale = (512f / (bounds.height().toFloat() * baseScale)).coerceIn(0.4f, 5.0f)
                                val effectiveScale = baseScale * newScale
                                val scaleRatio = if (measuredViewportPx > 0f) 512f / measuredViewportPx else 1f
                                val targetTx = -(bounds.exactCenterX() - srcW / 2f) * effectiveScale
                                val targetTy = -(bounds.exactCenterY() - srcH / 2f) * effectiveScale
                                scale = newScale
                                offsetX = targetTx / scaleRatio
                                offsetY = targetTy / scaleRatio
                                rotation = 0f
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (autoFitMode != CropAutoFitMode.NONE) EmeraldPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                val (icon, buttonText) = when (autoFitMode) {
                    CropAutoFitMode.NONE -> Pair(Icons.Default.AspectRatio, "Ajustar Completo (Bordes Transparentes)")
                    CropAutoFitMode.FIT_WIDTH -> Pair(Icons.Default.SwapHoriz, "Ajustar a lo Ancho (Sin margenes laterales)")
                    CropAutoFitMode.FIT_HEIGHT -> Pair(Icons.Default.SwapVert, "Ajustar a lo Alto (Sin margenes verticales)")
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (autoFitMode != CropAutoFitMode.NONE) EmeraldPrimary else TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buttonText,
                    color = if (autoFitMode != CropAutoFitMode.NONE) EmeraldPrimary else TextPrimary,
                    fontWeight = if (autoFitMode != CropAutoFitMode.NONE) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Controles de ajuste (Zoom, Rotacion, Reset)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        rotation = (rotation + 90f) % 360f
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                        contentDescription = "Rotar 90 grados",
                        tint = TextPrimary
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        scale = (scale + 0.2f).coerceAtMost(5f)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Aumentar zoom",
                        tint = TextPrimary
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                        rotation = 0f
                        autoFitMode = CropAutoFitMode.NONE
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restablecer posicion",
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Boton de accion para guardar el ajuste del sticker
            Button(
                onClick = {
                    onSaveCrop(
                        CropParameters(
                            scale = scale,
                            offsetX = offsetX,
                            offsetY = offsetY,
                            rotationDegrees = rotation,
                            viewportSizePx = measuredViewportPx
                        )
                    )
                },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = SurfaceDark,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardando cambios...",
                        fontWeight = FontWeight.Bold,
                        color = SurfaceDark
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = SurfaceDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardar Sticker (512x512 WebP)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = SurfaceDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(text = "Cancelar", color = TextPrimary)
            }
        }
    }
}
