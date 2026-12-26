package com.wallpaperstudio.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wallpaperstudio.app.model.PatternType
import com.wallpaperstudio.app.model.WallpaperConfig
import com.wallpaperstudio.app.model.WallpaperMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WallpaperCanvas(
    config: WallpaperConfig,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val angleRad = config.gradientAngle * (PI / 180.0)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = maxOf(size.width, size.height) / 2f
            val dx = (cos(angleRad) * radius).toFloat()
            val dy = (sin(angleRad) * radius).toFloat()

            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(config.primaryColor, config.secondaryColor),
                    start = Offset(center.x - dx, center.y - dy),
                    end = Offset(center.x + dx, center.y + dy)
                )
            )

            if (config.mode == WallpaperMode.PATTERN) {
                val patternColor = config.accentColor.copy(alpha = config.patternOpacity)
                val step = (140f - config.patternDensity * 100f).coerceAtLeast(28f)

                when (config.patternType) {
                    PatternType.DOTS -> {
                        val dotRadius = (step * 0.14f).coerceIn(3f, 14f)
                        var x = step / 2f
                        while (x < size.width) {
                            var y = step / 2f
                            while (y < size.height) {
                                drawCircle(
                                    color = patternColor,
                                    radius = dotRadius,
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                    }

                    PatternType.GRID -> {
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(
                                color = patternColor,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2f
                            )
                            x += step
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(
                                color = patternColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 2f
                            )
                            y += step
                        }
                    }

                    PatternType.WAVES -> {
                        val waveGap = step * 1.2f
                        val amplitude = step * 0.35f
                        var baseY = waveGap / 2f
                        while (baseY < size.height + waveGap) {
                            val path = Path().apply {
                                moveTo(0f, baseY)
                                var x = 0f
                                while (x <= size.width) {
                                    val y = baseY + sin((x / size.width) * 4 * PI).toFloat() * amplitude
                                    lineTo(x, y)
                                    x += 12f
                                }
                            }
                            drawPath(
                                path = path,
                                color = patternColor,
                                style = Stroke(width = 3.5f)
                            )
                            baseY += waveGap
                        }
                    }
                }
            }
        }

        if (config.mode == WallpaperMode.QUOTE && config.quoteText.isNotBlank()) {
            Text(
                text = config.quoteText,
                color = config.accentColor,
                fontSize = config.quoteSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = (config.quoteSizeSp * 1.3f).sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.4f),
                        offset = Offset(2f, 4f),
                        blurRadius = 8f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
            )
        }
    }
}
