package com.example.androidstats.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings

class OverlayWindowController(
    private val context: Context,
    private val windowManager: WindowManager = context.getSystemService(WindowManager::class.java),
    private val viewFactory: OverlayViewFactory = OverlayViewFactory(context),
    private val onStateChanged: (OverlayState) -> Unit,
    private val onOpenSettings: () -> Unit,
    private val onWindowUnavailable: () -> Unit = {},
    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop,
    private val longPressTimeoutMillis: Long = ViewConfiguration.getLongPressTimeout().toLong()
) {
    private var view: View? = null
    private var gesture = OverlayGestureController(32, 160)
    private val touchState = OverlayTouchStateMachine(touchSlop)
    private val handler = Handler(Looper.getMainLooper())
    private var longPressRunnable: Runnable? = null
    private var latestSnapshot: MetricSnapshot? = null
    private var latestSettings: AppSettings? = null
    private var pendingUpdate: PendingOverlayUpdate? = null

    fun show(snapshot: MetricSnapshot, settings: AppSettings): OverlayWindowResult {
        if (view != null) {
            return update(snapshot, settings)
        }
        if (!Settings.canDrawOverlays(context)) return OverlayWindowResult.Unavailable
        gesture = OverlayGestureController(settings.overlayX, settings.overlayY)
        val nextView = viewFactory.create(snapshot, settings, gesture.state.expanded)
        nextView.setOnTouchListener(touchListener())
        if (!safeWindowOperation { windowManager.addView(nextView, layoutParams()) }) {
            clearWindowState()
            return OverlayWindowResult.Unavailable
        }
        view = nextView
        latestSnapshot = snapshot
        latestSettings = settings
        return OverlayWindowResult.Visible
    }

    fun update(snapshot: MetricSnapshot, settings: AppSettings): OverlayWindowResult {
        if (view == null || !Settings.canDrawOverlays(context)) {
            return OverlayWindowResult.Unavailable
        }
        if (touchState.isPointerDown || touchState.isDragging) {
            pendingUpdate = PendingOverlayUpdate(snapshot, settings)
            latestSnapshot = snapshot
            latestSettings = settings
            return OverlayWindowResult.Visible
        }
        return renderOverlay(snapshot, settings)
    }

    fun hide() {
        cancelLongPress()
        touchState.onCancel()
        pendingUpdate = null
        removeCurrentView()
        clearWindowState()
    }

    private fun layoutParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = gesture.state.x
            y = gesture.state.y
        }
    }

    private fun touchListener(): View.OnTouchListener {
        return View.OnTouchListener { touchedView, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchState.onDown(rawX = event.rawX, rawY = event.rawY)
                    scheduleLongPress()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val move = touchState.onMove(rawX = event.rawX, rawY = event.rawY)
                    if (move.isDragging) {
                        cancelLongPress()
                        gesture.onDrag(move.deltaX, move.deltaY)
                        if (safeWindowOperation { windowManager.updateViewLayout(touchedView, layoutParams()) }) {
                            onStateChanged(gesture.state)
                        } else {
                            handleWindowUnavailable()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    cancelLongPress()
                    val wasTap = touchState.isTap(eventTime = event.eventTime, downTime = event.downTime)
                    if (wasTap) {
                        gesture.onTap()
                    }
                    onStateChanged(gesture.state.copy(x = gesture.state.x, y = gesture.state.y))
                    touchState.onUp()
                    val pendingApplied = applyPendingUpdate()
                    if (pendingApplied == OverlayWindowResult.Unavailable) {
                        handleWindowUnavailable()
                    } else if (pendingApplied == null && wasTap && renderLatest() == OverlayWindowResult.Unavailable) {
                        handleWindowUnavailable()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelLongPress()
                    touchState.onCancel()
                    if (applyPendingUpdate() == OverlayWindowResult.Unavailable) {
                        handleWindowUnavailable()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun renderOverlay(snapshot: MetricSnapshot, settings: AppSettings): OverlayWindowResult {
        val old = view ?: return OverlayWindowResult.Unavailable
        if (!Settings.canDrawOverlays(context)) {
            return OverlayWindowResult.Unavailable
        }
        val next = viewFactory.create(snapshot, settings, gesture.state.expanded)
        next.setOnTouchListener(touchListener())
        if (old.parent != null && !safeWindowOperation { windowManager.removeView(old) }) {
            clearWindowState()
            return OverlayWindowResult.Unavailable
        }
        view = null
        if (!safeWindowOperation { windowManager.addView(next, layoutParams()) }) {
            clearWindowState()
            return OverlayWindowResult.Unavailable
        }
        view = next
        latestSnapshot = snapshot
        latestSettings = settings
        return OverlayWindowResult.Visible
    }

    private fun renderLatest(): OverlayWindowResult? {
        val snapshot = latestSnapshot ?: return null
        val settings = latestSettings ?: return null
        return renderOverlay(snapshot, settings)
    }

    private fun applyPendingUpdate(): OverlayWindowResult? {
        val update = pendingUpdate ?: return null
        pendingUpdate = null
        return renderOverlay(update.snapshot, update.settings)
    }

    private fun scheduleLongPress() {
        cancelLongPress()
        val runnable = Runnable {
            longPressRunnable = null
            if (touchState.onLongPressTimeout() && gesture.onLongPress() == OverlayAction.OpenSettings) {
                onOpenSettings()
            }
        }
        longPressRunnable = runnable
        handler.postDelayed(runnable, longPressTimeoutMillis)
    }

    private fun cancelLongPress() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun removeCurrentView(): Boolean {
        val currentView = view ?: return true
        if (currentView.parent == null) return true
        return safeWindowOperation { windowManager.removeView(currentView) }
    }

    private fun clearWindowState() {
        view = null
        latestSnapshot = null
        latestSettings = null
        pendingUpdate = null
    }

    private fun handleWindowUnavailable() {
        cancelLongPress()
        touchState.onCancel()
        removeCurrentView()
        clearWindowState()
        onWindowUnavailable()
    }

    private inline fun safeWindowOperation(operation: () -> Unit): Boolean {
        return try {
            operation()
            true
        } catch (_: SecurityException) {
            false
        } catch (_: WindowManager.BadTokenException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }
}

enum class OverlayWindowResult {
    Visible,
    Unavailable
}

private data class PendingOverlayUpdate(
    val snapshot: MetricSnapshot,
    val settings: AppSettings
)
