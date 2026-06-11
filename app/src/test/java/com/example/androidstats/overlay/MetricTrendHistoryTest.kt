package com.example.androidstats.overlay

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricType
import org.junit.Assert.assertEquals
import org.junit.Test

class MetricTrendHistoryTest {
    @Test
    fun recordsAvailableMetricValuesByType() {
        val history = MetricTrendHistory(maxSamples = 3)

        history.record(snapshot(cpu = 20.0, memory = 1_000.0))
        history.record(snapshot(cpu = 40.0, memory = 2_000.0))

        assertEquals(listOf(20.0, 40.0), history.samples(MetricType.CPU))
        assertEquals(listOf(1_000.0, 2_000.0), history.samples(MetricType.MEMORY))
    }

    @Test
    fun keepsOnlyLatestSamples() {
        val history = MetricTrendHistory(maxSamples = 2)

        history.record(snapshot(cpu = 10.0))
        history.record(snapshot(cpu = 20.0))
        history.record(snapshot(cpu = 30.0))

        assertEquals(listOf(20.0, 30.0), history.samples(MetricType.CPU))
    }

    @Test
    fun ignoresUnavailableReadings() {
        val history = MetricTrendHistory(maxSamples = 3)

        history.record(
            MetricSnapshot(
                readings = mapOf(
                    MetricType.CPU to MetricReading.Unavailable(
                        com.example.androidstats.model.UnavailableReason.SourceMissing
                    )
                ),
                sampledAtMillis = 1L
            )
        )

        assertEquals(emptyList<Double>(), history.samples(MetricType.CPU))
    }

    private fun snapshot(
        cpu: Double? = null,
        memory: Double? = null
    ): MetricSnapshot {
        return MetricSnapshot(
            readings = buildMap {
                if (cpu != null) put(MetricType.CPU, MetricReading.Available(cpu, "%"))
                if (memory != null) put(MetricType.MEMORY, MetricReading.Available(memory, "bytes"))
            },
            sampledAtMillis = System.nanoTime()
        )
    }
}
