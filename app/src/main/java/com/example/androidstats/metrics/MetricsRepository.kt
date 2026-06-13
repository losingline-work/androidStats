package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricType
import com.example.androidstats.model.UnavailableReason
import com.example.androidstats.settings.AppSettings

class MetricsRepository(
    private val sources: MetricSources,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    fun snapshot(settings: AppSettings): MetricSnapshot {
        val readings = linkedMapOf<MetricType, MetricReading>()
        settings.enabledMetrics.forEach { type ->
            readings[type] = read(type)
        }
        return MetricSnapshot(
            readings = readings,
            sampledAtMillis = clockMillis()
        )
    }

    private fun read(type: MetricType): MetricReading {
        return try {
            when (type) {
                MetricType.CPU -> sources.cpu.readCpuPercent()
                MetricType.MEMORY -> sources.memory.readUsedMemoryBytes()
                MetricType.BATTERY_TEMP -> sources.battery.readBatteryTemperatureCelsius()
                MetricType.NETWORK_DOWN -> sources.network.readDownBytesPerSecond()
                MetricType.NETWORK_UP -> sources.network.readUpBytesPerSecond()
                MetricType.STORAGE -> sources.storage.readUsedStorageBytes()
                MetricType.GPU -> sources.gpu.readGpuUsagePercent()
                MetricType.SCREEN_REFRESH_RATE -> sources.screenRefreshRate.readRefreshRateHertz()
            }
        } catch (exception: Exception) {
            MetricReading.Unavailable(
                UnavailableReason.ReadFailed(exception.message ?: exception::class.java.simpleName)
            )
        }
    }
}
