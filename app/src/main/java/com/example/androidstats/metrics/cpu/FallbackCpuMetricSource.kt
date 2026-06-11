package com.example.androidstats.metrics.cpu

import com.example.androidstats.metrics.CpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason

class FallbackCpuMetricSource(
    private val primary: CpuMetricSource,
    private val fallback: CpuMetricSource
) : CpuMetricSource {
    override fun readCpuPercent(): MetricReading {
        val primaryReading = primary.readCpuPercent()
        if (primaryReading !is MetricReading.Unavailable) {
            return primaryReading
        }
        if (primaryReading.reason == UnavailableReason.SourceMissing) {
            return primaryReading
        }

        val fallbackReading = fallback.readCpuPercent()
        if (fallbackReading is MetricReading.Available) {
            return fallbackReading
        }
        fallbackReading as MetricReading.Unavailable
        return if (fallbackReading.reason == UnavailableReason.SourceMissing) {
            fallbackReading
        } else {
            MetricReading.Unavailable(UnavailableReason.NotSupported)
        }
    }
}
