@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.apps.AppCategory
import com.example.data.apps.AppShortcutItem
import com.example.data.apps.ContactSearchResult
import com.example.data.apps.InstalledApp
import com.example.data.local.AppCustomizationEntity
import com.example.data.local.DesktopItemEntity
import com.example.data.local.FolderEntity
import com.example.data.prefs.Mark31Prefs
import com.example.ui.LauncherLogic
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary

private enum class AppLibrarySort(val title: String) {
    ALPHABETICAL("A–Z"),
    RECENT("Recent"),
    CATEGORY("Category")
}

@Composable
fun AppLibraryPage(
    apps: List<InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    prefs: Mark31Prefs,
    accentColor: Color,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddToDesktop: (InstalledApp) -> Unit,
    onPinToDock: (InstalledApp) -> Unit,
    onCustomizeApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var sortMode by remember { mutableStateOf(AppLibrarySort.ALPHABETICAL) }

    fun effectiveCategory(app: InstalledApp): AppCategory {
        val raw = customizations[app.appKey]?.customCategory ?: return app.category
        return runCatching { AppCategory.valueOf(raw) }.getOrDefault(app.category)
    }

    val filtered = remember(apps, query, selectedCategory, sortMode, customizations) {
        val matched = apps.filter { app ->
            val label = customizations[app.appKey]?.customLabel ?: app.originalLabel
            val catMatch = selectedCategory == null || effectiveCategory(app) == selectedCategory
            val qMatch = query.isBlank() ||
                label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            catMatch && qMatch
        }
        when (sortMode) {
            AppLibrarySort.ALPHABETICAL -> matched.sortedBy {
                (customizations[it.appKey]?.customLabel ?: it.originalLabel).lowercase()
            }
            AppLibrarySort.RECENT -> matched.sortedWith(
                compareByDescending<InstalledApp> { it.lastUsedMs }
                    .thenBy { (customizations[it.appKey]?.customLabel ?: it.originalLabel).lowercase() }
            )
            AppLibrarySort.CATEGORY -> matched.sortedWith(
                compareBy<InstalledApp> { effectiveCategory(it).ordinal }
                    .thenBy { (customizations[it.appKey]?.customLabel ?: it.originalLabel).lowercase() }
            )
        }
    }

    val privateApps = remember(filtered) { filtered.filter { it.isPrivateProfile } }
    val standardApps = remember(filtered) { filtered.filterNot { it.isPrivateProfile } }
    val hasUsageHistory = remember(apps) { apps.any { it.lastUsedMs > 0L } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "App Library",
                style = MaterialTheme.typography.headlineMedium,
                color = SilverPrimary
            )
            Text(
                text = "${filtered.size} apps",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter installed apps…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear filter", tint = SilverMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_library_search_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Scrollable Category Filter Row (shows all 6 AppCategory values + All)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FilterPill(
                    label = "All",
                    selected = selectedCategory == null,
                    accent = accentColor,
                    onClick = { selectedCategory = null }
                )
            }
            items(AppCategory.entries, key = { it.name }) { cat ->
                FilterPill(
                    label = cat.title.substringBefore(" "),
                    selected = selectedCategory == cat,
                    accent = accentColor,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Sort bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sort:", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
            AppLibrarySort.entries.forEach { sort ->
                FilterPill(
                    label = sort.title,
                    selected = sortMode == sort,
                    accent = accentColor,
                    onClick = { sortMode = sort }
                )
            }
        }
        if (sortMode == AppLibrarySort.RECENT && !hasUsageHistory) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Grant Usage Access in Permissions Center to rank by recent opens.",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                shape = RoundedCornerShape(20.dp),
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "No apps match your current filter.",
                        style = MaterialTheme.typography.titleMedium,
                        color = SilverPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = {
                        query = ""
                        selectedCategory = null
                    }) {
                        Text("Clear Filters")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(standardApps, key = { it.appKey }) { app ->
                    AppLibraryRow(
                        app = app,
                        effectiveCategory = effectiveCategory(app),
                        custom = customizations[app.appKey],
                        prefs = prefs,
                        accentColor = accentColor,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAddToDesktop = onAddToDesktop,
                        onPinToDock = onPinToDock,
                        onCustomizeApp = onCustomizeApp,
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp
                    )
                }
                if (privateApps.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Android Private Space", style = MaterialTheme.typography.labelSmall, color = accentColor)
                        }
                    }
                    items(privateApps, key = { "priv_${it.appKey}" }) { app ->
                        AppLibraryRow(
                            app = app,
                            effectiveCategory = effectiveCategory(app),
                            custom = customizations[app.appKey],
                            prefs = prefs,
                            accentColor = accentColor,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = onLaunchApp,
                            onAddToDesktop = onAddToDesktop,
                            onPinToDock = onPinToDock,
                            onCustomizeApp = onCustomizeApp,
                            onOpenAppInfo = onOpenAppInfo,
                            onUninstallApp = onUninstallApp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLibraryRow(
    app: InstalledApp,
    effectiveCategory: AppCategory,
    custom: AppCustomizationEntity?,
    prefs: Mark31Prefs,
    accentColor: Color,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddToDesktop: (InstalledApp) -> Unit,
    onPinToDock: (InstalledApp) -> Unit,
    onCustomizeApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    GlassSurface(
        material = prefs.activeGlassMaterial,
        shape = RoundedCornerShape(18.dp),
        accentColor = accentColor,
        safeMode = prefs.safeModeEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onLaunchApp(app) },
                onLongClick = { menuOpen = true }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LauncherAppIconTile(
                app = app,
                customLabel = custom?.customLabel,
                customIconUri = custom?.customIconUri,
                iconSize = 44.dp,
                showLabel = false,
                editMode = false,
                reduceMotion = true,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onClick = { onLaunchApp(app) },
                onLongClick = { menuOpen = true }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = custom?.customLabel ?: app.originalLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = SilverPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (app.isPrivateProfile) "Private Space • ${effectiveCategory.title}" else effectiveCategory.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMuted
                    )
                    if (app.isSuspended) {
                        Text(
                            text = "• Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFBBF24)
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "App actions", tint = SilverMuted, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Add to Desktop") },
                        onClick = { menuOpen = false; onAddToDesktop(app) }
                    )
                    DropdownMenuItem(
                        text = { Text("Pin to Dock") },
                        onClick = { menuOpen = false; onPinToDock(app) }
                    )
                    DropdownMenuItem(
                        text = { Text("Customize Label & Icon") },
                        onClick = { menuOpen = false; onCustomizeApp(app) }
                    )
                    DropdownMenuItem(
                        text = { Text("App Info") },
                        onClick = { menuOpen = false; onOpenAppInfo(app.packageName) }
                    )
                    DropdownMenuItem(
                        text = { Text("Uninstall") },
                        onClick = { menuOpen = false; onUninstallApp(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, if (selected) accent else Color.White.copy(alpha = 0.12f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else SilverPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun FolderModalDialog(
    folder: FolderEntity,
    members: List<DesktopItemEntity>,
    appByKey: Map<String, InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    prefs: Mark31Prefs,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onRename: (String) -> Unit,
    onRemoveMember: (DesktopItemEntity) -> Unit,
    onDissolveFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var titleInput by remember(folder.folderId, folder.title) { mutableStateOf(folder.title) }
    val visibleMembers = remember(members, appByKey) {
        members.filter { appByKey.containsKey("${it.packageName}#${it.userSerial}") }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            material = prefs.activeGlassMaterial,
            shape = RoundedCornerShape(28.dp),
            safeMode = prefs.safeModeEnabled,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = {
                            titleInput = it
                            onRename(it)
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close folder", tint = SilverMuted)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (visibleMembers.isEmpty()) {
                    Text(
                        text = "No visible apps inside this folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMuted
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.height(220.dp)
                    ) {
                        items(visibleMembers, key = { it.itemKey }) { item ->
                            val app = appByKey["${item.packageName}#${item.userSerial}"]
                            if (app != null) {
                                val custom = customizations[app.appKey]
                                LauncherAppIconTile(
                                    app = app,
                                    customLabel = custom?.customLabel,
                                    customIconUri = custom?.customIconUri,
                                    iconSize = 52.dp,
                                    showLabel = true,
                                    editMode = false,
                                    reduceMotion = true,
                                    getCachedIcon = getCachedIcon,
                                    loadIcon = loadIcon,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onRemoveMember(item) }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Long-press an app to move it out.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDissolveFolder) {
                        Text("Dissolve Folder", color = NothingRedAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun SpotlightSearchOverlay(
    prefs: Mark31Prefs,
    apps: List<InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    contacts: List<ContactSearchResult>,
    hasContactsPermission: Boolean,
    accentColor: Color,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onQueryChanged: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onEnableContactsInSpotlight: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler {
        onQueryChanged("")
        onDismiss()
    }
    DisposableEffect(Unit) {
        onDispose { onQueryChanged("") }
    }

    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val matchingApps = remember(query, apps, customizations) {
        LauncherLogic.rankSpotlightApps(
            query = query,
            apps = apps,
            customizations = customizations,
            limit = 14
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onQueryChanged(it)
                    },
                    placeholder = { Text("Search installed apps or contacts…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentColor) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                onQueryChanged("")
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = SilverMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("spotlight_query_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    onQueryChanged("")
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Spotlight", tint = SilverPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchingApps.isNotEmpty()) {
                    item {
                        Text(
                            text = if (query.isBlank()) "Suggested Apps" else "Applications",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                    items(matchingApps, key = { it.appKey }) { app ->
                        val custom = customizations[app.appKey]
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            shape = RoundedCornerShape(16.dp),
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LauncherAppIconTile(
                                    app = app,
                                    customLabel = custom?.customLabel,
                                    customIconUri = custom?.customIconUri,
                                    iconSize = 40.dp,
                                    showLabel = false,
                                    editMode = false,
                                    reduceMotion = true,
                                    getCachedIcon = getCachedIcon,
                                    loadIcon = loadIcon,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = {}
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = custom?.customLabel ?: app.originalLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SilverPrimary
                                    )
                                    Text(
                                        text = app.category.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMuted
                                    )
                                }
                            }
                        }
                    }
                }

                if (contacts.isNotEmpty()) {
                    item {
                        Text("Contacts", style = MaterialTheme.typography.labelSmall, color = accentColor, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(contacts, key = { "${it.id}_${it.phoneNumber}" }) { contact ->
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            shape = RoundedCornerShape(16.dp),
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val num = contact.phoneNumber
                                    if (num.isNullOrBlank()) {
                                        onShowMessage("No phone number saved for ${contact.displayName}.")
                                    } else {
                                        val dial = Intent(Intent.ACTION_DIAL, "tel:$num".toUri())
                                        if (dial.resolveActivity(context.packageManager) != null) {
                                            runCatching { context.startActivity(dial) }
                                                .onFailure { onShowMessage("Unable to open dialer.") }
                                        } else {
                                            onShowMessage("No dialer app available on this device.")
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(contact.displayName, color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                                    contact.phoneNumber?.let { Text(it, color = SilverMuted, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }

                if (query.length >= 2 && (!prefs.spotlightContactsEnabled || !hasContactsPermission)) {
                    item {
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            shape = RoundedCornerShape(16.dp),
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Search local contacts?", color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (!prefs.spotlightContactsEnabled) "Opt-in Spotlight Contacts is currently off." else "Requires READ_CONTACTS permission.",
                                        color = SilverMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                TextButton(onClick = onEnableContactsInSpotlight) {
                                    Text(if (!hasContactsPermission) "Grant" else "Enable")
                                }
                            }
                        }
                    }
                }

                if (matchingApps.isEmpty() && contacts.isEmpty() && query.isNotBlank()) {
                    item {
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            shape = RoundedCornerShape(18.dp),
                            safeMode = prefs.safeModeEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("No matches for \"$query\"", color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(onClick = {
                                    query = ""
                                    onQueryChanged("")
                                }) {
                                    Text("Clear Search")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppQuickActionsDialog(
    app: InstalledApp,
    desktopItem: DesktopItemEntity?,
    custom: AppCustomizationEntity?,
    isDefaultLauncher: Boolean,
    accentColor: Color,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLoadShortcuts: suspend (InstalledApp) -> List<AppShortcutItem>,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onCustomize: () -> Unit,
    onPinToDock: () -> Unit,
    onMoveToDesktop: () -> Unit,
    onEnterEditMode: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    var shortcuts by remember(app.appKey) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    var shortcutsLoaded by remember(app.appKey) { mutableStateOf(false) }

    LaunchedEffect(app.appKey) {
        shortcuts = onLoadShortcuts(app)
        shortcutsLoaded = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141820),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LauncherAppIconTile(
                    app = app,
                    customLabel = custom?.customLabel,
                    customIconUri = custom?.customIconUri,
                    iconSize = 40.dp,
                    showLabel = false,
                    editMode = false,
                    reduceMotion = true,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onClick = {},
                    onLongClick = {}
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = custom?.customLabel ?: app.originalLabel,
                        color = SilverPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (shortcuts.isNotEmpty()) {
                    Text("App Shortcuts", style = MaterialTheme.typography.labelSmall, color = accentColor)
                    shortcuts.forEach { sc ->
                        TextButton(
                            onClick = { onLaunchShortcut(sc); onDismiss() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = sc.longLabel?.takeIf { it.isNotBlank() } ?: sc.shortLabel,
                                color = SilverPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (shortcutsLoaded && !isDefaultLauncher) {
                    Text(
                        text = "Android app shortcuts require MARK 31 to hold Default Home (ROLE_HOME).",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMuted
                    )
                }

                QuickActionRow(icon = Icons.Default.Edit, label = "Customize Label & Icon") {
                    onDismiss()
                    onCustomize()
                }
                if (desktopItem?.isDock == true) {
                    QuickActionRow(icon = Icons.Default.Add, label = "Move to Home Grid") {
                        onDismiss()
                        onMoveToDesktop()
                    }
                } else {
                    QuickActionRow(icon = Icons.Default.PushPin, label = "Pin to Dock") {
                        onDismiss()
                        onPinToDock()
                    }
                }
                QuickActionRow(icon = Icons.Default.Folder, label = "Edit Home Layout") {
                    onDismiss()
                    onEnterEditMode()
                }
                QuickActionRow(icon = Icons.Default.Info, label = "App Info") {
                    onDismiss()
                    onOpenAppInfo()
                }
                QuickActionRow(icon = Icons.Default.Delete, label = "Uninstall", tint = NothingRedAccent) {
                    onDismiss()
                    onUninstall()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = SilverPrimary,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, color = tint, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun OrganizeDesktopItemDialog(
    item: DesktopItemEntity,
    displayName: String,
    gridRows: Int,
    gridColumns: Int,
    homePagesCount: Int,
    pageItems: List<DesktopItemEntity>,
    pageFolders: List<FolderEntity>,
    appByKey: Map<String, InstalledApp>,
    customizations: Map<String, AppCustomizationEntity>,
    onMoveSlot: (Int, Int, Int) -> Unit,
    onAddToFolder: (FolderEntity) -> Unit,
    onMergeWithItem: (DesktopItemEntity) -> Unit,
    onPinToDock: () -> Unit,
    onCustomize: () -> Unit,
    onRemoveDesktopItem: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141820),
        title = { Text("Organize $displayName", color = SilverPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Slot: Page ${item.pageIndex + 1} • Row ${item.row + 1}, Col ${item.column + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        enabled = item.column > 0,
                        onClick = { onMoveSlot(item.pageIndex, item.row, item.column - 1); onDismiss() }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        enabled = item.row > 0,
                        onClick = { onMoveSlot(item.pageIndex, item.row - 1, item.column); onDismiss() }
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        enabled = item.row < gridRows - 1,
                        onClick = { onMoveSlot(item.pageIndex, item.row + 1, item.column); onDismiss() }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        enabled = item.column < gridColumns - 1,
                        onClick = { onMoveSlot(item.pageIndex, item.row, item.column + 1); onDismiss() }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right", modifier = Modifier.size(16.dp))
                    }
                }
                val nextPage = (item.pageIndex + 1) % homePagesCount
                TextButton(onClick = {
                    onMoveSlot(nextPage, if (nextPage == 0) 2.coerceAtMost(gridRows - 1) else 0, item.column)
                    onDismiss()
                }) {
                    Text("Move to Page ${nextPage + 1}")
                }
                pageFolders.firstOrNull()?.let { targetFolder ->
                    TextButton(onClick = { onAddToFolder(targetFolder); onDismiss() }) {
                        Text("Add to Folder \"${targetFolder.title}\"")
                    }
                }
                pageItems.firstOrNull { it.itemKey != item.itemKey }?.let { neighbor ->
                    val neighborKey = "${neighbor.packageName}#${neighbor.userSerial}"
                    val neighborName = customizations[neighborKey]?.customLabel
                        ?: appByKey[neighborKey]?.originalLabel
                        ?: neighbor.packageName
                    TextButton(onClick = { onMergeWithItem(neighbor); onDismiss() }) {
                        Text("Create Folder with $neighborName")
                    }
                }
                TextButton(onClick = { onPinToDock(); onDismiss() }) {
                    Text("Pin to Dock")
                }
                TextButton(onClick = { onCustomize(); onDismiss() }) {
                    Text("Customize Label & Icon")
                }
                TextButton(onClick = { onRemoveDesktopItem(); onDismiss() }) {
                    Text("Remove from Desktop", color = NothingRedAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun OrganizeDockItemDialog(
    item: DesktopItemEntity,
    displayName: String,
    dockSize: Int,
    onMoveDock: (Int) -> Unit,
    onMoveToDesktop: () -> Unit,
    onCustomize: () -> Unit,
    onRemoveFromDock: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141820),
        title = { Text("Dock: $displayName", color = SilverPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = item.column > 0,
                        onClick = { onMoveDock(item.column - 1); onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Move Left")
                    }
                    OutlinedButton(
                        enabled = item.column < dockSize - 1,
                        onClick = { onMoveDock(item.column + 1); onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Move Right")
                    }
                }
                TextButton(onClick = { onMoveToDesktop(); onDismiss() }) {
                    Text("Move to Home Grid")
                }
                TextButton(onClick = { onCustomize(); onDismiss() }) {
                    Text("Customize Label & Icon")
                }
                TextButton(onClick = { onRemoveFromDock(); onDismiss() }) {
                    Text("Remove from Dock", color = NothingRedAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CustomizeAppDialog(
    app: InstalledApp,
    existing: AppCustomizationEntity?,
    accentColor: Color,
    onSave: (String?, String?, AppCategory?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var labelDraft by remember(app.appKey) { mutableStateOf(existing?.customLabel ?: app.originalLabel) }
    var iconUriDraft by remember(app.appKey) { mutableStateOf(existing?.customIconUri) }
    var categoryDraft by remember(app.appKey) {
        mutableStateOf(
            existing?.customCategory?.let { runCatching { AppCategory.valueOf(it) }.getOrNull() }
        )
    }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            iconUriDraft = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141820),
        title = { Text("Customize ${app.originalLabel}", color = SilverPrimary) },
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
                    Text(if (iconUriDraft != null) "Custom Icon Selected (Change)" else "Pick Custom Icon Image")
                }
                Text("App Library Category", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterPill(
                            label = "Auto (${app.category.title.substringBefore(" ")})",
                            selected = categoryDraft == null,
                            accent = accentColor,
                            onClick = { categoryDraft = null }
                        )
                    }
                    items(AppCategory.entries, key = { it.name }) { cat ->
                        FilterPill(
                            label = cat.title.substringBefore(" "),
                            selected = categoryDraft == cat,
                            accent = accentColor,
                            onClick = { categoryDraft = cat }
                        )
                    }
                }
                TextButton(onClick = {
                    onReset()
                    onDismiss()
                }) {
                    Text("Reset to Original", color = Color(0xFFFBBF24))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(labelDraft, iconUriDraft, categoryDraft)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBlack)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
