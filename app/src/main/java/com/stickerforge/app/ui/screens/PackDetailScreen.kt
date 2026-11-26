package com.stickerforge.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.platform.LocalClipboardManager
import com.stickerforge.app.ui.components.StickerMetadataDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.mutableFloatStateOf
import com.stickerforge.app.model.PackSortOption
import com.stickerforge.app.model.VideoDurationMode
import com.stickerforge.app.model.VideoSpeedConfig
import com.stickerforge.app.model.sortedByOption
import com.stickerforge.app.ui.components.PackSearchAndSortBar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import android.os.Build
import com.stickerforge.app.R
import com.stickerforge.app.domain.SocialPlatform
import com.stickerforge.app.domain.UniversalMediaResolver
import com.stickerforge.app.model.PackStickerItem
import com.stickerforge.app.model.StickerPack
import com.stickerforge.app.ui.components.TransparencyGrid
import com.stickerforge.app.ui.theme.AccentTeal
import com.stickerforge.app.ui.theme.AnimatedPurple
import com.stickerforge.app.ui.theme.CardDark
import com.stickerforge.app.ui.theme.EmeraldLight
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.ErrorRed
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary
import com.stickerforge.app.ui.theme.WarningAmber
import com.stickerforge.app.ui.viewmodel.CurrentScreen
import com.stickerforge.app.ui.viewmodel.StickerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackDetailScreen(
    viewModel: StickerViewModel,
    onProceedToPhase3: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val activePack = uiState.activePack

    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var stickerIdToDelete by remember { mutableStateOf<String?>(null) }
    var showUrlImportDialog by remember { mutableStateOf(false) }
    var showAddAnimatedOptionsDialog by remember { mutableStateOf(false) }
    var showAddStaticOptionsDialog by remember { mutableStateOf(false) }
    var pendingSpeedConfig by remember { mutableStateOf(VideoSpeedConfig()) }

    // Multi-image photo picker (permite seleccionar hasta 30 de una sola vez)
    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addImagesToActivePack(context.contentResolver, context, uris, pendingSpeedConfig)
        }
    }

    val onAddMediaClick = {
        if (activePack.isAnimated) {
            showAddAnimatedOptionsDialog = true
        } else {
            showAddStaticOptionsDialog = true
        }
    }

    LaunchedEffect(activePack.id) {
        viewModel.ensurePlaceholdersBalancedForActivePack(context)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.dismissError()
        }
    }

    LaunchedEffect(uiState.warningMessage) {
        uiState.warningMessage?.let { warning ->
            snackbarHostState.showSnackbar(warning)
            viewModel.dismissWarning()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackToPacksList() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (activePack.isAnimated) AnimatedPurple else AccentTeal,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (activePack.isAnimated) Icons.Default.Animation else Icons.Default.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = activePack.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (activePack.isAnimated) "Pack Animado" else "Pack Estatico",
                                    fontSize = 11.sp,
                                    color = if (activePack.isAnimated) AnimatedPurple else AccentTeal,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = " • por ${activePack.publisher}",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = " • ${activePack.count}/30",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showUrlImportDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = "Importar desde enlace (URL)",
                            tint = AccentTeal
                        )
                    }
                    IconButton(onClick = { viewModel.navigateTo(CurrentScreen.PREVIEW) }) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Vista Previa de WhatsApp",
                            tint = AccentTeal
                        )
                    }
                    IconButton(onClick = onProceedToPhase3) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Metadatos y Tray Icon",
                            tint = EmeraldLight
                        )
                    }
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Renombrar pack",
                            tint = TextSecondary
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar pack",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        floatingActionButton = {
            if (!activePack.isFull) {
                FloatingActionButton(
                    onClick = onAddMediaClick,
                    containerColor = EmeraldPrimary,
                    contentColor = SurfaceDark
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.add_more_images)
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = uiState.processingProgress.ifBlank { "Procesando stickers a 512x512 WebP..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Grid de stickers o vista vacia
            if (activePack.stickers.isEmpty()) {
                EmptyPackView(
                    isAnimated = activePack.isAnimated,
                    onSelectImages = onAddMediaClick,
                    onImportUrl = { showUrlImportDialog = true },
                    onProceedToPhase3 = onProceedToPhase3
                )
            } else {
                PackStickersGrid(
                    pack = activePack,
                    onEditSticker = { sticker ->
                        viewModel.startEditingSticker(sticker)
                    },
                    onEditMetadata = { sticker ->
                        viewModel.startEditingMetadata(sticker)
                    },
                    onMoveSticker = { sticker ->
                        viewModel.startMovingSticker(sticker)
                    },
                    onDeleteSticker = { stickerId ->
                        if (uiState.skipDeleteStickerConfirm) {
                            viewModel.removeStickerFromActivePack(stickerId, context)
                        } else {
                            stickerIdToDelete = stickerId
                        }
                    },
                    onAddMore = onAddMediaClick,
                    onProceedToPhase3 = onProceedToPhase3
                )
            }
        }
    }

    // Dialogo de confirmacion al eliminar un sticker individual
    stickerIdToDelete?.let { pendingId ->
        var dontAskAgain by remember(pendingId) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { stickerIdToDelete = null },
            title = {
                Text(
                    text = "Eliminar sticker",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "¿Estas seguro de que deseas eliminar este sticker del paquete?",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { dontAskAgain = !dontAskAgain }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = dontAskAgain,
                            onCheckedChange = { dontAskAgain = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmeraldPrimary,
                                uncheckedColor = TextSecondary
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "No volver a preguntar",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (dontAskAgain) {
                            viewModel.setSkipDeleteStickerConfirm(true)
                        }
                        viewModel.removeStickerFromActivePack(pendingId, context)
                        stickerIdToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Eliminar", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { stickerIdToDelete = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Dialogo de edicion de metadatos y emojis del sticker
    uiState.editingMetadataSticker?.let { sticker ->
        StickerMetadataDialog(
            stickerItem = sticker,
            onDismiss = { viewModel.dismissEditingMetadata() },
            onSave = { name, emojis, accessibilityText ->
                viewModel.updateStickerMetadata(sticker.id, name, emojis, accessibilityText)
            }
        )
    }

    // Dialogo de mover sticker a otro paquete
    uiState.movingSticker?.let { sticker ->
        MoveStickerDialog(
            sticker = sticker,
            sourcePack = activePack,
            availablePacks = uiState.packs,
            sortOption = uiState.packSortOption,
            onSelectSortOption = { viewModel.setPackSortOption(it) },
            onDismiss = { viewModel.dismissMovingSticker() },
            onSelectDestinationPack = { destinationPack ->
                viewModel.moveStickerToPack(
                    sticker = sticker,
                    fromPackId = activePack.id,
                    toPackId = destinationPack.id,
                    context = context,
                    onSuccess = { destName ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.msg_sticker_moved_success, destName)
                            )
                        }
                    },
                    onError = { errorMsg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(errorMsg)
                        }
                    }
                )
            },
            onCreateNewPack = { name, isAnimated ->
                viewModel.createNewPack(name = name, isAnimated = isAnimated)
                // El nuevo paquete creado pasa a ser el activo, ahora movemos el sticker allí
                val newlyCreatedPack = viewModel.uiState.value.activePack
                viewModel.moveStickerToPack(
                    sticker = sticker,
                    fromPackId = activePack.id,
                    toPackId = newlyCreatedPack.id,
                    context = context,
                    onSuccess = { destName ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.msg_sticker_moved_success, destName)
                            )
                        }
                    }
                )
            }
        )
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

    if (showDeleteConfirm) {
        DeletePackConfirmDialog(
            packName = activePack.name,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                viewModel.deletePack(activePack.id)
                showDeleteConfirm = false
            }
        )
    }

    if (showUrlImportDialog) {
        UrlMediaImportDialog(
            isAnimatedPack = activePack.isAnimated,
            onDismiss = { showUrlImportDialog = false },
            onImport = { url, speedConfig ->
                showUrlImportDialog = false
                viewModel.addUrlMediaToActivePack(context, url, speedConfig)
            }
        )
    }

    if (showAddAnimatedOptionsDialog) {
        AddAnimatedMediaOptionsDialog(
            onDismiss = { showAddAnimatedOptionsDialog = false },
            onPickGallery = { config ->
                pendingSpeedConfig = config
                multiImagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onImportUrl = {
                showUrlImportDialog = true
            }
        )
    }

    if (showAddStaticOptionsDialog) {
        AddStaticMediaOptionsDialog(
            onDismiss = { showAddStaticOptionsDialog = false },
            onPickGallery = {
                multiImagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onImportUrl = {
                showUrlImportDialog = true
            }
        )
    }

    uiState.lastDiagnosticLog?.let { diagText ->
        val clipboardManager = LocalClipboardManager.current
        val coroutineScope = rememberCoroutineScope()
        AlertDialog(
            onDismissRequest = { viewModel.clearDiagnosticLog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚠️", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Diagnóstico de Importación",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Ocurrió un error al procesar el medio. Puedes copiar este diagnóstico para pegarlo y revisarlo en detalle:",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .background(Color(0xFF141A1F), shape = RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF2A3942), shape = RoundedCornerShape(8.dp))
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                text = diagText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xFF81C784),
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(diagText))
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Diagnóstico copiado al portapapeles")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar Diagnóstico", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearDiagnosticLog() }) {
                    Text("Cerrar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun PackStickersGrid(
    pack: StickerPack,
    onEditSticker: (PackStickerItem) -> Unit,
    onEditMetadata: (PackStickerItem) -> Unit,
    onMoveSticker: (PackStickerItem) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onAddMore: () -> Unit,
    onProceedToPhase3: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Encabezado del paquete
        item(span = { GridItemSpan(3) }) {
            PackHeaderStatus(pack = pack, onProceedToPhase3 = onProceedToPhase3)
        }

        // Elementos de la cuadricula
        items(pack.stickers, key = { it.id }) { stickerItem ->
            if (stickerItem.isPlaceholder) {
                PlaceholderStickerCard(
                    onClick = onAddMore
                )
            } else {
                StickerGridCard(
                    stickerItem = stickerItem,
                    onEditCrop = { onEditSticker(stickerItem) },
                    onEditMetadata = { onEditMetadata(stickerItem) },
                    onMove = { onMoveSticker(stickerItem) },
                    onDelete = { onDeleteSticker(stickerItem.id) }
                )
            }
        }

        // Boton agregar dentro de la cuadricula si aun no esta lleno
        if (!pack.isFull) {
            item {
                AddStickerSlotCard(onClick = onAddMore)
            }
        }
    }
}

@Composable
fun PackHeaderStatus(
    pack: StickerPack,
    onProceedToPhase3: () -> Unit
) {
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
                Column {
                    Text(
                        text = pack.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Autor: ${pack.publisher} • " + if (pack.isAnimated) "Animado (WebP)" else "Estatico (WebP 512x512)",
                        fontSize = 11.sp,
                        color = if (pack.isAnimated) AnimatedPurple else AccentTeal
                    )
                }
                Text(
                    text = if (pack.placeholderCount > 0) {
                        "${pack.realCount} (+${pack.placeholderCount} temporales) / 30"
                    } else {
                        stringResource(R.string.pack_count_format, pack.count)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (pack.canExport) EmeraldLight else WarningAmber
                )
            }

            if (pack.placeholderCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Incluye ${pack.placeholderCount} sticker(s) de relleno transparente temporal para habilitar exportacion a WhatsApp.",
                    fontSize = 11.sp,
                    color = EmeraldLight.copy(alpha = 0.9f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!pack.canExport) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pack_min_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onProceedToPhase3,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ver Metadatos y Tray Icon",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pack_valid_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldLight
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onProceedToPhase3,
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
                        text = stringResource(R.string.action_next_phase),
                        fontWeight = FontWeight.Bold,
                        color = SurfaceDark
                    )
                }
            }
        }
    }
}

