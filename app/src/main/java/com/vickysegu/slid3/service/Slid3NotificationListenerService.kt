package com.vickysegu.slid3.service

import android.app.Notification
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.vickysegu.slid3.model.NotifItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import java.util.concurrent.ConcurrentHashMap

class Slid3NotificationListenerService : NotificationListenerService() {
    private val appLabelCache = ConcurrentHashMap<String, String>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActive()
    }

    private fun refreshActive() {
        val pm = packageManager
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val items = runCatching { activeNotifications?.toList() ?: emptyList() }
            .getOrDefault(emptyList())
            .filter { !it.isOngoing && it.packageName != packageName }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
                val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                    ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    ?.lastOrNull()
                    .orEmpty()
                val text = rawText.ifEmpty { bigText.ifEmpty { textLines } }
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                val appName = appLabelCache.getOrPut(sbn.packageName) {
                    runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                    }.getOrDefault(sbn.packageName)
                }

                val replyAction = sbn.notification.actions?.firstOrNull { act ->
                    act.remoteInputs?.isNotEmpty() == true
                }
                NotifItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    sender = title.ifEmpty { appName },
                    text = text.ifEmpty { title },
                    timeLabel = fmt.format(Date(sbn.postTime)),
                    timestamp = sbn.postTime,
                    contentIntent = sbn.notification.contentIntent,
                    replyIntent = replyAction?.actionIntent,
                    remoteInput = replyAction?.remoteInputs?.firstOrNull()
                )
            }
            .sortedByDescending { it.timestamp }
        _notifications.value = items
    }

    companion object {
        @Volatile
        private var instance: Slid3NotificationListenerService? = null
        private val _notifications = MutableStateFlow<List<NotifItem>>(emptyList())
        val notifications: StateFlow<List<NotifItem>> = _notifications

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun clearAll() {
            runCatching { instance?.cancelAllNotifications() }
            _notifications.value = emptyList()
        }

        fun sendQuickReply(item: NotifItem, message: String): Boolean {
            val pi = item.replyIntent ?: return false
            val ri = item.remoteInput ?: return false
            val ctx = instance ?: return false
            return runCatching {
                val intent = Intent()
                val bundle = Bundle().apply { putCharSequence(ri.resultKey, message) }
                android.app.RemoteInput.addResultsToIntent(arrayOf(ri), intent, bundle)
                pi.send(ctx, 0, intent)
                true
            }.getOrDefault(false)
        }
    }
}
