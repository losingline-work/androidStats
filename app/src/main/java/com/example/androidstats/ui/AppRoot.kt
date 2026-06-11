package com.example.androidstats.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.example.androidstats.settings.AppSettings

@Composable
fun AppRoot(
    settings: AppSettings,
    permissionState: PermissionState,
    onSettingsChanged: (AppSettings) -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    MaterialTheme {
        Surface {
            SettingsScreen(
                settings = settings,
                permissionState = permissionState,
                onSettingsChanged = onSettingsChanged,
                onStartOverlay = onStartOverlay,
                onStopOverlay = onStopOverlay,
                onOpenOverlayPermission = onOpenOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onOpenBatterySettings = onOpenBatterySettings
            )
        }
    }
}
