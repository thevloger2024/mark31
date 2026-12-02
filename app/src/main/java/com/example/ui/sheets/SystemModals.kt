package com.example.ui.sheets

import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.controlcenter.SystemControlSnapshot
import com.example.core.PermissionAccessState
import com.example.core.PermissionEntry
import com.example.core.PermissionGroup
import com.example.core.PermissionKey
import com.example.data.local.DiagnosticLogEntity
import com.example.data.prefs.Mark31Prefs
import com.example.ui.AviUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary

@Composable
fun ControlCenterModal(
    prefs: Mark31Prefs,
    snapshot: SystemControlSnapshot,
    accentColor: Color,
    onToggleTorch: () -> Unit,
    onToggleDnd: () -> Unit,
    onOpenConnectivityPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAirplaneSettings: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit,
    onVolumeChanged: (Int) -> Unit,
    onBrightnessChanged: (Int) -> Unit,
    onGrantWriteSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("MARK 31 Control Center", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                    Text(
                        "Active Style: ${prefs.activeControlCenterDesign.displayName} • Custom panel (system shade untouched)",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Control Center", tint = SilverPrimary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ControlTileButton(
                    icon = Icons.Default.Wifi,
                    label = if (snapshot.wifiConnected) "Wi-Fi On" else "Wi-Fi Panel",
                    sublabel = "Opens Panel",
                    active = snapshot.wifiConnected,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenConnectivityPanel
                )
                ControlTileButton(
                    icon = Icons.Default.Bluetooth,
                    label = if (snapshot.bluetoothEnabled) "Bluetooth On" else "Bluetooth",
                    sublabel = "Opens Settings",
                    active = snapshot.bluetoothEnabled,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBluetoothSettings
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ControlTileButton(
                    icon = Icons.Default.FlashlightOn,
                    label = if (snapshot.torchOn) "Flashlight On" else "Flashlight",
                    sublabel = if (snapshot.torchSupported) "Direct Toggle" else "Unavailable",
                    active = snapshot.torchOn,
                    accent = accentColor,
                    modifier = Modifier.weight(1f).testTag("cc_torch_tile"),
                    onClick = onToggleTorch
                )
                ControlTileButton(
                    icon = Icons.Default.DoNotDisturb,
                    label = if (snapshot.dndActive) "DND Active" else "Do Not Disturb",
                    sublabel = "Direct / Settings",
                    active = snapshot.dndActive,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleDnd
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ControlTileButton(
                    icon = Icons.Default.Flight,
                    label = if (snapshot.airplaneModeOn) "Airplane On" else "Airplane",
                    sublabel = "System Settings",
                    active = snapshot.airplaneModeOn,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAirplaneSettings
                )
                ControlTileButton(
                    icon = Icons.Default.BatterySaver,
                    label = if (snapshot.batterySaverOn) "Saver On" else "Battery Saver",
                    sublabel = "System Settings",
                    active = snapshot.batterySaverOn,
                    accent = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBatterySaverSettings
                )
            }

            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Media Volume (${snapshot.mediaVolumePercent}%)", color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                    }
                    Slider(
                        value = snapshot.mediaVolumePercent.toFloat(),
                        onValueChange = { onVolumeChanged(it.toInt()) },
                        valueRange = 0f..100f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BrightnessHigh, contentDescription = null, tint = accentColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Brightness (${snapshot.brightnessPercent}%)", color = SilverPrimary, style = MaterialTheme.typography.titleMedium)
                        }
                        if (!snapshot.canWriteSettings) {
                            TextButton(onClick = onGrantWriteSettings) {
                                Text("Enable Write", color = accentColor)
                            }
                        }
                    }
                    Slider(
                        value = snapshot.brightnessPercent.toFloat(),
                        onValueChange = { onBrightnessChanged(it.toInt()) },
                        valueRange = 5f..100f
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlTileButton(
    icon: ImageVector,
    label: String,
    sublabel: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) accent.copy(alpha = 0.22f) else Color(0xFF151922),
        border = BorderStroke(1.dp, if (active) accent else Color.White.copy(alpha = 0.12f)),
        modifier = modifier.height(78.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (active) accent else SilverPrimary)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.titleMedium, color = SilverPrimary, maxLines = 1)
                Text(sublabel, style = MaterialTheme.typography.labelSmall, color = SilverMuted, maxLines = 1)
            }
        }
    }
}

