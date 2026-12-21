package com.aioperatingsys.adi.agent.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class NotificationPeek(
  val key: String,
  val packageName: String,
  val appName: String,
  val title: String,
  val text: String,
)

/**
 * Surfaces recent non-ongoing notifications on Adi's home screen
 * for Niagara-style glanceability and one-tap AI reply prompts.
 */
class AdiNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    instance = this
    _isConnected.value = true
    refreshActive()
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    if (instance === this) instance = null
    _isConnected.value = false
    _notifications.value = emptyList()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn == null || sbn.packageName == packageName || sbn.isOngoing) return
    if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
    refreshActive()
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    if (sbn == null || sbn.packageName == packageName) return
    refreshActive()
  }

  private fun refreshActive() {
    val pm = packageManager
    val selfPkg = packageName
    val list = runCatching { activeNotifications }.getOrNull().orEmpty()
      .asSequence()
      .filter { sbn ->
        sbn.packageName != selfPkg &&
          !sbn.isOngoing &&
          (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
      }
      .sortedByDescending { it.postTime }
      .mapNotNull { sbn ->
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
        val appLabel = appLabelCache.getOrPut(sbn.packageName) {
          runCatching {
            val info = pm.getApplicationInfo(sbn.packageName, 0)
            pm.getApplicationLabel(info).toString()
          }.getOrDefault(sbn.packageName.substringAfterLast('.'))
        }
        NotificationPeek(
          key = sbn.key,
          packageName = sbn.packageName,
          appName = appLabel,
          title = title.ifEmpty { appLabel },
          text = text,
        )
      }
      .take(3)
      .toList()

    _notifications.value = list
  }

  companion object {
    @Volatile
    var instance: AdiNotificationListenerService? = null
      private set

    private val appLabelCache = ConcurrentHashMap<String, String>()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationPeek>>(emptyList())
    val notifications: StateFlow<List<NotificationPeek>> = _notifications.asStateFlow()

    fun dismissNotification(key: String) {
      runCatching {
        instance?.cancelNotification(key)
      }
      _notifications.value = _notifications.value.filterNot { it.key == key }
    }
  }
}
