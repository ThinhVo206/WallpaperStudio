package com.wallpaperstudio.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import com.wallpaperstudio.app.export.WallpaperExporter
import com.wallpaperstudio.app.model.AnimatedScene
import com.wallpaperstudio.app.model.WallpaperConfig

@Composable
fun WallpaperCanvas(
    config: WallpaperConfig,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var timeSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(config.animatedScene) {
        if (config.animatedScene == AnimatedScene.NONE) {
            timeSeconds = 0f
            return@LaunchedEffect
        }
        val startMs = withFrameMillis { it }
        while (true) {
            val nowMs = withFrameMillis { it }
            timeSeconds = (nowMs - startMs) / 1000f
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width.toInt().coerceAtLeast(1)
        val h = size.height.toInt().coerceAtLeast(1)
        drawIntoCanvas { canvas ->
            WallpaperExporter.drawWallpaperToCanvas(
                canvas = canvas.nativeCanvas,
                width = w,
                height = h,
                density = density.density,
                scaledDensity = density.density * density.fontScale,
                config = config,
                timeSeconds = timeSeconds
            )
        }
    }
}
