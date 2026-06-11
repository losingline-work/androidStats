package com.example.androidstats.metrics.cpu

object CpuUsageCalculator {
    fun calculatePercent(previous: CpuStat, current: CpuStat): Double {
        val totalDelta = current.total - previous.total
        val idleDelta = current.idleTotal - previous.idleTotal
        if (totalDelta <= 0L) return 0.0
        val busyDelta = totalDelta - idleDelta
        return busyDelta.toDouble() * 100.0 / totalDelta.toDouble()
    }
}
