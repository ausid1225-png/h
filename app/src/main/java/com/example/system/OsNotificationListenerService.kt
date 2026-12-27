package com.example.system

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.model.NotificationCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 100% local on-device notification mirror service.
 * Never uploads, stores persistently, or transmits notification data off the device.
 */
class OsNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        _isConnected.value = true
        publishSnapshot()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishSnapshot()
    }

    private fun publishSnapshot() {
        val active = runCatching { activeNotifications.orEmpty() }.getOrDefault(emptyArray())
        val pm = packageManager
        val intentMap = mutableMapOf<String, PendingIntent>()
        val cards = active
            .filter { it.packageName != packageName }
            .sortedByDescending { it.postTime }
            .map { sbn ->
                val extras = sbn.notification?.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
                val appName = runCatching {
                    val info = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(sbn.packageName)
                sbn.notification?.contentIntent?.let { intentMap[sbn.key] = it }
                val sensitive = sbn.notification?.visibility == Notification.VISIBILITY_PRIVATE ||
                    sbn.notification?.visibility == Notification.VISIBILITY_SECRET
                NotificationCard(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifBlank { appName },
                    text = text,
                    postTimeMillis = sbn.postTime,
                    isOngoing = sbn.isOngoing,
                    isSensitive = sensitive,
                )
            }
        contentIntents = intentMap
        _notifications.value = cards
    }

    companion object {
        @Volatile
        private var instance: OsNotificationListenerService? = null

        @Volatile
        private var contentIntents: Map<String, PendingIntent> = emptyMap()

        private val _notifications = MutableStateFlow<List<NotificationCard>>(emptyList())
        val notifications: StateFlow<List<NotificationCard>> = _notifications.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }

        fun clearAll() {
            runCatching { instance?.cancelAllNotifications() }
        }

        fun open(key: String): Boolean {
            val pi = contentIntents[key] ?: return false
            return runCatching {
                pi.send()
                true
            }.getOrDefault(false)
        }
    }
}
