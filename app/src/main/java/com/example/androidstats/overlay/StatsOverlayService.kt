package com.example.androidstats.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.androidstats.metrics.GpuMetricSource
import com.example.androidstats.metrics.MetricSources
import com.example.androidstats.metrics.MetricsRepository
import com.example.androidstats.metrics.advanced.SysfsGpuProvider
import com.example.androidstats.metrics.cpu.FallbackCpuMetricSource
import com.example.androidstats.metrics.cpu.ProcCpuMetricSource
import com.example.androidstats.metrics.cpu.SysfsCpuFrequencyMetricSource
import com.example.androidstats.metrics.platform.AndroidBatteryMetricSource
import com.example.androidstats.metrics.platform.AndroidMemoryMetricSource
import com.example.androidstats.metrics.platform.AndroidNetworkMetricSource
import com.example.androidstats.metrics.platform.AndroidScreenRefreshRateMetricSource
import com.example.androidstats.metrics.platform.AndroidStorageMetricSource
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.MetricSnapshot
import com.example.androidstats.model.UnavailableReason
import com.example.androidstats.settings.SharedPreferencesSettingsStore

class StatsOverlayService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var samplingThread: HandlerThread
    private lateinit var samplingHandler: Handler
    private lateinit var store: SharedPreferencesSettingsStore
    private lateinit var repository: MetricsRepository
    private lateinit var overlay: OverlayWindowController
    @Volatile
    private var overlayRunning = false
    private var overlayVisible = false
    private var repositoryAdvancedModeEnabled = false

    private val tick = object : Runnable {
        override fun run() {
            if (!overlayRunning) return
            val sample = try {
                val settings = store.load()
                syncRepository(settings.advancedModeEnabled)
                OverlaySample(
                    settings = settings,
                    snapshot = repository.snapshot(settings)
                )
            } catch (_: Exception) {
                mainHandler.post { stopOverlayService() }
                return
            }
            mainHandler.post { renderSample(sample) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        samplingThread = HandlerThread("AndroidStatsSampler").apply { start() }
        samplingHandler = Handler(samplingThread.looper)
        store = SharedPreferencesSettingsStore(this)
        repository = MetricsRepository(defaultSources(advancedModeEnabled = false))
        repositoryAdvancedModeEnabled = false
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
        startInForeground()
        overlayRunning = true
        scheduleNextSample(delayMillis = 0L)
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
        mainHandler.removeCallbacksAndMessages(null)
        shutdownSamplingThread()
        if (::overlay.isInitialized) {
            overlay.hide()
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        overlayRunning = false
        overlayVisible = false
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
        overlayVisible = false
        mainHandler.removeCallbacksAndMessages(null)
        shutdownSamplingThread()
        if (::overlay.isInitialized) {
            overlay.hide()
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun renderSample(sample: OverlaySample) {
        if (!overlayRunning) return
        val result = if (overlayVisible) {
            overlay.update(sample.snapshot, sample.settings)
        } else {
            overlay.show(sample.snapshot, sample.settings)
        }
        if (result != OverlayWindowResult.Visible) {
            stopOverlayService()
            return
        }
        overlayVisible = true
        scheduleNextSample(sample.settings.refreshMillis)
    }

    private fun scheduleNextSample(delayMillis: Long) {
        if (!overlayRunning) return
        samplingHandler.removeCallbacks(tick)
        samplingHandler.postDelayed(tick, delayMillis)
    }

    private fun shutdownSamplingThread() {
        if (::samplingHandler.isInitialized) {
            samplingHandler.removeCallbacksAndMessages(null)
        }
        if (::samplingThread.isInitialized) {
            samplingThread.quitSafely()
        }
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
            cpu = FallbackCpuMetricSource(
                primary = ProcCpuMetricSource(),
                fallback = SysfsCpuFrequencyMetricSource()
            ),
            memory = AndroidMemoryMetricSource(this),
            battery = AndroidBatteryMetricSource(this),
            network = AndroidNetworkMetricSource(),
            storage = AndroidStorageMetricSource(),
            gpu = gpuSource,
            screenRefreshRate = AndroidScreenRefreshRateMetricSource(this)
        )
    }

    companion object {
        const val ACTION_STOP = "com.example.androidstats.action.STOP_OVERLAY"
    }
}

private data class OverlaySample(
    val settings: com.example.androidstats.settings.AppSettings,
    val snapshot: MetricSnapshot
)
