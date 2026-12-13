package org.sanatan.app.notify

import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import org.sanatan.app.R

/**
 * How the app's notifications look: the event name with a small tag in the app's blue, on the phone's own
 * background. The title and text are also set on the notification itself, for watches and screen readers.
 */
object AlertCard {
    enum class Kind(val en: String, val hi: String) {
        REMINDER("Reminder", "रिमाइंडर"),
        ALARM("Alarm", "अलार्म"),
        MORNING("Today", "आज"),
        /** Its title already says "Personal reminder", so it has no tag. */
        PRIVATE("", ""),
    }

    private const val BLUE = 0xFF1D4ED8.toInt()

    /** [body] may have several lines: the small view joins them, the expanded one shows them one below another. */
    fun style(context: Context, b: NotificationCompat.Builder, kind: Kind, title: String, body: String, hindi: Boolean) {
        val oneLine = body.lineSequence().filter { it.isNotBlank() }.joinToString(" · ")
        val tag = if (hindi) kind.hi else kind.en
        fun view(layout: Int, text: String) = RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_body, text)
            setTextViewText(R.id.notif_tag, tag)
            setViewVisibility(R.id.notif_tag, if (tag.isEmpty()) View.GONE else View.VISIBLE)
        }
        b.setContentTitle(title)
            .setContentText(oneLine)
            .setColor(BLUE)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(view(R.layout.notif_small, oneLine))
            .setCustomHeadsUpContentView(view(R.layout.notif_small, oneLine))
            .setCustomBigContentView(view(R.layout.notif_big, body))
    }

    /** The app's own reminder tone: four rising bell notes. */
    fun chime(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/raw/${context.resources.getResourceEntryName(R.raw.chime)}")

    val chimeAttributes: AudioAttributes
        get() = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
}
