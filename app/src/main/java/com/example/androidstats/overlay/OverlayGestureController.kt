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

data class OverlayMove(
    val deltaX: Int,
    val deltaY: Int,
    val isDragging: Boolean
)

class OverlayTouchStateMachine(
    private val touchSlop: Int
) {
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var longPressTriggered = false

    var isPointerDown = false
        private set

    var isDragging = false
        private set

    fun onDown(rawX: Float, rawY: Float) {
        isPointerDown = true
        isDragging = false
        longPressTriggered = false
        downRawX = rawX
        downRawY = rawY
        lastRawX = rawX
        lastRawY = rawY
    }

    fun onMove(rawX: Float, rawY: Float): OverlayMove {
        if (!isPointerDown) {
            return OverlayMove(deltaX = 0, deltaY = 0, isDragging = false)
        }
        if (!isDragging && hasMovedPastSlop(rawX, rawY)) {
            isDragging = true
        }
        if (!isDragging) {
            return OverlayMove(deltaX = 0, deltaY = 0, isDragging = false)
        }

        val deltaX = (rawX - lastRawX).toInt()
        val deltaY = (rawY - lastRawY).toInt()
        lastRawX = rawX
        lastRawY = rawY
        return OverlayMove(deltaX = deltaX, deltaY = deltaY, isDragging = true)
    }

    fun onLongPressTimeout(): Boolean {
        if (!isPointerDown || isDragging || longPressTriggered) {
            return false
        }
        longPressTriggered = true
        return true
    }

    fun isTap(eventTime: Long, downTime: Long): Boolean {
        return isPointerDown &&
            !isDragging &&
            !longPressTriggered
    }

    fun onUp() {
        clearPointerState()
    }

    fun onCancel() {
        clearPointerState()
    }

    private fun hasMovedPastSlop(rawX: Float, rawY: Float): Boolean {
        val deltaX = rawX - downRawX
        val deltaY = rawY - downRawY
        return deltaX * deltaX + deltaY * deltaY > touchSlop * touchSlop
    }

    private fun clearPointerState() {
        isPointerDown = false
        isDragging = false
        longPressTriggered = false
    }
}
