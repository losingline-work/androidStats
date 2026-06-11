package com.example.androidstats.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

class SparklineView(context: Context) : View(context) {
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(42, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(34, 255, 255, 255)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(96, 77, 229, 205)
        strokeWidth = 7f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3.5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 255, 248)
        style = Paint.Style.FILL
    }
    private val samples = mutableListOf<Double>()
    private val path = Path()
    private val fillPath = Path()
    private val panel = RectF()
    private var range = SparklineRange(0.0, 100.0)

    fun setSamples(values: List<Double>, range: SparklineRange = SparklineRange(0.0, 100.0)) {
        samples.clear()
        samples.addAll(values.filter { it.isFinite() })
        this.range = range
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val inset = 3f
        panel.set(inset, inset, width - inset, height - inset)
        canvas.drawRoundRect(panel, 8f, 8f, panelPaint)
        drawGrid(canvas, panel)
        if (samples.isEmpty()) return

        val min = range.min
        val max = range.max
        linePaint.shader = LinearGradient(
            panel.left,
            0f,
            panel.right,
            0f,
            intArrayOf(Color.rgb(92, 244, 220), Color.rgb(91, 167, 255)),
            null,
            Shader.TileMode.CLAMP
        )
        fillPaint.shader = LinearGradient(
            0f,
            panel.top,
            0f,
            panel.bottom,
            intArrayOf(Color.argb(82, 92, 244, 220), Color.argb(0, 92, 244, 220)),
            null,
            Shader.TileMode.CLAMP
        )
        if (samples.size == 1 || samples.all { it == samples.first() }) {
            val y = yFor(samples.last(), panel, min, max)
            canvas.drawLine(panel.left, y, panel.right, y, glowPaint)
            canvas.drawLine(panel.left, y, panel.right, y, linePaint)
            canvas.drawCircle(panel.right, y, 3.5f, dotPaint)
            linePaint.shader = null
            fillPaint.shader = null
            return
        }

        val points = samples.mapIndexed { index, value ->
            val x = panel.left + index * (panel.width() / (samples.size - 1))
            val y = yFor(value, panel, min, max)
            x to y
        }

        buildSmoothPath(points)
        fillPath.reset()
        fillPath.addPath(path)
        fillPath.lineTo(points.last().first, panel.bottom)
        fillPath.lineTo(points.first().first, panel.bottom)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(path, glowPaint)
        canvas.drawPath(path, linePaint)
        canvas.drawCircle(points.last().first, points.last().second, 3.5f, dotPaint)

        linePaint.shader = null
        fillPaint.shader = null
    }

    private fun yFor(value: Double, bounds: RectF, min: Double, max: Double): Float {
        val safeRange = (max - min).takeIf { it > 0.0001 } ?: 1.0
        val normalized = ((value - min) / safeRange).coerceIn(0.0, 1.0)
        return bounds.bottom - (normalized.toFloat() * bounds.height())
    }

    private fun drawGrid(canvas: Canvas, bounds: RectF) {
        val step = bounds.height() / 3f
        repeat(2) { index ->
            val y = bounds.top + step * (index + 1)
            canvas.drawLine(bounds.left + 4f, y, bounds.right - 4f, y, gridPaint)
        }
    }

    private fun buildSmoothPath(points: List<Pair<Float, Float>>) {
        path.reset()
        points.forEachIndexed { index, point ->
            val x = point.first
            val y = point.second
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                val previous = points[index - 1]
                val midX = (previous.first + x) / 2f
                val midY = (previous.second + y) / 2f
                path.quadTo(previous.first, previous.second, midX, midY)
            }
        }
        val last = points.last()
        path.lineTo(last.first, last.second)
    }
}
