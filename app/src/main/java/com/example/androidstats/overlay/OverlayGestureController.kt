package com.example.androidstats.overlay

data class OverlayState(
    val x: Int,
    val y: Int,
    val expanded: Boolean
)

class OverlayGestureController(initialX: Int, initialY: Int) {
    var state: OverlayState = OverlayState(initialX, initialY, expanded = false)
        private set

    fun onTap() {
        state = state.copy(expanded = !state.expanded)
    }

    fun onDrag(deltaX: Int, deltaY: Int) {
        state = state.copy(x = state.x + deltaX, y = state.y + deltaY)
    }

    fun onLongPress(): OverlayAction {
        return OverlayAction.OpenSettings
    }
}

enum class OverlayAction {
    OpenSettings
}
