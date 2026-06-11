package com.example.androidstats.metrics.cpu

import org.junit.Assert.assertEquals
import org.junit.Test

class ProcStatParserTest {
    @Test
    fun parsesAggregateCpuLine() {
        val sample = "cpu  100 20 30 850 5 0 10 0 0 0"

        val stat = ProcStatParser.parseAggregate(sample)

        assertEquals(100L, stat.user)
        assertEquals(20L, stat.nice)
        assertEquals(30L, stat.system)
        assertEquals(850L, stat.idle)
        assertEquals(5L, stat.iowait)
        assertEquals(10L, stat.softIrq)
    }

    @Test
    fun defaultsMissingOptionalFieldsToZero() {
        val sample = "cpu  100 20 30 850"

        val stat = ProcStatParser.parseAggregate(sample)

        assertEquals(0L, stat.iowait)
        assertEquals(0L, stat.irq)
        assertEquals(0L, stat.softIrq)
        assertEquals(0L, stat.steal)
    }
}
