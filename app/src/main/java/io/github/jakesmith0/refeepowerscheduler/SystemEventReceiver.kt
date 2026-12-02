package io.github.jakesmith0.refeepowerscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.Instant

class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try { recover(context, intent.action ?: "unknown") } finally { pending.finish() }
        }.start()
    }

    private fun recover(context: Context, reason: String) {
        if (TestRepository(context).load().active) {
            TestCoordinator.recoverInterrupted(context, reason)
        }
        val schedule = ScheduleRepository(context).load()
        if (!schedule.enabled) {
            AlarmCoordinator.cancel(context)
            context.stopService(Intent(context, SchedulerService::class.java))
            EventLogRepository(context).add("System event $reason; schedule disabled")
            return
        }
        runCatching { HardeningManager.apply(context) }
        runCatching { SchedulerService.start(context) }
        if (ScheduleEngine.safeRecoveryAction(schedule, Instant.now()) == TransitionType.ON) {
            PowerExecutor.ensureOn(context, "system recovery: $reason")
        }
        AlarmCoordinator.scheduleNext(context, schedule, Instant.now())
        EventLogRepository(context).add("System event $reason; schedule replanned")
    }
}
