package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
        configureRoot(root, settings, expanded)
        renderRows(root, snapshot, settings, expanded)
        return root
    }

    fun update(view: View, snapshot: MetricSnapshot, settings: AppSettings, expanded: Boolean): Boolean {
        val root = view as? LinearLayout ?: return false
        configureRoot(root, settings, expanded)
        renderRows(root, snapshot, settings, expanded)
        return true
    }

    private fun configureRoot(root: LinearLayout, settings: AppSettings, expanded: Boolean) {
        val horizontalPadding = if (expanded) {
            EXPANDED_HORIZONTAL_PADDING_DP
        } else {
            CAPSULE_HORIZONTAL_PADDING_DP
        }
        val verticalPadding = if (expanded) {
            EXPANDED_VERTICAL_PADDING_DP
        } else {
            CAPSULE_VERTICAL_PADDING_DP
        }
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_VERTICAL
        root.setPadding(
            dp(horizontalPadding),
            dp(verticalPadding),
            dp(horizontalPadding),
            dp(verticalPadding)
        )
        root.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(CAPSULE_CORNER_RADIUS_DP).toFloat()
            setColor(Color.argb(alphaForOpacityPercent(settings.opacityPercent), 20, 22, 26))
        }
    }

    private fun renderRows(
        root: LinearLayout,
        snapshot: MetricSnapshot,
        settings: AppSettings,
        expanded: Boolean
    ) {
        recordSnapshot(snapshot)
        val items = visibleItems(settings, expanded)
        val rowCount = if (expanded) {
            items.size
        } else if (items.isNotEmpty()) {
            2
        } else {
            0
        }
        while (root.childCount > rowCount) {
            root.removeViewAt(root.childCount - 1)
        }
        if (expanded) {
            items.forEachIndexed { index, item ->
                val text = displayText(snapshot, item)
                val samples = chartSamples(item)
                val row = chartRowAt(root, index)
                rowLabel(row).text = text
                rowSparkline(row).setSamples(samples, rangeFor(item, samples))
            }
        }

        if (!expanded && items.isNotEmpty()) {
            val group = collapsedTextGroupAt(root, 0)
            val rows = items.chunked(CAPSULE_ITEMS_PER_TEXT_ROW)
            while (group.childCount > rows.size) {
                group.removeViewAt(group.childCount - 1)
            }
            rows.forEachIndexed { rowIndex, rowItems ->
                val row = collapsedTextRowAt(group, rowIndex, isLast = rowIndex == rows.lastIndex)
                while (row.childCount > rowItems.size) {
                    row.removeViewAt(row.childCount - 1)
                }
                rowItems.forEachIndexed { columnIndex, item ->
                    val textView = collapsedTextAt(
                        row,
                        columnIndex,
                        isLast = columnIndex == rowItems.lastIndex
                    )
                    configureText(textView)
                    textView.text = displayText(snapshot, item)
                }
            }
            val item = items.first()
            val samples = chartSamples(item)
            collapsedChartAt(root, 1).setSamples(samples, rangeFor(item, samples))
        }
    }

    private fun collapsedTextGroupAt(root: LinearLayout, index: Int): LinearLayout {
        val existing = root.getChildAt(index)
        if (existing is LinearLayout && existing.tag == COLLAPSED_TEXT_GROUP_TAG) {
            return existing
        }

        val replacement = LinearLayout(context).apply {
            tag = COLLAPSED_TEXT_GROUP_TAG
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (existing == null) {
            root.addView(replacement)
        } else {
            root.removeViewAt(index)
            root.addView(replacement, index)
        }
        return replacement
    }

    private fun collapsedTextRowAt(group: LinearLayout, index: Int, isLast: Boolean): LinearLayout {
        val existing = group.getChildAt(index)
        val row = if (existing is LinearLayout && existing.tag == COLLAPSED_TEXT_ROW_TAG) {
            existing
        } else {
            LinearLayout(context).also { replacement ->
                replacement.tag = COLLAPSED_TEXT_ROW_TAG
                replacement.orientation = LinearLayout.HORIZONTAL
                replacement.gravity = Gravity.CENTER_VERTICAL
                if (existing == null) {
                    group.addView(replacement)
                } else {
                    group.removeViewAt(index)
                    group.addView(replacement, index)
                }
            }
        }
        row.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = if (isLast) 0 else dp(CAPSULE_TEXT_ROW_SPACING_DP)
        }
        return row
    }

    private fun collapsedTextAt(row: LinearLayout, index: Int, isLast: Boolean): TextView {
        val existing = row.getChildAt(index)
        val textView = if (existing is TextView) {
            existing
        } else {
            TextView(context).also { replacement ->
                if (existing == null) {
                    row.addView(replacement)
                } else {
                    row.removeViewAt(index)
                    row.addView(replacement, index)
                }
            }
        }
        textView.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = if (isLast) 0 else dp(CAPSULE_ITEM_SPACING_DP)
        }
        return textView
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
        textView.maxLines = 1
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

    private fun displayText(snapshot: MetricSnapshot, item: MetricDisplayItem): String {
        val label = context.getString(MetricText.labelRes(item))
        return context.getString(R.string.metric_line, label, formattedValue(snapshot, item))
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
        private const val EXPANDED_HORIZONTAL_PADDING_DP = 10
        private const val EXPANDED_VERTICAL_PADDING_DP = 7
        private const val CHART_ROW_TAG = "chart-row"
        private const val CAPSULE_CORNER_RADIUS_DP = 18
        internal const val CAPSULE_HORIZONTAL_PADDING_DP = 6
        internal const val CAPSULE_VERTICAL_PADDING_DP = 9
        internal const val CAPSULE_ITEM_SPACING_DP = 7
        private const val CAPSULE_TEXT_ROW_SPACING_DP = 2
        internal const val CAPSULE_ITEMS_PER_TEXT_ROW = 2
        private const val COLLAPSED_TEXT_GROUP_TAG = "collapsed-text-group"
        internal const val COLLAPSED_TEXT_ROW_TAG = "collapsed-text-row"

        internal fun alphaForOpacityPercent(opacityPercent: Int): Int {
            return opacityPercent.coerceIn(0, 100) * 255 / 100
        }
    }
}
