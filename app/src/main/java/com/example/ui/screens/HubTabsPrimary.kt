package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.PermissionAccessState
import com.example.core.PermissionEntry
import com.example.data.apps.InstalledApp
import com.example.data.prefs.FocusMode
import com.example.data.prefs.Mark31Prefs
import com.example.island.IslandEngine
import com.example.island.IslandUiState
import com.example.privacy.SecondSpaceCapabilities
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IceCyanHighlight
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary

@Composable
fun HubHomeTab(
    prefs: Mark31Prefs,
    isDefaultLauncher: Boolean,
    permissions: List<PermissionEntry>,
    islandState: IslandUiState,
    accentColor: Color,
    onReturnToDesktop: () -> Unit,
    onRequestRoleHome: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenPermissionsCenter: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAviSheet: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onSelectFocusMode: (FocusMode) -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val grantedCount = remember(permissions) {
        permissions.count { it.state == PermissionAccessState.Granted }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefaultLauncher) "MARK 31 is Default Home" else "Launcher Preview Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = SilverPrimary
                            )
                            Text(
                                text = "Material: ${prefs.activeGlassMaterial.displayName} • Island: ${prefs.islandStyle.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onReturnToDesktop,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBlack),
                            modifier = Modifier.testTag("hub_open_desktop_button")
                        ) {
                            Text("Open Desktop", fontWeight = FontWeight.SemiBold)
                        }
                        if (!isDefaultLauncher) {
                            OutlinedButton(onClick = onRequestRoleHome) {
                                Text("Set Default Home")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    icon = Icons.Default.AutoAwesome,
                    title = "Avi AI",
                    subtitle = "Gemini 3.1 Flash-Lite",
                    accentColor = accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f).testTag("hub_open_avi_button"),
                    onClick = onOpenAviSheet
                )
                QuickActionTile(
                    icon = Icons.Default.Tune,
                    title = "Control Center",
                    subtitle = prefs.activeControlCenterDesign.displayName,
                    accentColor = accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f).testTag("hub_open_cc_button"),
                    onClick = onOpenControlCenter
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    icon = Icons.Default.Security,
                    title = "Permissions",
                    subtitle = "$grantedCount/${permissions.size} active",
                    accentColor = accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f).testTag("hub_open_permissions_button"),
                    onClick = onOpenPermissionsCenter
                )
                QuickActionTile(
                    icon = Icons.Default.Build,
                    title = "Safe Mode & Health",
                    subtitle = if (prefs.safeModeEnabled) "Safe Mode ON" else "Healthy",
                    accentColor = if (prefs.safeModeEnabled) NothingRedAccent else accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f).testTag("hub_open_diagnostics_button"),
                    onClick = onOpenDiagnostics
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    icon = Icons.Default.Widgets,
                    title = "Add Widget",
                    subtitle = "External & Stacks",
                    accentColor = accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f).testTag("hub_open_widgets_button"),
                    onClick = onOpenWidgetPicker
                )
                QuickActionTile(
                    icon = Icons.Default.Shield,
                    title = "Island Timer Test",
                    subtitle = "${islandState.activities.size} live activity",
                    accentColor = accentColor,
                    material = prefs.activeGlassMaterial,
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { IslandEngine.startTimer(60L, "Quick Timer") }
                )
            }
        }

        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Focus Mode Filter", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocusMode.entries.forEach { mode ->
                            val selected = prefs.focusMode == mode
                            Surface(
                                onClick = { onSelectFocusMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.1f))
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accentColor else SilverPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onOpenOnboarding) {
                        Text("Re-run Setup Wizard", color = SilverMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    material: com.example.data.prefs.GlassMaterial,
    safeMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassSurface(
        material = material,
        accentColor = accentColor,
        safeMode = safeMode,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SilverMuted)
        }
    }
}

