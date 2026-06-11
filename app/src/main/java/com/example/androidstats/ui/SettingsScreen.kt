package com.example.androidstats.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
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
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Android Stats", style = MaterialTheme.typography.headlineMedium)

        SectionTitle("Overlay")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onStartOverlay, enabled = permissionState.canDrawOverlays) {
                Text("Start")
            }
            OutlinedButton(onClick = onStopOverlay) {
                Text("Stop")
            }
        }
        PermissionRow("Draw over apps", permissionState.canDrawOverlays, onOpenOverlayPermission)
        PermissionRow("Notifications", permissionState.canPostNotifications, onRequestNotificationPermission)
        PermissionRow("Battery unrestricted", permissionState.ignoringBatteryOptimizations, onOpenBatterySettings)

        SectionTitle("Metrics")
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
                Text(type.label)
            }
        }

        SectionTitle("Capsule")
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
                Text(type.label, modifier = Modifier.weight(1f))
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
                    Text("Up")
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
                    Text("Down")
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
                    Text(type.label, modifier = Modifier.weight(1f))
                }
            }

        Text("Opacity: ${settings.opacityPercent}%", style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = settings.opacityPercent.toFloat(),
            onValueChange = { value ->
                onSettingsChanged(SettingsMutations.setOpacityPercent(settings, value.roundToInt()))
            },
            valueRange = 0f..100f,
            steps = 9
        )

        SectionTitle("Refresh")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(500L, 1_000L, 2_000L, 5_000L).forEach { millis ->
                FilterChip(
                    selected = settings.refreshMillis == millis,
                    onClick = { onSettingsChanged(settings.copy(refreshMillis = millis)) },
                    label = { Text("${millis / 1000.0}s") }
                )
            }
        }

        SectionTitle("Advanced")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Advanced mode", modifier = Modifier.weight(1f))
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
        Text("$label: ${if (granted) "OK" else "Missing"}")
        OutlinedButton(onClick = onClick, enabled = !granted) {
            Text("Open")
        }
    }
}
