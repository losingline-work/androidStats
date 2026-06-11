package com.example.androidstats.overlay

import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayWindowControllerApiTest {
    @Test
    fun showAndUpdateExposeWindowAvailabilityToCallers() {
        val showReturnType = OverlayWindowController::class.java
            .getDeclaredMethod("show", MetricSnapshot::class.java, AppSettings::class.java)
            .returnType
        val updateReturnType = OverlayWindowController::class.java
            .getDeclaredMethod("update", MetricSnapshot::class.java, AppSettings::class.java)
            .returnType

        assertEquals(OverlayWindowResult::class.java, showReturnType)
        assertEquals(OverlayWindowResult::class.java, updateReturnType)
    }
}
