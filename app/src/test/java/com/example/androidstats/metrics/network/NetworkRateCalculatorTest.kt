package com.example.androidstats.metrics.network

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkRateCalculatorTest {
    @Test
    fun calculatesBytesPerSecond() {
        val previous = NetworkSample(rxBytes = 1_000, txBytes = 2_000, sampledAtMillis = 1_000)
        val current = NetworkSample(rxBytes = 3_048, txBytes = 3_024, sampledAtMillis = 2_000)

        val rate = NetworkRateCalculator.calculate(previous, current)

        assertEquals(2048.0, rate.rxBytesPerSecond, 0.01)
        assertEquals(1024.0, rate.txBytesPerSecond, 0.01)
    }

    @Test
    fun returnsZeroWhenElapsedMillisIsNotPositive() {
        val previous = NetworkSample(rxBytes = 1_000, txBytes = 2_000, sampledAtMillis = 2_000)
        val current = NetworkSample(rxBytes = 3_048, txBytes = 3_024, sampledAtMillis = 1_000)

        val rate = NetworkRateCalculator.calculate(previous, current)

        assertEquals(0.0, rate.rxBytesPerSecond, 0.0)
        assertEquals(0.0, rate.txBytesPerSecond, 0.0)
    }

    @Test
    fun clampsNegativeDeltasToZero() {
        val previous = NetworkSample(rxBytes = 3_048, txBytes = 3_024, sampledAtMillis = 1_000)
        val current = NetworkSample(rxBytes = 1_000, txBytes = 2_000, sampledAtMillis = 2_000)

        val rate = NetworkRateCalculator.calculate(previous, current)

        assertEquals(0.0, rate.rxBytesPerSecond, 0.0)
        assertEquals(0.0, rate.txBytesPerSecond, 0.0)
    }
}
