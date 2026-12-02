package com.example.widgets

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.GlassMaterial
import com.example.data.prefs.IslandStyle
import com.example.island.IslandEngine
import com.example.island.IslandUiState
import com.example.island.LiveActivity
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IceCyanHighlight
import com.example.ui.theme.NothingRedAccent
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NativeWidgetType(val title: String) {
    CLOCK_GLANCE("Clock & Date"),
    TIMER("Focus Timer"),
    BATTERY("Battery Status"),
    MEDIA("Now Playing"),
    STACK("Smart Widget Stack")
}

@Composable
fun Mark31WidgetStackCard(
    material: GlassMaterial,
    islandStyle: IslandStyle,
    accentColor: Color,
    safeMode: Boolean,
    islandState: IslandUiState,
    initialPage: Int = 0,
    onAskAvi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeIndex by remember { mutableIntStateOf(initialPage) }
    val widgetPages = remember {
        listOf(
            NativeWidgetType.CLOCK_GLANCE,
            NativeWidgetType.TIMER,
            NativeWidgetType.BATTERY,
            NativeWidgetType.MEDIA
        )
    }

    var dragAccumulator by remember { mutableStateOf(0f) }

    GlassSurface(
        material = material,
        shape = RoundedCornerShape(26.dp),
        accentColor = accentColor,
        safeMode = safeMode,
        modifier = modifier
            .fillMaxWidth()
            .height(136.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator < -28f) {
                            activeIndex = (activeIndex + 1) % widgetPages.size
                        } else if (dragAccumulator > 28f) {
                            activeIndex = (activeIndex - 1 + widgetPages.size) % widgetPages.size
                        }
                        dragAccumulator = 0f
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (widgetPages[activeIndex]) {
                    NativeWidgetType.CLOCK_GLANCE -> ClockGlanceWidgetContent(
                        islandStyle = islandStyle,
                        accentColor = accentColor,
                        onAskAvi = onAskAvi
                    )
                    NativeWidgetType.TIMER -> TimerWidgetContent(
                        islandState = islandState,
                        accentColor = accentColor
                    )
                    NativeWidgetType.BATTERY -> BatteryWidgetContent(accentColor = accentColor)
                    NativeWidgetType.MEDIA, NativeWidgetType.STACK -> MediaWidgetContent(
                        islandState = islandState,
                        accentColor = accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Stack indicator dots (swipe vertically to switch)
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                widgetPages.forEachIndexed { idx, _ ->
                    Surface(
                        color = if (idx == activeIndex) accentColor else SilverMuted.copy(alpha = 0.35f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(if (idx == activeIndex) 7.dp else 5.dp)
                            .clickable { activeIndex = idx }
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun ClockGlanceWidgetContent(
    islandStyle: IslandStyle,
    accentColor: Color,
    onAskAvi: () -> Unit
) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(nowMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = if (islandStyle == IslandStyle.NOTHING) {
                        DotMatrixFontFamily
                    } else {
                        MaterialTheme.typography.displayLarge.fontFamily
                    },
                    fontSize = 40.sp,
                    color = SilverPrimary
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMuted
                )
            }
        }

        Surface(
            onClick = onAskAvi,
            shape = RoundedCornerShape(16.dp),
            color = accentColor.copy(alpha = 0.16f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AVI AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap to ask",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverPrimary
                )
            }
        }
    }
}

@Composable
private fun TimerWidgetContent(
    islandState: IslandUiState,
    accentColor: Color
) {
    val activeTimer = islandState.activities.filterIsInstance<LiveActivity.Timer>().firstOrNull()
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = activeTimer?.label ?: "Focus Timer",
                style = MaterialTheme.typography.titleMedium,
                color = SilverPrimary
            )
        }

        if (activeTimer != null) {
            val totalSec = (activeTimer.remainingMs / 1000L).coerceAtLeast(0L)
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NothingRedAccent
                )
                Surface(
                    onClick = { IslandEngine.stopTimer() },
                    shape = RoundedCornerShape(12.dp),
                    color = NothingRedAccent.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "Stop",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = SilverPrimary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1L to "1m", 5L to "5m", 15L to "15m").forEach { (mins, label) ->
                    Surface(
                        onClick = { IslandEngine.startTimer(mins * 60L, "$label Focus") },
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = SilverPrimary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryWidgetContent(accentColor: Color) {
    val context = LocalContext.current
    val batteryInfo = remember {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = (intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0) (level * 100) / scale else 100
        pct to charging
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.BatteryChargingFull,
                contentDescription = null,
                tint = if (batteryInfo.second) Color(0xFF34D399) else accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (batteryInfo.second) "Charging" else "Device Power",
                style = MaterialTheme.typography.titleMedium,
                color = SilverPrimary
            )
        }
        Text(
            text = "${batteryInfo.first}%",
            style = MaterialTheme.typography.headlineMedium,
            color = SilverPrimary
        )
        LinearProgressIndicator(
            progress = { batteryInfo.first / 100f },
            color = if (batteryInfo.second) Color(0xFF34D399) else accentColor,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}

@Composable
private fun MediaWidgetContent(
    islandState: IslandUiState,
    accentColor: Color
) {
    val media = islandState.activities.filterIsInstance<LiveActivity.Media>().firstOrNull()
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = media?.title ?: "No active media",
                    style = MaterialTheme.typography.titleMedium,
                    color = SilverPrimary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = media?.artist ?: "Grant Notification Access for live player sync",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMuted,
                maxLines = 1
            )
        }
        if (media != null) {
            Row {
                if (media.hasPlayPause) {
                    IconButton(onClick = { IslandEngine.dispatchMediaPlayPause() }) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = SilverPrimary
                        )
                    }
                }
                if (media.hasNext) {
                    IconButton(onClick = { IslandEngine.dispatchMediaNext() }) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next track",
                            tint = SilverPrimary
                        )
                    }
                }
            }
        }
    }
}
