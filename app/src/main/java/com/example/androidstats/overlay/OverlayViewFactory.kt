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
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SettingsMutations

class OverlayViewFactory(
    private val context: Context
) {
    fun create(snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): View {
        val root = LinearLayout(context)
        configureRoot(root, settings)
        renderRows(root, snapshot, settings, expanded)
        return root
    }

    fun update(view: View, snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): Boolean {
        val root = view as? LinearLayout ?: return false
        configureRoot(root, settings)
        renderRows(root, snapshot, settings, expanded)
        return true
    }

    private fun configureRoot(root: LinearLayout, settings: AppSettings) {
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_VERTICAL
        root.setPadding(20, 12, 20, 12)
        root.setBackgroundColor(Color.argb(alphaForOpacityPercent(settings.opacityPercent), 20, 22, 26))
    }

    private fun renderRows(
        root: LinearLayout,
        snapshot: MetricSnapshot,
        settings: AppSettings,
        expanded: Boolean
    ) {
        val types = visibleTypes(settings, expanded)
        while (root.childCount > types.size) {
            root.removeViewAt(root.childCount - 1)
        }
        types.forEachIndexed { index, type ->
            val reading = snapshot.readings[type]
            val textView = rowAt(root, index)
            textView.setTextColor(Color.WHITE)
            textView.textSize = 12f
            val label = MetricText.label(context, type)
            val value = if (reading == null) {
                context.getString(R.string.metric_empty)
            } else {
                MetricText.format(context, reading)
            }
            textView.text = context.getString(R.string.metric_line, label, value)
        }
    }

    private fun rowAt(root: LinearLayout, index: Int): TextView {
        val existing = root.getChildAt(index)
        if (existing is TextView) return existing

        val replacement = TextView(context)
        if (existing == null) {
            root.addView(replacement)
        } else {
            root.removeViewAt(index)
            root.addView(replacement, index)
        }
        return replacement
    }

    private fun visibleTypes(settings: AppSettings, expanded: Boolean): List<MetricType> {
        return if (expanded) {
            settings.enabledMetrics
        } else {
            SettingsMutations.visibleCapsuleMetrics(settings)
        }
    }

    companion object {
        internal fun alphaForOpacityPercent(opacityPercent: Int): Int {
            return opacityPercent.coerceIn(0, 100) * 255 / 100
        }
    }
}
