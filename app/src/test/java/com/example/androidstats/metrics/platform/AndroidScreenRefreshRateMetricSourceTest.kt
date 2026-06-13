package com.example.androidstats.metrics.platform

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidScreenRefreshRateMetricSourceTest {
    @Test
    fun readsRefreshRateFromProvider() {
        val source = AndroidScreenRefreshRateMetricSource(refreshRateProvider = { 120f })

        assertEquals(
            MetricReading.Available(120.0, "hertz"),
            source.readRefreshRateHertz()
        )
    }

    @Test
    fun reportsSourceMissingForInvalidRefreshRate() {
        val source = AndroidScreenRefreshRateMetricSource(refreshRateProvider = { 0f })

        assertEquals(
            MetricReading.Unavailable(UnavailableReason.SourceMissing),
            source.readRefreshRateHertz()
        )
    }
}