@Composable
fun HubPrivacyTab(
    prefs: Mark31Prefs,
    installedApps: List<InstalledApp>,
    vaultUnlocked: Boolean,
    secondSpaceCaps: SecondSpaceCapabilities,
    accentColor: Color,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onSetupVaultSecret: (String) -> Unit,
    onVerifyVaultSecret: (String) -> Boolean,
    onRequestBiometricUnlock: () -> Unit,
    onLockVault: () -> Unit,
    onToggleAppHidden: (String) -> Unit,
    onOpenSystemSpaceSettings: () -> Unit,
    onToggleSpotlightContacts: (Boolean) -> Unit
) {
    var secretInput by remember { mutableStateOf("") }
    var confirmDeleteSpaceDialog by remember { mutableStateOf(false) }

    val hasSecret = prefs.vaultPinHash.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (vaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (vaultUnlocked) EmeraldStatus else accentColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Ghost Vault", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                                Text(
                                    text = "Long-press MARK 31 logo on Desktop or use Quick Settings tile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMuted
                                )
                            }
                        }
                        if (vaultUnlocked) {
                            TextButton(onClick = onLockVault) {
                                Text("Lock", color = NothingRedAccent)
                            }
                        }
                    }

                    if (!vaultUnlocked) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = secretInput,
                            onValueChange = { secretInput = it },
                            label = {
                                Text(
                                    if (hasSecret) "Enter PIN / Alphanumeric Secret"
                                    else "Create Vault Secret (min 4 chars)"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_secret_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (!hasSecret && secretInput.length >= 4) {
                                        onSetupVaultSecret(secretInput)
                                        secretInput = ""
                                    } else if (hasSecret && secretInput.isNotBlank()) {
                                        if (onVerifyVaultSecret(secretInput)) {
                                            secretInput = ""
                                        }
                                    }
                                },
                                enabled = secretInput.length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBlack),
                                modifier = Modifier.testTag("vault_unlock_button")
                            ) {
                                Text(if (hasSecret) "Unlock Vault" else "Set Secret & Open")
                            }

                            if (hasSecret && prefs.vaultBiometricEnabled) {
                                OutlinedButton(onClick = onRequestBiometricUnlock) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Biometric")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (vaultUnlocked) {
            item {
                Text(
                    text = "Hidden Apps (${prefs.hiddenAppKeys.size}) • Launcher-level hiding (Settings remains OS-controlled)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMuted
                )
            }
            items(installedApps, key = { it.appKey }) { app ->
                val isHidden = app.appKey in prefs.hiddenAppKeys
                GlassSurface(
                    material = prefs.activeGlassMaterial,
                    shape = RoundedCornerShape(16.dp),
                    safeMode = prefs.safeModeEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LauncherAppIconTile(
                            app = app,
                            customLabel = null,
                            customIconUri = null,
                            iconSize = 40.dp,
                            showLabel = false,
                            editMode = false,
                            reduceMotion = true,
                            loadIcon = loadIcon,
                            onClick = {},
                            onLongClick = {}
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.originalLabel, color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isHidden) "Hidden from Desktop, App Library & Spotlight" else "Visible",
                                color = if (isHidden) accentColor else SilverMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = isHidden,
                            onCheckedChange = { onToggleAppHidden(app.appKey) }
                        )
                    }
                }
            }
        }

        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Private Space & Second Space", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(secondSpaceCaps.summaryMessage, style = MaterialTheme.typography.bodyMedium, color = SilverPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(secondSpaceCaps.oemSpaceHint, style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onOpenSystemSpaceSettings) {
                            Text("System Space Settings")
                        }
                        TextButton(onClick = { confirmDeleteSpaceDialog = true }) {
                            Text("Profile Removal Warning", color = NothingRedAccent)
                        }
                    }
                }
            }
        }

        item {
            GlassSurface(
                material = prefs.activeGlassMaterial,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Spotlight Contact Search", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                        Text(
                            "Opt-in only. Uses READ_CONTACTS locally; never uploaded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMuted
                        )
                    }
                    Switch(
                        checked = prefs.spotlightContactsEnabled,
                        onCheckedChange = onToggleSpotlightContacts
                    )
                }
            }
        }
    }

    if (confirmDeleteSpaceDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSpaceDialog = false },
            containerColor = Color(0xFF141820),
            title = { Text("Second Space / Private Space Data Warning", color = SilverPrimary) },
            text = {
                Text(
                    "Deleting an Android Private Space or secondary user profile permanently deletes all apps and data installed inside that profile. MARK 31 cannot silently move or recover deleted profile data.",
                    color = SilverMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteSpaceDialog = false
                    onOpenSystemSpaceSettings()
                }) {
                    Text("Open System Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSpaceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
