package com.example.androidstats.metrics.advanced

import com.example.androidstats.metrics.GpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSourceKind
import com.example.androidstats.model.UnavailableReason
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.streams.asSequence

class SysfsGpuProvider(
    private val candidateDirs: List<Path> = defaultGpuCandidateDirs()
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

        candidateDirs
            .map { it.resolve(GPU_BUSY_TIME) }
            .filter(Files::exists)
            .forEach { busyNode ->
                foundNode = true
                when (val reading = readGpuBusyTimeNode(busyNode)) {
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

    private fun readGpuBusyTimeNode(busyNode: Path): MetricReading {
        return try {
            val sample = parseGpuBusyTime(String(Files.readAllBytes(busyNode)).trim())
            val value = if (sample.totalTime == 0L) {
                check(sample.busyTime == 0L) { "gpu busy sample out of range" }
                0.0
            } else {
                check(sample.busyTime <= sample.totalTime) { "gpu busy sample out of range" }
                sample.busyTime.toDouble() / sample.totalTime.toDouble() * 100.0
            }
            MetricReading.Available(value, "%", MetricSourceKind.DeviceNode)
        } catch (exception: Exception) {
            MetricReading.Unavailable(
                UnavailableReason.ReadFailed(exception.message ?: "gpu read failed")
            )
        }
    }

    private fun parseGpuBusyTime(rawValue: String): GpuBusyTimeSample {
        val parts = rawValue.split(Regex("\\s+")).filter { it.isNotBlank() }
        check(parts.size >= 2) { "invalid gpu busy sample: $rawValue" }
        val busyTime = parts[0].toLongOrNull() ?: error("invalid gpu busy time: ${parts[0]}")
        val totalTime = parts[1].toLongOrNull() ?: error("invalid gpu total time: ${parts[1]}")
        check(busyTime >= 0L && totalTime >= 0L) { "gpu busy sample out of range: $rawValue" }
        return GpuBusyTimeSample(busyTime, totalTime)
    }

    private companion object {
        const val GPU_BUSY_PERCENTAGE = "gpu_busy_percentage"
        const val GPU_BUSY_TIME = "gpubusy"
    }
}

private data class GpuBusyTimeSample(
    val busyTime: Long,
    val totalTime: Long
)

internal fun defaultGpuCandidateDirs(): List<Path> {
    val fixedDirs = listOf(
        Paths.get("/sys/class/kgsl/kgsl-3d0"),
        Paths.get("/sys/class/devfreq/gpu"),
        Paths.get("/sys/class/devfreq/13000000.mali")
    )
    return (fixedDirs +
        discoverGpuCandidateDirs(Paths.get("/sys/class/devfreq")) +
        discoverGpuCandidateDirs(Paths.get("/sys/class/kgsl")))
        .distinct()
}

internal fun discoverGpuCandidateDirs(root: Path): List<Path> {
    return try {
        Files.list(root).use { entries ->
            entries
                .asSequence()
                .filter(Files::isDirectory)
                .toList()
        }
    } catch (_: Exception) {
        emptyList()
    }
}
