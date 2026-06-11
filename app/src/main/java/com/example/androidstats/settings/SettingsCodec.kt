package com.example.androidstats.settings

import com.example.androidstats.model.MetricType

object SettingsCodec {
    fun encode(settings: AppSettings): String {
        return listOf(
            settings.enabledMetrics.joinToString(",") { it.name },
            settings.capsuleMetrics.joinToString(",") { it.name },
            settings.refreshMillis.toString(),
            settings.overlayX.toString(),
            settings.overlayY.toString(),
            settings.advancedModeEnabled.toString(),
            settings.opacityPercent.toString()
        ).joinToString("|")
    }

    fun decode(raw: String): AppSettings {
        val parts = raw.split("|")
        require(parts.size == 7) { "Invalid settings payload" }
        return AppSettings(
            enabledMetrics = decodeMetrics(parts[0]),
            capsuleMetrics = decodeMetrics(parts[1]),
            refreshMillis = parts[2].toLong(),
            overlayX = parts[3].toInt(),
            overlayY = parts[4].toInt(),
            advancedModeEnabled = parts[5].toBooleanStrict(),
            opacityPercent = parts[6].toInt()
        )
    }

    private fun decodeMetrics(raw: String): List<MetricType> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { MetricType.valueOf(it) }
    }
}
