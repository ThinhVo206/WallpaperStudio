package com.wallpaperstudio.app.model

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

object WallpaperPrefs {
    private const val PREF_NAME = "wallpaper_studio_prefs"

    fun save(context: Context, config: WallpaperConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().apply {
            putString("mode", config.mode.name)
            putInt("primaryColor", config.primaryColor.toArgb())
            putInt("secondaryColor", config.secondaryColor.toArgb())
            putInt("accentColor", config.accentColor.toArgb())
            putFloat("gradientAngle", config.gradientAngle)
            putString("patternType", config.patternType.name)
            putFloat("patternDensity", config.patternDensity)
            putFloat("patternOpacity", config.patternOpacity)
            putString("quoteText", config.quoteText)
            putFloat("quoteSizeSp", config.quoteSizeSp)
            putString("animatedScene", config.animatedScene.name)
            putFloat("animationSpeed", config.animationSpeed)
            apply()
        }
    }

    fun load(context: Context): WallpaperConfig {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val defaults = WallpaperConfig()
        return WallpaperConfig(
            mode = runCatching {
                WallpaperMode.valueOf(prefs.getString("mode", defaults.mode.name)!!)
            }.getOrDefault(defaults.mode),
            primaryColor = Color(prefs.getInt("primaryColor", defaults.primaryColor.toArgb())),
            secondaryColor = Color(prefs.getInt("secondaryColor", defaults.secondaryColor.toArgb())),
            accentColor = Color(prefs.getInt("accentColor", defaults.accentColor.toArgb())),
            gradientAngle = prefs.getFloat("gradientAngle", defaults.gradientAngle),
            patternType = runCatching {
                PatternType.valueOf(prefs.getString("patternType", defaults.patternType.name)!!)
            }.getOrDefault(defaults.patternType),
            patternDensity = prefs.getFloat("patternDensity", defaults.patternDensity),
            patternOpacity = prefs.getFloat("patternOpacity", defaults.patternOpacity),
            quoteText = prefs.getString("quoteText", defaults.quoteText) ?: defaults.quoteText,
            quoteSizeSp = prefs.getFloat("quoteSizeSp", defaults.quoteSizeSp),
            animatedScene = runCatching {
                AnimatedScene.valueOf(prefs.getString("animatedScene", defaults.animatedScene.name)!!)
            }.getOrDefault(defaults.animatedScene),
            animationSpeed = prefs.getFloat("animationSpeed", defaults.animationSpeed)
        )
    }
}
