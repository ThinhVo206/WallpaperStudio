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
import com.wallpaperstudio.app.model.AnimatedScene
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

    fun drawWallpaperToCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        density: Float,
        scaledDensity: Float,
        config: WallpaperConfig,
        timeSeconds: Float = 0f
    ) {
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Gradient background (gently drifts if animated)
        val driftAngle = if (config.animatedScene != AnimatedScene.NONE) {
            config.gradientAngle + sin(timeSeconds * config.animationSpeed * 0.4f) * 18f
        } else {
            config.gradientAngle
        }
        val angleRad = driftAngle * (PI / 180.0)
        val cx = w / 2f
        val cy = h / 2f
        val radius = maxOf(w, h) / 2f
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
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Pattern overlay
        if (config.mode == WallpaperMode.PATTERN) {
            val patternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor.copy(alpha = config.patternOpacity).toArgb()
            }
            val step = ((140f - config.patternDensity * 100f).coerceAtLeast(28f)) *
                (density / 2.5f).coerceAtLeast(1f)

            when (config.patternType) {
                PatternType.DOTS -> {
                    patternPaint.style = Paint.Style.FILL
                    val dotRadius = (step * 0.14f).coerceIn(4f, 20f)
                    var x = step / 2f
                    while (x < w) {
                        var y = step / 2f
                        while (y < h) {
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
                    while (x <= w) {
                        canvas.drawLine(x, 0f, x, h, patternPaint)
                        x += step
                    }
                    var y = 0f
                    while (y <= h) {
                        canvas.drawLine(0f, y, w, y, patternPaint)
                        y += step
                    }
                }

                PatternType.WAVES -> {
                    patternPaint.style = Paint.Style.STROKE
                    patternPaint.strokeWidth = 4f
                    val waveGap = step * 1.2f
                    val amplitude = step * 0.35f
                    var baseY = waveGap / 2f
                    while (baseY < h + waveGap) {
                        val path = Path().apply {
                            moveTo(0f, baseY)
                            var x = 0f
                            while (x <= w) {
                                val y = baseY + sin((x / w) * 4 * PI).toFloat() * amplitude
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

        // 3. Animated procedural scene (Trees or Character)
        when (config.animatedScene) {
            AnimatedScene.NONE -> Unit
            AnimatedScene.SWAYING_TREE -> drawSwayingTreeScene(canvas, w, h, timeSeconds, config.animationSpeed)
            AnimatedScene.LITTLE_SPIRIT -> drawLittleSpiritScene(canvas, w, h, timeSeconds, config.animationSpeed)
        }

        // 4. Quote text
        if (config.mode == WallpaperMode.QUOTE && config.quoteText.isNotBlank()) {
            val horizontalPadding = (32f * density).toInt()
            val textWidth = (width - horizontalPadding * 2).coerceAtLeast(100)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = config.accentColor.toArgb()
                textSize = config.quoteSizeSp * scaledDensity
                isFakeBoldText = true
                setShadowLayer(8f, 2f, 4f, android.graphics.Color.argb(102, 0, 0, 0))
            }
            val layout = StaticLayout.Builder
                .obtain(config.quoteText, 0, config.quoteText.length, textPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.3f)
                .build()

            canvas.save()
            canvas.translate(horizontalPadding.toFloat(), (h - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawSwayingTreeScene(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeSeconds: Float,
        speed: Float
    ) {
        val t = timeSeconds * speed
        val sway = sin(t * 1.4f) * (w * 0.025f)

        // Hill silhouette at bottom
        val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(140, 10, 16, 28)
            style = Paint.Style.FILL
        }
        val hillPath = Path().apply {
            moveTo(0f, h * 0.88f)
            quadTo(w * 0.35f, h * 0.82f, w * 0.72f, h * 0.86f)
            quadTo(w * 0.88f, h * 0.88f, w, h * 0.84f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(hillPath, groundPaint)

        // Tree trunk + main branches
        val trunkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(210, 22, 18, 26)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val baseX = w * 0.74f
        val baseY = h * 0.88f
        val topX = baseX - w * 0.06f + sway
        val topY = h * 0.56f

        trunkPaint.strokeWidth = w * 0.032f
        val trunkPath = Path().apply {
            moveTo(baseX, baseY)
            quadTo(baseX - w * 0.01f, h * 0.72f, topX, topY)
        }
        canvas.drawPath(trunkPath, trunkPaint)

        trunkPaint.strokeWidth = w * 0.016f
        val leftBranchX = topX - w * 0.18f + sway * 1.2f
        val leftBranchY = h * 0.50f
        canvas.drawLine(topX, h * 0.64f, leftBranchX, leftBranchY, trunkPaint)

        val rightBranchX = topX + w * 0.13f + sway * 1.15f
        val rightBranchY = h * 0.52f
        canvas.drawLine(topX, h * 0.61f, rightBranchX, rightBranchY, trunkPaint)

        // Foliage clusters swaying
        val leafDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(180, 26, 42, 48)
        }
        val leafLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(145, 255, 214, 224)
        }

        val clusters = listOf(
            Triple(topX, topY - h * 0.03f, w * 0.15f),
            Triple(leftBranchX, leftBranchY - h * 0.02f, w * 0.12f),
            Triple(rightBranchX, rightBranchY - h * 0.02f, w * 0.11f),
            Triple(topX - w * 0.07f + sway * 0.9f, topY + h * 0.03f, w * 0.10f)
        )
        clusters.forEachIndexed { idx, (cx, cy, r) ->
            canvas.drawCircle(cx, cy, r, if (idx % 2 == 0) leafDarkPaint else leafLightPaint)
        }

        // Falling leaves / blossoms
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(200, 255, 225, 235)
        }
        for (i in 0 until 18) {
            val seed = i * 1.73f
            val fallProgress = ((t * (0.09f + (i % 4) * 0.02f) + seed * 0.17f) % 1.0f)
            val px = ((w * ((i * 0.19f) % 1.0f)) + sin(t * 1.3f + seed) * (w * 0.07f) + w) % w
            val py = h * 0.32f + fallProgress * (h * 0.65f)
            val r = (w * 0.008f) + (i % 3) * (w * 0.003f)
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate((t * 45f + i * 30f) % 360f)
            canvas.drawOval(-r * 1.4f, -r * 0.8f, r * 1.4f, r * 0.8f, petalPaint)
            canvas.restore()
        }
    }

    private fun drawLittleSpiritScene(
        canvas: Canvas,
        w: Float,
        h: Float,
        timeSeconds: Float,
        speed: Float
    ) {
        val t = timeSeconds * speed
        val bobY = sin(t * 2.1f) * (h * 0.018f)
        val cx = w * 0.5f + sin(t * 0.8f) * (w * 0.02f)
        val cy = h * 0.58f + bobY
        val bodyRadius = w * 0.12f

        // Soft outer glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(55, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, bodyRadius * 1.45f, glowPaint)

        // Character body + cute ears
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(235, 248, 250, 255)
        }
        val earPath = Path().apply {
            moveTo(cx - bodyRadius * 0.72f, cy - bodyRadius * 0.45f)
            lineTo(cx - bodyRadius * 0.92f, cy - bodyRadius * 1.25f)
            lineTo(cx - bodyRadius * 0.25f, cy - bodyRadius * 0.85f)
            close()

            moveTo(cx + bodyRadius * 0.72f, cy - bodyRadius * 0.45f)
            lineTo(cx + bodyRadius * 0.92f, cy - bodyRadius * 1.25f)
            lineTo(cx + bodyRadius * 0.25f, cy - bodyRadius * 0.85f)
            close()
        }
        canvas.drawPath(earPath, bodyPaint)
        canvas.drawOval(
            cx - bodyRadius,
            cy - bodyRadius * 0.95f,
            cx + bodyRadius,
            cy + bodyRadius * 1.05f,
            bodyPaint
        )

        // Eyes (blink every ~3.5 seconds)
        val isBlinking = (t % 3.5f) > 3.35f
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(230, 32, 36, 52)
            strokeWidth = w * 0.008f
            strokeCap = Paint.Cap.ROUND
        }
        val eyeOffsetX = bodyRadius * 0.34f
        val eyeY = cy - bodyRadius * 0.1f
        if (isBlinking) {
            canvas.drawLine(cx - eyeOffsetX - 10f, eyeY, cx - eyeOffsetX + 10f, eyeY, eyePaint)
            canvas.drawLine(cx + eyeOffsetX - 10f, eyeY, cx + eyeOffsetX + 10f, eyeY, eyePaint)
        } else {
            val eyeR = bodyRadius * 0.11f
            canvas.drawCircle(cx - eyeOffsetX, eyeY, eyeR, eyePaint)
            canvas.drawCircle(cx + eyeOffsetX, eyeY, eyeR, eyePaint)
        }

        // Floating fireflies around character
        val fireflyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 12) {
            val phase = i * 0.9f
            val fx = cx + cos(t * 0.9f + phase) * (w * (0.18f + (i % 3) * 0.08f))
            val fy = cy + sin(t * 1.2f + phase * 1.3f) * (h * (0.10f + (i % 4) * 0.04f))
            val alpha = (110 + (sin(t * 3f + phase) * 90).toInt()).coerceIn(30, 220)
            fireflyPaint.color = android.graphics.Color.argb(alpha, 255, 240, 180)
            canvas.drawCircle(fx, fy, w * 0.008f, fireflyPaint)
        }
    }

    fun renderBitmap(context: Context, config: WallpaperConfig): Bitmap {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1080)
        val height = metrics.heightPixels.coerceAtLeast(2400)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawWallpaperToCanvas(
            canvas = canvas,
            width = width,
            height = height,
            density = metrics.density,
            scaledDensity = metrics.density,
            config = config,
            timeSeconds = 0f
        )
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
