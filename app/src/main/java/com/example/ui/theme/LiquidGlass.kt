package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.prefs.GlassMaterial

@Immutable
data class GlassTokens(
    val fillBrush: Brush,
    val borderBrush: Brush,
    val borderWidth: Dp,
    val shadowElevation: Dp,
    val accentTint: Color
)

object LiquidGlassRegistry {
    fun tokensFor(material: GlassMaterial, accent: Color = IceCyanHighlight): GlassTokens {
        return when (material) {
            GlassMaterial.CLEAR -> GlassTokens(
                fillBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
                ),
                borderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f))
                ),
                borderWidth = 1.dp,
                shadowElevation = 2.dp,
                accentTint = accent
            )
            GlassMaterial.FROSTED -> GlassTokens(
                fillBrush = Brush.verticalGradient(
                    listOf(Color(0xFF282E3A).copy(alpha = 0.72f), Color(0xFF171A21).copy(alpha = 0.78f))
                ),
                borderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.10f))
                ),
                borderWidth = 1.dp,
                shadowElevation = 6.dp,
                accentTint = accent
            )
            GlassMaterial.SMOKY -> GlassTokens(
                fillBrush = Brush.verticalGradient(
                    listOf(Color(0xFF191C23).copy(alpha = 0.86f), Color(0xFF0C0E12).copy(alpha = 0.90f))
                ),
                borderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))
                ),
                borderWidth = 1.dp,
                shadowElevation = 8.dp,
                accentTint = accent
            )
            GlassMaterial.LIQUID -> GlassTokens(
                fillBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFF27303D).copy(alpha = 0.68f),
                        Color(0xFF12151C).copy(alpha = 0.84f),
                        accent.copy(alpha = 0.12f)
                    )
                ),
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.48f),
                        accent.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                borderWidth = 1.1.dp,
                shadowElevation = 10.dp,
                accentTint = accent
            )
            GlassMaterial.CRYSTAL -> GlassTokens(
                fillBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFF2B3544).copy(alpha = 0.62f),
                        Color(0xFF12161E).copy(alpha = 0.78f)
                    )
                ),
                borderBrush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.35f), accent.copy(alpha = 0.20f))
                ),
                borderWidth = 1.2.dp,
                shadowElevation = 8.dp,
                accentTint = accent
            )
            GlassMaterial.MIRROR -> GlassTokens(
                fillBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFF323741).copy(alpha = 0.84f),
                        Color(0xFF14171D).copy(alpha = 0.92f),
                        Color(0xFF2A2F39).copy(alpha = 0.86f)
                    )
                ),
                borderBrush = Brush.linearGradient(
                    listOf(Color(0xFFE4E8EF).copy(alpha = 0.55f), Color(0xFF5D6472).copy(alpha = 0.25f))
                ),
                borderWidth = 1.dp,
                shadowElevation = 10.dp,
                accentTint = SilverPrimary
            )
            GlassMaterial.THREE_D -> GlassTokens(
                fillBrush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF262B35).copy(alpha = 0.88f),
                        Color(0xFF101318).copy(alpha = 0.94f)
                    )
                ),
                borderBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.44f), Color.Black.copy(alpha = 0.55f))
                ),
                borderWidth = 1.25.dp,
                shadowElevation = 14.dp,
                accentTint = accent
            )
            GlassMaterial.BLACK_OBSIDIAN -> GlassTokens(
                fillBrush = Brush.verticalGradient(
                    listOf(Color(0xFF0A0B0E).copy(alpha = 0.94f), Color(0xFF020203).copy(alpha = 0.97f))
                ),
                borderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))
                ),
                borderWidth = 0.9.dp,
                shadowElevation = 4.dp,
                accentTint = SilverPrimary
            )
        }
    }
}

@Composable
fun GlassSurface(
    material: GlassMaterial,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentColor: Color = IceCyanHighlight,
    safeMode: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val effectiveMaterial = if (safeMode) GlassMaterial.BLACK_OBSIDIAN else material
    val tokens = LiquidGlassRegistry.tokensFor(effectiveMaterial, accentColor)
    Box(
        modifier = modifier
            .then(
                if (!safeMode && tokens.shadowElevation > 0.dp) {
                    Modifier.shadow(tokens.shadowElevation, shape, clip = false)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(tokens.fillBrush)
            .border(BorderStroke(tokens.borderWidth, tokens.borderBrush), shape),
        content = content
    )
}