@Composable
fun PermissionsCenterModal(
    prefs: Mark31Prefs,
    permissions: List<PermissionEntry>,
    accentColor: Color,
    onRequestRoleHome: () -> Unit,
    onRequestRuntimePermission: (String) -> Unit,
    onOpenSettings: (PermissionKey) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Permissions Center", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Permissions Center", tint = SilverPrimary)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Grouped by Android access model (A: Install-time, B: Runtime, C: Special/Role, D: System-Only).",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(permissions, key = { it.key.name }) { entry ->
                    val statusColor = when (entry.state) {
                        PermissionAccessState.Granted -> EmeraldStatus
                        PermissionAccessState.Unavailable -> NothingRedAccent
                        PermissionAccessState.NeedsUserAction, PermissionAccessState.NotGranted -> AmberWarning
                        else -> SilverMuted
                    }
                    GlassSurface(
                        material = prefs.activeGlassMaterial,
                        accentColor = accentColor,
                        safeMode = prefs.safeModeEnabled,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary, modifier = Modifier.weight(1f))
                                Text(entry.state.name, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(entry.featureReason, style = MaterialTheme.typography.bodyMedium, color = SilverPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Fallback: ${entry.fallbackNote}", style = MaterialTheme.typography.labelSmall, color = SilverMuted)

                            if (entry.group != PermissionGroup.GROUP_D_SYSTEM_ONLY &&
                                entry.state != PermissionAccessState.Granted &&
                                entry.state != PermissionAccessState.NotApplicable
                            ) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = {
                                    when {
                                        entry.key == PermissionKey.ROLE_HOME -> onRequestRoleHome()
                                        entry.runtimePermission != null -> onRequestRuntimePermission(entry.runtimePermission)
                                        entry.canOpenSettings -> onOpenSettings(entry.key)
                                    }
                                }) {
                                    Text("Grant / Open Settings")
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
fun DiagnosticsSafeModeModal(
    prefs: Mark31Prefs,
    isDefaultLauncher: Boolean,
    logs: List<DiagnosticLogEntity>,
    accentColor: Color,
    onToggleSafeMode: (Boolean) -> Unit,
    onRestoreLastKnownGood: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBuildExportJson: () -> String,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var copiedNotice by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Diagnostics & Safe Mode", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Diagnostics", tint = SilverPrimary)
                }
            }

            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Safe Mode", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                            Text("Disables blur, heavy motion, and Mode B overlay while keeping Home & recovery active.", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                        }
                        Switch(checked = prefs.safeModeEnabled, onCheckedChange = onToggleSafeMode)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRestoreLastKnownGood) {
                            Text("Restore Last Good")
                        }
                        OutlinedButton(onClick = onOpenHomeSettings) {
                            Text(if (isDefaultLauncher) "Switch OEM Home" else "Home Settings")
                        }
                    }
                    OutlinedButton(onClick = {
                        val json = onBuildExportJson()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("MARK 31 Redacted Diagnostics", json))
                        copiedNotice = true
                    }) {
                        Text(if (copiedNotice) "Redacted JSON Copied!" else "Copy Redacted Diagnostics JSON")
                    }
                }
            }

            Text("Recent Local Logs (Secrets & Notifications Redacted)", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    Surface(
                        color = Color(0xFF13161E),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("[${log.level}] ${log.category}", style = MaterialTheme.typography.labelSmall, color = accentColor)
                            Text(log.message, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = SilverPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AviAiSheet(
    prefs: Mark31Prefs,
    aviState: AviUiState,
    hasMicPermission: Boolean,
    accentColor: Color,
    onAskAvi: (String) -> Unit,
    onClear: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        onDispose { runCatching { speechRecognizer?.destroy() } }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accentColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Avi AI Assistant", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                        Text("Powered by Gemini 3.1 Flash-Lite • Low-Latency Stream", style = MaterialTheme.typography.labelSmall, color = accentColor)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Avi AI", tint = SilverPrimary)
                }
            }

            GlassSurface(
                material = prefs.activeGlassMaterial,
                accentColor = accentColor,
                safeMode = prefs.safeModeEnabled,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    when (aviState) {
                        AviUiState.Idle -> {
                            Text(
                                text = "Ask Avi anything—summarize your day, troubleshoot Android launcher settings, draft a quick message, or ask about MARK 31 features.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SilverMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Quick focus tip", "Explain Private Space").forEach { suggestion ->
                                    Surface(
                                        onClick = { onAskAvi(suggestion) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = accentColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(suggestion, style = MaterialTheme.typography.labelSmall, color = SilverPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                                    }
                                }
                            }
                        }
                        AviUiState.Thinking -> {
                            Text("Thinking with Gemini 3.1 Flash-Lite…", color = accentColor, style = MaterialTheme.typography.bodyLarge)
                        }
                        is AviUiState.Streaming -> {
                            Text(aviState.prompt, color = SilverMuted, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(aviState.text, color = SilverPrimary, style = MaterialTheme.typography.bodyLarge)
                        }
                        is AviUiState.Success -> {
                            Text(aviState.prompt, color = SilverMuted, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(aviState.text, color = SilverPrimary, style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Latency: ${aviState.latencyMs} ms", style = MaterialTheme.typography.labelSmall, color = EmeraldStatus)
                                TextButton(onClick = onClear) {
                                    Text("Clear", color = SilverMuted)
                                }
                            }
                        }
                        is AviUiState.Error -> {
                            Text(aviState.message, color = NothingRedAccent, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text(if (isListening) "Listening…" else "Ask Avi…") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).testTag("avi_prompt_input")
                )
                IconButton(onClick = {
                    if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else if (speechRecognizer != null) {
                        isListening = true
                        speechRecognizer.setRecognitionListener(object : RecognitionListener {
                            override fun onResults(results: Bundle?) {
                                isListening = false
                                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                                if (!spoken.isNullOrBlank()) {
                                    prompt = spoken
                                    onAskAvi(spoken)
                                }
                            }
                            override fun onError(error: Int) { isListening = false }
                            override fun onReadyForSpeech(params: Bundle?) {}
                            override fun onBeginningOfSpeech() {}
                            override fun onRmsChanged(rmsdB: Float) {}
                            override fun onBufferReceived(buffer: ByteArray?) {}
                            override fun onEndOfSpeech() {}
                            override fun onPartialResults(partialResults: Bundle?) {}
                            override fun onEvent(eventType: Int, params: Bundle?) {}
                        })
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        }
                        speechRecognizer.startListening(intent)
                    }
                }) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice input", tint = if (isListening) NothingRedAccent else SilverPrimary)
                }
                Button(
                    onClick = {
                        if (prompt.isNotBlank()) {
                            val p = prompt
                            prompt = ""
                            onAskAvi(p)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBlack),
                    modifier = Modifier.testTag("avi_send_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send to Avi")
                }
            }
        }
    }
}

@Composable
fun WidgetPickerModal(
    prefs: Mark31Prefs,
    providers: List<AppWidgetProviderInfo>,
    accentColor: Color,
    onPickProvider: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add External Widget", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Widget Picker", tint = SilverPrimary)
                }
            }
            Text(
                "Uses standard AppWidgetHost + Android user-consent binding. Provider internals keep their native appearance.",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(providers, key = { it.provider.flattenToString() }) { info ->
                    val label = runCatching { info.loadLabel(context.packageManager) }.getOrDefault(info.provider.className)
                    GlassSurface(
                        material = prefs.activeGlassMaterial,
                        safeMode = prefs.safeModeEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPickProvider(info)
                                onDismiss()
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(label, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                            Text("${info.provider.packageName} • ${info.minWidth}x${info.minHeight}dp", style = MaterialTheme.typography.labelSmall, color = SilverMuted)
                        }
                    }
                }
            }
        }
    }
}
