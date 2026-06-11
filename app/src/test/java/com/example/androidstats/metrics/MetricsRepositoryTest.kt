package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MetricsRepositoryTest {
    @Test
    fun onlyReadsEnabledMetrics() {
        val repository = MetricsRepository(
            sources = fakeSources(),
            clockMillis = { 1234L }
        )

        val snapshot = repository.snapshot(
            AppSettings(enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY))
        )

        assertEquals(1234L, snapshot.sampledAtMillis)
        assertEquals(MetricReading.Available(25.0, "%"), snapshot.readings[MetricType.CPU])
        assertEquals(MetricReading.Available(512.0, "bytes"), snapshot.readings[MetricType.MEMORY])
        assertFalse(snapshot.readings.containsKey(MetricType.GPU))
    }

    private fun fakeSources(): MetricSources {
        return MetricSources(
            cpu = object : CpuMetricSource {
                override fun readCpuPercent() = MetricReading.Available(25.0, "%")
            },
            memory = object : MemoryMetricSource {
                override fun readUsedMemoryBytes() = MetricReading.Available(512.0, "bytes")
            },
            battery = object : BatteryMetricSource {
                override fun readBatteryTemperatureCelsius() = MetricReading.Available(36.0, "celsius")
            },
            network = object : NetworkMetricSource {
                override fun readDownBytesPerSecond() = MetricReading.Available(1.0, "bytes_per_second")
                override fun readUpBytesPerSecond() = MetricReading.Available(2.0, "bytes_per_second")
            },
            storage = object : StorageMetricSource {
                override fun readUsedStorageBytes() = MetricReading.Available(3.0, "bytes")
            },
            gpu = object : GpuMetricSource {
                override fun readGpuUsagePercent() = MetricReading.Available(4.0, "%")
            }
        )
    }
}
