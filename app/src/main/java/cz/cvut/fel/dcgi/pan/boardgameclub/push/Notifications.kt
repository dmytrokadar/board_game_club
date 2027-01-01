package cz.cvut.fel.dcgi.pan.boardgameclub.push

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import cz.cvut.fel.dcgi.pan.boardgameclub.MainActivity
import cz.cvut.fel.dcgi.pan.boardgameclub.R

data class PushMessage(
    val type: String,
    val title: String,
    val body: String,
    val targetRoute: String,
    val targetId: String,
)

object Notifications {
    const val LINK = "boardgameclub://"

    private const val EVENTS = "events"
    private const val SALES = "sales"
    private const val LOANS = "loans"

    fun createChannels(context: Context) {
        NotificationManagerCompat.from(context).createNotificationChannelsCompat(
            listOf(
                channel(EVENTS, "New events", "When a club announces a new event"),
                channel(SALES, "Purchase requests", "When somebody wants to buy your game"),
                channel(LOANS, "Loan reminders", "The day before a borrowed game is due"),
            ),
        )
    }

    fun show(context: Context, message: PushMessage) {
        if (!context.canNotify()) return
        val id = "${message.type}/${message.targetId}".hashCode()
        val link = "$LINK${message.targetRoute}/${message.targetId}".toUri()
        val intent = Intent(Intent.ACTION_VIEW, link, context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val tap = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, channelOf(message.type))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun channel(id: String, name: String, description: String) =
        NotificationChannelCompat.Builder(id, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(name)
            .setDescription(description)
            .build()

    private fun channelOf(type: String): String = when (type) {
        "purchase" -> SALES
        "loan" -> LOANS
        else -> EVENTS
    }
}
