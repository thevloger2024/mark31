package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.IslandStyle
import com.example.island.AviActivityPhase
import com.example.island.IslandEngine
import com.example.island.IslandNotificationBanner
import com.example.island.IslandPresentation
import com.example.island.IslandUiState
import com.example.island.LiveActivity
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.IceCyanHighlight
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.PureAmoledBlack
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import java.util.Locale

@Composable
fun UnifiedIslandOverlayCard(
    state: IslandUiState,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    onCycle: (Int) -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    val isNothing = state.style == IslandStyle.NOTHING
    val containerColor = if (isNothing) Color(0xFF0A0A0B) else PureAmoledBlack
    val borderColor = if (isNothing) {
        Color.White.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }
    val cornerShape = if (isNothing) RoundedCornerShape(18.dp) else RoundedCornerShape(28.dp)
    val fontFamily = if (isNothing) DotMatrixFontFamily else MaterialTheme.typography.bodyMedium.fontFamily

    var vDrag by remember { mutableFloatStateOf(0f) }
    var hDrag by remember { mutableFloatStateOf(0f) }

    val primaryActivity = state.activities.getOrNull(state.selectedActivityIndex)
        ?: state.activities.firstOrNull()
    val secondaryActivity = if (state.activities.size >= 2) {
        state.activities.getOrNull((state.selectedActivityIndex + 1) % state.activities.size)
    } else null

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = containerColor,
            shape = cornerShape,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 8.dp,
            modifier = Modifier
                .testTag("unified_island_pill")
                .widthIn(min = 136.dp, max = 368.dp)
                .then(
                    if (!reduceMotion) {
                        Modifier.animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    } else Modifier
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (vDrag < -26f) onDismiss()
                            else if (vDrag > 26f && state.activeBanner != null) IslandEngine.expandBanner()
                            vDrag = 0f
                        },
                        onVerticalDrag = { _, dy -> vDrag += dy }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (hDrag < -30f) onCycle(1) else if (hDrag > 30f) onCycle(-1)
                            hDrag = 0f
                        },
                        onHorizontalDrag = { _, dx -> hDrag += dx }
                    )
                }
                .clickable(onClick = onTap)
        ) {
            AnimatedContent(
                targetState = state.presentation to state.activeBanner,
                label = "island_presentation"
            ) { (presentation, banner) ->
                when {
                    banner != null -> BannerContent(
                        banner = banner,
                        expanded = state.bannerExpanded,
                        isNothing = isNothing,
                        fontFamily = fontFamily,
                        onDismiss = onDismiss
                    )
                    presentation == IslandPresentation.HIDDEN -> {
                        // Subtle idle dot pill
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isNothing) NothingRedAccent else IceCyanHighlight.copy(alpha = 0.7f))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MARK 31",
                                color = SilverMuted,
                                fontSize = 11.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                    presentation == IslandPresentation.EXPANDED && primaryActivity != null -> {
                        ExpandedActivityContent(
                            activity = primaryActivity,
                            isNothing = isNothing,
                            fontFamily = fontFamily,
                            onCollapse = onDismiss
                        )
                    }
                    primaryActivity != null -> {
                        CompactActivityContent(
                            activity = primaryActivity,
                            isNothing = isNothing,
                            fontFamily = fontFamily
                        )
                    }
                    else -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isNothing) NothingRedAccent else IceCyanHighlight)
                            )
                            Text(
                                text = if (isNothing) "MARK 31 // READY" else "MARK 31 Island",
                                color = SilverPrimary,
                                fontSize = 12.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            }
        }

        // Minimal secondary bubble when 2+ live activities are active
        if (state.presentation == IslandPresentation.MINIMAL && secondaryActivity != null && state.activeBanner == null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = containerColor,
                shape = CircleShape,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onCycle(1) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForActivity(secondaryActivity),
                        contentDescription = "Switch live activity",
                        tint = if (isNothing) NothingRedAccent else IceCyanHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactActivityContent(
    activity: LiveActivity,
    isNothing: Boolean,
    fontFamily: FontFamily?
) {
    val accent = if (isNothing) NothingRedAccent else IceCyanHighlight
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = iconForActivity(activity),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        when (activity) {
            is LiveActivity.Media -> {
                Text(
                    text = activity.title,
                    color = SilverPrimary,
                    fontSize = 12.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp)
                )
                Text(
                    text = if (activity.isPlaying) "PLAY" else "PAUSE",
                    color = accent,
                    fontSize = 10.sp,
                    fontFamily = fontFamily
                )
            }
            is LiveActivity.Timer -> {
                val sec = (activity.remainingMs / 1000L).coerceAtLeast(0L)
                Text(
                    text = activity.label,
                    color = SilverMuted,
                    fontSize = 11.sp,
                    fontFamily = fontFamily
                )
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", sec / 60L, sec % 60L),
                    color = if (isNothing) NothingRedAccent else Color(0xFFFBBF24),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            }
            is LiveActivity.Battery -> {
                Text(
                    text = if (activity.isCharging) "Charging ${activity.levelPercent}%" else "Low Battery ${activity.levelPercent}%",
                    color = if (activity.isCharging) Color(0xFF34D399) else NothingRedAccent,
                    fontSize = 12.sp,
                    fontFamily = fontFamily
                )
            }
            is LiveActivity.OngoingProgress -> {
                Text(
                    text = activity.title,
                    color = SilverPrimary,
                    fontSize = 12.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 170.dp)
                )
            }
            is LiveActivity.AviAi -> {
                val label = when (activity.phase) {
                    AviActivityPhase.LISTENING -> "Avi Listening"
                    AviActivityPhase.THINKING -> "Avi Thinking…"
                    AviActivityPhase.SPEAKING, AviActivityPhase.RESULT_AVAILABLE -> activity.previewText
                    AviActivityPhase.IDLE -> "Avi Ready"
                }
                Text(
                    text = label,
                    color = SilverPrimary,
                    fontSize = 12.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpandedActivityContent(
    activity: LiveActivity,
    isNothing: Boolean,
    fontFamily: FontFamily?,
    onCollapse: () -> Unit
) {
    val accent = if (isNothing) NothingRedAccent else IceCyanHighlight
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(iconForActivity(activity), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (activity) {
                        is LiveActivity.Media -> activity.title
                        is LiveActivity.Timer -> activity.label
                        is LiveActivity.Battery -> "Power Telemetry"
                        is LiveActivity.OngoingProgress -> activity.title
                        is LiveActivity.AviAi -> "Avi AI • Gemini 3.1 Flash-Lite"
                    },
                    color = SilverPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCollapse, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Collapse Island", tint = SilverMuted, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (activity) {
            is LiveActivity.Media -> {
                Text(activity.artist, color = SilverMuted, fontSize = 12.sp, fontFamily = fontFamily)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (activity.hasPrev) {
                        IconButton(onClick = { IslandEngine.dispatchMediaPrevious() }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = SilverPrimary)
                        }
                    }
                    if (activity.hasPlayPause) {
                        IconButton(onClick = { IslandEngine.dispatchMediaPlayPause() }) {
                            Icon(
                                if (activity.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Pause",
                                tint = accent
                            )
                        }
                    }
                    if (activity.hasNext) {
                        IconButton(onClick = { IslandEngine.dispatchMediaNext() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = SilverPrimary)
                        }
                    }
                }
            }
            is LiveActivity.Timer -> {
                val sec = (activity.remainingMs / 1000L).coerceAtLeast(0L)
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", sec / 60L, sec % 60L),
                    color = accent,
                    fontSize = 26.sp,
                    fontFamily = fontFamily
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = { IslandEngine.stopTimer() },
                    shape = RoundedCornerShape(12.dp),
                    color = NothingRedAccent.copy(alpha = 0.22f)
                ) {
                    Text("Stop Timer", color = SilverPrimary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            is LiveActivity.Battery -> {
                Text(
                    text = "${activity.levelPercent}% • ${if (activity.isCharging) "Charging active" else "Low battery alert"}",
                    color = SilverPrimary,
                    fontSize = 13.sp,
                    fontFamily = fontFamily
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { activity.levelPercent / 100f },
                    color = if (activity.isCharging) Color(0xFF34D399) else NothingRedAccent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is LiveActivity.OngoingProgress -> {
                if (activity.detail.isNotBlank()) {
                    Text(activity.detail, color = SilverMuted, fontSize = 12.sp, fontFamily = fontFamily)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (activity.progress != null) {
                    LinearProgressIndicator(
                        progress = { activity.progress.toFloat() / activity.max.toFloat() },
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(color = accent, modifier = Modifier.fillMaxWidth())
                }
                activity.contentIntent?.let { pi ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        onClick = { runCatching { pi.send() } },
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text("Open App", color = SilverPrimary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
            is LiveActivity.AviAi -> {
                Text(
                    text = activity.previewText.ifBlank { "Processing request…" },
                    color = SilverPrimary,
                    fontSize = 13.sp,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
private fun BannerContent(
    banner: IslandNotificationBanner,
    expanded: Boolean,
    isNothing: Boolean,
    fontFamily: FontFamily?,
    onDismiss: () -> Unit
) {
    val accent = if (isNothing) NothingRedAccent else IceCyanHighlight
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                runCatching { banner.contentIntent?.send() }
                onDismiss()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${banner.appName} • ${banner.title}",
                    color = SilverPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss banner", tint = SilverMuted, modifier = Modifier.size(14.dp))
            }
        }
        if (banner.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = banner.body,
                color = SilverMuted,
                fontSize = 12.sp,
                fontFamily = fontFamily,
                maxLines = if (expanded) 5 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (expanded && banner.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                banner.actions.forEach { action ->
                    Surface(
                        onClick = {
                            runCatching { action.intent?.send() }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = action.title,
                            color = SilverPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun iconForActivity(activity: LiveActivity) = when (activity) {
    is LiveActivity.Media -> Icons.Default.MusicNote
    is LiveActivity.Timer -> Icons.Default.Timer
    is LiveActivity.Battery -> Icons.Default.BatteryChargingFull
    is LiveActivity.OngoingProgress -> if (activity.isCall) Icons.Default.Call else Icons.Default.Notifications
    is LiveActivity.AviAi -> Icons.Default.AutoAwesome
}
