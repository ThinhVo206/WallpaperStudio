package com.wallpaperstudio.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.model.WallpaperConfig
import com.wallpaperstudio.app.ui.components.ControlPanel
import com.wallpaperstudio.app.ui.components.HomePreviewOverlay
import com.wallpaperstudio.app.ui.components.WallpaperCanvas

@Composable
fun WallpaperStudioScreen(
    onApplyClick: (WallpaperConfig) -> Unit = {}
) {
    var config by remember { mutableStateOf(WallpaperConfig()) }
    var showHomePreview by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live wallpaper canvas
        WallpaperCanvas(config = config)

        // Optional Home Screen mockup overlay
        HomePreviewOverlay(visible = showHomePreview)

        // Floating top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 40.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = { showHomePreview = !showHomePreview }) {
                    Icon(
                        imageVector = if (showHomePreview) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Bật/tắt xem trước màn hình chính"
                    )
                }
                FilledTonalIconButton(onClick = { showControls = !showControls }) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Ẩn/hiện bảng điều khiển"
                    )
                }
                FilledTonalIconButton(onClick = { onApplyClick(config) }) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = "Lưu hoặc đặt hình nền"
                    )
                }
            }
        }

        // Bottom control panel
        if (showControls) {
            ControlPanel(
                config = config,
                onConfigChange = { config = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
