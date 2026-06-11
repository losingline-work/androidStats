package com.example.androidstats.metrics.platform

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.example.androidstats.metrics.BatteryMetricSource
import com.example.androidstats.metrics.MemoryMetricSource
import com.example.androidstats.metrics.NetworkMetricSource
import com.example.androidstats.metrics.StorageMetricSource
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
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : NetworkMetricSource {
    private var previous: NetworkSample? = null
    private var lastRate = com.example.androidstats.metrics.network.NetworkRate(0.0, 0.0)

    override fun readDownBytesPerSecond(): MetricReading {
        update()
        return MetricReading.Available(lastRate.rxBytesPerSecond, "bytes_per_second")
    }

    override fun readUpBytesPerSecond(): MetricReading {
        update()
        return MetricReading.Available(lastRate.txBytesPerSecond, "bytes_per_second")
    }

    private fun update() {
        val current = NetworkSample(
            rxBytes = TrafficStats.getTotalRxBytes().coerceAtLeast(0L),
            txBytes = TrafficStats.getTotalTxBytes().coerceAtLeast(0L),
            sampledAtMillis = clockMillis()
        )
        val old = previous
        previous = current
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
