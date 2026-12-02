package io.github.jakesmith0.refeepowerscheduler

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class SchedulerService : Service() {
    private val executor = Executors.newSingleThreadScheduledExecutor()

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(42, notification())
        executor.scheduleWithFixedDelay({ tick() }, 0, 5, TimeUnit.MINUTES)
        EventLogRepository(this).add("Scheduler service started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun tick() {
        val test = TestRepository(this).load()
        if (test.active) {
            if (System.currentTimeMillis() > test.expiresEpochMs) {
                TestCoordinator.recoverInterrupted(this, "watchdog expiry")
            }
            return
        }
        val schedule = ScheduleRepository(this).load()
        if (!schedule.enabled) {
            AlarmCoordinator.cancel(this)
            stopSelf()
            return
        }
        if (ScheduleEngine.safeRecoveryAction(schedule, Instant.now()) == TransitionType.ON &&
            Hardware.controller().readState() != PowerState.ON
        ) {
            PowerExecutor.ensureOn(this, "watchdog ON recovery")
        }
        AlarmCoordinator.repairIfNeeded(this, schedule, Instant.now())
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            "scheduler",
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_MIN
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, "scheduler")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText("Reliability watchdog running")
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, SchedulerService::class.java)
            context.startForegroundService(intent)
        }
    }
}
