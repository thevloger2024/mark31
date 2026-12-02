package com.example.island

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.prefs.IslandMode
import com.example.data.prefs.IslandStyle
import com.example.ui.components.UnifiedIslandOverlayCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class IslandPresentation {
    HIDDEN,
    COMPACT,
    MINIMAL,
    EXPANDED,
    BANNER
}

enum class AviActivityPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    RESULT_AVAILABLE
}

sealed interface LiveActivity {
    val id: String
    val priority: Int

    data class Media(
        override val id: String = "media",
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val packageName: String,
        val hasPlayPause: Boolean,
        val hasNext: Boolean,
        val hasPrev: Boolean
    ) : LiveActivity {
        override val priority: Int = 3
    }

    data class Timer(
        override val id: String = "timer",
        val label: String,
        val endElapsedRealtimeMs: Long,
        val remainingMs: Long,
        val isRunning: Boolean
    ) : LiveActivity {
        override val priority: Int = 4
    }

    data class Battery(
        override val id: String = "battery",
        val levelPercent: Int,
        val isCharging: Boolean
    ) : LiveActivity {
        override val priority: Int = 1
    }

    data class OngoingProgress(
        override val id: String,
        val title: String,
        val detail: String,
        val progress: Int?, // null when indeterminate
        val max: Int = 100,
        val isCall: Boolean = false,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity {
        override val priority: Int = if (isCall) 6 else 2
    }

    data class AviAi(
        override val id: String = "avi_ai",
        val phase: AviActivityPhase,
        val previewText: String
    ) : LiveActivity {
        override val priority: Int = 5
    }
}

data class IslandBannerAction(
    val title: String,
    val intent: PendingIntent?
)

data class IslandNotificationBanner(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val timestampMs: Long,
    val isPriorityCallOrMessage: Boolean,
    val contentIntent: PendingIntent?,
    val actions: List<IslandBannerAction> = emptyList()
)

data class IslandUiState(
    val style: IslandStyle = IslandStyle.IOS,
    val mode: IslandMode = IslandMode.MODE_A_IN_HOME,
    val presentation: IslandPresentation = IslandPresentation.COMPACT,
    val activities: List<LiveActivity> = emptyList(),
    val selectedActivityIndex: Int = 0,
    val activeBanner: IslandNotificationBanner? = null,
    val bannerQueueSize: Int = 0,
    val bannerExpanded: Boolean = false,
    val overlayActive: Boolean = false
)

/**
 * Single shared Unified Island state machine supporting both IOS and NOTHING renderers,
 * Mode A (in-Home) & Mode B (overlay), genuine MediaSession/Battery/Timer/Notification inputs,
 * and the Avi AI live state hook.
 */
object IslandEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    private val bannerQueue = ArrayDeque<IslandNotificationBanner>()
    private var bannerJob: Job? = null
    private var timerJob: Job? = null
    private var activeMediaController: MediaController? = null
    private var preBannerPresentation: IslandPresentation = IslandPresentation.COMPACT

