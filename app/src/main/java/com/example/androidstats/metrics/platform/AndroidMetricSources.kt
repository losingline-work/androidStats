package com.example.androidstats.metrics.platform

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.view.Display
import com.example.androidstats.metrics.BatteryMetricSource
import com.example.androidstats.metrics.MemoryMetricSource
import com.example.androidstats.metrics.NetworkMetricSource
import com.example.androidstats.metrics.ScreenRefreshRateMetricSource
import com.example.androidstats.metrics.StorageMetricSource
import com.example.androidstats.metrics.network.NetworkRate
import com.example.androidstats.metrics.network.NetworkRateCalculator
import com.example.androidstats.metrics.network.NetworkSample
import com.example.androidstats.model.MetricReading
import com.example.androidstats.model.UnavailableReason

class AndroidMemoryMetricSource(
    private val context: Context
) : MemoryMetricSource {
    override fun readUsedMemoryBytes(): MetricReading {
        val manager = context.getSystemService(ActivityManager::class.java)
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return MetricReading.Available((info.totalMem - info.availMem).toDouble(), "bytes")
    }
}

class AndroidBatteryMetricSource(
    private val context: Context
) : BatteryMetricSource {
    override fun readBatteryTemperatureCelsius(): MetricReading {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        val tenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        if (tenths == Int.MIN_VALUE) {
            return MetricReading.Unavailable(UnavailableReason.SourceMissing)
        }
        return MetricReading.Available(tenths / 10.0, "celsius")
    }
}

class AndroidNetworkMetricSource(
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val totalBytesReader: () -> Pair<Long, Long> = {
        TrafficStats.getTotalRxBytes() to TrafficStats.getTotalTxBytes()
    },
    private val minSamplingIntervalMillis: Long = 250L
) : NetworkMetricSource {
    private var previous: NetworkSample? = null
    private var lastUpdatedAtMillis: Long? = null
    private var lastRate = NetworkRate(0.0, 0.0)
    private var lastUnavailableReason: UnavailableReason? = null

    override fun readDownBytesPerSecond(): MetricReading {
        ensureUpdated()
        val reason = lastUnavailableReason
        return if (reason == null) {
            MetricReading.Available(lastRate.rxBytesPerSecond, "bytes_per_second")
        } else {
            MetricReading.Unavailable(reason)
        }
    }

    override fun readUpBytesPerSecond(): MetricReading {
        ensureUpdated()
        val reason = lastUnavailableReason
        return if (reason == null) {
            MetricReading.Available(lastRate.txBytesPerSecond, "bytes_per_second")
        } else {
            MetricReading.Unavailable(reason)
        }
    }

    private fun ensureUpdated() {
        val now = clockMillis()
        val lastUpdate = lastUpdatedAtMillis
        if (lastUpdate != null && now - lastUpdate < minSamplingIntervalMillis) return

        val (rxBytes, txBytes) = totalBytesReader()
        lastUpdatedAtMillis = now
        if (rxBytes == TrafficStats.UNSUPPORTED.toLong() || txBytes == TrafficStats.UNSUPPORTED.toLong()) {
            lastUnavailableReason = UnavailableReason.NotSupported
            return
        }

        val current = NetworkSample(
            rxBytes = rxBytes,
            txBytes = txBytes,
            sampledAtMillis = now
        )
        val old = previous
        previous = current
        lastUnavailableReason = null
        if (old != null) {
            lastRate = NetworkRateCalculator.calculate(old, current)
        }
    }
}

class AndroidStorageMetricSource : StorageMetricSource {
    override fun readUsedStorageBytes(): MetricReading {
        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        val total = stat.blockCountLong * stat.blockSizeLong
        val available = stat.availableBlocksLong * stat.blockSizeLong
        return MetricReading.Available((total - available).toDouble(), "bytes")
    }
}

class AndroidScreenRefreshRateMetricSource(
    private val refreshRateProvider: () -> Float
) : ScreenRefreshRateMetricSource {
    constructor(context: Context) : this(
        refreshRateProvider = {
            context.getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
                ?.refreshRate
                ?: 0f
        }
    )

    override fun readRefreshRateHertz(): MetricReading {
        val refreshRate = refreshRateProvider()
        return if (refreshRate.isFinite() && refreshRate > 0f) {
            MetricReading.Available(refreshRate.toDouble(), "hertz")
        } else {
            MetricReading.Unavailable(UnavailableReason.SourceMissing)
        }
    }
}
