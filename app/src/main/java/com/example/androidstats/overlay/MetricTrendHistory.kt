package com.example.androidstats.overlay

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricType
import java.util.ArrayDeque

class MetricTrendHistory(
    maxSamples: Int = maxSamplesForRefreshMillis(DEFAULT_REFRESH_MILLIS)
) {
    private var maxSamples = maxSamples.coerceAtLeast(1)
    private val samples = mutableMapOf<MetricType, ArrayDeque<Double>>()

    fun record(snapshot: MetricSnapshot) {
        snapshot.readings.forEach { (type, reading) ->
            if (reading is MetricReading.Available && reading.value.isFinite()) {
                append(type, reading.value)
            }
        }
    }

    fun record(snapshot: MetricSnapshot, refreshMillis: Long) {
        maxSamples = maxSamplesForRefreshMillis(refreshMillis)
        trimAll()
        record(snapshot)
    }

    fun samples(type: MetricType): List<Double> {
        return samples[type]?.toList().orEmpty()
    }

    fun combinedSamples(first: MetricType, second: MetricType): List<Double> {
        val firstSamples = samples(first)
        val secondSamples = samples(second)
        return firstSamples.zip(secondSamples) { firstValue, secondValue ->
            firstValue + secondValue
        }
    }

    private fun append(type: MetricType, value: Double) {
        val values = samples.getOrPut(type) { ArrayDeque() }
        values.addLast(value)
        while (values.size > maxSamples) {
            values.removeFirst()
        }
    }

    private fun trimAll() {
        samples.values.forEach { values ->
            while (values.size > maxSamples) {
                values.removeFirst()
            }
        }
    }

    companion object {
        internal const val TARGET_WINDOW_MILLIS = 20_000L
        private const val DEFAULT_REFRESH_MILLIS = 1_000L

        internal fun maxSamplesForRefreshMillis(refreshMillis: Long): Int {
            val safeRefreshMillis = refreshMillis.coerceAtLeast(1L)
            return ((TARGET_WINDOW_MILLIS + safeRefreshMillis - 1L) / safeRefreshMillis)
                .coerceAtLeast(1L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        }
    }
}
