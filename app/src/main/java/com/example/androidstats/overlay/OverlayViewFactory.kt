package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.androidstats.R
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricText
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SettingsMutations

class OverlayViewFactory(
    private val context: Context
) {
    fun create(snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.argb(alphaForOpacityPercent(settings.opacityPercent), 20, 22, 26))
        }
        val types = if (expanded) {
            settings.enabledMetrics
        } else {
            SettingsMutations.visibleCapsuleMetrics(settings)
        }
        types.forEach { type ->
            val reading = snapshot.readings[type]
            val text = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12f
                val label = MetricText.label(context, type)
                val value = if (reading == null) {
                    context.getString(R.string.metric_empty)
                } else {
                    MetricText.format(context, reading)
                }
                text = context.getString(R.string.metric_line, label, value)
            }
            root.addView(text)
        }
        return root
    }

    companion object {
        internal fun alphaForOpacityPercent(opacityPercent: Int): Int {
            return opacityPercent.coerceIn(0, 100) * 255 / 100
        }
    }
}
