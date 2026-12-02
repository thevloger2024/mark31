package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class Mark31ThemePreset(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val recommendedMaterial: com.example.data.prefs.GlassMaterial,
    val recommendedIslandStyle: com.example.data.prefs.IslandStyle,
    val recommendedWallpaperId: String
)

object ThemeCatalog {
    val presets = listOf(
        Mark31ThemePreset(
            id = "liquid_obsidian",
            title = "Liquid Obsidian",
            category = "Liquid Glass",
            description = "Default MARK 31 translucent liquid glass with ice-silver edges.",
            primaryAccent = IceCyanHighlight,
            secondaryAccent = SilverPrimary,
            recommendedMaterial = com.example.data.prefs.GlassMaterial.LIQUID,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.IOS,
            recommendedWallpaperId = "wp_liquid_glass"
        ),
        Mark31ThemePreset(
            id = "nothing_matrix",
            title = "Mono Matrix",
            category = "Dot-Matrix",
            description = "Pure AMOLED black with dot-matrix telemetry and crimson alert accent.",
            primaryAccent = NothingRedAccent,
            secondaryAccent = SilverPrimary,
            recommendedMaterial = com.example.data.prefs.GlassMaterial.BLACK_OBSIDIAN,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.NOTHING,
            recommendedWallpaperId = "wp_obsidian_matrix"
        ),
        Mark31ThemePreset(
            id = "crystal_ice",
            title = "Crystal Refraction",
            category = "Crystal Glass",
            description = "Faceted ice refraction borders and crisp slate depth.",
            primaryAccent = Color(0xFF7DD3FC),
            secondaryAccent = Color(0xFFE0F2FE),
            recommendedMaterial = com.example.data.prefs.GlassMaterial.CRYSTAL,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.IOS,
            recommendedWallpaperId = "wp_liquid_glass"
        ),
        Mark31ThemePreset(
            id = "frosted_studio",
            title = "Frosted Minimal",
            category = "Minimal",
            description = "Diffused milky graphite glass tuned for long daytime legibility.",
            primaryAccent = SilverPrimary,
            secondaryAccent = SilverMuted,
            recommendedMaterial = com.example.data.prefs.GlassMaterial.FROSTED,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.IOS,
            recommendedWallpaperId = "wp_minimal_slate"
        ),
        Mark31ThemePreset(
            id = "cyber_orbital",
            title = "Orbital Sci-Fi",
            category = "Sci-Fi",
            description = "High-contrast 3D glass frames inspired by orbital telemetry.",
            primaryAccent = Color(0xFF38BDF8),
            secondaryAccent = Color(0xFF94A3B8),
            recommendedMaterial = com.example.data.prefs.GlassMaterial.THREE_D,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.NOTHING,
            recommendedWallpaperId = "wp_cyber_horizon"
        ),
        Mark31ThemePreset(
            id = "retro_dusk",
            title = "Retro Dusk",
            category = "Adventure / Gaming",
            description = "Warm dusk amber highlights on smoky obsidian surfaces.",
            primaryAccent = Color(0xFFF59E0B),
            secondaryAccent = Color(0xFFFB7185),
            recommendedMaterial = com.example.data.prefs.GlassMaterial.SMOKY,
            recommendedIslandStyle = com.example.data.prefs.IslandStyle.IOS,
            recommendedWallpaperId = "wp_retro_dusk"
        )
    )

    fun findById(id: String): Mark31ThemePreset =
        presets.firstOrNull { it.id == id } ?: presets.first()
}

@Composable
fun Mark31Theme(
    accentColor: Color = IceCyanHighlight,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = ObsidianBlack,
        secondary = SilverPrimary,
        onSecondary = ObsidianBlack,
        tertiary = NothingRedAccent,
        background = ObsidianBlack,
        onBackground = SilverPrimary,
        surface = GraphiteSurface,
        onSurface = SilverPrimary,
        surfaceVariant = SmokySlate,
        onSurfaceVariant = SilverMuted,
        outline = SilverMuted.copy(alpha = 0.35f)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Mark31Typography,
        content = content
    )
}