    private var batteryReceiverRegistered = false
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (level >= 0) {
                val pct = (level * 100) / scale
                if (isCharging || pct <= 20) {
                    upsertActivity(LiveActivity.Battery(levelPercent = pct, isCharging = isCharging))
                } else {
                    removeActivity("battery")
                }
            }
        }
    }

    fun attachSystemBatteryMonitor(context: Context) {
        if (batteryReceiverRegistered) return
        val appCtx = context.applicationContext
        runCatching {
            val sticky = appCtx.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryReceiverRegistered = true
            batteryReceiver.onReceive(appCtx, sticky)
        }
    }

    fun setStyle(style: IslandStyle) {
        _state.update { it.copy(style = style) }
    }

    fun setMode(mode: IslandMode, canDrawOverlay: Boolean) {
        val effectiveMode = if (mode == IslandMode.MODE_B_OVERLAY && canDrawOverlay) {
            IslandMode.MODE_B_OVERLAY
        } else {
            IslandMode.MODE_A_IN_HOME
        }
        _state.update { it.copy(mode = effectiveMode) }
    }

    fun updateAviState(phase: AviActivityPhase, preview: String) {
        if (phase == AviActivityPhase.IDLE) {
            removeActivity("avi_ai")
        } else {
            upsertActivity(LiveActivity.AviAi(phase = phase, previewText = preview))
        }
    }

    fun startTimer(durationSeconds: Long, label: String = "Focus Timer") {
        timerJob?.cancel()
        val durationMs = (durationSeconds * 1000L).coerceAtLeast(5_000L)
        val endRealtime = SystemClock.elapsedRealtime() + durationMs
        upsertActivity(
            LiveActivity.Timer(
                label = label,
                endElapsedRealtimeMs = endRealtime,
                remainingMs = durationMs,
                isRunning = true
            )
        )
        timerJob = scope.launch {
            while (true) {
                val left = endRealtime - SystemClock.elapsedRealtime()
                if (left <= 0L) {
                    upsertActivity(
                        LiveActivity.Timer(
                            label = "$label Done",
                            endElapsedRealtimeMs = endRealtime,
                            remainingMs = 0L,
                            isRunning = false
                        )
                    )
                    delay(4_000L)
                    removeActivity("timer")
                    break
                } else {
                    upsertActivity(
                        LiveActivity.Timer(
                            label = label,
                            endElapsedRealtimeMs = endRealtime,
                            remainingMs = left,
                            isRunning = true
                        )
                    )
                }
                delay(1_000L)
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        removeActivity("timer")
    }

    fun updateMediaSession(controller: MediaController?) {
        activeMediaController = controller
        if (controller == null) {
            removeActivity("media")
            return
        }
        val playback = controller.playbackState
        val state = playback?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED) {
            removeActivity("media")
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Now Playing"
        val artist = meta?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() } ?: controller.packageName
        val actions = playback?.actions ?: 0L
        upsertActivity(
            LiveActivity.Media(
                title = title,
                artist = artist,
                isPlaying = state == PlaybackState.STATE_PLAYING,
                packageName = controller.packageName,
                hasPlayPause = (actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)) != 0L,
                hasNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
                hasPrev = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L
            )
        )
    }

    fun dispatchMediaPlayPause() {
        val ctrl = activeMediaController ?: return
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }

    fun dispatchMediaNext() {
        activeMediaController?.transportControls?.skipToNext()
    }

    fun dispatchMediaPrevious() {
        activeMediaController?.transportControls?.skipToPrevious()
    }

    fun updateNotificationActivities(ongoing: List<LiveActivity.OngoingProgress>) {
        _state.update { current ->
            val kept = current.activities.filterNot { it is LiveActivity.OngoingProgress }
            val merged = (kept + ongoing).sortedByDescending { it.priority }
            current.copy(
                activities = merged,
                presentation = resolveDefaultPresentation(current.presentation, merged, current.activeBanner)
            )
        }
    }

    fun enqueueBanner(banner: IslandNotificationBanner) {
        if (banner.isPriorityCallOrMessage) {
            bannerQueue.addFirst(banner)
        } else {
            // Group/deduplicate by package key to avoid overlapping spam
            bannerQueue.removeAll { it.key == banner.key }
            bannerQueue.addLast(banner)
        }
        _state.update { it.copy(bannerQueueSize = bannerQueue.size) }
        if (bannerJob?.isActive != true) {
            drainBannerQueue()
        }
    }

    private fun drainBannerQueue() {
        bannerJob = scope.launch {
            if (_state.value.activeBanner == null) {
                preBannerPresentation = _state.value.presentation
            }
            while (bannerQueue.isNotEmpty()) {
                val next = bannerQueue.removeFirst()
                _state.update {
                    it.copy(
                        activeBanner = next,
                        bannerExpanded = false,
                        bannerQueueSize = bannerQueue.size,
                        presentation = IslandPresentation.BANNER
                    )
                }
                delay(4_200L)
            }
            _state.update {
                it.copy(
                    activeBanner = null,
                    bannerExpanded = false,
                    bannerQueueSize = 0,
                    presentation = resolveDefaultPresentation(preBannerPresentation, it.activities, null)
                )
            }
        }
    }

    fun expandBanner() {
        _state.update { if (it.activeBanner != null) it.copy(bannerExpanded = true) else it }
    }

    fun dismissBannerOrCollapse() {
        if (_state.value.activeBanner != null) {
            bannerJob?.cancel()
            if (bannerQueue.isNotEmpty()) {
                drainBannerQueue()
            } else {
                _state.update {
                    it.copy(
                        activeBanner = null,
                        bannerExpanded = false,
                        bannerQueueSize = 0,
                        presentation = resolveDefaultPresentation(preBannerPresentation, it.activities, null)
                    )
                }
            }
        } else {
            _state.update {
                it.copy(
                    presentation = when (it.presentation) {
                        IslandPresentation.EXPANDED -> if (it.activities.size >= 2) IslandPresentation.MINIMAL else IslandPresentation.COMPACT
                        IslandPresentation.COMPACT, IslandPresentation.MINIMAL -> IslandPresentation.HIDDEN
                        else -> IslandPresentation.COMPACT
                    }
                )
            }
        }
    }

    fun toggleExpand() {
        _state.update {
            if (it.activeBanner != null) {
                it.copy(bannerExpanded = !it.bannerExpanded)
            } else {
                val next = when (it.presentation) {
                    IslandPresentation.EXPANDED -> if (it.activities.size >= 2) IslandPresentation.MINIMAL else IslandPresentation.COMPACT
                    IslandPresentation.HIDDEN -> IslandPresentation.COMPACT
                    else -> IslandPresentation.EXPANDED
                }
                it.copy(presentation = next)
            }
        }
    }

    fun cycleActivity(delta: Int) {
        _state.update {
            if (it.activities.size <= 1) return@update it
            val nextIdx = (it.selectedActivityIndex + delta).mod(it.activities.size)
            it.copy(selectedActivityIndex = nextIdx)
        }
    }

    private fun upsertActivity(activity: LiveActivity) {
        _state.update { current ->
            val updated = (current.activities.filterNot { it.id == activity.id } + activity)
                .sortedByDescending { it.priority }
            val nextPresentation = if (current.activeBanner != null) {
                IslandPresentation.BANNER
            } else if (current.presentation == IslandPresentation.HIDDEN) {
                IslandPresentation.COMPACT
            } else {
                resolveDefaultPresentation(current.presentation, updated, null)
            }
            current.copy(
                activities = updated,
                selectedActivityIndex = current.selectedActivityIndex.coerceIn(0, (updated.size - 1).coerceAtLeast(0)),
                presentation = nextPresentation
            )
        }
    }

    private fun removeActivity(id: String) {
        _state.update { current ->
            val updated = current.activities.filterNot { it.id == id }
            current.copy(
                activities = updated,
                selectedActivityIndex = current.selectedActivityIndex.coerceIn(0, (updated.size - 1).coerceAtLeast(0)),
                presentation = resolveDefaultPresentation(current.presentation, updated, current.activeBanner)
            )
        }
    }

    private fun resolveDefaultPresentation(
        current: IslandPresentation,
        activities: List<LiveActivity>,
        banner: IslandNotificationBanner?
    ): IslandPresentation {
        if (banner != null) return IslandPresentation.BANNER
        if (current == IslandPresentation.EXPANDED) return IslandPresentation.EXPANDED
        if (current == IslandPresentation.HIDDEN && activities.isEmpty()) return IslandPresentation.HIDDEN
        return if (activities.size >= 2) IslandPresentation.MINIMAL else IslandPresentation.COMPACT
    }

    fun setOverlayActive(active: Boolean) {
        _state.update { it.copy(overlayActive = active) }
    }
}

