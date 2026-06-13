package com.example.androidstats.model

import android.content.Context
import androidx.annotation.StringRes
import com.example.androidstats.R

object MetricText {
    @StringRes
    fun labelRes(type: MetricType): Int {
        return when (type) {
            MetricType.CPU -> R.string.metric_cpu
            MetricType.MEMORY -> R.string.metric_memory
            MetricType.BATTERY_TEMP -> R.string.metric_battery
            MetricType.NETWORK_DOWN -> R.string.metric_network_down
            MetricType.NETWORK_UP -> R.string.metric_network_up
            MetricType.STORAGE -> R.string.metric_storage
            MetricType.GPU -> R.string.metric_gpu
            MetricType.SCREEN_REFRESH_RATE -> R.string.metric_screen_refresh_rate
        }
    }

    @StringRes
    fun labelRes(item: MetricDisplayItem): Int {
        return when (item) {
            is MetricDisplayItem.Single -> labelRes(item.type)
            MetricDisplayItem.Network -> R.string.metric_network
        }
    }

    @StringRes
    fun reasonRes(reason: UnavailableReason): Int {
        return when (reason) {
            UnavailableReason.PermissionMissing -> R.string.unavailable_permission_missing
            UnavailableReason.NotSupported -> R.string.unavailable_not_supported
            UnavailableReason.SourceMissing -> R.string.unavailable_source_missing
            is UnavailableReason.ReadFailed -> R.string.unavailable_read_failed
        }
    }

    fun label(context: Context, type: MetricType): String {
        return context.getString(labelRes(type))
    }

    fun format(context: Context, reading: MetricReading): String {
        return when (reading) {
            is MetricReading.Available -> MetricFormatter.formatValue(reading)
            is MetricReading.Unavailable -> context.getString(
                R.string.unavailable_format,
                reason(context, reading.reason)
            )
        }
    }

    private fun reason(context: Context, reason: UnavailableReason): String {
        return when (reason) {
            is UnavailableReason.ReadFailed -> context.getString(reasonRes(reason), reason.message)
            else -> context.getString(reasonRes(reason))
        }
    }
}
