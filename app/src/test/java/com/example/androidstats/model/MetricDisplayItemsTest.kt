package com.example.androidstats.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MetricDisplayItemsTest {
    @Test
    fun combinesNetworkDownAndUpIntoOneDisplayItem() {
        val items = MetricDisplayItems.fromMetricTypes(
            listOf(
                MetricType.CPU,
                MetricType.NETWORK_DOWN,
                MetricType.NETWORK_UP,
                MetricType.MEMORY
            )
        )

        assertEquals(
            listOf(
                MetricDisplayItem.Single(MetricType.CPU),
                MetricDisplayItem.Network,
                MetricDisplayItem.Single(MetricType.MEMORY)
            ),
            items
        )
    }

    @Test
    fun usesFirstNetworkPositionWhenOnlyUploadAppearsFirst() {
        val items = MetricDisplayItems.fromMetricTypes(
            listOf(MetricType.NETWORK_UP, MetricType.CPU, MetricType.NETWORK_DOWN)
        )

        assertEquals(
            listOf(MetricDisplayItem.Network, MetricDisplayItem.Single(MetricType.CPU)),
            items
        )
    }

    @Test
    fun includesScreenRefreshRateAsSingleMetric() {
        val items = MetricDisplayItems.fromMetricTypes(
            listOf(MetricType.CPU, MetricType.SCREEN_REFRESH_RATE)
        )

        assertEquals(
            listOf(
                MetricDisplayItem.Single(MetricType.CPU),
                MetricDisplayItem.Single(MetricType.SCREEN_REFRESH_RATE)
            ),
            items
        )
    }
}
