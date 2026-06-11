package com.example.androidstats.settings

import com.example.androidstats.model.MetricType

enum class CapsuleMetricMoveDirection {
    Up,
    Down
}

object SettingsMutations {
    fun setMetricEnabled(settings: AppSettings, type: MetricType, enabled: Boolean): AppSettings {
        val enabledMetrics = if (enabled) {
            (settings.enabledMetrics + type).distinct()
        } else {
            settings.enabledMetrics.filterNot { it == type }
        }
        val capsuleMetrics = if (enabled) {
            settings.capsuleMetrics
        } else {
            settings.capsuleMetrics.filterNot { it == type }
        }
        return settings.copy(
            enabledMetrics = enabledMetrics,
            capsuleMetrics = capsuleMetrics
        )
    }

    fun setCapsuleMetricVisible(settings: AppSettings, type: MetricType, visible: Boolean): AppSettings {
        val capsuleMetrics = when {
            visible && type in settings.enabledMetrics -> (settings.capsuleMetrics + type).distinct()
            visible -> settings.capsuleMetrics
            else -> settings.capsuleMetrics.filterNot { it == type }
        }
        return settings.copy(capsuleMetrics = capsuleMetrics)
    }

    fun moveCapsuleMetric(
        settings: AppSettings,
        type: MetricType,
        direction: CapsuleMetricMoveDirection
    ): AppSettings {
        val metrics = visibleCapsuleMetrics(settings).toMutableList()
        val index = metrics.indexOf(type)
        if (index == -1) return settings.copy(capsuleMetrics = metrics)
        val targetIndex = when (direction) {
            CapsuleMetricMoveDirection.Up -> index - 1
            CapsuleMetricMoveDirection.Down -> index + 1
        }
        if (targetIndex !in metrics.indices) return settings.copy(capsuleMetrics = metrics)
        metrics[index] = metrics[targetIndex]
        metrics[targetIndex] = type
        return settings.copy(capsuleMetrics = metrics)
    }

    fun visibleCapsuleMetrics(settings: AppSettings): List<MetricType> {
        return settings.capsuleMetrics
            .distinct()
            .filter { it in settings.enabledMetrics }
    }

    fun setOpacityPercent(settings: AppSettings, opacityPercent: Int): AppSettings {
        return settings.copy(opacityPercent = opacityPercent.coerceIn(0, 100))
    }
}
