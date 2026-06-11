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
    fun twentySecondWindowCapacityFollowsRefreshInterval() {
        assertEquals(200, MetricTrendHistory.maxSamplesForRefreshMillis(100L))
        assertEquals(80, MetricTrendHistory.maxSamplesForRefreshMillis(250L))
        assertEquals(40, MetricTrendHistory.maxSamplesForRefreshMillis(500L))
        assertEquals(20, MetricTrendHistory.maxSamplesForRefreshMillis(1_000L))
        assertEquals(4, MetricTrendHistory.maxSamplesForRefreshMillis(5_000L))
    }

    @Test
    fun fastRefreshKeepsTwentySecondsOfSamples() {
        val history = MetricTrendHistory()

        repeat(201) { index ->
            history.record(snapshot(cpu = index.toDouble()), refreshMillis = 100L)
        }

        assertEquals(200, history.samples(MetricType.CPU).size)
        assertEquals(1.0, history.samples(MetricType.CPU).first(), 0.0)
        assertEquals(200.0, history.samples(MetricType.CPU).last(), 0.0)
    }

    @Test
    fun slowerRefreshTrimsToTwentySecondWindow() {
        val history = MetricTrendHistory()

        repeat(21) { index ->
            history.record(snapshot(cpu = index.toDouble()), refreshMillis = 1_000L)
        }

        assertEquals(20, history.samples(MetricType.CPU).size)
        assertEquals(1.0, history.samples(MetricType.CPU).first(), 0.0)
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

    @Test
    fun combinesLatestSamplesForNetworkCharts() {
        val history = MetricTrendHistory(maxSamples = 3)

        history.record(
            MetricSnapshot(
                readings = mapOf(
                    MetricType.NETWORK_DOWN to MetricReading.Available(100.0, "bytes_per_second"),
                    MetricType.NETWORK_UP to MetricReading.Available(25.0, "bytes_per_second")
                ),
                sampledAtMillis = 1L
            )
        )
        history.record(
            MetricSnapshot(
                readings = mapOf(
                    MetricType.NETWORK_DOWN to MetricReading.Available(200.0, "bytes_per_second"),
                    MetricType.NETWORK_UP to MetricReading.Available(50.0, "bytes_per_second")
                ),
                sampledAtMillis = 2L
            )
        )

        assertEquals(
            listOf(125.0, 250.0),
            history.combinedSamples(MetricType.NETWORK_DOWN, MetricType.NETWORK_UP)
        )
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
