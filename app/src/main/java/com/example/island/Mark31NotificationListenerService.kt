package com.example.island

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Feeds real active notifications and MediaSessions into the shared IslandEngine.
 * Never cancels original notifications so the Android system shade remains intact.
 */
class Mark31NotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        IslandEngine.updateMediaSession(controllers?.firstOrNull())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            mediaSessionManager = mgr
            val component = ComponentName(this, Mark31NotificationListenerService::class.java)
            mgr?.addOnActiveSessionsChangedListener(sessionListener, component)
            IslandEngine.updateMediaSession(mgr?.getActiveSessions(component)?.firstOrNull())
            refreshOngoing()
        }
    }

    override fun onListenerDisconnected() {
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionListener) }
        IslandEngine.updateMediaSession(null)
        IslandEngine.updateNotificationActivities(emptyList())
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        refreshOngoing()

        val notif = sbn.notification ?: return
        val extras = notif.extras ?: return
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
        if (isOngoing) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(sbn.packageName)

        val isPriority = notif.category == Notification.CATEGORY_CALL ||
            notif.category == Notification.CATEGORY_MESSAGE

        val actions = notif.actions?.take(2)?.map { action ->
            IslandBannerAction(
                title = action.title?.toString().orEmpty(),
                intent = action.actionIntent
            )
        }.orEmpty()

        IslandEngine.enqueueBanner(
            IslandNotificationBanner(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appLabel,
                title = title.ifBlank { appLabel },
                body = body,
                timestampMs = sbn.postTime,
                isPriorityCallOrMessage = isPriority,
                contentIntent = notif.contentIntent,
                actions = actions
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshOngoing()
    }

    private fun refreshOngoing() {
        val list = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        val mapped = list.mapNotNull { sbn ->
            val notif = sbn.notification ?: return@mapNotNull null
            val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
            if (!isOngoing) return@mapNotNull null
            val extras = notif.extras ?: return@mapNotNull null
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val detail = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
            val progressVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
            val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
            val isCall = notif.category == Notification.CATEGORY_CALL
            if (!isCall && progressMax <= 0 && !indeterminate) return@mapNotNull null

            LiveActivity.OngoingProgress(
                id = "notif_${sbn.key}",
                title = title.ifBlank { sbn.packageName },
                detail = detail,
                progress = if (indeterminate || progressMax <= 0) null else progressVal,
                max = progressMax.coerceAtLeast(1),
                isCall = isCall,
                contentIntent = notif.contentIntent
            )
        }
        IslandEngine.updateNotificationActivities(mapped)
    }
}
