package com.stickerforge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.stickerforge.app.model.PackStickerItem
import com.stickerforge.app.util.tr
import com.stickerforge.app.ui.theme.AccentTeal
import com.stickerforge.app.ui.theme.CardDark
import com.stickerforge.app.ui.theme.EmeraldLight
import com.stickerforge.app.ui.theme.EmeraldPrimary
import com.stickerforge.app.ui.theme.SurfaceDark
import com.stickerforge.app.ui.theme.TextPrimary
import com.stickerforge.app.ui.theme.TextSecondary
import com.stickerforge.app.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerMetadataDialog(
    stickerItem: PackStickerItem,
    onDismiss: () -> Unit,
    onSave: (name: String, emojis: List<String>, accessibilityText: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(stickerItem.name) }
    var accessibilityText by remember { mutableStateOf(stickerItem.accessibilityText) }
    var selectedEmojis by remember { mutableStateOf(stickerItem.emojis.take(3)) }
    var hasUserEditedKeywordsManually by remember { mutableStateOf(stickerItem.accessibilityText.isNotBlank()) }

    val emojiCategories = listOf(
        tr("Populares", "Popular") to listOf("😂", "😊", "😮", "😭", "😡", "👍", "✖️", "🎵", "▶️", "📸", "🐸", "💃", "👌", "🗿", "😨", "❤️", "🔥", "😴", "🤔", "🤡", "😎", "🙏", "🤦", "💀", "⬜"),
        tr("Emociones", "Emotions") to listOf("😂", "😊", "😮", "😭", "😡", "😨", "😴", "🤔", "🤡", "😎", "😀", "🤣", "😍", "🥳", "😱", "🥺"),
        tr("Gestos y Personas", "Gestures & People") to listOf("💃", "👌", "🙏", "🤦", "👍", "👎", "👏", "💪", "🤷", "👀", "🤠", "🤪", "🤐", "🤫"),
        tr("Objetos y Simbolos", "Objects & Symbols") to listOf("✖️", "🎵", "▶️", "📸", "🗿", "❤️", "🔥", "💀", "⬜", "✨", "🎉", "💯", "⭐", "🚀", "🎁", "💡", "💥", "💣", "☕", "⚽"),
        tr("Animales", "Animals") to listOf("🐸", "🐶", "🐱", "🐭", "🦊", "🐻", "🐼", "🦁", "🐯", "🐵", "🦄", "🐔", "🐧", "🐺", "🐷", "🐝")
    )
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var emojiSearchQuery by remember { mutableStateOf("") }

    val emojiKeywordMap = remember {
        mapOf(
            "👍" to listOf("like", "facebook", "fb", "pulgar", "me gusta", "bien", "ok", "aprobado", "thumbs up", "good"),
            "▶️" to listOf("youtube", "video", "reproducir", "play", "boton", "short", "yt", "clip", "streaming", "button"),
            "📸" to listOf("instagram", "ig", "camara", "foto", "reel", "post", "fotografia", "captura", "imagen", "picture", "camera", "photo"),
            "✖️" to listOf("x", "twitter", "cruz", "multiplicacion", "cancelar", "cross", "tache", "cerrar", "simbolo", "cancel", "close"),
            "🎵" to listOf("tiktok", "musica", "nota", "cancion", "sonido", "audio", "ritmo", "musical", "music", "dance", "baile", "melodia", "song", "sound"),
            "😂" to listOf("risa", "llorar de risa", "carcajada", "gracia", "jajaja", "feliz", "alegria", "laugh", "lol", "haha", "funny", "joy"),
            "😊" to listOf("sonrisa", "feliz", "tierno", "alegre", "contento", "smile", "happy", "cute", "blush"),
            "😮" to listOf("sorpresa", "asombro", "boca", "abierta", "wow", "surprise", "shock", "omg"),
            "😭" to listOf("llanto", "triste", "llorar", "dolor", "lagrimas", "cry", "sad", "tears", "sobbing"),
            "😡" to listOf("enojo", "furia", "rabia", "rojo", "molesto", "bravo", "angry", "mad", "rage", "furious"),
            "🐸" to listOf("rana", "pepe", "sapo", "verde", "frog", "toad", "green"),
            "💃" to listOf("baile", "bailar", "fiesta", "mujer", "danzar", "dance", "party", "salsa"),
            "👌" to listOf("ok", "perfecto", "mano", "bien", "aprobado", "perfect", "hand", "nice"),
            "🗿" to listOf("moai", "estatua", "sigma", "piedra", "chad", "serio", "statue", "stone"),
            "😨" to listOf("miedo", "susto", "asustado", "panico", "temor", "fear", "scared", "panic"),
            "❤️" to listOf("corazon", "amor", "love", "rojo", "te amo", "heart", "red"),
            "🔥" to listOf("fuego", "fire", "candela", "llama", "hot", "caliente", "lit", "flame"),
            "😴" to listOf("dormir", "sueno", "cansado", "zz", "mimir", "sleep", "tired", "sleepy"),
            "🤔" to listOf("pensar", "duda", "pregunta", "idea", "pensativo", "think", "thinking", "hmm", "question"),
            "🤡" to listOf("payaso", "clown", "broma", "circo", "tonto", "joke", "circus"),
            "😎" to listOf("gafas", "lentes", "cool", "genial", "facha", "sunglasses", "awesome"),
            "🙏" to listOf("rezar", "gracias", "por favor", "plegaria", "amen", "pray", "please", "thanks", "thank you"),
            "🤦" to listOf("facepalm", "decepcion", "mano", "cara", "verguenza", "disappointed", "smh"),
            "💀" to listOf("calavera", "muerto", "morir", "huesos", "skull", "dead", "rip"),
            "⬜" to listOf("cuadrado", "blanco", "vacio", "square", "white", "blank"),
            "✨" to listOf("brillos", "estrellas", "magia", "brillante", "sparkles", "magic", "shine"),
            "🎉" to listOf("fiesta", "celebracion", "cumpleanos", "confeti", "party", "celebration", "birthday"),
            "💯" to listOf("cien", "perfecto", "100", "nota", "hundred", "perfect", "score"),
            "⭐" to listOf("estrella", "star", "favorito", "favorite"),
            "🚀" to listOf("cohete", "espacio", "rocket", "despegue", "space", "launch"),
            "🎁" to listOf("regalo", "presente", "caja", "gift", "present", "box"),
            "💡" to listOf("foco", "bombilla", "idea", "luz", "bulb", "light"),
            "💥" to listOf("explosion", "choque", "boom", "golpe", "crash", "hit"),
            "💣" to listOf("bomba", "boom", "dinamita", "bomb", "dynamite"),
            "☕" to listOf("cafe", "taza", "desayuno", "coffee", "cup", "mug"),
            "⚽" to listOf("futbol", "balon", "pelota", "gol", "soccer", "football", "ball", "goal"),
            "🐶" to listOf("perro", "perrito", "dog", "can", "puppy"),
            "🐱" to listOf("gato", "gatito", "michi", "cat", "felino", "kitty"),
            "🐭" to listOf("raton", "mouse", "rat"),
            "🦊" to listOf("zorro", "fox"),
            "🐻" to listOf("oso", "bear"),
            "🐼" to listOf("panda"),
            "🦁" to listOf("leon", "lion", "rey", "king"),
            "🐯" to listOf("tigre", "tiger"),
            "🐵" to listOf("mono", "chango", "monkey"),
            "🦄" to listOf("unicornio", "fantasia", "unicorn", "fantasy"),
            "🐔" to listOf("pollo", "gallina", "chicken", "hen"),
            "🐧" to listOf("pinguino", "penguin"),
            "🐺" to listOf("lobo", "wolf"),
            "🐷" to listOf("cerdo", "chancho", "pig"),
            "🐝" to listOf("abeja", "bee", "miel", "honey")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr("Metadatos y Busqueda del Sticker", "Sticker Metadata & Search"),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Previsualizacion miniatura y estado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceDark),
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
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = if (stickerItem.isAnimated) tr("Sticker animado", "Animated sticker") else tr("Sticker estatico (512x512)", "Static sticker (512x512)"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentTeal
                        )
                        Text(
                            text = tr("Peso: ${stickerItem.processedSticker.formattedSize}", "Size: ${stickerItem.processedSticker.formattedSize}"),
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Campo 1: Nombre del sticker
                OutlinedTextField(
                    value = name,
                    onValueChange = { newName ->
                        name = newName
                        // Recomendacion UX: precargar palabras clave con el nombre si no ha sido editado manualmente
                        if (!hasUserEditedKeywordsManually) {
                            accessibilityText = newName.take(125)
                        }
                    },
                    label = { Text(tr("Nombre del sticker", "Sticker name")) },
                    placeholder = { Text(tr("Ej: Gato pensativo", "e.g. Thinking cat")) },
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

                Spacer(modifier = Modifier.height(12.dp))

                // Campo 2: Palabras clave de busqueda (accessibility_text max 125 chars)
                OutlinedTextField(
                    value = accessibilityText,
                    onValueChange = {
                        hasUserEditedKeywordsManually = true
                        accessibilityText = it.take(125)
                    },
                    label = { Text(tr("Palabras clave de busqueda", "Search keywords")) },
                    placeholder = { Text(tr("Ej: gato pensando risa humor", "e.g. cat thinking laugh humor")) },
                    supportingText = {
                        Text(
                            text = tr("${accessibilityText.length} / 125 caracteres (accessibility_text)", "${accessibilityText.length} / 125 characters (accessibility_text)"),
                            fontSize = 10.sp,
                            color = if (accessibilityText.length >= 120) WarningAmber else TextSecondary
                        )
                    },
                    singleLine = false,
                    maxLines = 2,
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

                // Campo 3: Selector de hasta 3 emojis
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Emojis asociados para WhatsApp", "Associated emojis for WhatsApp"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${selectedEmojis.size} / 3",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedEmojis.isNotEmpty()) EmeraldLight else WarningAmber
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Emojis actualmente seleccionados
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDark, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedEmojis.isEmpty()) {
                        Text(
                            text = tr("Toca abajo para asociar entre 1 y 3 emojis", "Tap below to link 1 to 3 emojis"),
                            fontSize = 12.sp,
                            color = WarningAmber
                        )
                    } else {
                        selectedEmojis.forEach { emoji ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceDark,
                                modifier = Modifier.clickable {
                                    selectedEmojis = selectedEmojis.filterNot { it == emoji }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = emoji, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Quitar emoji", "Remove emoji"),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Campo de busqueda de emojis
                OutlinedTextField(
                    value = emojiSearchQuery,
                    onValueChange = { emojiSearchQuery = it },
                    placeholder = { Text(tr("Buscar emoji (ej: x, fuego, gato)", "Search emoji (e.g. x, fire, cat)"), fontSize = 12.sp) },
                    singleLine = true,
                    trailingIcon = {
                        if (emojiSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { emojiSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Limpiar busqueda", "Clear search"),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                val isSearching = emojiSearchQuery.isNotBlank()
                val activeEmojiList = if (isSearching) {
                    val query = emojiSearchQuery.trim().lowercase()
                    emojiKeywordMap.entries
                        .filter { (emoji, keywords) ->
                            emoji == query || keywords.any { it.contains(query) }
                        }
                        .map { it.key }
                } else {
                    // Selector rapido por categorias
                    ScrollableTabRow(
                        selectedTabIndex = selectedCategoryIndex,
                        containerColor = SurfaceDark,
                        contentColor = TextPrimary,
                        edgePadding = 0.dp
                    ) {
                        emojiCategories.forEachIndexed { idx, pair ->
                            Tab(
                                selected = selectedCategoryIndex == idx,
                                onClick = { selectedCategoryIndex = idx },
                                text = {
                                    Text(
                                        text = pair.first,
                                        fontSize = 11.sp,
                                        color = if (selectedCategoryIndex == idx) EmeraldLight else TextSecondary
                                    )
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    emojiCategories[selectedCategoryIndex].second
                }

                // Grilla de emojis
                if (isSearching && activeEmojiList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("No se encontraron emojis para '$emojiSearchQuery'", "No emojis found for '$emojiSearchQuery'"),
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeEmojiList.forEach { emoji ->
                            val isSelected = selectedEmojis.contains(emoji)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.3f) else CardDark)
                                    .clickable {
                                        if (isSelected) {
                                            selectedEmojis = selectedEmojis.filterNot { it == emoji }
                                        } else if (selectedEmojis.size < 3) {
                                            selectedEmojis = selectedEmojis + emoji
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        selectedEmojis,
                        accessibilityText.trim().take(125)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(
                    text = tr("Guardar", "Save"),
                    color = SurfaceDark,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = tr("Cancelar", "Cancel"), color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}
