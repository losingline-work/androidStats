package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.androidstats.model.MetricFormatter
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.settings.AppSettings

class OverlayViewFactory(
    private val context: Context
) {
    fun create(snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.argb(settings.opacityPercent * 255 / 100, 20, 22, 26))
        }
        val types = if (expanded) settings.enabledMetrics else settings.capsuleMetrics
        types.forEach { type ->
            val reading = snapshot.readings[type]
            val text = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12f
                text = if (reading == null) {
                    "${type.label}: --"
                } else {
                    "${type.label}: ${MetricFormatter.format(type, reading)}"
                }
            }
            root.addView(text)
        }
        return root
    }
}
