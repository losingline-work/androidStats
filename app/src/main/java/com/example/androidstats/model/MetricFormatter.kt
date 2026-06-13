package com.example.androidstats.model

import java.util.Locale
import kotlin.math.roundToLong

object MetricFormatter {
    fun format(type: MetricType, reading: MetricReading): String {
        return when (reading) {
            is MetricReading.Available -> formatValue(reading)
            is MetricReading.Unavailable -> "Unavailable: ${formatReason(reading.reason)}"
        }
    }

    fun formatValue(reading: MetricReading.Available): String {
        return when (reading.unit) {
            "%" -> "${reading.value.roundToLong()}%"
            "bytes" -> formatBytes(reading.value)
            "celsius" -> String.format(Locale.US, "%.1f C", reading.value)
            "bytes_per_second" -> "${formatBytes(reading.value)}/s"
            "hertz" -> formatHertz(reading.value)
            else -> "${reading.value} ${reading.unit}"
        }
    }

    private fun formatHertz(hertz: Double): String {
        return if (kotlin.math.abs(hertz - hertz.roundToLong()) < 0.05) {
            "${hertz.roundToLong()} Hz"
        } else {
            String.format(Locale.US, "%.1f Hz", hertz)
        }
    }

    private fun formatBytes(bytes: Double): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> "${(bytes / kb).roundToLong()} KB"
            else -> "${bytes.roundToLong()} B"
        }
    }

    private fun formatReason(reason: UnavailableReason): String {
        return when (reason) {
            UnavailableReason.PermissionMissing -> "permission missing"
            UnavailableReason.NotSupported -> "not supported"
            UnavailableReason.SourceMissing -> "source missing"
            is UnavailableReason.ReadFailed -> "read failed: ${reason.message}"
        }
    }
}
