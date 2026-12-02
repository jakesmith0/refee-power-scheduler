package io.github.jakesmith0.refeepowerscheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import java.time.Instant

object TestCoordinator {
    private const val OFF_REQUEST = 7201
    private const val ON_REQUEST = 7202
    private const val VERIFY_REQUEST = 7203
    const val EXTRA_PHASE = "test_phase"

    fun start(context: Context): Boolean {
        val repo = TestRepository(context)
        if (repo.load().active || !AlarmCoordinator.canScheduleExactly(context)) return false
        val status = Hardware.controller().status()
        if (!status.rootAvailable || !status.panelPowerAvailable) return false
        PowerExecutor.ensureOn(context, "self-test preflight")
        AlarmCoordinator.cancel(context)
        val now = System.currentTimeMillis()
        repo.save(TestState(
            active = true,
            startedUptimeMs = SystemClock.elapsedRealtime(),
            expiresEpochMs = now + 10 * 60_000L,
            result = "Test armed: OFF in 30s, ON 60s later"
        ))
        set(context, OFF_REQUEST, "OFF", now + 30_000L)
        set(context, ON_REQUEST, "ON", now + 90_000L)
        set(context, VERIFY_REQUEST, "VERIFY", now + 100_000L)
        EventLogRepository(context).add("Self-test armed")
        return true
    }

    private fun set(context: Context, request: Int, phase: String, at: Long) {
        val intent = Intent(context, TestReceiver::class.java).putExtra(EXTRA_PHASE, phase)
        val pending = PendingIntent.getBroadcast(
            context, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        context.getSystemService(AlarmManager::class.java)
            .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    fun cancelAlarms(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        listOf(OFF_REQUEST, ON_REQUEST, VERIFY_REQUEST).forEach { request ->
            val pending = PendingIntent.getBroadcast(
                context, request, Intent(context, TestReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                manager.cancel(pending)
                pending.cancel()
            }
        }
    }

    fun recoverInterrupted(context: Context, reason: String) {
        val repo = TestRepository(context)
        if (!repo.load().active) return
        cancelAlarms(context)
        PowerExecutor.ensureOn(context, "self-test recovery")
        repo.save(TestState(
            active = false,
            lastPassed = false,
            result = "Test interrupted ($reason); recovered to ON"
        ))
        EventLogRepository(context).add("Self-test interrupted: $reason")
        val schedule = ScheduleRepository(context).load()
        AlarmCoordinator.scheduleNext(context, schedule, Instant.now())
    }
}
