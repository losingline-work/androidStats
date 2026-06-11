package com.example.androidstats.metrics.cpu

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import java.io.File

class ProcCpuMetricSource(
    private val procStat: File = File("/proc/stat")
) {
    private var previous: CpuStat? = null

    fun readCpuPercent(): MetricReading {
        return runCatching {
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
        }.getOrElse { error ->
            MetricReading.Unavailable(UnavailableReason.ReadFailed(error.message ?: "cpu read failed"))
        }
    }
}
