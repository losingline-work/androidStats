package com.example.androidstats.metrics.cpu

import org.junit.Assert.assertEquals
import org.junit.Test

class CpuUsageCalculatorTest {
    @Test
    fun calculatesBusyPercentFromTwoSamples() {
        val previous = CpuStat(user = 100, nice = 0, system = 50, idle = 850, iowait = 0, irq = 0, softIrq = 0, steal = 0)
        val current = CpuStat(user = 150, nice = 0, system = 70, idle = 930, iowait = 0, irq = 0, softIrq = 0, steal = 0)

        val usage = CpuUsageCalculator.calculatePercent(previous, current)

        assertEquals(46.67, usage, 0.01)
    }

    @Test
    fun returnsZeroWhenTotalDeltaIsNotPositive() {
        val previous = CpuStat(user = 100, nice = 0, system = 50, idle = 850, iowait = 0, irq = 0, softIrq = 0, steal = 0)
        val current = CpuStat(user = 100, nice = 0, system = 50, idle = 850, iowait = 0, irq = 0, softIrq = 0, steal = 0)

        val usage = CpuUsageCalculator.calculatePercent(previous, current)

        assertEquals(0.0, usage, 0.0)
    }
}
