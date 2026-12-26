package com.wallpaperstudio.app.export

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import com.wallpaperstudio.app.model.PatternType
import com.wallpaperstudio.app.model.WallpaperConfig
import com.wallpaperstudio.app.model.WallpaperMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class WallpaperTarget(val label: String) {
    HOME("Màn hình chính"),
    LOCK("Màn hình khoá"),
    BOTH("Cả hai màn hình")
}

object WallpaperExporter {

    fun renderBitmap(context: Context, config: WallpaperConfig): Bitmap {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1080)
        val height = metrics.heightPixels.coerceAtLeast(2400)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Gradient background
        val angleRad = config.gradientAngle * (PI / 180.0)
        val cx = width / 2f
        val cy = height / 2f
        val radius = maxOf(width, height) / 2f
        val dx = (cos(angleRad) * radius).toFloat()
        val dy = (sin(angleRad) * radius).toFloat()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - dx, cy - dy,
                cx + dx, cy + dy,
                config.primaryColor.toArgb(),
                config.secondaryColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Pattern overlay
        if (config.mode == WallpaperMode.PATTERN) {
            val scale = metrics.density
            val patternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor.copy(alpha = config.patternOpacity).toArgb()
            }
            val step = ((140f - config.patternDensity * 100f).coerceAtLeast(28f)) * (scale / 2.5f).coerceAtLeast(1f)

            when (config.patternType) {
                PatternType.DOTS -> {
                    patternPaint.style = Paint.Style.FILL
                    val dotRadius = (step * 0.14f).coerceIn(4f, 20f)
                    var x = step / 2f
                    while (x < width) {
                        var y = step / 2f
                        while (y < height) {
                            canvas.drawCircle(x, y, dotRadius, patternPaint)
                            y += step
                        }
                        x += step
                    }
                }

                PatternType.GRID -> {
                    patternPaint.style = Paint.Style.STROKE
                    patternPaint.strokeWidth = 2.5f
                    var x = 0f
                    while (x <= width) {
                        canvas.drawLine(x, 0f, x, height.toFloat(), patternPaint)
                        x += step
                    }
                    var y = 0f
                    while (y <= height) {
                        canvas.drawLine(0f, y, width.toFloat(), y, patternPaint)
                        y += step
                    }
                }

                PatternType.WAVES -> {
                    patternPaint.style = Paint.Style.STROKE
                    patternPaint.strokeWidth = 4f
                    val waveGap = step * 1.2f
                    val amplitude = step * 0.35f
                    var baseY = waveGap / 2f
                    while (baseY < height + waveGap) {
                        val path = Path().apply {
                            moveTo(0f, baseY)
                            var x = 0f
                            while (x <= width) {
                                val y = baseY + sin((x / width) * 4 * PI).toFloat() * amplitude
                                lineTo(x, y)
                                x += 12f
                            }
                        }
                        canvas.drawPath(path, patternPaint)
                        baseY += waveGap
                    }
                }
            }
        }

        // 3. Quote text
        if (config.mode == WallpaperMode.QUOTE && config.quoteText.isNotBlank()) {
            val horizontalPadding = (32f * metrics.density).toInt()
            val textWidth = (width - horizontalPadding * 2).coerceAtLeast(100)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor.toArgb()
                textSize = config.quoteSizeSp * metrics.scaledDensity
                isFakeBoldText = true
                setShadowLayer(8f, 2f, 4f, android.graphics.Color.argb(102, 0, 0, 0))
            }
            val layout = StaticLayout.Builder
                .obtain(config.quoteText, 0, config.quoteText.length, textPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.3f)
                .build()

            canvas.save()
            canvas.translate(horizontalPadding.toFloat(), (height - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    suspend fun applyWallpaper(
        context: Context,
        config: WallpaperConfig,
        target: WallpaperTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val bitmap = renderBitmap(context, config)
        try {
            val manager = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            manager.setBitmap(bitmap, null, true, flags)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun saveToGallery(
        context: Context,
        config: WallpaperConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        val bitmap = renderBitmap(context, config)
        try {
            val fileName = "WallpaperStudio_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/WallpaperStudio"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext Result.failure(IllegalStateException("Không thể tạo tệp ảnh"))

            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IllegalStateException("Không thể nén ảnh PNG")
                }
            } ?: throw IllegalStateException("Không thể mở luồng ghi ảnh")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }

            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap.recycle()
        }
    }
}
