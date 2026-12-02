package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PermissionAccessState
import com.example.core.PermissionEntry
import com.example.core.PermissionKey
import com.example.data.prefs.GlassMaterial
import com.example.data.prefs.IslandStyle
import com.example.data.prefs.Mark31Prefs
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IceCyanHighlight
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary

@Composable
fun OnboardingScreen(
    prefs: Mark31Prefs,
    isDefaultLauncher: Boolean,
    permissions: List<PermissionEntry>,
    onRequestRoleHome: () -> Unit,
    onSelectPreset: (themeId: String, material: GlassMaterial, style: IslandStyle) -> Unit,
    onOpenPermissionSettings: (PermissionKey) -> Unit,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060709), Color(0xFF10141C), ObsidianBlack)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MARK 31 SETUP • ${step + 1}/4",
                    style = MaterialTheme.typography.labelSmall,
                    color = IceCyanHighlight
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip", color = SilverMuted)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                when (step) {
                    0 -> {
                        Image(
                            painter = painterResource(id = R.drawable.mark31_icon_fg_1796228710914),
                            contentDescription = stringResource(id = R.string.cd_mark31_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Welcome to MARK 31",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SilverPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "A calm, offline-first Liquid Glass Android launcher with a cutout-aware Unified Island, Ghost Vault, Control Center, and low-latency Avi AI.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SilverMuted
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        GlassSurface(
                            material = prefs.activeGlassMaterial,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Home, contentDescription = null, tint = IceCyanHighlight)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isDefaultLauncher) "MARK 31 is your active Home launcher" else "Set as Default Home Launcher",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SilverPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Your OEM launcher remains untouched so you can switch back anytime in Android Home settings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverMuted
                                )
                                if (!isDefaultLauncher) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = onRequestRoleHome,
                                        modifier = Modifier.testTag("onboarding_set_home_button")
                                    ) {
                                        Text("Choose Default Home")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Choose Your Baseline Look",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SilverPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Both Island styles share one engine. You can switch materials and presets anytime in Themes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMuted
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        PresetChoiceCard(
                            title = "Liquid Glass + iOS Pill",
                            subtitle = "Translucent cyan-silver glass surfaces with smooth pill morphs.",
                            selected = prefs.islandStyle == IslandStyle.IOS,
                            accent = IceCyanHighlight,
                            onClick = {
                                onSelectPreset("liquid_obsidian", GlassMaterial.LIQUID, IslandStyle.IOS)
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PresetChoiceCard(
                            title = "Black Obsidian + Nothing Matrix",
                            subtitle = "Pure AMOLED black with dot-matrix typography and red alert accents.",
                            selected = prefs.islandStyle == IslandStyle.NOTHING,
                            accent = NothingRedAccent,
                            onClick = {
                                onSelectPreset("nothing_matrix", GlassMaterial.BLACK_OBSIDIAN, IslandStyle.NOTHING)
                            }
                        )
                    }

                    2 -> {
                        Text(
                            text = "Optional Device Access",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SilverPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "The Home Screen works without sensitive access. Enable optional grants one by one when needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val optionalKeys = listOf(
                            PermissionKey.NOTIFICATION_LISTENER,
                            PermissionKey.SYSTEM_ALERT_WINDOW,
                            PermissionKey.USAGE_ACCESS
                        )
                        permissions.filter { it.key in optionalKeys }.forEach { entry ->
                            val granted = entry.state == PermissionAccessState.Granted
                            GlassSurface(
                                material = prefs.activeGlassMaterial,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (granted) Color(0xFF34D399) else IceCyanHighlight
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                                        Text(entry.featureReason, style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
                                    }
                                    if (!granted) {
                                        TextButton(onClick = { onOpenPermissionSettings(entry.key) }) {
                                            Text("Enable")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = IceCyanHighlight, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Ready for Launch", style = MaterialTheme.typography.headlineMedium, color = SilverPrimary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Swipe down on the middle of the desktop for Spotlight + Avi AI. Long-press the MARK 31 emblem to open Ghost Vault. Tap the Hub icon in the dock to open Privacy, Themes, and Customization.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SilverMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    OutlinedButton(onClick = { step -= 1 }) {
                        Text("Back")
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Button(
                    onClick = {
                        if (step < 3) step += 1 else onFinish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IceCyanHighlight, contentColor = ObsidianBlack),
                    modifier = Modifier.testTag("onboarding_next_button")
                ) {
                    Text(if (step < 3) "Continue" else "Enter MARK 31", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PresetChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.14f) else Color(0xFF14171F),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent else SilverMuted.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SilverMuted)
            }
        }
    }
}
