package com.example.androidstats.overlay

import android.view.View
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

    @Test
    fun viewFactoryCanUpdateExistingOverlayViewInPlace() {
        val updateReturnType = OverlayViewFactory::class.java
            .getDeclaredMethod(
                "update",
                View::class.java,
                MetricSnapshot::class.java,
                AppSettings::class.java,
                Boolean::class.javaPrimitiveType
            )
            .returnType

        assertEquals(Boolean::class.javaPrimitiveType, updateReturnType)
    }

    @Test
    fun viewFactoryExposesCollapsedHorizontalTextRowTag() {
        val field = OverlayViewFactory::class.java.getDeclaredField("COLLAPSED_TEXT_ROW_TAG")
        field.isAccessible = true

        assertEquals("collapsed-text-row", field.get(null))
    }
}
