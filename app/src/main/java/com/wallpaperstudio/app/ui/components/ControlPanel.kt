package com.wallpaperstudio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.model.AnimatedScene
import com.wallpaperstudio.app.model.PatternType
import com.wallpaperstudio.app.model.PresetPalettes
import com.wallpaperstudio.app.model.WallpaperConfig
import com.wallpaperstudio.app.model.WallpaperMode

@Composable
fun ControlPanel(
    config: WallpaperConfig,
    onConfigChange: (WallpaperConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.mode == mode,
                        onClick = { onConfigChange(config.copy(mode = mode)) },
                        label = { Text(mode.label) }
                    )
                }
            }

            // Animated scene selector (Trees / Character)
            Text(
                text = "Hiệu ứng động (Cây cối / Nhân vật)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedScene.entries.forEach { scene ->
                    FilterChip(
                        selected = config.animatedScene == scene,
                        onClick = { onConfigChange(config.copy(animatedScene = scene)) },
                        label = { Text(scene.label) }
                    )
                }
            }

            if (config.animatedScene != AnimatedScene.NONE) {
                LabeledSlider(
                    label = "Tốc độ chuyển động: ${String.format("%.1fx", config.animationSpeed)}",
                    value = config.animationSpeed,
                    valueRange = 0.4f..2.0f,
                    onValueChange = { onConfigChange(config.copy(animationSpeed = it)) }
                )
            }

            // Palette presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetPalettes.forEach { (c1, c2) ->
                    val isSelected = config.primaryColor == c1 && config.secondaryColor == c2
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(c1, c2)))
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, Color.White, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                onConfigChange(config.copy(primaryColor = c1, secondaryColor = c2))
                            }
                    )
                }
            }

            // Gradient angle slider
            LabeledSlider(
                label = "Góc chuyển sắc: ${config.gradientAngle.toInt()}°",
                value = config.gradientAngle,
                valueRange = 0f..360f,
                onValueChange = { onConfigChange(config.copy(gradientAngle = it)) }
            )

            // Pattern-specific controls
            if (config.mode == WallpaperMode.PATTERN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PatternType.entries.forEach { type ->
                        FilterChip(
                            selected = config.patternType == type,
                            onClick = { onConfigChange(config.copy(patternType = type)) },
                            label = { Text(type.label) }
                        )
                    }
                }
                LabeledSlider(
                    label = "Mật độ hoạ tiết",
                    value = config.patternDensity,
                    valueRange = 0.1f..1f,
                    onValueChange = { onConfigChange(config.copy(patternDensity = it)) }
                )
                LabeledSlider(
                    label = "Độ rõ hoạ tiết",
                    value = config.patternOpacity,
                    valueRange = 0.05f..0.75f,
                    onValueChange = { onConfigChange(config.copy(patternOpacity = it)) }
                )
            }

            // Quote-specific controls
            if (config.mode == WallpaperMode.QUOTE) {
                OutlinedTextField(
                    value = config.quoteText,
                    onValueChange = { onConfigChange(config.copy(quoteText = it)) },
                    label = { Text("Nội dung chữ") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                LabeledSlider(
                    label = "Cỡ chữ: ${config.quoteSizeSp.toInt()}sp",
                    value = config.quoteSizeSp,
                    valueRange = 18f..48f,
                    onValueChange = { onConfigChange(config.copy(quoteSizeSp = it)) }
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
