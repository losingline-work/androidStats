package com.example.androidstats.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StatusPanel(
            settings = settings,
            permissionState = permissionState,
            onStartOverlay = onStartOverlay,
            onStopOverlay = onStopOverlay,
            onOpenOverlayPermission = onOpenOverlayPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenBatterySettings = onOpenBatterySettings
        )

        SectionTitle(stringResource(R.string.capsule_preview))
        CapsulePreview(settings)

        SectionTitle(stringResource(R.string.section_metrics))
        MetricGrid(settings, onSettingsChanged)

        SectionTitle(stringResource(R.string.section_capsule))
        CapsuleMetricList(settings, onSettingsChanged)

        ControlsSection(settings, onSettingsChanged)

        GpuDeviceNodeSection(settings, onSettingsChanged)
    }
}

@Composable
private fun StatusPanel(
    settings: AppSettings,
    permissionState: PermissionState,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(
                        R.string.metrics_enabled_count,
                        settings.enabledMetrics.size,
                        MetricType.entries.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStartOverlay, enabled = permissionState.canDrawOverlays) {
                    Text(stringResource(R.string.action_start))
                }
                OutlinedButton(onClick = onStopOverlay) {
                    Text(stringResource(R.string.action_stop))
                }
            }
        }

        SectionTitle(stringResource(R.string.section_status))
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
    }
}

@Composable
private fun CapsulePreview(settings: AppSettings) {
    val visibleMetrics = SettingsMutations.visibleCapsuleMetrics(settings)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF14161A),
        border = BorderStroke(1.dp, Color(0xFF2E333A))
    ) {
        if (visibleMetrics.isEmpty()) {
            Text(
                stringResource(R.string.metric_empty),
                modifier = Modifier.padding(14.dp),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleMetrics.forEach { type ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF20242B))
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            stringResource(MetricText.labelRes(type)),
                            color = Color(0xFFB7F7EA),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            stringResource(R.string.metric_empty),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGrid(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricType.entries.chunked(2).forEach { rowTypes ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowTypes.forEach { type ->
                    MetricToggleChip(
                        type = type,
                        checked = type in settings.enabledMetrics,
                        modifier = Modifier.weight(1f),
                        onCheckedChange = { enabled ->
                            onSettingsChanged(SettingsMutations.setMetricEnabled(settings, type, enabled))
                        }
                    )
                }
                if (rowTypes.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MetricToggleChip(
    type: MetricType,
    checked: Boolean,
    modifier: Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    FilterChip(
        modifier = modifier,
        selected = checked,
        onClick = { onCheckedChange(!checked) },
        label = { Text(stringResource(MetricText.labelRes(type))) }
    )
}

@Composable
private fun CapsuleMetricList(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
    val visibleCapsuleMetrics = SettingsMutations.visibleCapsuleMetrics(settings)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        visibleCapsuleMetrics.forEach { type ->
            val index = visibleCapsuleMetrics.indexOf(type)
            CapsuleMetricRow(
                type = type,
                checked = true,
                modifier = Modifier.testTag("capsule-selected-${type.name}"),
                onCheckedChange = { visible ->
                    onSettingsChanged(SettingsMutations.setCapsuleMetricVisible(settings, type, visible))
                },
                onMoveUp = {
                    onSettingsChanged(
                        SettingsMutations.moveCapsuleMetric(settings, type, CapsuleMetricMoveDirection.Up)
                    )
                },
                onMoveDown = {
                    onSettingsChanged(
                        SettingsMutations.moveCapsuleMetric(settings, type, CapsuleMetricMoveDirection.Down)
                    )
                },
                moveUpEnabled = index > 0,
                moveDownEnabled = index in 0 until visibleCapsuleMetrics.lastIndex
            )
        }
        settings.enabledMetrics
            .filterNot { it in visibleCapsuleMetrics }
            .forEach { type ->
                CapsuleMetricRow(
                    type = type,
                    checked = false,
                    onCheckedChange = { visible ->
                        onSettingsChanged(SettingsMutations.setCapsuleMetricVisible(settings, type, visible))
                    }
                )
            }
    }
}

@Composable
private fun CapsuleMetricRow(
    type: MetricType,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    moveUpEnabled: Boolean = false,
    moveDownEnabled: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(stringResource(MetricText.labelRes(type)), modifier = Modifier.weight(1f))
        if (checked) {
            OutlinedButton(onClick = onMoveUp, enabled = moveUpEnabled) {
                Text(stringResource(R.string.action_up))
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedButton(onClick = onMoveDown, enabled = moveDownEnabled) {
                Text(stringResource(R.string.action_down))
            }
        }
    }
}

@Composable
private fun ControlsSection(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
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

    Spacer(modifier = Modifier.height(2.dp))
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
}

@Composable
private fun GpuDeviceNodeSection(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
    SectionTitle(stringResource(R.string.advanced_mode))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.metric_gpu), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.gpu_device_nodes_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = settings.advancedModeEnabled,
            onCheckedChange = { onSettingsChanged(settings.copy(advancedModeEnabled = it)) }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
        Text(stringResource(R.string.permission_status, label, status), modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onClick, enabled = !granted) {
            Text(stringResource(R.string.action_open))
        }
    }
}
