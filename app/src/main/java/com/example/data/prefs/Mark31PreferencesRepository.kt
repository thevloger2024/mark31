package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mark31DataStore: DataStore<Preferences> by preferencesDataStore(name = "mark31_prefs")

enum class IslandStyle(val displayName: String) {
    IOS("iOS Liquid Pill"),
    NOTHING("Nothing Dot-Matrix")
}

enum class IslandMode(val displayName: String) {
    MODE_A_IN_HOME("Mode A (In-Home Cutout Safe)"),
    MODE_B_OVERLAY("Mode B (System Overlay)")
}

enum class GlassMaterial(val displayName: String, val subtitle: String) {
    CLEAR("Clear Glass", "High transparency with razor-sharp silver rim"),
    FROSTED("Frosted Glass", "Diffused milky slate surface with soft sheen"),
    SMOKY("Smoky Glass", "Deep graphite translucent tint"),
    LIQUID("Liquid Glass", "Fluid reflective rim & subtle specular sweep"),
    CRYSTAL("Crystal Glass", "Faceted ice refraction highlights"),
    MIRROR("Mirror Glass", "Restrained brushed titanium metallic sheen"),
    THREE_D("3D Glass", "Elevated layered depth and perspective rim"),
    BLACK_OBSIDIAN("Black Obsidian", "Deep AMOLED glossy black with crisp border")
}

enum class ControlCenterDesign(val displayName: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Fluid translucent pills and silver sliders"),
    FROSTED_GLASS("Frosted Glass", "Milky diffused tiles with soft depth"),
    CLASSIC("Classic", "Familiar rounded Android quick tiles"),
    MINIMAL("Minimal", "Ultra-clean monochrome toggles"),
    BOLD("Bold", "High-contrast oversized tactile cards"),
    FUTURISTIC("Futuristic", "Telemetry grid with cyan-ice accents"),
    MOTION_GLASS("Motion Glass", "Spring-reactive modular glass cards"),
    THREE_D_GLASS("3D Glass", "Beveled layered elevation tiles")
}

enum class FocusMode(val displayName: String) {
    ALL("All Pages"),
    WORK("Work"),
    PERSONAL("Personal"),
    SLEEP("Sleep")
}

data class Mark31Prefs(
    val onboardingCompleted: Boolean = false,
    val islandStyle: IslandStyle = IslandStyle.IOS,
    val islandMode: IslandMode = IslandMode.MODE_A_IN_HOME,
    val islandTapExpands: Boolean = true,
    val activeThemeId: String = "liquid_obsidian",
    val activeGlassMaterial: GlassMaterial = GlassMaterial.LIQUID,
    val activeControlCenterDesign: ControlCenterDesign = ControlCenterDesign.LIQUID_GLASS,
    val pendingControlCenterDesign: ControlCenterDesign = ControlCenterDesign.LIQUID_GLASS,
    val gridColumns: Int = 4,
    val gridRows: Int = 6,
    val iconSizeDp: Int = 58,
    val showAppLabels: Boolean = true,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val safeModeEnabled: Boolean = false,
    val focusMode: FocusMode = FocusMode.ALL,
    val wallpaperId: String = "wp_liquid_glass",
    val wallpaperMotionEnabled: Boolean = true,
    val customWallpaperUri: String? = null,
    val wallpaperDimPercent: Int = 18,
    val hiddenAppKeys: Set<String> = emptySet(),
    val vaultPinSalt: String = "",
    val vaultPinHash: String = "",
    val vaultFailedAttempts: Int = 0,
    val vaultLockoutUntilMs: Long = 0L,
    val vaultBiometricEnabled: Boolean = true,
    val spotlightContactsEnabled: Boolean = false
)

