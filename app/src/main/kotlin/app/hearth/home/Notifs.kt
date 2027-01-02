package app.hearth.home

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One notification of another app, as the Quick Access Menu shows it. */
class NItem(
    val key: String, val pkg: String, val app: String, val title: String, val text: String, val whenMs: Long,
    /** The app marked it secret: the menu shows no text. */
    val hidden: Boolean, val intent: PendingIntent?, val autoCancel: Boolean,
)

/** The music or video player that is open in another app. [pos] was true at the elapsed-realtime time [at]. */
class MediaInfo(
    val pkg: String, val app: String, val title: String, val artist: String, val art: Bitmap?,
    val playing: Boolean, val pos: Long, val dur: Long, val at: Long, val speed: Float,
)

/**
 * Reads the notifications that Android shows, through notification access. Only the Quick Access Menu edition declares the service,
 * and it only runs after the player switched it on in Android's settings. Nothing is stored or sent anywhere.
 */
object Notifs {
    var items by mutableStateOf<List<NItem>>(emptyList())
    var media by mutableStateOf<MediaInfo?>(null)
    var connected by mutableStateOf(false)
    internal var service: NotifService? = null
    private var controller: MediaController? = null
    private val handler = Handler(Looper.getMainLooper())
    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) { readMedia() }
        override fun onMetadataChanged(metadata: MediaMetadata?) { readMedia() }
        override fun onSessionDestroyed() { drop(); media = null }
    }

    fun hasAccess(ctx: Context): Boolean {
        val list = runCatching { android.provider.Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") }.getOrNull()
        return list != null && list.contains(ctx.packageName)
    }

    /** Asks Android to connect the service again, for when access was just switched on. */
    fun rebind(ctx: Context) {
        runCatching { NotificationListenerService.requestRebind(ComponentName(ctx, NotifService::class.java)) }
    }

    private fun appName(pkg: String): String {
        val pm = service?.packageManager ?: return pkg.substringAfterLast('.')
        return runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg.substringAfterLast('.'))
    }

    private fun drop() {
        runCatching { controller?.unregisterCallback(callback) }
        controller = null
    }

    internal fun clear() {
        drop()
        items = emptyList()
        media = null
    }

    internal fun refresh(s: NotifService) {
        val all = runCatching { s.activeNotifications?.toList() }.getOrNull().orEmpty()
        val out = ArrayList<Pair<Long, NItem>>()
        var token: MediaSession.Token? = null
        for (sbn in all) {
            if (sbn.packageName == s.packageName) continue
            val n = sbn.notification ?: continue
            val ex = n.extras
            val template = ex?.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            if (template.contains("MediaStyle")) {
                if (token == null) token = runCatching { ex?.let { androidx.core.os.BundleCompat.getParcelable(it, Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java) } }.getOrNull()
                continue
            }
            if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) continue
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
            val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (ex?.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (title.isBlank() && text.isBlank()) continue
            val item = NItem(
                sbn.key, sbn.packageName, appName(sbn.packageName), title, text, sbn.postTime,
                n.visibility == Notification.VISIBILITY_SECRET, n.contentIntent, n.flags and Notification.FLAG_AUTO_CANCEL != 0,
            )
            out.add(sbn.postTime to item)
        }
        items = out.sortedByDescending { it.first }.map { it.second }
        val tk = token
        if (tk == null) {
            drop()
            media = null
        } else {
            if (controller?.sessionToken != tk) {
                drop()
                controller = runCatching { MediaController(s, tk) }.getOrNull()
                runCatching { controller?.registerCallback(callback, handler) }
            }
            readMedia()
        }
    }

    private fun readMedia() {
        val c = controller ?: return
        val md = c.metadata
        val st = c.playbackState
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: ""
        if (title.isBlank() && st == null) { media = null; return }
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        media = MediaInfo(
            c.packageName, appName(c.packageName), title, artist, art,
            st?.state == PlaybackState.STATE_PLAYING, st?.position ?: 0L, md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            st?.lastPositionUpdateTime ?: 0L, st?.playbackSpeed ?: 1f,
        )
    }

    fun playPause() {
        val c = controller ?: return
        runCatching { if (media?.playing == true) c.transportControls.pause() else c.transportControls.play() }
    }
    fun next() { runCatching { controller?.transportControls?.skipToNext() } }
    fun previous() { runCatching { controller?.transportControls?.skipToPrevious() } }

    fun dismiss(key: String) { runCatching { service?.cancelNotification(key) } }
    fun clearAll() { items.forEach { dismiss(it.key) } }

    /**
     * Starts what the notification points to. Since Android 14 the app that sends a notification's intent must say itself that the
     * other app may come to the front; without that Android blocks it and reports nothing. When the notification leads nowhere,
     * the app itself is opened. A notification that removes itself when tapped is removed, but only when something was opened.
     */
    fun open(ctx: Context, i: NItem) {
        val sent = i.intent != null && runCatching {
            val options = if (android.os.Build.VERSION.SDK_INT >= 34) android.app.ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle() else null
            i.intent.send(ctx, 0, null, null, null, null, options)
        }.isSuccess
        val opened = sent || runCatching {
            val start = ctx.packageManager.getLaunchIntentForPackage(i.pkg) ?: return@runCatching false
            ctx.startActivity(start.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (opened && i.autoCancel) dismiss(i.key)
    }
}

class NotifService : NotificationListenerService() {
    override fun onListenerConnected() {
        Notifs.service = this
        Notifs.connected = true
        Notifs.refresh(this)
    }

    override fun onListenerDisconnected() {
        Notifs.connected = false
        Notifs.service = null
        Notifs.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) { Notifs.refresh(this) }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) { Notifs.refresh(this) }
}
