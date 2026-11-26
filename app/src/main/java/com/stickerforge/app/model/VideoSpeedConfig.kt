package com.stickerforge.app.model

enum class VideoDurationMode {
    TRUNCATE_AT_MAX, // 1.0x normal, corta al maximo del pack (<= 9.6s)
    FIT_FULL_VIDEO,  // Ajusta velocidad dinamicamente hasta 3.0x
    CUSTOM_SPEED     // Velocidad fija definida por el usuario (0.5x a 3.0x)
}

data class VideoSpeedConfig(
    val mode: VideoDurationMode = VideoDurationMode.TRUNCATE_AT_MAX,
    val speedMultiplier: Float = 1.0f, // Entre 0.5f y 3.0f
    val targetDurationMs: Long? = null // Duracion maxima deseada del sticker resultante (<= maxDurationMs del pack)
) {
    fun effectiveMaxOutputMs(packMaxDurationMs: Long = MAX_WHATSAPP_DURATION_MS): Long {
        val clampedPackMax = packMaxDurationMs.coerceIn(1000L, MAX_WHATSAPP_DURATION_MS)
        return (targetDurationMs ?: clampedPackMax).coerceIn(MIN_DURATION_MS, clampedPackMax)
    }

    fun calculateEffectiveMultiplier(
        totalDurationMs: Long,
        packMaxDurationMs: Long = MAX_WHATSAPP_DURATION_MS
    ): Float {
        val maxOutMs = effectiveMaxOutputMs(packMaxDurationMs)
        return when (mode) {
            VideoDurationMode.TRUNCATE_AT_MAX -> 1.0f
            VideoDurationMode.CUSTOM_SPEED -> speedMultiplier.coerceIn(MIN_SPEED, MAX_SPEED)
            VideoDurationMode.FIT_FULL_VIDEO -> {
                if (totalDurationMs <= maxOutMs) {
                    1.0f
                } else {
                    (totalDurationMs.toFloat() / maxOutMs.toFloat()).coerceIn(1.0f, MAX_SPEED)
                }
            }
        }
    }

    fun sourceDurationSecondsFor(packMaxDurationMs: Long = MAX_WHATSAPP_DURATION_MS): Float {
        val outSec = effectiveMaxOutputMs(packMaxDurationMs) / 1000f
        val mult = when (mode) {
            VideoDurationMode.TRUNCATE_AT_MAX -> 1.0f
            VideoDurationMode.CUSTOM_SPEED -> speedMultiplier.coerceIn(MIN_SPEED, MAX_SPEED)
            VideoDurationMode.FIT_FULL_VIDEO -> MAX_SPEED
        }
        return outSec * mult
    }

    companion object {
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 3.0f
        const val MIN_DURATION_MS = 500L
        const val MAX_WHATSAPP_DURATION_MS = 9600L
    }
}
