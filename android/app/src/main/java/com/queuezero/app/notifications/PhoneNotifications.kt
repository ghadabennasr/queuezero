package com.queuezero.app.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.queuezero.app.MainActivity
import com.queuezero.app.R
import com.queuezero.app.data.remote.NotificationDto

/** Shows alerts in the phone's notification bar. */
class PhoneNotifications(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    init {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Waiting time alerts")
                .build()
        )
    }

    /** False when the user refused notifications, for the whole app or only for these alerts. */
    fun areAllowed(): Boolean =
        manager.areNotificationsEnabled() &&
            manager.getNotificationChannelCompat(CHANNEL)?.importance !=
            NotificationManagerCompat.IMPORTANCE_NONE

    // The callers check areAllowed() first; without permission Android just ignores the call.
    @SuppressLint("MissingPermission")
    fun show(notification: NotificationDto) {
        // The id repeats if the same alert arrives twice, so the phone shows it only once.
        val id = notification.id.toInt()
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        notification.locationId?.let { open.putExtra(EXTRA_LOCATION_ID, it) }
        manager.notify(
            id,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(notification.title)
                .setContentText(notification.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(
                    PendingIntent.getActivity(
                        context, id, open,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
        )
    }

    fun removeAll() = manager.cancelAll()

    companion object {
        const val EXTRA_LOCATION_ID = "com.queuezero.app.LOCATION_ID"
        private const val CHANNEL = "wait_alerts"
    }
}
