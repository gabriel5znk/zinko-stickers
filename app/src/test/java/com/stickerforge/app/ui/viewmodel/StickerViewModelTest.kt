package com.stickerforge.app.ui.viewmodel

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import java.io.File

@RunWith(MockitoJUnitRunner::class)
class StickerViewModelTest {

    @Mock
    lateinit var mockUri: Uri

    @Mock
    lateinit var mockFile: File

    private lateinit var viewModel: StickerViewModel

    @Before
    fun setUp() {
        viewModel = StickerViewModel()
    }

    @Test
    fun testInitialState() {
        val state = viewModel.uiState.value
        assertEquals(CurrentScreen.PACKS_LIST, state.currentScreen)
        assertEquals(1, state.packs.size)
        assertFalse("El pack inicial debe ser estatico por defecto", state.packs.first().isAnimated)
    }

    @Test
    fun testCreateNewPackDebounce() {
        val createdFirst = viewModel.createNewPack("Pack Alpha", isAnimated = false)
        assertTrue("La primera creacion debe ser exitosa", createdFirst)

        // Intento inmediato de creacion (simulando spam de clics)
        val createdSpam = viewModel.createNewPack("Pack Spam", isAnimated = false)
        assertFalse("El spam inmediato debe ser bloqueado por debounce", createdSpam)
    }

    @Test
    fun testPackTypeDistinction() {
        viewModel.createNewPack("Pack Estatico", isAnimated = false)
        Thread.sleep(450)
        viewModel.createNewPack("Pack Animado", isAnimated = true)

        val state = viewModel.uiState.value
        val animatedPacks = state.packs.filter { it.isAnimated }
        val staticPacks = state.packs.filter { !it.isAnimated }

        assertEquals(1, animatedPacks.size)
        assertEquals("Pack Animado", animatedPacks.first().name)
        assertTrue(animatedPacks.first().isAnimated)

        assertTrue(staticPacks.any { it.name == "Pack Estatico" && !it.isAnimated })
    }

    @Test
    fun testPackFilterAndSearch() {
        viewModel.createNewPack("Gatitos Tiernos", isAnimated = false)
        Thread.sleep(450)
        viewModel.createNewPack("Perritos Animados", isAnimated = true)

        // Filtro por tipo
        viewModel.setFilter(PackFilter.STATIC)
        var filtered = viewModel.uiState.value.filteredPacks
        assertTrue(filtered.all { !it.isAnimated })

        viewModel.setFilter(PackFilter.ANIMATED)
        filtered = viewModel.uiState.value.filteredPacks
        assertTrue(filtered.all { it.isAnimated })

        // Filtro no exportados (pendientes)
        viewModel.setFilter(PackFilter.NOT_EXPORTED)
        filtered = viewModel.uiState.value.filteredPacks
        assertTrue(filtered.all { !it.isExportedToWhatsApp })

        // Filtro con busqueda
        viewModel.setFilter(PackFilter.ALL)
        viewModel.setSearchQuery("Gatitos")
        filtered = viewModel.uiState.value.filteredPacks
        assertEquals(1, filtered.size)
        assertEquals("Gatitos Tiernos", filtered.first().name)
    }

    @Test
    fun testDeletePack() {
        viewModel.createNewPack("Pack Para Borrar", isAnimated = false)
        val packId = viewModel.uiState.value.activePack.id

        viewModel.deletePack(packId)
        val exists = viewModel.uiState.value.packs.any { it.id == packId }
        assertFalse("El pack debe haberse eliminado", exists)
    }

    @Test
    fun testPackPublisherCustomization() {
        viewModel.createNewPack("Pack Personalizado", publisher = "Artista Zinko", isAnimated = false)
        val pack = viewModel.uiState.value.activePack
        assertEquals("Pack Personalizado", pack.name)
        assertEquals("Artista Zinko", pack.publisher)

        viewModel.updatePackDetails(pack.id, "Pack Renombrado", "Nuevo Artista")
        val updatedPack = viewModel.uiState.value.activePack
        assertEquals("Pack Renombrado", updatedPack.name)
        assertEquals("Nuevo Artista", updatedPack.publisher)
    }

