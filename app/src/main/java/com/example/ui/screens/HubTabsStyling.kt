package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.apps.InstalledApp
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.LayoutSnapshotEntity
import com.example.data.prefs.ControlCenterDesign
import com.example.data.prefs.GlassMaterial
import com.example.data.prefs.IslandMode
import com.example.data.prefs.IslandStyle
import com.example.data.prefs.Mark31Prefs
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperCatalog
import com.example.wallpaper.WallpaperEntry
import com.example.wallpaper.WallpaperTarget

@Composable
fun HubThemesTab(
    prefs: Mark31Prefs,
    lastKnownGood: LayoutSnapshotEntity?,
    accentColor: Color,
    onApplyTheme: (themeId: String, material: GlassMaterial?, islandStyle: IslandStyle?) -> Unit,
    onRestoreLastKnownGood: () -> Unit,
    onApplyWallpaper: (WallpaperEntry, String?, WallpaperTarget, Boolean, Int) -> Unit,
    onLaunchLiveWallpaperChooser: () -> Unit
) {
    var previewThemeId by remember(prefs.activeThemeId) { mutableStateOf(prefs.activeThemeId) }
    var selectedMaterial by remember(prefs.activeGlassMaterial) { mutableStateOf(prefs.activeGlassMaterial) }
    var wallpaperTarget by remember { mutableStateOf(WallpaperTarget.BOTH) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onApplyWallpaper(
                WallpaperCatalog.entries.first(),
                uri.toString(),
                wallpaperTarget,
                prefs.wallpaperMotionEnabled,
                prefs.wallpaperDimPercent
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Theme Engine", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                    Text(
                        "Control Center pending: ${prefs.pendingControlCenterDesign.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                if (lastKnownGood != null) {
                    OutlinedButton(onClick = onRestoreLastKnownGood) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // Theme Presets
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ThemeCatalog.presets, key = { it.id }) { preset ->
                    val isSelected = previewThemeId == preset.id
                    GlassSurface(
                        material = preset.recommendedMaterial,
                        accentColor = preset.primaryAccent,
                        safeMode = prefs.safeModeEnabled,
                        modifier = Modifier
                            .width(210.dp)
                            .clickable {
                                previewThemeId = preset.id
                                selectedMaterial = preset.recommendedMaterial
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(preset.category, style = MaterialTheme.typography.labelSmall, color = preset.primaryAccent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.description, style = MaterialTheme.typography.bodyMedium, color = SilverMuted, maxLines = 2)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onApplyTheme(preset.id, selectedMaterial, preset.recommendedIslandStyle) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) preset.primaryAccent else Color.White.copy(alpha = 0.14f),
                                    contentColor = if (isSelected) ObsidianBlack else SilverPrimary
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("apply_theme_${preset.id}")
                            ) {
                                Text(if (prefs.activeThemeId == preset.id) "Active • Re-apply" else "Apply Theme")
                            }
                        }
                    }
                }
            }
        }

        // 8 Liquid Glass Materials
        item {
            Text("8 Liquid Glass Materials", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(GlassMaterial.entries, key = { it.name }) { mat ->
                    val active = selectedMaterial == mat
                    GlassSurface(
                        material = mat,
                        accentColor = accentColor,
                        safeMode = prefs.safeModeEnabled,
                        modifier = Modifier
                            .width(156.dp)
                            .clickable {
                                selectedMaterial = mat
                                onApplyTheme(previewThemeId, mat, null)
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mat.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (active) accentColor else SilverPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(mat.subtitle, style = MaterialTheme.typography.labelSmall, color = SilverMuted, maxLines = 2)
                        }
                    }
                }
            }
        }

        // Wallpaper Studio
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wallpaper Studio", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("wallpaper_photo_picker_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import")
                    }
                    OutlinedButton(onClick = onLaunchLiveWallpaperChooser) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Live")
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperTarget.entries.forEach { target ->
                    val selected = wallpaperTarget == target
                    Surface(
                        onClick = { wallpaperTarget = target },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = when (target) {
                                WallpaperTarget.HOME_ONLY -> "Home Only"
                                WallpaperTarget.LOCK_ONLY -> "Lock Screen"
                                WallpaperTarget.BOTH -> "Home & Lock"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) accentColor else SilverPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        items(WallpaperCatalog.entries, key = { it.id }) { wp ->
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 84.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        if (wp.drawableRes != null) {
                            Image(
                                painter = painterResource(id = wp.drawableRes),
                                contentDescription = wp.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(wp.gradientStart, wp.gradientEnd)))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(wp.category, style = MaterialTheme.typography.labelSmall, color = accentColor)
                        Text(wp.title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                        Text(wp.subtitle, style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                    }
                    Button(
                        onClick = {
                            onApplyWallpaper(wp, null, wallpaperTarget, prefs.wallpaperMotionEnabled, prefs.wallpaperDimPercent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBlack)
                    ) {
                        Text(if (prefs.wallpaperId == wp.id) "Active" else "Apply")
                    }
                }
            }
        }

        item {
            Text(
                text = "Reserved category notice: DMR slot remains hidden with zero unauthorized assets until explicitly defined.",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
        }
    }
}

@Composable
fun HubCustomizationTab(
    prefs: Mark31Prefs,
    installedApps: List<InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    accentColor: Color,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onSelectPendingControlCenter: (ControlCenterDesign) -> Unit,
    onUpdateGrid: (Int, Int, Int, Boolean) -> Unit,
    onSelectIslandStyle: (IslandStyle) -> Unit,
    onSelectIslandMode: (IslandMode) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSaveAppCustomization: (InstalledApp, String?, String?) -> Unit,
    onResetAppCustomization: (String) -> Unit
) {
    var editingApp by remember { mutableStateOf<InstalledApp?>(null) }
    var labelDraft by remember { mutableStateOf("") }
    var iconUriDraft by remember { mutableStateOf<String?>(null) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            iconUriDraft = uri.toString()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        // Control Center Design Gallery (Pending until Theme Apply)
        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Control Center Design Gallery", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                    Text(
                        "Selection is saved as pending (${prefs.pendingControlCenterDesign.displayName}) and activates when you Apply a Theme. Active now: ${prefs.activeControlCenterDesign.displayName}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ControlCenterDesign.entries, key = { it.name }) { design ->
                            val selected = prefs.pendingControlCenterDesign == design
                            Surface(
                                onClick = { onSelectPendingControlCenter(design) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(design.displayName, style = MaterialTheme.typography.titleMedium, color = if (selected) accentColor else SilverPrimary)
                                    Text(design.subtitle, style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified Island & Motion Controls
        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Unified Island & Motion", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IslandStyle.entries.forEach { style ->
                            val selected = prefs.islandStyle == style
                            Surface(
                                onClick = { onSelectIslandStyle(style) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f))
                            ) {
                                Text(style.displayName, style = MaterialTheme.typography.labelSmall, color = SilverPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IslandMode.entries.forEach { mode ->
                            val selected = prefs.islandMode == mode
                            Surface(
                                onClick = { onSelectIslandMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f))
                            ) {
                                Text(mode.displayName, style = MaterialTheme.typography.labelSmall, color = SilverPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reduce Motion", color = SilverPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = prefs.reduceMotion, onCheckedChange = onToggleReduceMotion)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Haptic Feedback", color = SilverPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = prefs.hapticsEnabled, onCheckedChange = onToggleHaptics)
                    }
                }
            }
        }

        // Desktop Grid Configuration
        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Desktop Grid (${prefs.gridColumns}x${prefs.gridRows})", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 5).forEach { col ->
                            Surface(
                                onClick = { onUpdateGrid(col, prefs.gridRows, prefs.iconSizeDp, prefs.showAppLabels) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (prefs.gridColumns == col) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)
                            ) {
                                Text("$col Cols", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = SilverPrimary)
                            }
                        }
                        listOf(4, 5, 6).forEach { row ->
                            Surface(
                                onClick = { onUpdateGrid(prefs.gridColumns, row, prefs.iconSizeDp, prefs.showAppLabels) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (prefs.gridRows == row) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)
                            ) {
                                Text("$row Rows", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = SilverPrimary)
                            }
                        }
                    }
                    Text("Icon Size: ${prefs.iconSizeDp}dp", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                    Slider(
                        value = prefs.iconSizeDp.toFloat(),
                        onValueChange = { onUpdateGrid(prefs.gridColumns, prefs.gridRows, it.toInt(), prefs.showAppLabels) },
                        valueRange = 48f..72f
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show App Labels", color = SilverPrimary, modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs.showAppLabels,
                            onCheckedChange = { onUpdateGrid(prefs.gridColumns, prefs.gridRows, prefs.iconSizeDp, it) }
                        )
                    }
                }
            }
        }

        // App Labels & Icons (MARK 31 Only)
        item {
            Text(
                "App Labels & Icons (Inside MARK 31 Only)",
                style = MaterialTheme.typography.titleMedium,
                color = SilverPrimary
            )
            Text(
                "Customizations persist locally across restarts and app updates without altering system Settings.",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
        }

        items(installedApps.take(30), key = { it.appKey }) { app ->
            val custom = customizations[app.appKey]
            GlassSurface(
                material = prefs.activeGlassMaterial,
                shape = RoundedCornerShape(16.dp),
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingApp = app
                        labelDraft = custom?.customLabel ?: app.originalLabel
                        iconUriDraft = custom?.customIconUri
                    }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LauncherAppIconTile(
                        app = app,
                        customLabel = custom?.customLabel,
                        customIconUri = custom?.customIconUri,
                        iconSize = 42.dp,
                        showLabel = false,
                        editMode = false,
                        reduceMotion = true,
                        loadIcon = loadIcon,
                        onClick = {},
                        onLongClick = {}
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(custom?.customLabel ?: app.originalLabel, color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(app.packageName, color = SilverMuted, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("Edit", color = accentColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editingApp?.let { target ->
        AlertDialog(
            onDismissRequest = { editingApp = null },
            containerColor = Color(0xFF141820),
            title = { Text("Customize ${target.originalLabel}", color = SilverPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelDraft,
                        onValueChange = { labelDraft = it },
                        label = { Text("Custom MARK 31 Label") },
                        singleLine = true
                    )
                    OutlinedButton(onClick = {
                        iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (iconUriDraft != null) "Custom Icon Selected (Tap to Change)" else "Pick Custom Icon Image")
                    }
                    TextButton(onClick = {
                        onResetAppCustomization(target.appKey)
                        editingApp = null
                    }) {
                        Text("Reset to Original", color = Color(0xFFFBBF24))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAppCustomization(target, labelDraft, iconUriDraft)
                    editingApp = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingApp = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
