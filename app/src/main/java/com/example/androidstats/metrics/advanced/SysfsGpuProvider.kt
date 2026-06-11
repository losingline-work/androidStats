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
        var foundNode = false
        var lastFailure: UnavailableReason.ReadFailed? = null

        candidateDirs
            .map { it.resolve(GPU_BUSY_PERCENTAGE) }
            .filter(Files::exists)
            .forEach { busyNode ->
                foundNode = true
                when (val reading = readGpuBusyNode(busyNode)) {
                    is MetricReading.Available -> return reading
                    is MetricReading.Unavailable -> {
                        val reason = reading.reason
                        if (reason is UnavailableReason.ReadFailed) {
                            lastFailure = reason
                        }
                    }
                }
            }

        return if (foundNode) {
            MetricReading.Unavailable(lastFailure ?: UnavailableReason.ReadFailed("gpu read failed"))
        } else {
            MetricReading.Unavailable(UnavailableReason.SourceMissing)
        }
    }

    private fun readGpuBusyNode(busyNode: Path): MetricReading {
        return try {
            val rawValue = String(Files.readAllBytes(busyNode))
                .trim()
                .removeSuffix("%")
                .trim()
            val value = rawValue.toDoubleOrNull()
                ?: error("invalid gpu busy percentage: $rawValue")
            check(value.isFinite() && value in 0.0..100.0) {
                "gpu busy percentage out of range: $rawValue"
            }
            MetricReading.Available(value, "%", MetricSourceKind.DeviceNode)
        } catch (exception: Exception) {
            MetricReading.Unavailable(
                UnavailableReason.ReadFailed(exception.message ?: "gpu read failed")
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
