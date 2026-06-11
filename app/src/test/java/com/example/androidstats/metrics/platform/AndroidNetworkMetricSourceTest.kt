package com.example.androidstats.metrics.platform

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidNetworkMetricSourceTest {
    @Test
    fun reusesCachedRateForConsecutiveDownAndUpReads() {
        var now = 0L
        var readCount = 0
        val samples = listOf(
            1_000L to 2_000L,
            3_000L to 5_000L,
            9_000L to 13_000L
        )
        val source = AndroidNetworkMetricSource(
            clockMillis = { now },
            totalBytesReader = {
                samples[readCount++]
            },
            minSamplingIntervalMillis = 250L
        )

        source.readDownBytesPerSecond()
        now = 1_000L

        val down = source.readDownBytesPerSecond()
        val up = source.readUpBytesPerSecond()

        assertAvailable(2_000.0, down)
        assertAvailable(3_000.0, up)
        assertEquals(2, readCount)
    }

    @Test
    fun returnsNotSupportedWithoutAdvancingPreviousSample() {
        var now = 0L
        var readCount = 0
        val samples = listOf(
            1_000L to 1_000L,
            UNSUPPORTED_BYTES to 2_000L,
            3_000L to 4_000L
        )
        val source = AndroidNetworkMetricSource(
            clockMillis = { now },
            totalBytesReader = {
                samples[readCount++]
            },
            minSamplingIntervalMillis = 250L
        )

        source.readDownBytesPerSecond()
        now = 1_000L

        assertEquals(MetricReading.Unavailable(UnavailableReason.NotSupported), source.readDownBytesPerSecond())
        assertEquals(MetricReading.Unavailable(UnavailableReason.NotSupported), source.readUpBytesPerSecond())
        assertEquals(2, readCount)

        now = 2_000L
        val down = source.readDownBytesPerSecond()
        val up = source.readUpBytesPerSecond()

        assertAvailable(1_000.0, down)
        assertAvailable(1_500.0, up)
        assertEquals(3, readCount)
    }

    private fun assertAvailable(expectedValue: Double, reading: MetricReading) {
        assertTrue(reading is MetricReading.Available)
        reading as MetricReading.Available
        assertEquals(expectedValue, reading.value, 0.01)
        assertEquals("bytes_per_second", reading.unit)
    }

    private companion object {
        const val UNSUPPORTED_BYTES = -1L
    }
}
