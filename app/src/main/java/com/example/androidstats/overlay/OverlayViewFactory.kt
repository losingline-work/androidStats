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
        root.elevation = dp(CAPSULE_ELEVATION_DP).toFloat()
        root.setPadding(
            dp(horizontalPadding),
            dp(verticalPadding),
            dp(horizontalPadding),
            dp(verticalPadding)
        )
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.argb(alphaForOpacityPercent(settings.opacityPercent), 18, 22, 30),
                Color.argb(alphaForOpacityPercent(settings.opacityPercent), 7, 9, 13)
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(CAPSULE_CORNER_RADIUS_DP).toFloat()
            setStroke(
                dp(CAPSULE_STROKE_WIDTH_DP),
                Color.argb(CAPSULE_STROKE_ALPHA, 255, 255, 255)
            )
        }
    }

    private fun renderRows(
        root: LinearLayout,
        snapshot: MetricSnapshot,
        settings: AppSettings,
        expanded: Boolean
    ) {
        recordSnapshot(snapshot, settings.refreshMillis)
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
            val row = collapsedTextRowAt(root, 0)
            while (row.childCount > items.size) {
                row.removeViewAt(row.childCount - 1)
            }
            items.forEachIndexed { index, item ->
                val textView = collapsedTextAt(row, index, isLast = index == items.lastIndex)
                configureCollapsedText(textView)
                textView.text = displayText(snapshot, item)
            }
            val item = items.first()
            val samples = chartSamples(item)
            collapsedChartAt(root, 1).setSamples(samples, rangeFor(item, samples))
        }
    }

    private fun collapsedTextRowAt(root: LinearLayout, index: Int): LinearLayout {
        val existing = root.getChildAt(index)
        if (existing is LinearLayout && existing.tag == COLLAPSED_TEXT_ROW_TAG) {
            applyCollapsedTextRowLayout(existing)
            return existing
        }

        val replacement = LinearLayout(context).apply {
            tag = COLLAPSED_TEXT_ROW_TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (existing == null) {
            root.addView(replacement)
        } else {
            root.removeViewAt(index)
            root.addView(replacement, index)
        }
        applyCollapsedTextRowLayout(replacement)
        return replacement
    }

    private fun applyCollapsedTextRowLayout(row: LinearLayout) {
        row.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(CAPSULE_TEXT_ROW_BOTTOM_MARGIN_DP)
        }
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

    private fun configureCollapsedText(textView: TextView) {
        configureText(textView)
        textView.textSize = 11.5f
        textView.setTextColor(Color.rgb(238, 246, 250))
        textView.setPadding(
            dp(CAPSULE_TEXT_CHIP_HORIZONTAL_PADDING_DP),
            dp(CAPSULE_TEXT_CHIP_VERTICAL_PADDING_DP),
            dp(CAPSULE_TEXT_CHIP_HORIZONTAL_PADDING_DP),
            dp(CAPSULE_TEXT_CHIP_VERTICAL_PADDING_DP)
        )
        textView.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(CAPSULE_TEXT_CHIP_RADIUS_DP).toFloat()
            setColor(Color.argb(CAPSULE_TEXT_CHIP_ALPHA, 255, 255, 255))
        }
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
            dp(CAPSULE_CHART_HEIGHT_DP)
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
                    MetricType.SCREEN_REFRESH_RATE -> SparklineScaleTracker.fixed(0.0, 240.0)
                    MetricType.NETWORK_DOWN,
                    MetricType.NETWORK_UP,
                    MetricType.MEMORY,
                    MetricType.STORAGE -> SparklineScaleTracker.dynamic()
                }
                MetricDisplayItem.Network -> SparklineScaleTracker.dynamic(minimumMax = 1024.0)
            }
        }.rangeFor(samples)
    }

    private fun recordSnapshot(snapshot: MetricSnapshot, refreshMillis: Long) {
        if (lastRecordedSampleAtMillis == snapshot.sampledAtMillis) return
        history.record(snapshot, refreshMillis)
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
        private const val CAPSULE_CORNER_RADIUS_DP = 10
        internal const val CAPSULE_HORIZONTAL_PADDING_DP = 6
        internal const val CAPSULE_VERTICAL_PADDING_DP = 9
        internal const val CAPSULE_ITEM_SPACING_DP = 7
        internal const val CAPSULE_TEXT_ROW_COUNT = 1
        internal const val CAPSULE_CHART_HEIGHT_DP = 48
        internal const val CAPSULE_STROKE_WIDTH_DP = 1
        internal const val CAPSULE_STROKE_ALPHA = 48
        internal const val CAPSULE_TEXT_CHIP_HORIZONTAL_PADDING_DP = 5
        internal const val CAPSULE_TEXT_CHIP_VERTICAL_PADDING_DP = 2
        private const val CAPSULE_TEXT_CHIP_RADIUS_DP = 6
        private const val CAPSULE_TEXT_CHIP_ALPHA = 28
        internal const val CAPSULE_TEXT_ROW_BOTTOM_MARGIN_DP = 6
        internal const val CAPSULE_ELEVATION_DP = 8
        internal const val COLLAPSED_TEXT_ROW_TAG = "collapsed-text-row"

        internal fun alphaForOpacityPercent(opacityPercent: Int): Int {
            return opacityPercent.coerceIn(0, 100) * 255 / 100
        }
    }
}
