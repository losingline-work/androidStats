package com.example.androidstats.settings

import com.example.androidstats.model.MetricType
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun roundTripsSettings() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.NETWORK_DOWN),
            capsuleMetrics = listOf(MetricType.CPU, MetricType.MEMORY),
            refreshMillis = 2_000L,
            overlayX = 24,
            overlayY = 48,
            advancedModeEnabled = true,
            opacityPercent = 82
        )

        val encoded = SettingsCodec.encode(settings)
        val decoded = SettingsCodec.decode(encoded)

        assertEquals(settings, decoded)
    }
}
