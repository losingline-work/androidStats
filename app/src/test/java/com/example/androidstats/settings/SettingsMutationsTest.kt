package com.example.androidstats.settings

import com.example.androidstats.model.MetricType
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMutationsTest {
    @Test
    fun disablingMetricRemovesItFromCapsuleMetrics() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.BATTERY_TEMP),
            capsuleMetrics = listOf(MetricType.CPU, MetricType.MEMORY)
        )

        val updated = SettingsMutations.setMetricEnabled(settings, MetricType.CPU, false)

        assertEquals(listOf(MetricType.MEMORY, MetricType.BATTERY_TEMP), updated.enabledMetrics)
        assertEquals(listOf(MetricType.MEMORY), updated.capsuleMetrics)
    }

    @Test
    fun visibleCapsuleMetricsOnlyIncludesEnabledMetrics() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.MEMORY),
            capsuleMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.CPU)
        )

        assertEquals(listOf(MetricType.MEMORY), SettingsMutations.visibleCapsuleMetrics(settings))
    }

    @Test
    fun capsuleMetricCanOnlyBeEnabledWhenMetricIsEnabled() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.CPU),
            capsuleMetrics = emptyList()
        )

        val enabled = SettingsMutations.setCapsuleMetricVisible(settings, MetricType.CPU, true)
        val ignored = SettingsMutations.setCapsuleMetricVisible(enabled, MetricType.MEMORY, true)

        assertEquals(listOf(MetricType.CPU), enabled.capsuleMetrics)
        assertEquals(listOf(MetricType.CPU), ignored.capsuleMetrics)
    }

    @Test
    fun movingCapsuleMetricChangesOrderWithinVisibleMetrics() {
        val settings = AppSettings(
            enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.BATTERY_TEMP),
            capsuleMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.BATTERY_TEMP)
        )

        val movedUp = SettingsMutations.moveCapsuleMetric(
            settings = settings,
            type = MetricType.BATTERY_TEMP,
            direction = CapsuleMetricMoveDirection.Up
        )
        val movedDown = SettingsMutations.moveCapsuleMetric(
            settings = movedUp,
            type = MetricType.BATTERY_TEMP,
            direction = CapsuleMetricMoveDirection.Down
        )

        assertEquals(
            listOf(MetricType.CPU, MetricType.BATTERY_TEMP, MetricType.MEMORY),
            movedUp.capsuleMetrics
        )
        assertEquals(
            listOf(MetricType.CPU, MetricType.MEMORY, MetricType.BATTERY_TEMP),
            movedDown.capsuleMetrics
        )
    }

    @Test
    fun opacityIsClampedToSupportedRange() {
        assertEquals(0, SettingsMutations.setOpacityPercent(AppSettings(), -10).opacityPercent)
        assertEquals(100, SettingsMutations.setOpacityPercent(AppSettings(), 120).opacityPercent)
    }
}
