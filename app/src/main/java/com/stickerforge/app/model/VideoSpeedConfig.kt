package com.stickerforge.app.model

enum class VideoDurationMode {
    TRUNCATE_AT_MAX, // 1.0x normal, corta a 9.6s
    FIT_FULL_VIDEO,  // Ajusta velocidad dinamicamente hasta 3.0x
    CUSTOM_SPEED     // Velocidad fija definida por el usuario
}

data class VideoSpeedConfig(
    val mode: VideoDurationMode = VideoDurationMode.TRUNCATE_AT_MAX,
    val speedMultiplier: Float = 1.0f // Entre 1.0f y 3.0f
) {
    fun calculateEffectiveMultiplier(totalDurationMs: Long): Float {
        return when (mode) {
            VideoDurationMode.TRUNCATE_AT_MAX -> 1.0f
            VideoDurationMode.CUSTOM_SPEED -> speedMultiplier.coerceIn(1.0f, 3.0f)
            VideoDurationMode.FIT_FULL_VIDEO -> {
                if (totalDurationMs <= 9600L) {
                    1.0f
                } else {
                    (totalDurationMs.toFloat() / 9600f).coerceIn(1.0f, 3.0f)
                }
            }
        }
    }
}
