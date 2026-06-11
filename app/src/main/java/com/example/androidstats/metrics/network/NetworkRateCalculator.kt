package com.example.androidstats.metrics.network

data class NetworkSample(
    val rxBytes: Long,
    val txBytes: Long,
    val sampledAtMillis: Long
)

data class NetworkRate(
    val rxBytesPerSecond: Double,
    val txBytesPerSecond: Double
)

object NetworkRateCalculator {
    fun calculate(previous: NetworkSample, current: NetworkSample): NetworkRate {
        val elapsedMillis = current.sampledAtMillis - previous.sampledAtMillis
        if (elapsedMillis <= 0L) return NetworkRate(0.0, 0.0)
        val elapsedSeconds = elapsedMillis / 1000.0
        val rxDelta = (current.rxBytes - previous.rxBytes).coerceAtLeast(0L)
        val txDelta = (current.txBytes - previous.txBytes).coerceAtLeast(0L)
        return NetworkRate(
            rxBytesPerSecond = rxDelta / elapsedSeconds,
            txBytesPerSecond = txDelta / elapsedSeconds
        )
    }
}
