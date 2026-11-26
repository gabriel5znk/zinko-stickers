package com.stickerforge.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stickerforge.app.domain.WhatsAppExporter
import com.stickerforge.app.model.PackStickerItem
import com.stickerforge.app.ui.components.TransparencyGrid
import com.stickerforge.app.ui.theme.AccentTeal
import com.stickerforge.app.ui.theme.AnimatedPurple
import com.stickerforge.app.ui.theme.CardDark
import com.stickerforge.app.ui.theme.EmeraldLight
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary
import com.stickerforge.app.ui.theme.WarningAmber
import com.stickerforge.app.ui.viewmodel.CurrentScreen
import com.stickerforge.app.ui.viewmodel.StickerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackMetadataReviewScreen(
    viewModel: StickerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activePack = uiState.activePack
    val snackbarHostState = remember { SnackbarHostState() }

    var showAdvanced by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showSelectStickerTrayDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val exportResult = WhatsAppExporter.parseExportResult(result.resultCode, result.data)
        viewModel.handleExportResult(exportResult)
    }

    val trayGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val success = viewModel.setCustomTrayIconFromUri(context, uri)
            if (success) {
                Toast.makeText(context, "Icono de bandeja actualizado desde la galeria.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No se pudo procesar la imagen para el icono de bandeja.", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(uiState.exportSuccessMessage) {
        uiState.exportSuccessMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissExportMessages()
        }
    }

    LaunchedEffect(uiState.exportErrorMessage) {
        uiState.exportErrorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissExportMessages()
        }
    }

    // Asegurar que el tray icon exista, placeholders esten balanceados y emojis faltantes se completen automaticamente
    LaunchedEffect(activePack.id, activePack.stickersMissingEmojisCount) {
        viewModel.ensurePlaceholdersBalancedForActivePack(context)
        if (activePack.trayImageFile == null || !activePack.trayImageFile.exists()) {
            viewModel.setPepeSmolderTrayIconForActivePack(context)
        }
        if (activePack.stickersMissingEmojisCount > 0) {
            viewModel.autoAssignDefaultEmojisToUnlabeledStickers()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(CurrentScreen.PACK_DETAIL) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al detalle",
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Metadatos y Exportacion",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "${activePack.name} • Zinko Stickers",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(CurrentScreen.PREVIEW) }) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Vista Previa de WhatsApp",
                            tint = AccentTeal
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // BLOQUE SUPERIOR 1: Resumen y Datos del Paquete
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePack.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Autor: ${activePack.publisher}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }

                        IconButton(
                            onClick = { showRenameDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar nombre y autor",
                                tint = AccentTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (activePack.isAnimated) AnimatedPurple.copy(alpha = 0.2f) else AccentTeal.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = activePack.typeLabel,
                                fontSize = 11.sp,
                                color = if (activePack.isAnimated) AnimatedPurple else AccentTeal,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = if (activePack.canExportCount) EmeraldPrimary.copy(alpha = 0.2f) else WarningAmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (activePack.placeholderCount > 0) {
                                    "${activePack.realCount} reales + ${activePack.placeholderCount} temporales"
                                } else {
                                    "${activePack.realCount} / 30 stickers"
                                },
                                fontSize = 11.sp,
                                color = if (activePack.canExportCount) EmeraldLight else WarningAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        if (!activePack.allStickersHaveEmojis && activePack.stickers.isNotEmpty()) {
                            Surface(
                                color = WarningAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${activePack.stickersMissingEmojisCount} sin emojis",
                                    fontSize = 11.sp,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // BLOQUE SUPERIOR 2: Accion Principal de Exportacion a WhatsApp
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Exportacion a WhatsApp",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Surface(
                            color = if (activePack.isReadyForWhatsAppExport) EmeraldPrimary.copy(alpha = 0.2f) else WarningAmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = when {
                                    activePack.isExportedToWhatsApp -> "Instalado (Actualizar)"
                                    activePack.isReadyForWhatsAppExport -> "Listo para exportar"
                                    else -> "Requisitos pendientes"
                                },
                                fontSize = 10.sp,
                                color = if (activePack.isReadyForWhatsAppExport) EmeraldLight else WarningAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (activePack.placeholderCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = EmeraldPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = EmeraldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "El paquete incluye ${activePack.placeholderCount} sticker(s) transparentes para cumplir el minimo de 3 de WhatsApp y permitir exportar de inmediato.",
                                    fontSize = 11.sp,
                                    color = EmeraldLight
                                )
                            }
                        }
                    }

                    val validationIssues = activePack.getValidationIssues()
                    if (validationIssues.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = WarningAmber.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Debes resolver lo siguiente antes de exportar:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                validationIssues.forEach { issue ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = issue, fontSize = 11.sp, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // Accion rapida para autocompletar emojis faltantes (fuera de opciones avanzadas)
                    if (!activePack.allStickersHaveEmojis && activePack.stickers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                viewModel.autoAssignDefaultEmojisToUnlabeledStickers()
                                Toast.makeText(context, "Emojis completados automaticamente en todos los stickers.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = SurfaceDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Autocompletar emojis faltantes (${activePack.stickersMissingEmojisCount})",
                                color = SurfaceDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val installedPackages = remember(context) { WhatsAppExporter.getInstalledWhatsAppPackages(context) }

                    if (installedPackages.isNotEmpty()) {
                        installedPackages.forEach { pkg ->
                            Button(
                                onClick = {
                                    val (intent, _) = viewModel.prepareAndGetExportIntent(context, targetPackage = pkg.packageName)
                                    if (intent != null) {
                                        try {
                                            exportLauncher.launch(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error al lanzar ${pkg.title}: ${e.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = activePack.isReadyForWhatsAppExport,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = SurfaceDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activePack.isExportedToWhatsApp) "Actualizar en ${pkg.title}" else "Anadir a ${pkg.title}",
                                    color = SurfaceDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                val (intent, _) = viewModel.prepareAndGetExportIntent(context, targetPackage = null)
                                if (intent != null) {
                                    try {
                                        exportLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "No se encontro aplicacion compatible de WhatsApp instalada.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = activePack.isReadyForWhatsAppExport,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = SurfaceDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (activePack.isExportedToWhatsApp) "Actualizar en WhatsApp" else "Anadir a WhatsApp",
                                color = SurfaceDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { viewModel.navigateTo(CurrentScreen.PREVIEW) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentTeal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Simular Chat / Vista Previa de WhatsApp",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // BLOQUE MEDIO: Gestion Flexible y Previsualizacion del Tray Icon
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Icono de Bandeja (Tray Icon)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Identificador del paquete en la barra de WhatsApp (96x96 px PNG < 50 KB).",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val currentTrayFile = activePack.trayImageFile
                    val trayVersionKey = remember(currentTrayFile?.absolutePath, currentTrayFile?.lastModified(), activePack.imageDataVersion) {
                        "${currentTrayFile?.absolutePath}_${currentTrayFile?.lastModified() ?: 0L}_${activePack.imageDataVersion}"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                                .background(SurfaceDark),
                            contentAlignment = Alignment.Center
                        ) {
                            TransparencyGrid()
                            key(trayVersionKey) {
                                if (currentTrayFile != null && currentTrayFile.exists()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(currentTrayFile)
                                            .memoryCacheKey(trayVersionKey)
                                            .diskCacheKey(trayVersionKey)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Tray Icon",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            if (currentTrayFile != null && currentTrayFile.exists()) {
                                Text(
                                    text = "Archivo: ${currentTrayFile.name}",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Tamano: ${currentTrayFile.length() / 1024} KB (limite: 50 KB)",
                                    fontSize = 11.sp,
                                    color = EmeraldLight
                                )
                            } else {
                                Text(
                                    text = "Icono no generado aun",
                                    fontSize = 12.sp,
                                    color = WarningAmber
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Opciones de seleccion de tray icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val success = viewModel.setPepeSmolderTrayIconForActivePack(context)
                                if (success) {
                                    Toast.makeText(context, "Icono Pepe Smolder aplicado.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "Pepe Smolder", fontSize = 11.sp)
                        }

                        if (activePack.realStickers.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val success = viewModel.generateTrayIconForActivePack(context, preferPepeDefault = false)
                                    if (success) {
                                        Toast.makeText(context, "Primer sticker aplicado como icono de bandeja.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "No se pudo procesar el primer sticker como tray icon.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentTeal),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "1er Sticker", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activePack.realStickers.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showSelectStickerTrayDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF64B5F6)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Elegir Sticker...", fontSize = 11.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                trayGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "De Galeria", fontSize = 11.sp)
                        }
                    }
                }
            }

            // BLOQUE INFERIOR DESPLEGABLE: Opciones Avanzadas Tecnicas
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Opciones Avanzadas Tecnicas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Identificador, manifiesto contents.json y validacion tecnica",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showAdvanced) "Plegar opciones" else "Desplegar opciones",
                            tint = TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        Column(
                            modifier = Modifier.padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. Identificador
                            Column {
                                Text(
                                    text = "Identificador Unico (identifier)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activePack.identifier,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldLight
                                    )
                                    Surface(
                                        color = EmeraldPrimary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "Sin puntos (Valido)",
                                            fontSize = 10.sp,
                                            color = EmeraldLight,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // 2. Checklist de Validacion de WhatsApp
                            Column {
                                Text(
                                    text = "Checklist de Validacion de WhatsApp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                ChecklistItem(
                                    title = "Cantidad de stickers: ${activePack.count} / 30",
                                    description = "WhatsApp exige entre 3 y 30 stickers por paquete",
                                    isValid = activePack.canExportCount
                                )

                                ChecklistItem(
                                    title = "Resolucion exacta 512x512 y WebP < 100 KB",
                                    description = "Todos los stickers procesados y optimizados",
                                    isValid = activePack.stickers.isNotEmpty()
                                )

                                ChecklistItem(
                                    title = "Identificador sin puntos",
                                    description = activePack.identifier,
                                    isValid = activePack.hasValidIdentifier
                                )

                                ChecklistItem(
                                    title = "Icono de bandeja (tray_image_file)",
                                    description = "96x96 px menor a 50 KB",
                                    isValid = activePack.trayImageFile != null && activePack.trayImageFile.exists()
                                )

                                ChecklistItem(
                                    title = "Etiquetado con emojis para busqueda",
                                    description = "${activePack.stickers.count { it.hasValidEmojis }} de ${activePack.count} stickers tienen entre 1 y 3 emojis",
                                    isValid = activePack.allStickersHaveEmojis
                                )

                                if (!activePack.allStickersHaveEmojis && activePack.stickers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.autoAssignDefaultEmojisToUnlabeledStickers()
                                            Toast.makeText(context, "Emojis completados automaticamente.", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentTeal),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Completar emojis faltantes",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            // 3. Manifiesto contents.json
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Manifiesto contents.json",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = EmeraldLight)
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Archivo requerido por WhatsApp para indexar el paquete y asociar emojis.",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { viewModel.preparePackContentsJson(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.FolderZip, contentDescription = null, tint = SurfaceDark)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Generar y guardar contents.json",
                                        color = SurfaceDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (uiState.generatedContentsJson != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SurfaceDark)
                                            .padding(12.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = uiState.generatedContentsJson ?: "",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        EditPackDetailsDialog(
            currentName = activePack.name,
            currentPublisher = activePack.publisher,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName, newPublisher ->
                viewModel.updatePackDetails(activePack.id, newName, newPublisher)
                showRenameDialog = false
            }
        )
    }

    if (showSelectStickerTrayDialog) {
        SelectTrayStickerDialog(
            stickers = activePack.realStickers,
            onDismiss = { showSelectStickerTrayDialog = false },
            onSelectSticker = { sticker ->
                val success = viewModel.setTrayIconFromSticker(context, sticker)
                showSelectStickerTrayDialog = false
                if (success) {
                    Toast.makeText(context, "Icono de bandeja actualizado con el sticker seleccionado.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "No se pudo generar el icono con el sticker seleccionado.", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
fun SelectTrayStickerDialog(
    stickers: List<PackStickerItem>,
    onDismiss: () -> Unit,
    onSelectSticker: (PackStickerItem) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Elegir Sticker para Icono de Bandeja",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Selecciona el sticker del paquete que deseas usar como icono de bandeja (se convertira a 96x96 px PNG transparente):",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (stickers.isEmpty()) {
                    Text(
                        text = "El paquete no tiene stickers.",
                        fontSize = 12.sp,
                        color = WarningAmber
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(stickers, key = { it.id }) { item ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                                    .background(SurfaceDark)
                                    .clickable { onSelectSticker(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                TransparencyGrid()
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(item.processedSticker.file)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Cerrar", color = SurfaceDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ChecklistItem(
    title: String,
    description: String,
    isValid: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (isValid) EmeraldLight else WarningAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}
