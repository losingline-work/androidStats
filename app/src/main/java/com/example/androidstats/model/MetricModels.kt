package com.example.androidstats.model

enum class MetricType(val label: String) {
    CPU("CPU"),
    MEMORY("Memory"),
    BATTERY_TEMP("Battery"),
    NETWORK_DOWN("Down"),
    NETWORK_UP("Up"),
    STORAGE("Storage"),
    GPU("GPU"),
    SCREEN_REFRESH_RATE("Refresh rate")
}

enum class MetricSourceKind {
    Normal,
    Root,
    ShellBridge,
    DeviceNode
}

sealed interface UnavailableReason {
    data object PermissionMissing : UnavailableReason
    data object NotSupported : UnavailableReason
    data object SourceMissing : UnavailableReason
    data class ReadFailed(val message: String) : UnavailableReason
}

sealed interface MetricReading {
    data class Available(
        val value: Double,
        val unit: String,
        val source: MetricSourceKind = MetricSourceKind.Normal
    ) : MetricReading

    data class Unavailable(
        val reason: UnavailableReason
    ) : MetricReading
}

data class MetricSnapshot(
    val readings: Map<MetricType, MetricReading>,
    val sampledAtMillis: Long
)
