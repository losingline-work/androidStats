package com.example.androidstats.settings

import com.example.androidstats.model.MetricType

data class AppSettings(
    val enabledMetrics: List<MetricType> = listOf(
        MetricType.CPU,
        MetricType.MEMORY,
        MetricType.BATTERY_TEMP,
        MetricType.NETWORK_DOWN,
        MetricType.NETWORK_UP,
        MetricType.SCREEN_REFRESH_RATE
    ),
    val capsuleMetrics: List<MetricType> = listOf(
        MetricType.CPU,
        MetricType.MEMORY,
        MetricType.BATTERY_TEMP
    ),
    val refreshMillis: Long = 1_000L,
    val overlayX: Int = 32,
    val overlayY: Int = 160,
    val advancedModeEnabled: Boolean = false,
    val opacityPercent: Int = 92
)
