package com.example.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperTarget {
    HOME_ONLY,
    LOCK_ONLY,
    BOTH
}

data class WallpaperEntry(
    val id: String,
    val title: String,
    val category: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int? = null,
    val gradientStart: Color = Color(0xFF0A0D12),
    val gradientEnd: Color = Color(0xFF1A2230),
    val supportsMotionLayer: Boolean = true
)

object WallpaperCatalog {
    val entries = listOf(
        WallpaperEntry(
            id = "wp_liquid_glass",
            title = "Liquid Glass Ribbon",
            category = "Liquid Glass",
            subtitle = "Sculpted obsidian glass waves with ice-silver edge light",
            drawableRes = R.drawable.img_wallpaper_liquid_glass_1796228711893,
            supportsMotionLayer = true
        ),
        WallpaperEntry(
            id = "wp_obsidian_matrix",
            title = "AMOLED Ring Matrix",
            category = "Black / AMOLED",
            subtitle = "True black geometric concentric rings & micro dot matrix",
            drawableRes = R.drawable.img_wallpaper_obsidian_matrix_1796228713767,
            supportsMotionLayer = true
        ),
        WallpaperEntry(
            id = "wp_cyber_horizon",
            title = "Orbital Megastructure",
            category = "Sci-Fi & Space",
            subtitle = "High-contrast orbital ring silhouette over atmospheric horizon",
            drawableRes = R.drawable.img_wallpaper_cyber_horizon_1796228712964,
            supportsMotionLayer = true
        ),
        WallpaperEntry(
            id = "wp_retro_dusk",
            title = "Coastal Retro Dusk",
            category = "Dark Minimal Retro",
            subtitle = "Original minimal dusk geometry with subtle water reflection",
            drawableRes = R.drawable.img_wallpaper_retro_dusk_1796228712901,
            supportsMotionLayer = true
        ),
        WallpaperEntry(
            id = "wp_minimal_slate",
            title = "Graphite Monolith",
            category = "Abstract",
            subtitle = "Procedural deep carbon gradient built for 120Hz readability",
            drawableRes = null,
            gradientStart = Color(0xFF060709),
            gradientEnd = Color(0xFF1B2029),
            supportsMotionLayer = true
        ),
        WallpaperEntry(
            id = "wp_tactical_grid",
            title = "Tactical Vector Field",
            category = "Gaming-Inspired",
            subtitle = "Clean tactical dark slate backdrop with low-glare grid",
            drawableRes = null,
            gradientStart = Color(0xFF070A0C),
            gradientEnd = Color(0xFF142126),
            supportsMotionLayer = true
        )
    )

    fun findById(id: String): WallpaperEntry =
        entries.firstOrNull { it.id == id } ?: entries.first()
}

class WallpaperApplier(private val context: Context) {

    suspend fun applySystemWallpaper(
        entry: WallpaperEntry,
        customUri: String?,
        target: WallpaperTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mgr = WallpaperManager.getInstance(context)
            val bitmap = when {
                !customUri.isNullOrBlank() -> {
                    context.contentResolver.openInputStream(Uri.parse(customUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    } ?: error("Unable to read selected image")
                }
                entry.drawableRes != null -> {
                    BitmapFactory.decodeResource(context.resources, entry.drawableRes)
                }
                else -> renderProceduralBitmap(entry)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flag = when (target) {
                    WallpaperTarget.HOME_ONLY -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK_ONLY -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                mgr.setBitmap(bitmap, null, true, flag)
            } else {
                mgr.setBitmap(bitmap)
            }
            Unit
        }
    }

    fun launchLiveWallpaperChooser(): Boolean {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(context, Mark31LiveWallpaperService::class.java)
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            val fallback = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (fallback.resolveActivity(context.packageManager) != null) {
                context.startActivity(fallback)
                true
            } else {
                false
            }
        }
    }

    private fun renderProceduralBitmap(entry: WallpaperEntry): Bitmap {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                entry.gradientStart.toArgbInt(),
                entry.gradientEnd.toArgbInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return bmp
    }

    private fun Color.toArgbInt(): Int {
        val a = (alpha * 255).toInt() shl 24
        val r = (red * 255).toInt() shl 16
        val g = (green * 255).toInt() shl 8
        val b = (blue * 255).toInt()
        return a or r or g or b
    }
}
