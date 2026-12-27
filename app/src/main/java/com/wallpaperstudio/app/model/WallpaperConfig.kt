package com.wallpaperstudio.app.model

import androidx.compose.ui.graphics.Color

enum class WallpaperMode(val label: String) {
    GRADIENT("Gradient"),
    PATTERN("Hoạ tiết"),
    QUOTE("Chữ / Quote")
}

enum class PatternType(val label: String) {
    DOTS("Chấm bi"),
    GRID("Lưới"),
    WAVES("Sóng")
}

enum class AnimatedScene(val label: String) {
    NONE("Tĩnh"),
    SWAYING_TREE("Cây & Lá rơi"),
    LITTLE_SPIRIT("Nhân vật")
}

data class WallpaperConfig(
    val mode: WallpaperMode = WallpaperMode.GRADIENT,
    val primaryColor: Color = Color(0xFF1A237E),
    val secondaryColor: Color = Color(0xFFAD1457),
    val accentColor: Color = Color(0xFFFFFFFF),
    val gradientAngle: Float = 45f,
    val patternType: PatternType = PatternType.DOTS,
    val patternDensity: Float = 0.5f,
    val patternOpacity: Float = 0.25f,
    val quoteText: String = "Stay focused,\nstay curious.",
    val quoteSizeSp: Float = 28f,
    val animatedScene: AnimatedScene = AnimatedScene.NONE,
    val animationSpeed: Float = 1.0f
)

val PresetPalettes: List<Pair<Color, Color>> = listOf(
    Color(0xFF1A237E) to Color(0xFFAD1457), // Deep Indigo -> Pink
    Color(0xFF0F2027) to Color(0xFF2C5364), // Midnight Teal
    Color(0xFF3A1C71) to Color(0xFFD76D77), // Sunset Purple
    Color(0xFF134E5E) to Color(0xFF71B280), // Forest Mint
    Color(0xFF232526) to Color(0xFF414345), // Minimal Dark
    Color(0xFFFF512F) to Color(0xFFDD2476), // Warm Coral
)
