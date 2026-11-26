package com.stickerforge.app.model

enum class PackSortOption(val label: String, val shortLabel: String) {
    CREATED_DESC("Creacion (mas reciente)", "Recientes"),
    CREATED_ASC("Creacion (mas antiguo)", "Antiguos"),
    UPDATED_DESC("Modificacion (mas reciente)", "Modificados"),
    UPDATED_ASC("Modificacion (mas antiguo)", "Menos recientes"),
    NAME_ASC("Nombre (A - Z)", "A - Z"),
    NAME_DESC("Nombre (Z - A)", "Z - A")
}

fun List<StickerPack>.sortedByOption(option: PackSortOption): List<StickerPack> {
    return when (option) {
        PackSortOption.NAME_ASC -> sortedBy { it.name.lowercase() }
        PackSortOption.NAME_DESC -> sortedByDescending { it.name.lowercase() }
        PackSortOption.CREATED_DESC -> sortedWith(
            compareByDescending<StickerPack> { it.createdAt }.thenBy { it.name.lowercase() }
        )
        PackSortOption.CREATED_ASC -> sortedWith(
            compareBy<StickerPack> { it.createdAt }.thenBy { it.name.lowercase() }
        )
        PackSortOption.UPDATED_DESC -> sortedWith(
            compareByDescending<StickerPack> { it.updatedAt }.thenBy { it.name.lowercase() }
        )
        PackSortOption.UPDATED_ASC -> sortedWith(
            compareBy<StickerPack> { it.updatedAt }.thenBy { it.name.lowercase() }
        )
    }
}
