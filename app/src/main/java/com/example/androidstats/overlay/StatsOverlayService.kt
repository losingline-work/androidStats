package com.example.androidstats.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.androidstats.metrics.MetricSources
import com.example.androidstats.metrics.MetricsRepository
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

    private val tick = object : Runnable {
        override fun run() {
            val settings = store.load()
            val snapshot = repository.snapshot(settings)
            overlay.update(snapshot, settings)
            handler.postDelayed(this, settings.refreshMillis)
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = SharedPreferencesSettingsStore(this)
        repository = MetricsRepository(defaultSources())
        overlay = OverlayWindowController(
            context = this,
            onStateChanged = { state ->
                val current = store.load()
                store.save(current.copy(overlayX = state.x, overlayY = state.y))
            },
            onOpenSettings = {
                startActivity(Intent(this, com.example.androidstats.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        )
        startInForeground()
        val settings = store.load()
        overlay.show(repository.snapshot(settings), settings)
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        overlay.hide()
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

    private fun defaultSources(): MetricSources {
        val unavailableGpu = object : com.example.androidstats.metrics.GpuMetricSource {
            override fun readGpuUsagePercent(): MetricReading {
                return MetricReading.Unavailable(UnavailableReason.NotSupported)
            }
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
            gpu = unavailableGpu
        )
    }

    companion object {
        const val ACTION_STOP = "com.example.androidstats.action.STOP_OVERLAY"
    }
}
