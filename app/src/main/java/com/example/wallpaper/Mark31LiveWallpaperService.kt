package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official Android WallpaperService providing battery-conscious obsidian & liquid silver
 * ambient motion waves for Home and Lock Screen where supported by the device OEM.
 */
class Mark31LiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LiquidMotionEngine()

    inner class LiquidMotionEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var phase = 0f
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 32L) // ~30fps low-power ambient motion
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()

                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    Color.rgb(7, 8, 10),
                    Color.rgb(18, 23, 31),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                for (ring in 1..4) {
                    val radius = (w * 0.24f) * ring + sin(phase + ring * 0.8f) * 24f
                    val cx = w * 0.5f + cos(phase * 0.6f + ring) * 36f
                    val cy = h * 0.44f + sin(phase * 0.4f + ring) * 44f
                    wavePaint.color = Color.argb(36 + ring * 10, 168, 216, 255)
                    canvas.drawCircle(cx, cy, radius, wavePaint)
                }
                phase += 0.025f
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}
