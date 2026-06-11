package com.example.androidstats.metrics.cpu

import com.example.androidstats.metrics.CpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Test

class FallbackCpuMetricSourceTest {
    @Test
    fun usesFallbackWhenPrimaryIsBlockedByPermissions() {
        val source = FallbackCpuMetricSource(
            primary = FixedCpuSource(MetricReading.Unavailable(UnavailableReason.PermissionMissing)),
            fallback = FixedCpuSource(MetricReading.Available(42.0, "%"))
        )

        assertEquals(MetricReading.Available(42.0, "%"), source.readCpuPercent())
    }

    @Test
    fun keepsInitialProcSampleUnavailableInsteadOfUsingFallback() {
        val source = FallbackCpuMetricSource(
            primary = FixedCpuSource(MetricReading.Unavailable(UnavailableReason.SourceMissing)),
            fallback = FixedCpuSource(MetricReading.Available(42.0, "%"))
        )

        assertEquals(
            MetricReading.Unavailable(UnavailableReason.SourceMissing),
            source.readCpuPercent()
        )
    }

    @Test
    fun reportsSourceMissingWhenFallbackNodesAreAbsent() {
        val source = FallbackCpuMetricSource(
            primary = FixedCpuSource(MetricReading.Unavailable(UnavailableReason.ReadFailed("Permission denied"))),
            fallback = FixedCpuSource(MetricReading.Unavailable(UnavailableReason.SourceMissing))
        )

        assertEquals(
            MetricReading.Unavailable(UnavailableReason.SourceMissing),
            source.readCpuPercent()
        )
    }

    private class FixedCpuSource(
        private val reading: MetricReading
    ) : CpuMetricSource {
        override fun readCpuPercent(): MetricReading = reading
    }
}
