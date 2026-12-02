package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.HubTab
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary

@Composable
fun HubShellScreen(
    activeTab: HubTab,
    accentColor: Color,
    onSelectTab: (HubTab) -> Unit,
    onReturnToDesktop: () -> Unit,
    content: @Composable (HubTab) -> Unit
) {
    BackHandler {
        onReturnToDesktop()
    }

    val navItems = listOf(
        HubTab.HOME to Icons.Default.Home,
        HubTab.PRIVACY to Icons.Default.Lock,
        HubTab.THEMES to Icons.Default.Palette,
        HubTab.CUSTOMIZATION to Icons.Default.Tune
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF090B0F), ObsidianBlack))
            )
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = Color(0xFF0E1117),
                    modifier = Modifier.fillMaxHeight().statusBarsPadding()
                ) {
                    IconButton(onClick = onReturnToDesktop) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = SilverPrimary
                        )
                    }
                    navItems.forEach { (tab, icon) ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("hub_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                        content(activeTab)
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onReturnToDesktop,
                            modifier = Modifier.testTag("hub_back_to_desktop_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.cd_back),
                                tint = SilverPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MARK 31 Hub", style = MaterialTheme.typography.titleMedium, color = SilverPrimary)
                            Text(activeTab.label, style = MaterialTheme.typography.labelSmall, color = accentColor)
                        }
                        TextButton(onClick = onReturnToDesktop) {
                            Text("Desktop", color = accentColor)
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = Color(0xFF0E1117),
                        contentColor = SilverPrimary
                    ) {
                        navItems.forEach { (tab, icon) ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = if (activeTab == tab) accentColor else SilverMuted
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        color = if (activeTab == tab) accentColor else SilverMuted
                                    )
                                },
                                modifier = Modifier.testTag("hub_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    content(activeTab)
                }
            }
        }
    }
}
