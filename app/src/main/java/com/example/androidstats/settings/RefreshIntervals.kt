package com.example.androidstats.settings

object RefreshIntervals {
    val supportedMillis = listOf(100L, 250L, 500L, 1_000L, 2_000L, 5_000L)

    fun labelFor(millis: Long): String {
        require(millis > 0) { "refresh interval must be positive" }
        return if (millis % 1_000L == 0L) {
            "${millis / 1_000L}s"
        } else {
            val whole = millis / 1_000L
            val fraction = (millis % 1_000L).toString().padStart(3, '0').trimEnd('0')
            "$whole.${fraction}s"
        }
    }
}
