package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading

interface CpuMetricSource {
    fun readCpuPercent(): MetricReading
}

interface MemoryMetricSource {
    fun readUsedMemoryBytes(): MetricReading
}

interface BatteryMetricSource {
    fun readBatteryTemperatureCelsius(): MetricReading
}

interface NetworkMetricSource {
    fun readDownBytesPerSecond(): MetricReading
    fun readUpBytesPerSecond(): MetricReading
}

interface StorageMetricSource {
    fun readUsedStorageBytes(): MetricReading
}

interface GpuMetricSource {
    fun readGpuUsagePercent(): MetricReading
}

interface ScreenRefreshRateMetricSource {
    fun readRefreshRateHertz(): MetricReading
}

data class MetricSources(
    val cpu: CpuMetricSource,
    val memory: MemoryMetricSource,
    val battery: BatteryMetricSource,
    val network: NetworkMetricSource,
    val storage: StorageMetricSource,
    val gpu: GpuMetricSource,
    val screenRefreshRate: ScreenRefreshRateMetricSource
)
