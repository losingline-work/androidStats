package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.example.androidstats.R
import com.example.androidstats.model.MetricDisplayItem
import com.example.androidstats.model.MetricDisplayItems
import com.example.androidstats.model.MetricFormatter
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.MetricText
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SettingsMutations

class OverlayViewFactory(
    private val context: Context
) {
    private val history = MetricTrendHistory()
    private val scaleTrackers = mutableMapOf<MetricDisplayItem, SparklineScaleTracker>()
    private var lastRecordedSampleAtMillis: Long? = null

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
        root.setPadding(dp(10), dp(7), dp(10), dp(7))
        root.setBackgroundColor(Color.argb(alphaForOpacityPercent(settings.opacityPercent), 20, 22, 26))
    }

    private fun renderRows(
        root: LinearLayout,
        snapshot: MetricSnapshot,
        settings: AppSettings,
        expanded: Boolean
    ) {
        recordSnapshot(snapshot)
        val items = visibleItems(settings, expanded)
        val rowCount = items.size + if (!expanded && items.isNotEmpty()) 1 else 0
        while (root.childCount > rowCount) {
            root.removeViewAt(root.childCount - 1)
        }
        items.forEachIndexed { index, item ->
            val label = context.getString(MetricText.labelRes(item))
            val value = formattedValue(snapshot, item)
            val text = context.getString(R.string.metric_line, label, value)
            if (expanded) {
                val samples = chartSamples(item)
                val row = chartRowAt(root, index)
                rowLabel(row).text = text
                rowSparkline(row).setSamples(samples, rangeFor(item, samples))
            } else {
                val textView = textRowAt(root, index)
                configureText(textView)
                textView.text = text
            }
        }
        if (!expanded && items.isNotEmpty()) {
            val item = items.first()
            val samples = chartSamples(item)
            collapsedChartAt(root, items.size).setSamples(samples, rangeFor(item, samples))
        }
    }

    private fun textRowAt(root: LinearLayout, index: Int): TextView {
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

    private fun chartRowAt(root: LinearLayout, index: Int): LinearLayout {
        val existing = root.getChildAt(index)
        if (existing is LinearLayout && existing.tag == CHART_ROW_TAG) {
            return existing
        }

        val replacement = LinearLayout(context).apply {
            tag = CHART_ROW_TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
            addView(TextView(context).apply { configureText(this) })
            addView(SparklineView(context))
        }
        if (existing == null) {
            root.addView(replacement)
        } else {
            root.removeViewAt(index)
            root.addView(replacement, index)
        }
        return replacement
    }

    private fun configureText(textView: TextView) {
        textView.setTextColor(Color.WHITE)
        textView.textSize = 12f
    }

    private fun rowLabel(row: LinearLayout): TextView {
        val label = row.getChildAt(0) as TextView
        label.layoutParams = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f
        )
        return label
    }

    private fun rowSparkline(row: LinearLayout): SparklineView {
        val chart = row.getChildAt(1) as SparklineView
        chart.layoutParams = LinearLayout.LayoutParams(dp(112), dp(32))
        return chart
    }

    private fun collapsedChartAt(root: LinearLayout, index: Int): SparklineView {
        val existing = root.getChildAt(index)
        if (existing is SparklineView) return existing

        val replacement = SparklineView(context)
        replacement.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(34)
        )
        if (existing == null) {
            root.addView(replacement)
        } else {
            root.removeViewAt(index)
            root.addView(replacement, index)
        }
        return replacement
    }

    private fun formattedValue(snapshot: MetricSnapshot, item: MetricDisplayItem): String {
        return when (item) {
            is MetricDisplayItem.Single -> {
                val reading = snapshot.readings[item.type]
                if (reading == null) {
                    context.getString(R.string.metric_empty)
                } else {
                    MetricText.format(context, reading)
                }
            }
            MetricDisplayItem.Network -> context.getString(
                R.string.metric_network_value,
                networkPart(snapshot.readings[MetricType.NETWORK_DOWN]),
                networkPart(snapshot.readings[MetricType.NETWORK_UP])
            )
        }
    }

    private fun networkPart(reading: MetricReading?): String {
        return if (reading is MetricReading.Available) {
            MetricFormatter.formatValue(reading)
        } else {
            context.getString(R.string.metric_empty)
        }
    }

    private fun chartSamples(item: MetricDisplayItem): List<Double> {
        return when (item) {
            is MetricDisplayItem.Single -> history.samples(item.type)
            MetricDisplayItem.Network -> history.combinedSamples(
                MetricType.NETWORK_DOWN,
                MetricType.NETWORK_UP
            )
        }
    }

    private fun rangeFor(item: MetricDisplayItem, samples: List<Double>): SparklineRange {
        return scaleTrackers.getOrPut(item) {
            when (item) {
                is MetricDisplayItem.Single -> when (item.type) {
                    MetricType.CPU, MetricType.GPU -> SparklineScaleTracker.fixed(0.0, 100.0)
                    MetricType.BATTERY_TEMP -> SparklineScaleTracker.fixed(0.0, 60.0)
                    MetricType.NETWORK_DOWN,
                    MetricType.NETWORK_UP,
                    MetricType.MEMORY,
                    MetricType.STORAGE -> SparklineScaleTracker.dynamic()
                }
                MetricDisplayItem.Network -> SparklineScaleTracker.dynamic(minimumMax = 1024.0)
            }
        }.rangeFor(samples)
    }

    private fun recordSnapshot(snapshot: MetricSnapshot) {
        if (lastRecordedSampleAtMillis == snapshot.sampledAtMillis) return
        history.record(snapshot)
        lastRecordedSampleAtMillis = snapshot.sampledAtMillis
    }

    private fun dp(value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private fun visibleItems(settings: AppSettings, expanded: Boolean): List<MetricDisplayItem> {
        val types = if (expanded) {
            settings.enabledMetrics
        } else {
            SettingsMutations.visibleCapsuleMetrics(settings)
        }
        return MetricDisplayItems.fromMetricTypes(types)
    }

    companion object {
        private const val CHART_ROW_TAG = "chart-row"

        internal fun alphaForOpacityPercent(opacityPercent: Int): Int {
            return opacityPercent.coerceIn(0, 100) * 255 / 100
        }
    }
}
