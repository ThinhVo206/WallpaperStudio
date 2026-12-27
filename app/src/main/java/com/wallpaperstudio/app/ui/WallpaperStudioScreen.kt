package com.wallpaperstudio.app.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.export.WallpaperExporter
import com.wallpaperstudio.app.export.WallpaperTarget
import com.wallpaperstudio.app.live.LiveWallpaperService
import com.wallpaperstudio.app.model.WallpaperPrefs
import com.wallpaperstudio.app.ui.components.ControlPanel
import com.wallpaperstudio.app.ui.components.HomePreviewOverlay
import com.wallpaperstudio.app.ui.components.WallpaperCanvas
import kotlinx.coroutines.launch

@Composable
fun WallpaperStudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var config by remember { mutableStateOf(WallpaperPrefs.load(context)) }
    var showHomePreview by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }

    val updateConfig: (com.wallpaperstudio.app.model.WallpaperConfig) -> Unit = { newConfig ->
        config = newConfig
        WallpaperPrefs.save(context, newConfig)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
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
                    FilledTonalIconButton(
                        onClick = { showExportDialog = true },
                        enabled = !isProcessing
                    ) {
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
                    onConfigChange = updateConfig,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Áp dụng hoặc Lưu hình nền") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Đặt làm Hình nền động (Live)") },
                        supportingContent = { Text("Chạy hiệu ứng cây cối / nhân vật ngoài màn hình") },
                        leadingContent = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showExportDialog = false
                            WallpaperPrefs.save(context, config)
                            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                                putExtra(
                                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                    ComponentName(context, LiveWallpaperService::class.java)
                                )
                            }
                            runCatching {
                                context.startActivity(intent)
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(WallpaperTarget.HOME.label) },
                        leadingContent = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showExportDialog = false
                            isProcessing = true
                            scope.launch {
                                val res = WallpaperExporter.applyWallpaper(context, config, WallpaperTarget.HOME)
                                isProcessing = false
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) "Đã đặt làm hình nền màn hình chính!"
                                    else "Lỗi: ${res.exceptionOrNull()?.localizedMessage}"
                                )
                            }
                        }
                    )
                    ListItem(
                        headlineContent = { Text(WallpaperTarget.LOCK.label) },
                        leadingContent = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showExportDialog = false
                            isProcessing = true
                            scope.launch {
                                val res = WallpaperExporter.applyWallpaper(context, config, WallpaperTarget.LOCK)
                                isProcessing = false
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) "Đã đặt làm hình nền màn hình khoá!"
                                    else "Lỗi: ${res.exceptionOrNull()?.localizedMessage}"
                                )
                            }
                        }
                    )
                    ListItem(
                        headlineContent = { Text(WallpaperTarget.BOTH.label) },
                        leadingContent = { Icon(Icons.Rounded.Smartphone, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showExportDialog = false
                            isProcessing = true
                            scope.launch {
                                val res = WallpaperExporter.applyWallpaper(context, config, WallpaperTarget.BOTH)
                                isProcessing = false
                                snackbarHostState.showSnackbar(
                                    if (res.isSuccess) "Đã đặt cho cả hai màn hình!"
                                    else "Lỗi: ${res.exceptionOrNull()?.localizedMessage}"
                                )
                            }
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Lưu vào Thư viện ảnh") },
                        leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showExportDialog = false
                            isProcessing = true
                            scope.launch {
                                val res = WallpaperExporter.saveToGallery(context, config)
                                isProcessing = false
                                snackbarHostState.showSnackbar(
                                    res.fold(
                                        onSuccess = { "Đã lưu ảnh: $it" },
                                        onFailure = { "Lỗi lưu ảnh: ${it.localizedMessage}" }
                                    )
                                )
                            }
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }
}
