package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.abs

class SparklineView(context: Context) : View(context) {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(72, 210, 190)
        strokeWidth = 3f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(72, 255, 255, 255)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    private val samples = mutableListOf<Double>()
    private val path = Path()

    fun setSamples(values: List<Double>) {
        samples.clear()
        samples.addAll(values.filter { it.isFinite() })
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val centerY = height / 2f
        canvas.drawLine(0f, centerY, width.toFloat(), centerY, baselinePaint)
        if (samples.isEmpty()) return

        val min = samples.minOrNull() ?: return
        val max = samples.maxOrNull() ?: return
        val flat = abs(max - min) < 0.0001
        if (samples.size == 1 || flat) {
            canvas.drawLine(0f, centerY, width.toFloat(), centerY, linePaint)
            return
        }
        val range = max - min
        val stepX = width.toFloat() / (samples.size - 1)

        path.reset()
        samples.forEachIndexed { index, value ->
            val x = index * stepX
            val normalized = ((value - min) / range).coerceIn(0.0, 1.0)
            val y = height.toFloat() - (normalized.toFloat() * height.toFloat())
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        canvas.drawPath(path, linePaint)
    }
}
