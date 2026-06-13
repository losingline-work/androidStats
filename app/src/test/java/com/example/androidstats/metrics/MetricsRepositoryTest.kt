package com.example.androidstats.metrics

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricType
import com.example.androidstats.model.UnavailableReason
import com.example.androidstats.settings.AppSettings
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class MetricsRepositoryTest {
    @Test
    fun onlyReadsEnabledMetrics() {
        val fakeSources = RecordingSources()
        val enabledMetrics = listOf(
            MetricType.MEMORY,
            MetricType.CPU,
            MetricType.NETWORK_UP,
            MetricType.SCREEN_REFRESH_RATE
        )
        val repository = MetricsRepository(
            sources = fakeSources.sources,
            clockMillis = { 1234L }
        )

        val snapshot = repository.snapshot(
            AppSettings(enabledMetrics = enabledMetrics)
        )

        assertEquals(1234L, snapshot.sampledAtMillis)
        assertEquals(enabledMetrics, snapshot.readings.keys.toList())
        assertEquals(MetricReading.Available(25.0, "%"), snapshot.readings[MetricType.CPU])
        assertEquals(MetricReading.Available(512.0, "bytes"), snapshot.readings[MetricType.MEMORY])
        assertEquals(
            MetricReading.Available(2.0, "bytes_per_second"),
            snapshot.readings[MetricType.NETWORK_UP]
        )
        assertEquals(
            MetricReading.Available(120.0, "hertz"),
            snapshot.readings[MetricType.SCREEN_REFRESH_RATE]
        )
        assertFalse(snapshot.readings.containsKey(MetricType.GPU))
        assertEquals(1, fakeSources.memoryReads)
        assertEquals(1, fakeSources.cpuReads)
        assertEquals(1, fakeSources.networkUpReads)
        assertEquals(0, fakeSources.batteryReads)
        assertEquals(0, fakeSources.networkDownReads)
        assertEquals(0, fakeSources.storageReads)
        assertEquals(0, fakeSources.gpuReads)
        assertEquals(1, fakeSources.screenRefreshRateReads)
    }

    @Test
    fun sourceFailureIsReportedForSingleMetric() {
        val fakeSources = RecordingSources(cpuThrows = true)
        val repository = MetricsRepository(
            sources = fakeSources.sources,
            clockMillis = { 1234L }
        )

        val snapshot = repository.snapshot(
            AppSettings(enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY))
        )

        val cpuReading = snapshot.readings[MetricType.CPU]
        assertTrue(cpuReading is MetricReading.Unavailable)
        assertTrue(
            (cpuReading as MetricReading.Unavailable).reason is UnavailableReason.ReadFailed
        )
        assertEquals(MetricReading.Available(512.0, "bytes"), snapshot.readings[MetricType.MEMORY])
    }

    @Test
    fun sourceFatalErrorIsRethrown() {
        val fatal = OutOfMemoryError("fatal cpu read")
        val fakeSources = RecordingSources(cpuFailure = fatal)
        val repository = MetricsRepository(
            sources = fakeSources.sources,
            clockMillis = { 1234L }
        )

        try {
            repository.snapshot(AppSettings(enabledMetrics = listOf(MetricType.CPU)))
            fail("fatal errors should be rethrown")
        } catch (error: OutOfMemoryError) {
            assertSame(fatal, error)
        }
    }

    private class RecordingSources {
        constructor(cpuThrows: Boolean = false, cpuFailure: Throwable? = null) {
            this.cpuThrows = cpuThrows
            this.cpuFailure = cpuFailure
        }

        private val cpuThrows: Boolean
        private val cpuFailure: Throwable?
        var cpuReads = 0
        var memoryReads = 0
        var batteryReads = 0
        var networkDownReads = 0
        var networkUpReads = 0
        var storageReads = 0
        var gpuReads = 0
        var screenRefreshRateReads = 0

        val sources = MetricSources(
            cpu = object : CpuMetricSource {
                override fun readCpuPercent(): MetricReading {
                    cpuReads++
                    cpuFailure?.let { throw it }
                    if (cpuThrows) error("CPU read failed")
                    return MetricReading.Available(25.0, "%")
                }
            },
            memory = object : MemoryMetricSource {
                override fun readUsedMemoryBytes(): MetricReading {
                    memoryReads++
                    return MetricReading.Available(512.0, "bytes")
                }
            },
            battery = object : BatteryMetricSource {
                override fun readBatteryTemperatureCelsius(): MetricReading {
                    batteryReads++
                    error("BATTERY_TEMP should not be read")
                }
            },
            network = object : NetworkMetricSource {
                override fun readDownBytesPerSecond(): MetricReading {
                    networkDownReads++
                    error("NETWORK_DOWN should not be read")
                }

                override fun readUpBytesPerSecond(): MetricReading {
                    networkUpReads++
                    return MetricReading.Available(2.0, "bytes_per_second")
                }
            },
            storage = object : StorageMetricSource {
                override fun readUsedStorageBytes(): MetricReading {
                    storageReads++
                    error("STORAGE should not be read")
                }
            },
            gpu = object : GpuMetricSource {
                override fun readGpuUsagePercent(): MetricReading {
                    gpuReads++
                    error("GPU should not be read")
                }
            },
            screenRefreshRate = object : ScreenRefreshRateMetricSource {
                override fun readRefreshRateHertz(): MetricReading {
                    screenRefreshRateReads++
                    return MetricReading.Available(120.0, "hertz")
                }
            }
        )
    }
}
