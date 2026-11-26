package com.stickerforge.app.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoSpeedConfigTest {

    @Test
    fun testDefaultSpeedConfigIsTruncateAtMaxWith1x() {
        val config = VideoSpeedConfig()
        assertEquals(VideoDurationMode.TRUNCATE_AT_MAX, config.mode)
        assertEquals(1.0f, config.speedMultiplier, 0.001f)
        assertEquals(1.0f, config.calculateEffectiveMultiplier(20000L), 0.001f)
    }

    @Test
    fun testCustomSpeedRespectsMultiplierAndClamps() {
        val config2x = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 2.0f)
        assertEquals(2.0f, config2x.calculateEffectiveMultiplier(15000L), 0.001f)

        val config15x = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 1.5f)
        assertEquals(1.5f, config15x.calculateEffectiveMultiplier(5000L), 0.001f)

        val configOverMax = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 5.0f)
        assertEquals(3.0f, configOverMax.calculateEffectiveMultiplier(10000L), 0.001f)

        val configSlowMo = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 0.5f)
        assertEquals(0.5f, configSlowMo.calculateEffectiveMultiplier(10000L), 0.001f)

        val configUnderMin = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 0.1f)
        assertEquals(0.5f, configUnderMin.calculateEffectiveMultiplier(10000L), 0.001f)
    }

    @Test
    fun testCustomPackMaxDurationAndSourceTimeConversion() {
        val configHalf = VideoSpeedConfig(VideoDurationMode.CUSTOM_SPEED, 0.5f)
        assertEquals(4.8f, configHalf.sourceDurationSecondsFor(9600L), 0.01f)

        val configDoubleShort = VideoSpeedConfig(
            mode = VideoDurationMode.CUSTOM_SPEED,
            speedMultiplier = 2.0f,
            targetDurationMs = 3000L
        )
        assertEquals(3000L, configDoubleShort.effectiveMaxOutputMs(5000L))
        assertEquals(6.0f, configDoubleShort.sourceDurationSecondsFor(5000L), 0.01f)

        val configFitCustomPack = VideoSpeedConfig(VideoDurationMode.FIT_FULL_VIDEO)
        assertEquals(2.0f, configFitCustomPack.calculateEffectiveMultiplier(10000L, 5000L), 0.001f)
    }

    @Test
    fun testFitFullVideoCalculatesProportionalAcceleration() {
        val configFit = VideoSpeedConfig(VideoDurationMode.FIT_FULL_VIDEO)

        // Video menor a 9.6s permanece en 1.0x
        assertEquals(1.0f, configFit.calculateEffectiveMultiplier(5000L), 0.001f)
        assertEquals(1.0f, configFit.calculateEffectiveMultiplier(9600L), 0.001f)

        // Video de 19.2s se acelera a 2.0x
        assertEquals(2.0f, configFit.calculateEffectiveMultiplier(19200L), 0.001f)

        // Video de 14.4s se acelera a 1.5x
        assertEquals(1.5f, configFit.calculateEffectiveMultiplier(14400L), 0.001f)

        // Video muy largo (ej. 60s) se acota al limite maximo de 3.0x
        assertEquals(3.0f, configFit.calculateEffectiveMultiplier(60000L), 0.001f)
    }
}
