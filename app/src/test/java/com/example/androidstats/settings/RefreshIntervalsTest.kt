package com.example.androidstats.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshIntervalsTest {
    @Test
    fun supportedIntervalsIncludeFastSamplingOptions() {
        assertEquals(
            listOf(100L, 250L, 500L, 1_000L, 2_000L, 5_000L),
            RefreshIntervals.supportedMillis
        )
    }

    @Test
    fun labelsDoNotShowUnnecessaryTrailingZeroes() {
        assertEquals("0.1s", RefreshIntervals.labelFor(100L))
        assertEquals("0.25s", RefreshIntervals.labelFor(250L))
        assertEquals("1s", RefreshIntervals.labelFor(1_000L))
    }
}
