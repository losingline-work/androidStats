package com.example.androidstats.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.androidstats.R
import com.example.androidstats.model.MetricText
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.CapsuleMetricMoveDirection
import com.example.androidstats.settings.SettingsMutations
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissionState: PermissionState,
    onSettingsChanged: (AppSettings) -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)

        SectionTitle(stringResource(R.string.section_overlay))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onStartOverlay, enabled = permissionState.canDrawOverlays) {
                Text(stringResource(R.string.action_start))
            }
            OutlinedButton(onClick = onStopOverlay) {
                Text(stringResource(R.string.action_stop))
            }
        }
        PermissionRow(
            stringResource(R.string.permission_draw_over_apps),
            permissionState.canDrawOverlays,
            onOpenOverlayPermission
        )
        PermissionRow(
            stringResource(R.string.permission_notifications),
            permissionState.canPostNotifications,
            onRequestNotificationPermission
        )
        PermissionRow(
            stringResource(R.string.permission_battery_unrestricted),
            permissionState.ignoringBatteryOptimizations,
            onOpenBatterySettings
        )

        SectionTitle(stringResource(R.string.section_metrics))
        MetricType.entries.forEach { type ->
            val checked = type in settings.enabledMetrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { enabled ->
                        onSettingsChanged(SettingsMutations.setMetricEnabled(settings, type, enabled))
                    }
                )
                Text(stringResource(MetricText.labelRes(type)))
            }
        }

        SectionTitle(stringResource(R.string.section_capsule))
        val visibleCapsuleMetrics = SettingsMutations.visibleCapsuleMetrics(settings)
        visibleCapsuleMetrics.forEach { type ->
            val index = visibleCapsuleMetrics.indexOf(type)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capsule-selected-${type.name}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = true,
                    onCheckedChange = { visible ->
                        onSettingsChanged(SettingsMutations.setCapsuleMetricVisible(settings, type, visible))
                    }
                )
                Text(stringResource(MetricText.labelRes(type)), modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        onSettingsChanged(
                            SettingsMutations.moveCapsuleMetric(
                                settings,
                                type,
                                CapsuleMetricMoveDirection.Up
                            )
                        )
                    },
                    enabled = index > 0
                ) {
                    Text(stringResource(R.string.action_up))
                }
                OutlinedButton(
                    onClick = {
                        onSettingsChanged(
                            SettingsMutations.moveCapsuleMetric(
                                settings,
                                type,
                                CapsuleMetricMoveDirection.Down
                            )
                        )
                    },
                    enabled = index in 0 until visibleCapsuleMetrics.lastIndex
                ) {
                    Text(stringResource(R.string.action_down))
                }
            }
        }
        settings.enabledMetrics
            .filterNot { it in visibleCapsuleMetrics }
            .forEach { type ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = false,
                        onCheckedChange = { visible ->
                            onSettingsChanged(
                                SettingsMutations.setCapsuleMetricVisible(settings, type, visible)
                            )
                        }
                    )
                    Text(stringResource(MetricText.labelRes(type)), modifier = Modifier.weight(1f))
                }
            }

        Text(
            stringResource(R.string.opacity_percent, settings.opacityPercent),
            style = MaterialTheme.typography.bodyLarge
        )
        Slider(
            value = settings.opacityPercent.toFloat(),
            onValueChange = { value ->
                onSettingsChanged(SettingsMutations.setOpacityPercent(settings, value.roundToInt()))
            },
            valueRange = 0f..100f,
            steps = 9
        )

        SectionTitle(stringResource(R.string.section_refresh))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(500L, 1_000L, 2_000L, 5_000L).forEach { millis ->
                FilterChip(
                    selected = settings.refreshMillis == millis,
                    onClick = { onSettingsChanged(settings.copy(refreshMillis = millis)) },
                    label = { Text("${millis / 1000.0}s") }
                )
            }
        }

        SectionTitle(stringResource(R.string.section_advanced))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.advanced_mode), modifier = Modifier.weight(1f))
            Switch(
                checked = settings.advancedModeEnabled,
                onCheckedChange = { onSettingsChanged(settings.copy(advancedModeEnabled = it)) }
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val status = stringResource(
            if (granted) R.string.permission_ok else R.string.permission_missing
        )
        Text(stringResource(R.string.permission_status, label, status))
        OutlinedButton(onClick = onClick, enabled = !granted) {
            Text(stringResource(R.string.action_open))
        }
    }
}