class Mark31PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ISLAND_STYLE = stringPreferencesKey("island_style")
        val ISLAND_MODE = stringPreferencesKey("island_mode")
        val ISLAND_TAP_EXPANDS = booleanPreferencesKey("island_tap_expands")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val ACTIVE_GLASS_MATERIAL = stringPreferencesKey("active_glass_material")
        val ACTIVE_CC_DESIGN = stringPreferencesKey("active_cc_design")
        val PENDING_CC_DESIGN = stringPreferencesKey("pending_cc_design")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SAFE_MODE_ENABLED = booleanPreferencesKey("safe_mode_enabled")
        val FOCUS_MODE = stringPreferencesKey("focus_mode")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val WALLPAPER_MOTION = booleanPreferencesKey("wallpaper_motion")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val WALLPAPER_DIM = intPreferencesKey("wallpaper_dim")
        val HIDDEN_APP_KEYS = stringSetPreferencesKey("hidden_app_keys")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_FAILED_ATTEMPTS = intPreferencesKey("vault_failed_attempts")
        val VAULT_LOCKOUT_UNTIL = longPreferencesKey("vault_lockout_until")
        val VAULT_BIOMETRIC = booleanPreferencesKey("vault_biometric")
        val SPOTLIGHT_CONTACTS = booleanPreferencesKey("spotlight_contacts")
    }

    val prefsFlow: Flow<Mark31Prefs> = context.mark31DataStore.data.map { p ->
        Mark31Prefs(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            islandStyle = enumValueOrDefault(p[Keys.ISLAND_STYLE], IslandStyle.IOS),
            islandMode = enumValueOrDefault(p[Keys.ISLAND_MODE], IslandMode.MODE_A_IN_HOME),
            islandTapExpands = p[Keys.ISLAND_TAP_EXPANDS] ?: true,
            activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: "liquid_obsidian",
            activeGlassMaterial = enumValueOrDefault(p[Keys.ACTIVE_GLASS_MATERIAL], GlassMaterial.LIQUID),
            activeControlCenterDesign = enumValueOrDefault(p[Keys.ACTIVE_CC_DESIGN], ControlCenterDesign.LIQUID_GLASS),
            pendingControlCenterDesign = enumValueOrDefault(p[Keys.PENDING_CC_DESIGN], ControlCenterDesign.LIQUID_GLASS),
            gridColumns = (p[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            gridRows = (p[Keys.GRID_ROWS] ?: 6).coerceIn(4, 6),
            iconSizeDp = (p[Keys.ICON_SIZE_DP] ?: 58).coerceIn(48, 72),
            showAppLabels = p[Keys.SHOW_APP_LABELS] ?: true,
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            safeModeEnabled = p[Keys.SAFE_MODE_ENABLED] ?: false,
            focusMode = enumValueOrDefault(p[Keys.FOCUS_MODE], FocusMode.ALL),
            wallpaperId = p[Keys.WALLPAPER_ID] ?: "wp_liquid_glass",
            wallpaperMotionEnabled = p[Keys.WALLPAPER_MOTION] ?: true,
            customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI],
            wallpaperDimPercent = (p[Keys.WALLPAPER_DIM] ?: 18).coerceIn(0, 60),
            hiddenAppKeys = p[Keys.HIDDEN_APP_KEYS] ?: emptySet(),
            vaultPinSalt = p[Keys.VAULT_PIN_SALT] ?: "",
            vaultPinHash = p[Keys.VAULT_PIN_HASH] ?: "",
            vaultFailedAttempts = p[Keys.VAULT_FAILED_ATTEMPTS] ?: 0,
            vaultLockoutUntilMs = p[Keys.VAULT_LOCKOUT_UNTIL] ?: 0L,
            vaultBiometricEnabled = p[Keys.VAULT_BIOMETRIC] ?: true,
            spotlightContactsEnabled = p[Keys.SPOTLIGHT_CONTACTS] ?: false
        )
    }

    suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.mark31DataStore.edit(block)
    }

    suspend fun setOnboardingCompleted(done: Boolean) = update {
        it[Keys.ONBOARDING_COMPLETED] = done
    }

    suspend fun setIslandStyle(style: IslandStyle) = update {
        it[Keys.ISLAND_STYLE] = style.name
    }

    suspend fun setIslandMode(mode: IslandMode) = update {
        it[Keys.ISLAND_MODE] = mode.name
    }

    suspend fun setPendingControlCenterDesign(design: ControlCenterDesign) = update {
        it[Keys.PENDING_CC_DESIGN] = design.name
    }

    suspend fun applyTheme(
        themeId: String,
        material: GlassMaterial,
        islandStyle: IslandStyle?,
        activatePendingControlCenter: Boolean = true,
        overrideControlCenterWith: ControlCenterDesign? = null
    ) = update {
        it[Keys.ACTIVE_THEME_ID] = themeId
        it[Keys.ACTIVE_GLASS_MATERIAL] = material.name
        if (islandStyle != null) {
            it[Keys.ISLAND_STYLE] = islandStyle.name
        }
        val targetCc = overrideControlCenterWith
            ?: if (activatePendingControlCenter) {
                enumValueOrDefault(it[Keys.PENDING_CC_DESIGN], ControlCenterDesign.LIQUID_GLASS)
            } else {
                enumValueOrDefault(it[Keys.ACTIVE_CC_DESIGN], ControlCenterDesign.LIQUID_GLASS)
            }
        it[Keys.ACTIVE_CC_DESIGN] = targetCc.name
        it[Keys.PENDING_CC_DESIGN] = targetCc.name
    }

    suspend fun setGridConfig(columns: Int, rows: Int, iconSizeDp: Int, showLabels: Boolean) = update {
        it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5)
        it[Keys.GRID_ROWS] = rows.coerceIn(4, 6)
        it[Keys.ICON_SIZE_DP] = iconSizeDp.coerceIn(48, 72)
        it[Keys.SHOW_APP_LABELS] = showLabels
    }

    suspend fun setReduceMotion(enabled: Boolean) = update { it[Keys.REDUCE_MOTION] = enabled }
    suspend fun setHapticsEnabled(enabled: Boolean) = update { it[Keys.HAPTICS_ENABLED] = enabled }
    suspend fun setSafeMode(enabled: Boolean) = update { it[Keys.SAFE_MODE_ENABLED] = enabled }
    suspend fun setFocusMode(mode: FocusMode) = update { it[Keys.FOCUS_MODE] = mode.name }
    suspend fun setSpotlightContacts(enabled: Boolean) = update { it[Keys.SPOTLIGHT_CONTACTS] = enabled }

    suspend fun setWallpaper(wallpaperId: String, customUri: String?, motionEnabled: Boolean, dimPercent: Int) = update {
        it[Keys.WALLPAPER_ID] = wallpaperId
        if (customUri != null) {
            it[Keys.CUSTOM_WALLPAPER_URI] = customUri
        } else {
            it.remove(Keys.CUSTOM_WALLPAPER_URI)
        }
        it[Keys.WALLPAPER_MOTION] = motionEnabled
        it[Keys.WALLPAPER_DIM] = dimPercent.coerceIn(0, 60)
    }

    suspend fun setHiddenAppKeys(keys: Set<String>) = update {
        it[Keys.HIDDEN_APP_KEYS] = keys
    }

    suspend fun saveVaultCredentials(salt: String, hash: String) = update {
        it[Keys.VAULT_PIN_SALT] = salt
        it[Keys.VAULT_PIN_HASH] = hash
        it[Keys.VAULT_FAILED_ATTEMPTS] = 0
        it[Keys.VAULT_LOCKOUT_UNTIL] = 0L
    }

    suspend fun recordVaultAttempt(failedAttempts: Int, lockoutUntilMs: Long) = update {
        it[Keys.VAULT_FAILED_ATTEMPTS] = failedAttempts
        it[Keys.VAULT_LOCKOUT_UNTIL] = lockoutUntilMs
    }

    suspend fun setVaultBiometricEnabled(enabled: Boolean) = update {
        it[Keys.VAULT_BIOMETRIC] = enabled
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
