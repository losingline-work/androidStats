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

    fun show(snapshot: MetricSnapshot, settings: AppSettings) {
        if (view != null) {
            update(snapshot, settings)
            return
        }
        if (!Settings.canDrawOverlays(context)) return
        gesture = OverlayGestureController(settings.overlayX, settings.overlayY)
        val nextView = viewFactory.create(snapshot, settings, gesture.state.expanded)
        nextView.setOnTouchListener(touchListener())
        windowManager.addView(nextView, layoutParams())
        view = nextView
        latestSnapshot = snapshot
        latestSettings = settings
    }

    fun update(snapshot: MetricSnapshot, settings: AppSettings) {
        if (touchState.isPointerDown || touchState.isDragging) {
            pendingUpdate = PendingOverlayUpdate(snapshot, settings)
            latestSnapshot = snapshot
            latestSettings = settings
            return
        }
        renderOverlay(snapshot, settings)
    }

    fun hide() {
        cancelLongPress()
        touchState.onCancel()
        pendingUpdate = null
        view?.let { currentView ->
            if (currentView.parent != null) {
                windowManager.removeView(currentView)
            }
        }
        view = null
        latestSnapshot = null
        latestSettings = null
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
                        windowManager.updateViewLayout(touchedView, layoutParams())
                        onStateChanged(gesture.state)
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
                    if (!applyPendingUpdate() && wasTap) {
                        renderLatest()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelLongPress()
                    touchState.onCancel()
                    applyPendingUpdate()
                    true
                }
                else -> false
            }
        }
    }

    private fun renderOverlay(snapshot: MetricSnapshot, settings: AppSettings) {
        val old = view ?: return
        val next = viewFactory.create(snapshot, settings, gesture.state.expanded)
        next.setOnTouchListener(touchListener())
        if (old.parent != null) {
            windowManager.removeView(old)
        }
        view = null
        windowManager.addView(next, layoutParams())
        view = next
        latestSnapshot = snapshot
        latestSettings = settings
    }

    private fun renderLatest() {
        val snapshot = latestSnapshot ?: return
        val settings = latestSettings ?: return
        renderOverlay(snapshot, settings)
    }

    private fun applyPendingUpdate(): Boolean {
        val update = pendingUpdate ?: return false
        pendingUpdate = null
        renderOverlay(update.snapshot, update.settings)
        return true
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
}

private data class PendingOverlayUpdate(
    val snapshot: MetricSnapshot,
    val settings: AppSettings
)
