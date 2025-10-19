package com.example.wellness.app.ui.custom

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.example.wellness.R
import kotlin.math.sin

class WaterProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.progress_background)
        style = Paint.Style.STROKE
        strokeWidth = 20f
        strokeCap = Paint.Cap.ROUND
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.water_blue)
        style = Paint.Style.STROKE
        strokeWidth = 20f
        strokeCap = Paint.Cap.ROUND
    }

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.water_blue_light)
        style = Paint.Style.FILL
        alpha = 150
    }

    private var progress = 0f
    private var maxProgress = 3700f
    private var waveOffset = 0f

    fun setProgress(current: Int, max: Int) {
        progress = (current.toFloat() / max.toFloat()) * 100f
        maxProgress = max.toFloat()
        invalidate()
    }

    fun updateWave() {
        waveOffset += 0.1f
        if (waveOffset > 100f) waveOffset = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (minOf(width, height) / 2f) - 20f

        // Draw background circle
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint)

        // Draw progress arc
        val sweepAngle = (progress / 100f) * 360f
        val rect = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        canvas.drawArc(rect, -90f, sweepAngle, false, progressPaint)


        if (progress > 0) {
            drawWaterWaves(canvas, centerX, centerY, radius)
        }
    }

    private fun drawWaterWaves(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        val waterLevel = (1 - progress / 100f) * (radius * 2)

        val path = Path()
        path.moveTo(centerX - radius, centerY + radius)

        for (x in (centerX - radius).toInt() until (centerX + radius).toInt() step 5) {
            val xPos = x.toFloat()
            val yPos = centerY + radius - waterLevel +
                    (sin((xPos + waveOffset) * 0.1).toFloat() * 5f)
            path.lineTo(xPos, yPos)
        }

        path.lineTo(centerX + radius, centerY + radius)
        path.close()

        canvas.drawPath(path, wavePaint)
    }

    private fun sin(value: Float): Double {
        return Math.sin(value.toDouble())
    }
}