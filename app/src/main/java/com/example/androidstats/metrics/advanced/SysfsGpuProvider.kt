package com.example.androidstats.metrics.advanced

import com.example.androidstats.metrics.GpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

class SysfsGpuProvider(
    private val candidateDirs: List<Path> = DEFAULT_CANDIDATE_DIRS
) : GpuMetricSource {
    override fun readGpuUsagePercent(): MetricReading {
        val busyNode = candidateDirs
            .map { it.resolve(GPU_BUSY_PERCENTAGE) }
            .firstOrNull(Files::exists)
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)

        return runCatching {
            val value = String(Files.readAllBytes(busyNode))
                .trim()
                .removeSuffix("%")
                .trim()
                .toDouble()
            MetricReading.Available(value, "%", MetricSourceKind.DeviceNode)
        }.getOrElse { error ->
            MetricReading.Unavailable(
                UnavailableReason.ReadFailed(error.message ?: "gpu read failed")
            )
        }
    }

    private companion object {
        const val GPU_BUSY_PERCENTAGE = "gpu_busy_percentage"
        val DEFAULT_CANDIDATE_DIRS: List<Path> = listOf(
            Paths.get("/sys/class/kgsl/kgsl-3d0"),
            Paths.get("/sys/class/devfreq/gpu"),
            Paths.get("/sys/class/devfreq/13000000.mali")
        )
    }
}
