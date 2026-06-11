package com.example.androidstats.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings

class OverlayWindowController(
    private val context: Context,
    private val windowManager: WindowManager = context.getSystemService(WindowManager::class.java),
    private val viewFactory: OverlayViewFactory = OverlayViewFactory(context),
    private val onStateChanged: (OverlayState) -> Unit,
    private val onOpenSettings: () -> Unit
) {
    private var view: View? = null
    private var gesture = OverlayGestureController(32, 160)
    private var lastRawX = 0f
    private var lastRawY = 0f

    fun show(snapshot: MetricSnapshot, settings: AppSettings) {
        if (!Settings.canDrawOverlays(context)) return
        gesture = OverlayGestureController(settings.overlayX, settings.overlayY)
        val nextView = viewFactory.create(snapshot, settings, gesture.state.expanded)
        nextView.setOnTouchListener(touchListener(settings))
        view = nextView
        windowManager.addView(nextView, layoutParams())
    }

    fun update(snapshot: MetricSnapshot, settings: AppSettings) {
        val old = view ?: return
        val next = viewFactory.create(snapshot, settings, gesture.state.expanded)
        next.setOnTouchListener(touchListener(settings))
        val parent = old.parent
        if (parent != null) {
            windowManager.removeView(old)
            view = next
            windowManager.addView(next, layoutParams())
        }
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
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

    private fun touchListener(settings: AppSettings): View.OnTouchListener {
        return View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    gesture.onDrag(dx, dy)
                    windowManager.updateViewLayout(view, layoutParams())
                    onStateChanged(gesture.state)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (event.eventTime - event.downTime < 180L) {
                        gesture.onTap()
                    }
                    onStateChanged(gesture.state.copy(x = gesture.state.x, y = gesture.state.y))
                    true
                }
                else -> false
            }
        }
    }
}
