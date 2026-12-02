package com.varzden.gymtracker.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.varzden.gymtracker.MainActivity
import com.varzden.gymtracker.R

/** Builds the two notifications the rest timer uses: the live countdown and the "rest over" alert. */
class RestTimerNotifications(private val context: Context) {

    fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_COUNTDOWN,
                context.getString(R.string.notification_channel_rest_timer),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FINISHED,
                context.getString(R.string.notification_channel_rest_over),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { enableVibration(true) },
        )
    }

    /** An ongoing notification whose chronometer counts down to the end of the rest on its own. */
    fun countdown(state: RestTimerState.Running): Notification =
        NotificationCompat.Builder(context, CHANNEL_COUNTDOWN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.rest_timer_running_title))
            .setContentText(context.getString(R.string.rest_timer_running_text))
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(state.endsAtMillis)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp())
            .addAction(0, context.getString(R.string.action_add_thirty_seconds), serviceAction(RestTimerService.ACTION_EXTEND))
            .addAction(0, context.getString(R.string.action_skip), serviceAction(RestTimerService.ACTION_SKIP))
            .build()

    fun finished(): Notification =
        NotificationCompat.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.rest_timer_finished_title))
            .setContentText(context.getString(R.string.rest_timer_finished_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .build()

    fun cancelFinished() = NotificationManagerCompat.from(context).cancel(FINISHED_ID)

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun serviceAction(action: String): PendingIntent = PendingIntent.getService(
        context,
        action.hashCode(),
        Intent(context, RestTimerService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val COUNTDOWN_ID = 1
        const val FINISHED_ID = 2
        private const val CHANNEL_COUNTDOWN = "rest_timer"
        private const val CHANNEL_FINISHED = "rest_over"
    }
}
