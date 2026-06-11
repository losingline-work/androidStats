package com.example.androidstats.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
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
        composeRule.onNodeWithText("Capsule").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Opacity: 92%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Advanced").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun canScrollToAdvancedSectionOnSmallScreens() {
        composeRule.setContent {
            Box(modifier = Modifier.height(240.dp)) {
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
        }

        composeRule.onNodeWithText("Advanced").performScrollTo().assertIsDisplayed()
    }
}