/**
 * Optional Mode B system-wide overlay controller. Gracefully tears down or falls back to Mode A
 * whenever SYSTEM_ALERT_WINDOW is absent or revoked.
 */
class IslandOverlayHost(private val context: Context) : LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var composeView: ComposeView? = null

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    init {
        savedStateController.performRestore(null)
    }

    fun sync(shouldShow: Boolean) {
        val canDraw = Settings.canDrawOverlays(context)
        if (!shouldShow || !canDraw) {
            hide()
            return
        }
        if (composeView != null) return

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 18
        }

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayHost)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayHost)
            setContent {
                val uiState by IslandEngine.state.collectAsState()
                Box(modifier = Modifier.padding(top = 6.dp)) {
                    UnifiedIslandOverlayCard(
                        state = uiState,
                        onTap = { IslandEngine.toggleExpand() },
                        onDismiss = { IslandEngine.dismissBannerOrCollapse() },
                        onCycle = { IslandEngine.cycleActivity(it) }
                    )
                }
            }
        }

        runCatching {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            windowManager.addView(view, params)
            composeView = view
            IslandEngine.setOverlayActive(true)
        }.onFailure {
            IslandEngine.setOverlayActive(false)
        }
    }

    fun hide() {
        composeView?.let { view ->
            runCatching { windowManager.removeView(view) }
            composeView = null
        }
        if (lifecycleRegistry.currentState != Lifecycle.State.CREATED) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        IslandEngine.setOverlayActive(false)
    }
}
