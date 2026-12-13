package org.sanatan.app.notify

import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import org.sanatan.app.R

/**
 * The app's own notification look: a coloured card with a large symbol, so it stands out from other apps.
 * The title and text are also set on the notification itself, for watches and screen readers.
 */
object AlertCard {
    enum class Kind(val emoji: String, val background: Int, val color: Int, val en: String, val hi: String) {
        REMINDER("🔔", R.drawable.notif_bg_reminder, 0xFFC2500A.toInt(), "REMINDER", "रिमाइंडर"),
        ALARM("⏰", R.drawable.notif_bg_alarm, 0xFFB3134E.toInt(), "ALARM", "अलार्म"),
        MORNING("🌅", R.drawable.notif_bg_morning, 0xFF1D47C9.toInt(), "TODAY", "आज"),
        PRIVATE("🌸", R.drawable.notif_bg_private, 0xFF5B3A99.toInt(), "PERSONAL", "निजी"),
    }

    /** [body] may have several lines: the small card joins them, the expanded card shows them one below another. */
    fun style(context: Context, b: NotificationCompat.Builder, kind: Kind, title: String, body: String, hindi: Boolean) {
        val oneLine = body.lineSequence().filter { it.isNotBlank() }.joinToString(" · ")
        fun card(layout: Int, text: String) = RemoteViews(context.packageName, layout).apply {
            setInt(R.id.notif_card, "setBackgroundResource", kind.background)
            setTextViewText(R.id.notif_emoji, kind.emoji)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_body, text)
        }
        val big = card(R.layout.notif_big, body).apply { setTextViewText(R.id.notif_label, if (hindi) kind.hi else kind.en) }
        b.setContentTitle(title)
            .setContentText(oneLine)
            .setColor(kind.color)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(card(R.layout.notif_small, oneLine))
            .setCustomHeadsUpContentView(card(R.layout.notif_small, oneLine))
            .setCustomBigContentView(big)
    }

    /** The app's own reminder tone: four rising bell notes. */
    fun chime(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/raw/${context.resources.getResourceEntryName(R.raw.chime)}")

    val chimeAttributes: AudioAttributes
        get() = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
}