@Composable
fun PlaceholderStickerCard(
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(
                    width = 1.dp,
                    color = Color(0x44FFFFFF),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = "Espacio disponible",
                tint = EmeraldLight.copy(alpha = 0.8f),
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Espacio disponible",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = "(Relleno temporal)",
                fontSize = 8.sp,
                color = TextSecondary.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun StickerGridCard(
    stickerItem: PackStickerItem,
    onEditCrop: () -> Unit,
    onEditMetadata: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Lienzo con patron de transparencia (al pulsar abre la edicion de metadatos)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(SurfaceDark)
                    .clickable(onClick = onEditMetadata),
                contentAlignment = Alignment.Center
            ) {
                TransparencyGrid()

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(stickerItem.processedSticker.file)
                        .decoderFactory(
                            if (Build.VERSION.SDK_INT >= 28) {
                                ImageDecoderDecoder.Factory()
                            } else {
                                GifDecoder.Factory()
                            }
                        )
                        .crossfade(true)
                        .build(),
                    contentDescription = "Sticker",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Etiqueta de peso en KB
                Surface(
                    color = SurfaceDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = stickerItem.processedSticker.formattedSize,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Insignia de emojis asignados o aviso en esquina superior
                if (stickerItem.emojis.isNotEmpty()) {
                    Surface(
                        color = SurfaceDark.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = stickerItem.emojis.joinToString(" "),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        color = WarningAmber.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = "Sin emojis",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarningAmber,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Barra de acciones: Recortar, Metadatos/Emojis, Mover y Eliminar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark)
                    .padding(horizontal = 1.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEditCrop,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Crop,
                        contentDescription = "Editar recorte",
                        tint = AccentTeal,
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = onEditMetadata,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Label,
                        contentDescription = "Editar emojis y palabras clave",
                        tint = EmeraldLight,
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = onMove,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                        contentDescription = stringResource(R.string.action_move_sticker),
                        tint = Color(0xFF64B5F6),
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = Color(0xFFEA4335),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddStickerSlotCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Anadir",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun EmptyPackView(
    isAnimated: Boolean,
    onSelectImages: () -> Unit,
    onImportUrl: (() -> Unit)? = null,
    onImportTwitter: (() -> Unit)? = null,
    onImportTikTok: (() -> Unit)? = null,
    onProceedToPhase3: () -> Unit
) {
    val handleImportUrl = onImportUrl ?: onImportTikTok ?: onImportTwitter

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(90.dp),
            shape = CircleShape,
            color = SurfaceDark
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isAnimated) Icons.Default.Animation else Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    tint = if (isAnimated) AnimatedPurple else EmeraldPrimary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = if (isAnimated) "Paquete Animado Vacio" else "Paquete Estatico Vacio",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isAnimated) {
                "Selecciona entre 3 y 30 archivos animados o importa desde enlace (YouTube, Instagram, TikTok o X)."
            } else {
                stringResource(R.string.empty_pack_hint)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onSelectImages,
            colors = ButtonDefaults.buttonColors(containerColor = if (isAnimated) AnimatedPurple else EmeraldPrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = null,
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.select_image_button),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.White
            )
        }

        if (handleImportUrl != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = handleImportUrl,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = AccentTeal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Importar desde enlace (URL)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onProceedToPhase3,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ver Metadatos y Tray Icon",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EditPackDetailsDialog(
    currentName: String,
    currentPublisher: String,
    onDismiss: () -> Unit,
    onConfirm: (newName: String, newPublisher: String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var publisher by remember { mutableStateOf(currentPublisher) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.edit_pack_details_title),
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.pack_name_label)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = EmeraldLight,
                        unfocusedLabelColor = TextSecondary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = publisher,
                    onValueChange = { publisher = it },
                    label = { Text(stringResource(R.string.pack_publisher_label)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = EmeraldLight,
                        unfocusedLabelColor = TextSecondary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.ifBlank { currentName },
                        publisher.ifBlank { currentPublisher }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(
                    text = stringResource(R.string.btn_save),
                    color = SurfaceDark,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.btn_cancel),
                    color = TextSecondary
                )
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun UrlMediaImportDialog(
    isAnimatedPack: Boolean,
    onDismiss: () -> Unit,
    onImport: (url: String, speedConfig: VideoSpeedConfig) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var urlText by remember { mutableStateOf("") }
    var durationMode by remember { mutableStateOf(VideoDurationMode.TRUNCATE_AT_MAX) }
    var customSpeed by remember { mutableFloatStateOf(1.5f) }
    val detectedPlatform = remember(urlText) {
        UniversalMediaResolver.detectPlatform(urlText.trim())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = AccentTeal,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Importar desde enlace",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pega un enlace de YouTube, Instagram, TikTok, Twitter / X o un archivo directo.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // WhatsApp 10s duration warning card
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x22F59E0B),
                    border = BorderStroke(1.dp, Color(0x55F59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "⏱️", fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Limite de duracion de WhatsApp (10 s)",
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "WhatsApp solo permite stickers animados de hasta 10 segundos (max. 9.6s en la app). Si el video dura mas (incluso horas), solo se descargaran y procesaran sus primeros segundos de forma optimizada.",
                                fontSize = 10.sp,
                                color = TextSecondary,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("URL de la publicacion o video") },
                    placeholder = { Text("https://youtube.com/..., instagram.com/..., etc.") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                urlText = clip.trim()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pegar del portapapeles", color = AccentTeal, fontSize = 12.sp)
                    }
                }

                if (urlText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CardDark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val (label, badgeEmoji) = when (detectedPlatform) {
                            SocialPlatform.YOUTUBE -> "Detectado: YouTube (Video o Short) con emoji ▶️" to "▶️"
                            SocialPlatform.INSTAGRAM -> "Detectado: Instagram (Reel, Video o Foto) con emoji 📸" to "📸"
                            SocialPlatform.TIKTOK -> "Detectado: TikTok (Video o Fotos) con emoji 🎵" to "🎵"
                            SocialPlatform.TWITTER -> "Detectado: Twitter / X con emoji ✖️" to "✖️"
                            SocialPlatform.FACEBOOK -> "Detectado: Facebook (Video, Reel o Foto) con emoji 👍" to "👍"
                            SocialPlatform.DIRECT_LINK -> "Detectado: Enlace directo a archivo con emoji ✨" to "✨"
                            SocialPlatform.UNKNOWN -> "Formato no especifico de red social (se intentara descarga directa)" to "🔗"
                        }

                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = badgeEmoji, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (isAnimatedPack) {
                    Spacer(modifier = Modifier.height(10.dp))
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
                            onClick = { durationMode = VideoDurationMode.TRUNCATE_AT_MAX },
                            label = { Text("1.0x (Hasta 9.6s)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                        FilterChip(
                            selected = durationMode == VideoDurationMode.FIT_FULL_VIDEO,
                            onClick = { durationMode = VideoDurationMode.FIT_FULL_VIDEO },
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
                            onClick = { durationMode = VideoDurationMode.CUSTOM_SPEED },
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
                                    onClick = { customSpeed = speed },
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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (urlText.isNotBlank()) {
                        val config = VideoSpeedConfig(
                            mode = durationMode,
                            speedMultiplier = if (durationMode == VideoDurationMode.CUSTOM_SPEED) customSpeed else 1.0f
                        )
                        onImport(urlText.trim(), config)
                    }
                },
                enabled = urlText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(
                    text = "Descargar y convertir",
                    color = SurfaceDark,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun AddAnimatedMediaOptionsDialog(
    onDismiss: () -> Unit,
    onPickGallery: (VideoSpeedConfig) -> Unit,
    onImportUrl: () -> Unit,
    onImportTwitter: (() -> Unit)? = null,
    onImportTikTok: (() -> Unit)? = null
) {
    var durationMode by remember { mutableStateOf(VideoDurationMode.TRUNCATE_AT_MAX) }
    var customSpeed by remember { mutableFloatStateOf(1.5f) }
    val handleImportUrl = onImportUrl

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Anadir Sticker Animado",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val config = VideoSpeedConfig(
                                mode = durationMode,
                                speedMultiplier = if (durationMode == VideoDurationMode.CUSTOM_SPEED) customSpeed else 1.0f
                            )
                            onDismiss()
                            onPickGallery(config)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = AnimatedPurple,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Elegir de la galeria",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Selecciona videos o GIFs descargados",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            handleImportUrl()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = AccentTeal,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Importar desde enlace (URL)",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "YouTube, Instagram, TikTok, Twitter / X o enlace directo",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun AddStaticMediaOptionsDialog(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onImportUrl: () -> Unit,
    onImportTikTok: (() -> Unit)? = null
) {
    val handleImportUrl = onImportUrl

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Anadir Sticker",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onPickGallery()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Elegir fotos de la galeria",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Selecciona fotos o imagenes (JPG, PNG, WebP)",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            handleImportUrl()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = AccentTeal,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Importar desde enlace (URL)",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Instagram, TikTok, YouTube, Twitter / X o enlace directo",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun TwitterImportDialog(
    onDismiss: () -> Unit,
    onImport: (url: String) -> Unit
) {
    UrlMediaImportDialog(
        isAnimatedPack = true,
        onDismiss = onDismiss,
        onImport = { url, _ -> onImport(url) }
    )
}

@Composable
fun TikTokImportDialog(
    isAnimatedPack: Boolean,
    onDismiss: () -> Unit,
    onImport: (url: String) -> Unit
) {
    UrlMediaImportDialog(
        isAnimatedPack = isAnimatedPack,
        onDismiss = onDismiss,
        onImport = { url, _ -> onImport(url) }
    )
}

@Composable
fun MoveStickerDialog(
    sticker: PackStickerItem,
    sourcePack: StickerPack,
    availablePacks: List<StickerPack>,
    sortOption: PackSortOption = PackSortOption.CREATED_DESC,
    onSelectSortOption: (PackSortOption) -> Unit = {},
    onDismiss: () -> Unit,
    onSelectDestinationPack: (StickerPack) -> Unit,
    onCreateNewPack: (name: String, isAnimated: Boolean) -> Unit
) {
    var showCreateNewDialog by remember { mutableStateOf(false) }
    var newPackName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    if (showCreateNewDialog) {
        AlertDialog(
            onDismissRequest = { showCreateNewDialog = false },
            title = {
                Text(
                    text = "Crear Nuevo Paquete",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "El nuevo paquete tendra el tipo " + if (sticker.isAnimated) "Animado" else "Estatico" + " para alojar este sticker.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newPackName,
                        onValueChange = { newPackName = it },
                        label = { Text("Nombre del paquete") },
                        placeholder = { Text("Ej: Mis Favoritos") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0xFF2A3942),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nameToUse = newPackName.trim().ifEmpty { "Nuevo Pack" }
                        showCreateNewDialog = false
                        onCreateNewPack(nameToUse, sticker.isAnimated)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Crear y Mover", color = SurfaceDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateNewDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
        return
    }

    val eligiblePacks = availablePacks.filter { pack ->
        pack.id != sourcePack.id && pack.isAnimated == sticker.isAnimated
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                    contentDescription = null,
                    tint = Color(0xFF64B5F6),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dialog_move_sticker_title),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.dialog_move_sticker_desc),
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Previsualizacion compacta del sticker a mover
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDark, shape = RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(SurfaceDark, shape = RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0x33FFFFFF), shape = RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        TransparencyGrid()
                        AsyncImage(
                            model = sticker.processedSticker.file,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = sticker.name.ifBlank { "Sticker" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tipo: ${if (sticker.isAnimated) "Animado" else "Estatico"} • ${sticker.processedSticker.formattedSize}",
                            fontSize = 11.sp,
                            color = if (sticker.isAnimated) AnimatedPurple else AccentTeal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (eligiblePacks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tienes otros paquetes compatibles (" + (if (sticker.isAnimated) "Animados" else "Estaticos") + "). Puedes crear uno nuevo a continuacion.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    PackSearchAndSortBar(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        sortOption = sortOption,
                        onSelectSortOption = onSelectSortOption
                    )

                    val displayedPacks = remember(eligiblePacks, searchQuery, sortOption) {
                        eligiblePacks.filter {
                            searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true)
                        }.sortedByOption(sortOption)
                    }

                    if (displayedPacks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No se encontraron paquetes que coincidan con \"${searchQuery.trim()}\".",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    } else {
                        val listScrollState = rememberScrollState()
                        LaunchedEffect(sortOption) {
                            listScrollState.scrollTo(0)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(listScrollState)
                        ) {
                            displayedPacks.forEach { targetPack ->
                            val isFull = targetPack.stickers.size >= 30
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable(enabled = !isFull) {
                                        onSelectDestinationPack(targetPack)
                                    },
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isFull) CardDark.copy(alpha = 0.5f) else CardDark
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFull) Color.Transparent else Color(0xFF2A3942)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = targetPack.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isFull) TextSecondary else TextPrimary
                                        )
                                        Text(
                                            text = "${targetPack.count} / 30 stickers" + if (isFull) " (Lleno)" else "",
                                            fontSize = 11.sp,
                                            color = if (isFull) WarningAmber else EmeraldLight
                                        )
                                    }
                                    if (!isFull) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Boton para crear un nuevo paquete y mover alli
                OutlinedButton(
                    onClick = { showCreateNewDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Crear Nuevo Paquete Destino",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}


