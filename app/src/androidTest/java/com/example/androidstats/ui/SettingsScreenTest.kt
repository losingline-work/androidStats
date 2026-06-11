package com.example.androidstats.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.androidstats.model.MetricType
import com.example.androidstats.settings.AppSettings
import org.junit.Assert.assertTrue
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
        composeRule.onNodeWithText("Status").assertIsDisplayed()
        composeRule.onNodeWithText("Capsule preview").assertIsDisplayed()
        composeRule.onNodeWithText("CPU: --").assertIsDisplayed()
        composeRule.onNodeWithText("Metrics").assertIsDisplayed()
        composeRule.onNodeWithText("Capsule").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Opacity: 92%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("GPU device nodes").performScrollTo().assertIsDisplayed()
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

        composeRule.onNodeWithText("GPU device nodes").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun capsuleSelectedRowsFollowCapsuleOrder() {
        composeRule.setContent {
            SettingsScreen(
                settings = AppSettings(
                    enabledMetrics = listOf(MetricType.CPU, MetricType.MEMORY, MetricType.BATTERY_TEMP),
                    capsuleMetrics = listOf(MetricType.BATTERY_TEMP, MetricType.CPU)
                ),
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

        composeRule.onNodeWithText("Capsule").performScrollTo()

        val batteryTop = composeRule
            .onNodeWithTag("capsule-selected-BATTERY_TEMP", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
            .top
        val cpuTop = composeRule
            .onNodeWithTag("capsule-selected-CPU", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
            .top

        assertTrue("BATTERY_TEMP row should render above CPU row", batteryTop < cpuTop)
    }
}
