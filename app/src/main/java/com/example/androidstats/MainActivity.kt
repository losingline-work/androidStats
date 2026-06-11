package com.example.androidstats

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.androidstats.settings.AppSettings
import com.example.androidstats.settings.SharedPreferencesSettingsStore
import com.example.androidstats.ui.AppRoot
import com.example.androidstats.ui.PermissionState

class MainActivity : ComponentActivity() {
    private lateinit var store: SharedPreferencesSettingsStore
    private var currentSettings = AppSettings()

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { recreate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SharedPreferencesSettingsStore(this)
        currentSettings = store.load()
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::store.isInitialized) {
            currentSettings = store.load()
            render()
        }
    }

    private fun render() {
        setContent {
            AppRoot(
                settings = currentSettings,
                permissionState = readPermissionState(),
                onSettingsChanged = { settings ->
                    currentSettings = settings
                    store.save(settings)
                    render()
                },
                onStartOverlay = { startOverlayService() },
                onStopOverlay = { stopOverlayService() },
                onOpenOverlayPermission = { openOverlayPermission() },
                onRequestNotificationPermission = { requestNotificationPermission() },
                onOpenBatterySettings = { openBatterySettings() }
            )
        }
    }

    private fun readPermissionState(): PermissionState {
        val power = getSystemService(PowerManager::class.java)
        val canPostNotifications = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return PermissionState(
            canDrawOverlays = Settings.canDrawOverlays(this),
            canPostNotifications = canPostNotifications,
            ignoringBatteryOptimizations = power?.isIgnoringBatteryOptimizations(packageName) == true
        )
    }

    private fun startOverlayService() {
        val serviceClass = overlayServiceClassOrNull() ?: return
        val intent = Intent(this, serviceClass)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopOverlayService() {
        val serviceClass = overlayServiceClassOrNull() ?: return
        val intent = Intent(this, serviceClass)
        stopService(intent)
    }

    private fun overlayServiceClassOrNull(): Class<*>? =
        runCatching { Class.forName("com.example.androidstats.overlay.StatsOverlayService") }.getOrNull()

    private fun openOverlayPermission() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openBatterySettings() {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}
