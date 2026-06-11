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

    @Test
    fun returnsOpenSettingsOnLongPress() {
        val controller = OverlayGestureController(initialX = 10, initialY = 20)

        assertEquals(OverlayAction.OpenSettings, controller.onLongPress())
    }

    @Test
    fun quickDragPastSlopIsNotTap() {
        val touchState = OverlayTouchStateMachine(touchSlop = 8)

        touchState.onDown(rawX = 0f, rawY = 0f)
        val move = touchState.onMove(rawX = 12f, rawY = 0f)

        assertEquals(true, move.isDragging)
        assertEquals(false, touchState.isTap(eventTime = 50L, downTime = 0L))
    }

    @Test
    fun slowerPressIsTapWhenLongPressHasNotTriggered() {
        val touchState = OverlayTouchStateMachine(touchSlop = 8)

        touchState.onDown(rawX = 0f, rawY = 0f)

        assertEquals(true, touchState.isTap(eventTime = 250L, downTime = 0L))
    }

    @Test
    fun longPressAfterUpIsNotTap() {
        val touchState = OverlayTouchStateMachine(touchSlop = 8)

        touchState.onDown(rawX = 0f, rawY = 0f)
        assertEquals(true, touchState.onLongPressTimeout())
        assertEquals(false, touchState.isTap(eventTime = 650L, downTime = 0L))
        touchState.onUp()

        assertEquals(false, touchState.isPointerDown)
    }

    @Test
    fun longPressIsCancelledAfterDragOrRelease() {
        val touchState = OverlayTouchStateMachine(touchSlop = 8)

        touchState.onDown(rawX = 0f, rawY = 0f)
        assertEquals(true, touchState.isPointerDown)
        touchState.onMove(rawX = 9f, rawY = 0f)
        assertEquals(false, touchState.onLongPressTimeout())

        touchState.onCancel()
        assertEquals(false, touchState.isDragging)
    }

    @Test
    fun clampsOpacityBeforeConvertingToAlpha() {
        assertEquals(0, OverlayViewFactory.alphaForOpacityPercent(-20))
        assertEquals(127, OverlayViewFactory.alphaForOpacityPercent(50))
        assertEquals(255, OverlayViewFactory.alphaForOpacityPercent(120))
    }
}
