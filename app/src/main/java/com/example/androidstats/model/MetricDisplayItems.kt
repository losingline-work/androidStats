package com.example.androidstats.model

sealed interface MetricDisplayItem {
    data class Single(val type: MetricType) : MetricDisplayItem
    data object Network : MetricDisplayItem
}

object MetricDisplayItems {
    val all: List<MetricDisplayItem> = listOf(
        MetricDisplayItem.Single(MetricType.CPU),
        MetricDisplayItem.Single(MetricType.MEMORY),
        MetricDisplayItem.Single(MetricType.BATTERY_TEMP),
        MetricDisplayItem.Network,
        MetricDisplayItem.Single(MetricType.STORAGE),
        MetricDisplayItem.Single(MetricType.GPU),
        MetricDisplayItem.Single(MetricType.SCREEN_REFRESH_RATE)
    )

    fun fromMetricTypes(types: List<MetricType>): List<MetricDisplayItem> {
        val result = mutableListOf<MetricDisplayItem>()
        types.forEach { type ->
            val item = when (type) {
                MetricType.NETWORK_DOWN, MetricType.NETWORK_UP -> MetricDisplayItem.Network
                else -> MetricDisplayItem.Single(type)
            }
            if (item !in result) {
                result += item
            }
        }
        return result
    }
}
