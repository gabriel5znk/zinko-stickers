package com.stickerforge.app.model

import com.stickerforge.app.util.tr

enum class PackSortOption(
    val label: String,
    val shortLabel: String,
    val labelEn: String,
    val shortLabelEn: String
) {
    CREATED_DESC("Creacion (mas reciente)", "Recientes", "Created (newest)", "Newest"),
    CREATED_ASC("Creacion (mas antiguo)", "Antiguos", "Created (oldest)", "Oldest"),
    UPDATED_DESC("Modificacion (mas reciente)", "Modificados", "Modified (newest)", "Updated"),
    UPDATED_ASC("Modificacion (mas antiguo)", "Menos recientes", "Modified (oldest)", "Least recent"),
    NAME_ASC("Nombre (A - Z)", "A - Z", "Name (A - Z)", "A - Z"),
    NAME_DESC("Nombre (Z - A)", "Z - A", "Name (Z - A)", "Z - A");

    fun displayLabel(): String = tr(label, labelEn)
    fun shortDisplayLabel(): String = tr(shortLabel, shortLabelEn)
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
