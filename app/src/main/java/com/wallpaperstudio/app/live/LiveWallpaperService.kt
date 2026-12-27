package com.wallpaperstudio.app.live

import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.wallpaperstudio.app.export.WallpaperExporter
import com.wallpaperstudio.app.model.AnimatedScene
import com.wallpaperstudio.app.model.WallpaperConfig
import com.wallpaperstudio.app.model.WallpaperPrefs

class LiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = StudioEngine()

    inner class StudioEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var config: WallpaperConfig = WallpaperConfig()
        private var startTimeMs: Long = System.currentTimeMillis()

        private val drawRunner = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible && config.animatedScene != AnimatedScene.NONE) {
                    handler.postDelayed(this, 30L)
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunner)
            if (visible) {
                config = WallpaperPrefs.load(applicationContext)
                handler.post(drawRunner)
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            config = WallpaperPrefs.load(applicationContext)
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunner)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: android.graphics.Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val metrics = resources.displayMetrics
                    val elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000f
                    WallpaperExporter.drawWallpaperToCanvas(
                        canvas = canvas,
                        width = canvas.width,
                        height = canvas.height,
                        density = metrics.density,
                        scaledDensity = metrics.density,
                        config = config,
                        timeSeconds = elapsedSec
                    )
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }
    }
}
