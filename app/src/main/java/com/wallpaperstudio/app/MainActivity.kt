package com.wallpaperstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wallpaperstudio.app.ui.WallpaperStudioScreen
import com.wallpaperstudio.app.ui.theme.WallpaperStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WallpaperStudioTheme {
                WallpaperStudioScreen()
            }
        }
    }
}