    @Test
    fun testUpdateDialogVisibilityControls() {
        assertFalse(viewModel.uiState.value.isUpdateDialogVisible)
        viewModel.showUpdateDialog()
        // Como availableUpdate es null inicialmente, isUpdateDialogVisible sigue false
        assertFalse(viewModel.uiState.value.isUpdateDialogVisible)

        viewModel.dismissUpdateDialog()
        assertFalse(viewModel.uiState.value.isUpdateDialogVisible)
    }

    @Test
    fun testDismissUpdateMessages() {
        viewModel.dismissUpdateStatusMessage()
        val state = viewModel.uiState.value
        assertEquals(null, state.updateStatusMessage)
        assertEquals(null, state.updateErrorMessage)
    }

    @Test
    fun testMoveStickerSuccess() {
        viewModel.createNewPack("Origen", isAnimated = false)
        val fromPackId = viewModel.uiState.value.activePack.id
        Thread.sleep(450)
        viewModel.createNewPack("Destino", isAnimated = false)
        val toPackId = viewModel.uiState.value.activePack.id

        val fakeSticker = com.stickerforge.app.model.PackStickerItem(
            id = "test-sticker-1",
            sourceUri = mockUri,
            processedSticker = com.stickerforge.app.model.ProcessedSticker(
                file = mockFile,
                uri = mockUri,
                sizeBytes = 1024L
            ),
            isAnimated = false,
            name = "Sticker Movible"
        )

        // Simular que el pack de origen tiene el sticker
        val currentState = viewModel.uiState.value
        val fromPackWithSticker = currentState.packs.first { it.id == fromPackId }.copy(
            stickers = listOf(fakeSticker)
        )
        val packsUpdated = currentState.packs.map { if (it.id == fromPackId) fromPackWithSticker else it }
        // Actualizamos estado interno para la prueba
        val field = StickerViewModel::class.java.getDeclaredField("_uiState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(viewModel) as kotlinx.coroutines.flow.MutableStateFlow<StickerUiState>
        stateFlow.value = currentState.copy(packs = packsUpdated)

        var successDestination = ""
        val result = viewModel.moveStickerToPack(
            sticker = fakeSticker,
            fromPackId = fromPackId,
            toPackId = toPackId,
            onSuccess = { successDestination = it }
        )

        assertTrue("El movimiento debe ser exitoso", result)
        assertEquals("Destino", successDestination)

        val updatedPacks = viewModel.uiState.value.packs
        val updatedFrom = updatedPacks.first { it.id == fromPackId }
        val updatedTo = updatedPacks.first { it.id == toPackId }

        assertFalse("El sticker ya no debe estar en el paquete origen", updatedFrom.stickers.any { it.id == "test-sticker-1" })
        assertTrue("El sticker debe estar en el paquete destino", updatedTo.stickers.any { it.id == "test-sticker-1" })
    }

    @Test
    fun testMoveStickerIncompatibleFormatRejected() {
        viewModel.createNewPack("Origen Estatico", isAnimated = false)
        val fromPackId = viewModel.uiState.value.activePack.id
        Thread.sleep(450)
        viewModel.createNewPack("Destino Animado", isAnimated = true)
        val toPackId = viewModel.uiState.value.activePack.id

        val staticSticker = com.stickerforge.app.model.PackStickerItem(
            id = "static-1",
            sourceUri = mockUri,
            processedSticker = com.stickerforge.app.model.ProcessedSticker(
                file = mockFile,
                uri = mockUri,
                sizeBytes = 1024L
            ),
            isAnimated = false
        )

        var errorMessage = ""
        val result = viewModel.moveStickerToPack(
            sticker = staticSticker,
            fromPackId = fromPackId,
            toPackId = toPackId,
            onError = { errorMessage = it }
        )

        assertFalse("No se debe permitir mover sticker estatico a pack animado", result)
        assertTrue("Debe informar la incompatibilidad", errorMessage.contains("animado") || errorMessage.contains("estatico"))
    }
}
