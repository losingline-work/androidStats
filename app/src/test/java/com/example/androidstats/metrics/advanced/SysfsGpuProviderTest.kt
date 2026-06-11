package com.example.androidstats.metrics.advanced

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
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

        assertEquals(
            MetricReading.Unavailable(UnavailableReason.SourceMissing),
            provider.readGpuUsagePercent()
        )
    }

    @Test
    fun returnsReadFailedForInvalidGpuBusyPercentValues() {
        listOf("NaN", "Infinity", "-1", "100.1").forEach { value ->
            val root = Files.createTempDirectory("gpu")
            Files.write(root.resolve("gpu_busy_percentage"), value.toByteArray())

            val reading = SysfsGpuProvider(listOf(root)).readGpuUsagePercent()

            assertTrue("$value should be unavailable", reading is MetricReading.Unavailable)
            assertTrue(
                "$value should fail as ReadFailed",
                (reading as MetricReading.Unavailable).reason is UnavailableReason.ReadFailed
            )
        }
    }

    @Test
    fun fallsBackToNextCandidateWhenFirstExistingNodeIsInvalid() {
        val invalidRoot = Files.createTempDirectory("gpu-invalid")
        val validRoot = Files.createTempDirectory("gpu-valid")
        Files.write(invalidRoot.resolve("gpu_busy_percentage"), "NaN".toByteArray())
        Files.write(validRoot.resolve("gpu_busy_percentage"), "42".toByteArray())

        val provider = SysfsGpuProvider(listOf(invalidRoot, validRoot))

        assertEquals(
            MetricReading.Available(42.0, "%", MetricSourceKind.DeviceNode),
            provider.readGpuUsagePercent()
        )
    }
}
