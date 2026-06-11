package com.example.androidstats.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayGestureControllerTest {
    @Test
    fun togglesExpandedOnTapAndMovesOnDrag() {
        val controller = OverlayGestureController(initialX = 10, initialY = 20)

        controller.onTap()
        controller.onDrag(deltaX = 5, deltaY = -3)

        assertEquals(true, controller.state.expanded)
        assertEquals(15, controller.state.x)
        assertEquals(17, controller.state.y)
    }
}
