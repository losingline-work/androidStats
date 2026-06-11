package com.example.androidstats.metrics.advanced

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class SysfsGpuProviderTest {
    @Test
    fun readsGpuBusyPercentWhenNodesExist() {
        val root = Files.createTempDirectory("gpu")
        Files.write(root.resolve("gpu_busy_percentage"), "37\n".toByteArray())

        val provider = SysfsGpuProvider(listOf(root))

        assertEquals(
            MetricReading.Available(37.0, "%", MetricSourceKind.DeviceNode),
            provider.readGpuUsagePercent()
        )
    }

    @Test
    fun returnsUnavailableWhenNodesAreMissing() {
        val provider = SysfsGpuProvider(emptyList())

        assertTrue(provider.readGpuUsagePercent() is MetricReading.Unavailable)
    }
}
