package com.example.androidstats.metrics.cpu

import com.example.androidstats.metrics.CpuMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import java.io.File
import java.nio.file.AccessDeniedException

class ProcCpuMetricSource(
    private val procStat: File = File("/proc/stat")
) : CpuMetricSource {
    private var previous: CpuStat? = null

    override fun readCpuPercent(): MetricReading {
        return try {
            val line = procStat.useLines { lines ->
                lines.first { it.startsWith("cpu ") }
            }
            val current = ProcStatParser.parseAggregate(line)
            val old = previous
            previous = current
            if (old == null) {
                MetricReading.Unavailable(UnavailableReason.SourceMissing)
            } else {
                MetricReading.Available(CpuUsageCalculator.calculatePercent(old, current), "%")
            }
        } catch (exception: Exception) {
            MetricReading.Unavailable(procStatUnavailableReason(exception))
        }
    }
}

internal fun procStatUnavailableReason(exception: Exception): UnavailableReason {
    if (exception is SecurityException || exception is AccessDeniedException) {
        return UnavailableReason.PermissionMissing
    }
    val message = exception.message ?: "cpu read failed"
    return if (
        message.contains("Permission denied", ignoreCase = true) ||
        message.contains("EACCES", ignoreCase = true)
    ) {
        UnavailableReason.PermissionMissing
    } else {
        UnavailableReason.ReadFailed(message)
    }
}
