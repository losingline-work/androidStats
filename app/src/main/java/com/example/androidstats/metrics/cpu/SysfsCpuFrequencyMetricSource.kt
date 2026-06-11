package com.example.androidstats.metrics.cpu

import com.example.androidstats.metrics.CpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.name
import kotlin.streams.asSequence

class SysfsCpuFrequencyMetricSource(
    private val cpuRoot: Path = Paths.get("/sys/devices/system/cpu")
) : CpuMetricSource {
    override fun readCpuPercent(): MetricReading {
        val ratios = try {
            Files.list(cpuRoot).use { entries ->
                entries.asSequence()
                    .filter { it.name.matches(CPU_DIR_PATTERN) }
                    .mapNotNull(::readFrequencyRatio)
                    .toList()
            }
        } catch (exception: Exception) {
            return MetricReading.Unavailable(
                UnavailableReason.ReadFailed(exception.message ?: "cpu frequency read failed")
            )
        }

        if (ratios.isEmpty()) {
            return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        }

        return MetricReading.Available(ratios.average() * 100.0, "%", MetricSourceKind.DeviceNode)
    }

    private fun readFrequencyRatio(cpuDir: Path): Double? {
        val cpufreq = cpuDir.resolve("cpufreq")
        val current = readPositiveLong(cpufreq.resolve("scaling_cur_freq")) ?: return null
        val max = readPositiveLong(cpufreq.resolve("cpuinfo_max_freq"))
            ?: readPositiveLong(cpufreq.resolve("scaling_max_freq"))
            ?: return null

        return (current.toDouble() / max.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun readPositiveLong(path: Path): Long? {
        return try {
            String(Files.readAllBytes(path)).trim().toLongOrNull()?.takeIf { it > 0L }
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        val CPU_DIR_PATTERN = Regex("cpu\\d+")
    }
}
