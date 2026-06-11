package com.example.androidstats.overlay

import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricType
import java.util.ArrayDeque

class MetricTrendHistory(
    private val maxSamples: Int = 30
) {
    private val samples = mutableMapOf<MetricType, ArrayDeque<Double>>()

    fun record(snapshot: MetricSnapshot) {
        snapshot.readings.forEach { (type, reading) ->
            if (reading is MetricReading.Available && reading.value.isFinite()) {
                append(type, reading.value)
            }
        }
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
}
