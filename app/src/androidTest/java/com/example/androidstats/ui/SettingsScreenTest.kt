package com.example.androidstats.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.androidstats.settings.AppSettings
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsSettingsSections() {
        composeRule.setContent {
            SettingsScreen(
                settings = AppSettings(),
                onSettingsChanged = {},
                onStartOverlay = {},
                onStopOverlay = {},
                permissionState = PermissionState(
                    canDrawOverlays = false,
                    canPostNotifications = false,
                    ignoringBatteryOptimizations = false
                ),
                onOpenOverlayPermission = {},
                onRequestNotificationPermission = {},
                onOpenBatterySettings = {}
            )
        }

        composeRule.onNodeWithText("Android Stats").assertIsDisplayed()
        composeRule.onNodeWithText("Overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Metrics").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").assertIsDisplayed()
    }
}
