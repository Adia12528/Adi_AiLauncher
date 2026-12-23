package com.aioperatingsys.adi.agent.notifications

import android.app.Notification
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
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

data class MediaPeek(
  val packageName: String,
  val appName: String,
  val title: String,
  val artist: String,
  val isPlaying: Boolean,
  val token: MediaSession.Token? = null,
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
    _activeMedia.value = null
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn == null || sbn.packageName == packageName) return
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
    val activeList = runCatching { activeNotifications }.getOrNull().orEmpty()
    val list = activeList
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
        val appLabel = getCachedAppLabel(pm, sbn.packageName)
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

    // Extract active MediaSession notification (Spotify, YouTube Music, Apple Music, etc.)
    val mediaSbn = activeList
      .filter { it.packageName != selfPkg }
      .sortedByDescending { it.postTime }
      .firstOrNull { sbn ->
        val notif = sbn.notification
        val extras = notif.extras
        val template = extras?.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        notif.category == Notification.CATEGORY_TRANSPORT ||
          template.contains("MediaStyle", ignoreCase = true) ||
          getMediaToken(extras) != null
      }

    _activeMedia.value = mediaSbn?.let { sbn ->
      val extras = sbn.notification.extras
      val token = getMediaToken(extras)
      val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
      val artist = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
      if (title.isEmpty() && artist.isEmpty()) {
        null
      } else {
        val isPlaying = token?.let { tok ->
          runCatching {
            val ctrl = MediaController(this, tok)
            ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
          }.getOrDefault(false)
        } ?: sbn.isOngoing
        MediaPeek(
          packageName = sbn.packageName,
          appName = getCachedAppLabel(pm, sbn.packageName),
          title = title.ifEmpty { "Now Playing" },
          artist = artist,
          isPlaying = isPlaying,
          token = token,
        )
      }
    }
  }

  private fun getCachedAppLabel(pm: android.content.pm.PackageManager, pkg: String): String =
    appLabelCache.getOrPut(pkg) {
      runCatching {
        val info = pm.getApplicationInfo(pkg, 0)
        pm.getApplicationLabel(info).toString()
      }.getOrDefault(pkg.substringAfterLast('.'))
    }

  @Suppress("DEPRECATION")
  private fun getMediaToken(extras: android.os.Bundle?): MediaSession.Token? {
    extras ?: return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
    } else {
      extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
    }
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

    private val _activeMedia = MutableStateFlow<MediaPeek?>(null)
    val activeMedia: StateFlow<MediaPeek?> = _activeMedia.asStateFlow()

    fun toggleMediaPlayPause(context: android.content.Context) {
      val media = _activeMedia.value ?: return
      val token = media.token ?: return
      runCatching {
        val ctrl = MediaController(context, token)
        if (ctrl.playbackState?.state == PlaybackState.STATE_PLAYING) {
          ctrl.transportControls.pause()
          _activeMedia.value = media.copy(isPlaying = false)
        } else {
          ctrl.transportControls.play()
          _activeMedia.value = media.copy(isPlaying = true)
        }
      }
    }

    fun skipNextMedia(context: android.content.Context) {
      val token = _activeMedia.value?.token ?: return
      runCatching { MediaController(context, token).transportControls.skipToNext() }
    }

    fun skipPrevMedia(context: android.content.Context) {
      val token = _activeMedia.value?.token ?: return
      runCatching { MediaController(context, token).transportControls.skipToPrevious() }
    }

    fun dismissNotification(key: String) {
      runCatching {
        instance?.cancelNotification(key)
      }
      _notifications.value = _notifications.value.filterNot { it.key == key }
    }
  }
}
