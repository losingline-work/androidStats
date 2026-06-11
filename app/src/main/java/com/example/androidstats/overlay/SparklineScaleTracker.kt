package com.example.androidstats.overlay

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class SparklineRange(
    val min: Double,
    val max: Double
)

class SparklineScaleTracker private constructor(
    private val fixedRange: SparklineRange?,
    private val minimumDynamicMax: Double
) {
    private var dynamicMax = minimumDynamicMax

    fun rangeFor(samples: List<Double>): SparklineRange {
        fixedRange?.let { return it }
        val sampleMax = samples
            .filter { it.isFinite() }
            .maxOrNull()
            ?: 0.0
        if (sampleMax > dynamicMax) {
            dynamicMax = niceCeil(sampleMax)
        }
        return SparklineRange(0.0, dynamicMax)
    }

    private fun niceCeil(value: Double): Double {
        if (value <= minimumDynamicMax) return minimumDynamicMax
        val magnitude = 10.0.pow(floor(log10(value)))
        val normalized = value / magnitude
        val nice = when {
            normalized <= 1.0 -> 1.0
            normalized <= 2.0 -> 2.0
            normalized <= 5.0 -> 5.0
            else -> 10.0
        }
        return nice * magnitude
    }

    companion object {
        fun fixed(min: Double, max: Double): SparklineScaleTracker {
            require(max > min) { "max must be greater than min" }
            return SparklineScaleTracker(SparklineRange(min, max), minimumDynamicMax = max)
        }

        fun dynamic(minimumMax: Double = 1.0): SparklineScaleTracker {
            require(minimumMax > 0.0) { "minimumMax must be positive" }
            return SparklineScaleTracker(null, minimumMax)
        }
    }
}
