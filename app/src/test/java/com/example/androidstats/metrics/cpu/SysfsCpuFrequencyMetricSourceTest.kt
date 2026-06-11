package com.example.androidstats.metrics.cpu

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files

class SysfsCpuFrequencyMetricSourceTest {
    @Test
    fun readsAverageFrequencyRatioAsCpuPercent() {
        val root = Files.createTempDirectory("cpu-root")
        writeFrequency(root, "cpu0", current = 1_000, max = 2_000)
        writeFrequency(root, "cpu1", current = 1_500, max = 3_000)

        val source = SysfsCpuFrequencyMetricSource(root)

        assertEquals(
            MetricReading.Available(50.0, "%", MetricSourceKind.DeviceNode),
            source.readCpuPercent()
        )
    }

    @Test
    fun returnsSourceMissingWhenFrequencyNodesAreAbsent() {
        val root = Files.createTempDirectory("cpu-root")

        val source = SysfsCpuFrequencyMetricSource(root)

        assertEquals(
            MetricReading.Unavailable(UnavailableReason.SourceMissing),
            source.readCpuPercent()
        )
    }

    private fun writeFrequency(root: java.nio.file.Path, cpu: String, current: Int, max: Int) {
        val cpufreq = root.resolve(cpu).resolve("cpufreq")
        Files.createDirectories(cpufreq)
        Files.write(cpufreq.resolve("scaling_cur_freq"), current.toString().toByteArray())
        Files.write(cpufreq.resolve("cpuinfo_max_freq"), max.toString().toByteArray())
    }
}
