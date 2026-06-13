package com.example.androidstats.model

import com.example.androidstats.R
import org.junit.Assert.assertEquals
import org.junit.Test

class MetricTextTest {
    @Test
    fun mapsMetricsToStringResources() {
        assertEquals(R.string.metric_cpu, MetricText.labelRes(MetricType.CPU))
        assertEquals(R.string.metric_memory, MetricText.labelRes(MetricType.MEMORY))
        assertEquals(R.string.metric_battery, MetricText.labelRes(MetricType.BATTERY_TEMP))
        assertEquals(R.string.metric_network_down, MetricText.labelRes(MetricType.NETWORK_DOWN))
        assertEquals(R.string.metric_network_up, MetricText.labelRes(MetricType.NETWORK_UP))
        assertEquals(R.string.metric_storage, MetricText.labelRes(MetricType.STORAGE))
        assertEquals(R.string.metric_gpu, MetricText.labelRes(MetricType.GPU))
        assertEquals(R.string.metric_screen_refresh_rate, MetricText.labelRes(MetricType.SCREEN_REFRESH_RATE))
    }

    @Test
    fun mapsDisplayItemsToStringResources() {
        assertEquals(R.string.metric_cpu, MetricText.labelRes(MetricDisplayItem.Single(MetricType.CPU)))
        assertEquals(R.string.metric_network, MetricText.labelRes(MetricDisplayItem.Network))
    }

    @Test
    fun mapsUnavailableReasonsToStringResources() {
        assertEquals(R.string.unavailable_permission_missing, MetricText.reasonRes(UnavailableReason.PermissionMissing))
        assertEquals(R.string.unavailable_not_supported, MetricText.reasonRes(UnavailableReason.NotSupported))
        assertEquals(R.string.unavailable_source_missing, MetricText.reasonRes(UnavailableReason.SourceMissing))
    }
}
