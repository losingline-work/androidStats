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

    @Test
    fun viewFactoryExposesCompactCapsuleDimensions() {
        assertEquals(6, intField("CAPSULE_HORIZONTAL_PADDING_DP"))
        assertEquals(9, intField("CAPSULE_VERTICAL_PADDING_DP"))
        assertEquals(7, intField("CAPSULE_ITEM_SPACING_DP"))
        assertEquals(1, intField("CAPSULE_TEXT_ROW_COUNT"))
        assertEquals(48, intField("CAPSULE_CHART_HEIGHT_DP"))
        assertEquals(10, intField("CAPSULE_CORNER_RADIUS_DP"))
        assertEquals(1, intField("CAPSULE_STROKE_WIDTH_DP"))
        assertEquals(48, intField("CAPSULE_STROKE_ALPHA"))
        assertEquals(5, intField("CAPSULE_TEXT_CHIP_HORIZONTAL_PADDING_DP"))
        assertEquals(2, intField("CAPSULE_TEXT_CHIP_VERTICAL_PADDING_DP"))
        assertEquals(6, intField("CAPSULE_TEXT_ROW_BOTTOM_MARGIN_DP"))
        assertEquals(8, intField("CAPSULE_ELEVATION_DP"))
    }

    private fun intField(name: String): Int {
        val field = OverlayViewFactory::class.java.getDeclaredField(name)
        field.isAccessible = true
        return field.getInt(null)
    }
}
