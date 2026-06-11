package com.example.androidstats.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MetricFormatterTest {
    @Test
    fun formatsPercentBytesTemperatureAndSpeed() {
        assertEquals("42%", MetricFormatter.format(MetricType.CPU, MetricReading.Available(42.4, "%")))
        assertEquals("1.5 GB", MetricFormatter.format(MetricType.MEMORY, MetricReading.Available(1_610_612_736.0, "bytes")))
        assertEquals("36.5 C", MetricFormatter.format(MetricType.BATTERY_TEMP, MetricReading.Available(36.5, "celsius")))
        assertEquals("128 KB/s", MetricFormatter.format(MetricType.NETWORK_DOWN, MetricReading.Available(131_072.0, "bytes_per_second")))
    }

    @Test
    fun formatsUnavailableReason() {
        val reading = MetricReading.Unavailable(UnavailableReason.PermissionMissing)

        assertEquals("Unavailable: permission missing", MetricFormatter.format(MetricType.GPU, reading))
    }
}
