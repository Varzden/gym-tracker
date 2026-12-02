package com.varzden.gymtracker.timer

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.varzden.gymtracker.GymTrackerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Keeps the process alive while a rest countdown runs and mirrors it into a notification, so the
 * timer keeps going and can alert the user after the screen is locked. The countdown itself lives
 * in [RestTimer]; this service only observes it and handles the notification actions.
 */
class RestTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var timer: RestTimer
    private lateinit var notifications: RestTimerNotifications
    private var observer: Job? = null

    override fun onCreate() {
        super.onCreate()
        timer = (application as GymTrackerApplication).container.restTimer
        notifications = RestTimerNotifications(this)
        notifications.ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EXTEND -> timer.extend(EXTEND_MILLIS)
            ACTION_SKIP -> timer.stop()
        }

        // A service started with startForegroundService must promote itself promptly, even if it
        // is about to stop again because the timer is no longer running.
        val running = timer.state.value as? RestTimerState.Running
        if (running == null) {
            showCountdownOrPlaceholder(RestTimerState.Running(System.currentTimeMillis(), 1, 0))
            finish()
            return START_NOT_STICKY
        }
        showCountdownOrPlaceholder(running)

        if (observer == null) {
            observer = scope.launch {
                timer.state
                    .onEach { state ->
                        when (state) {
                            is RestTimerState.Running -> showCountdownOrPlaceholder(state)
                            RestTimerState.Finished -> {
                                vibrate()
                                postFinished()
                                finish()
                            }
                            RestTimerState.Idle -> finish()
                        }
                    }
                    .collect()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun showCountdownOrPlaceholder(state: RestTimerState.Running) {
        // Android 14 requires the type at start time; older versions take it from the manifest.
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            FOREGROUND_SERVICE_TYPE_NONE
        }
        ServiceCompat.startForeground(this, RestTimerNotifications.COUNTDOWN_ID, notifications.countdown(state), type)
    }

    @SuppressLint("MissingPermission") // guarded by areNotificationsEnabled()
    private fun postFinished() {
        if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            NotificationManagerCompat.from(this).notify(RestTimerNotifications.FINISHED_ID, notifications.finished())
        }
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, -1))
    }

    private fun finish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_EXTEND = "com.varzden.gymtracker.timer.EXTEND"
        const val ACTION_SKIP = "com.varzden.gymtracker.timer.SKIP"
        const val EXTEND_MILLIS = 30_000L
        /** ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE, which only exists from API 29. */
        private const val FOREGROUND_SERVICE_TYPE_NONE = 0
        private val VIBRATION_PATTERN = longArrayOf(0, 350, 200, 350, 200, 600)

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, RestTimerService::class.java))
        }
    }
}
