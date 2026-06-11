package com.example.androidstats.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SparklineScaleTrackerTest {
    @Test
    fun fixedRangeDoesNotChangeWithSamples() {
        val tracker = SparklineScaleTracker.fixed(min = 0.0, max = 100.0)

        assertEquals(SparklineRange(0.0, 100.0), tracker.rangeFor(listOf(20.0, 80.0)))
        assertEquals(SparklineRange(0.0, 100.0), tracker.rangeFor(listOf(45.0, 46.0)))
    }

    @Test
    fun dynamicRangeDoesNotShrinkWhenVisibleSamplesDrop() {
        val tracker = SparklineScaleTracker.dynamic()

        val first = tracker.rangeFor(listOf(0.0, 1_200.0))
        val second = tracker.rangeFor(listOf(300.0, 400.0))

        assertEquals(first, second)
    }

    @Test
    fun dynamicRangeCanGrowForLargerSamples() {
        val tracker = SparklineScaleTracker.dynamic()

        val first = tracker.rangeFor(listOf(0.0, 1_200.0))
        val second = tracker.rangeFor(listOf(2_400.0))

        assertEquals(0.0, first.min, 0.0)
        assertEquals(0.0, second.min, 0.0)
        assertTrue(second.max > first.max)
    }
}
