package com.example.androidstats.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.androidstats.metrics.GpuMetricSource
import com.example.androidstats.metrics.MetricSources
import com.example.androidstats.metrics.MetricsRepository
import com.example.androidstats.metrics.advanced.SysfsGpuProvider
import com.example.androidstats.metrics.cpu.ProcCpuMetricSource
import com.example.androidstats.metrics.platform.AndroidBatteryMetricSource
import com.example.androidstats.metrics.platform.AndroidMemoryMetricSource
import com.example.androidstats.metrics.platform.AndroidNetworkMetricSource
import com.example.androidstats.metrics.platform.AndroidStorageMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason
import com.example.androidstats.settings.SharedPreferencesSettingsStore

class StatsOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: SharedPreferencesSettingsStore
    private lateinit var repository: MetricsRepository
    private lateinit var overlay: OverlayWindowController
    private var overlayRunning = false
    private var repositoryAdvancedModeEnabled = false

    private val tick = object : Runnable {
        override fun run() {
            val settings = store.load()
            syncRepository(settings.advancedModeEnabled)
            val snapshot = repository.snapshot(settings)
            if (overlay.update(snapshot, settings) != OverlayWindowResult.Visible) {
                stopOverlayService()
                return
            }
            handler.postDelayed(this, settings.refreshMillis)
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = SharedPreferencesSettingsStore(this)
        val settings = store.load()
        repository = MetricsRepository(defaultSources(settings.advancedModeEnabled))
        repositoryAdvancedModeEnabled = settings.advancedModeEnabled
        overlay = OverlayWindowController(
            context = this,
            onStateChanged = { state ->
                val current = store.load()
                store.save(current.copy(overlayX = state.x, overlayY = state.y))
            },
            onOpenSettings = {
                startActivity(Intent(this, com.example.androidstats.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            onWindowUnavailable = {
                stopOverlayService()
            }
        )
        if (overlay.show(repository.snapshot(settings), settings) != OverlayWindowResult.Visible) {
            stopOverlayService()
            return
        }
        startInForeground()
        overlayRunning = true
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopOverlayService()
            return START_NOT_STICKY
        }
        if (!overlayRunning) return START_NOT_STICKY
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (::overlay.isInitialized) {
            overlay.hide()
        }
        overlayRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startInForeground() {
        val notification = StatsNotificationFactory(this).create()
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this,
                StatsNotificationFactory.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(StatsNotificationFactory.NOTIFICATION_ID, notification)
        }
    }

    private fun stopOverlayService() {
        overlayRunning = false
        handler.removeCallbacks(tick)
        if (::overlay.isInitialized) {
            overlay.hide()
        }
        stopSelf()
    }

    private fun syncRepository(advancedModeEnabled: Boolean) {
        if (repositoryAdvancedModeEnabled == advancedModeEnabled) return
        repository = MetricsRepository(defaultSources(advancedModeEnabled))
        repositoryAdvancedModeEnabled = advancedModeEnabled
    }

    private fun defaultSources(advancedModeEnabled: Boolean): MetricSources {
        val unavailableGpu = object : GpuMetricSource {
            override fun readGpuUsagePercent(): MetricReading {
                return MetricReading.Unavailable(UnavailableReason.NotSupported)
            }
        }
        val gpuSource = if (advancedModeEnabled) {
            SysfsGpuProvider()
        } else {
            unavailableGpu
        }
        return MetricSources(
            cpu = object : com.example.androidstats.metrics.CpuMetricSource {
                private val source = ProcCpuMetricSource()
                override fun readCpuPercent() = source.readCpuPercent()
            },
            memory = AndroidMemoryMetricSource(this),
            battery = AndroidBatteryMetricSource(this),
            network = AndroidNetworkMetricSource(),
            storage = AndroidStorageMetricSource(),
            gpu = gpuSource
        )
    }

    companion object {
        const val ACTION_STOP = "com.example.androidstats.action.STOP_OVERLAY"
    }
}
