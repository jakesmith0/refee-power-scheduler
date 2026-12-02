package io.github.jakesmith0.refeepowerscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.Instant

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try { execute(context, intent) } finally { pending.finish() }
        }.start()
    }

    private fun execute(context: Context, intent: Intent) {
        val schedule = ScheduleRepository(context).load()
        if (!schedule.enabled) return
        val type = runCatching {
            TransitionType.valueOf(intent.getStringExtra(AlarmCoordinator.EXTRA_TYPE) ?: "")
        }.getOrNull() ?: return
        val planned = intent.getLongExtra(AlarmCoordinator.EXTRA_EPOCH, -1L)
        val revision = intent.getLongExtra(AlarmCoordinator.EXTRA_REVISION, -1L)
        val now = Instant.now()
        val log = EventLogRepository(context)

        if (revision != schedule.revision || planned <= 0L) {
            log.add("Ignored stale transition: $type")
            AlarmCoordinator.scheduleNext(context, schedule, now)
            return
        }

        val desired = ScheduleEngine.desiredState(schedule, now)
        val execute = TransitionPolicy.shouldExecute(type, planned, now.toEpochMilli(), desired)
        when {
            execute && type == TransitionType.ON ->
                PowerExecutor.ensureOn(context, "scheduled ON")
            execute && type == TransitionType.OFF ->
                PowerExecutor.ensureOff(context, "scheduled OFF")
            else -> {
                val delta = now.toEpochMilli() - planned
                log.add("Skipped stale/missed $type; deltaMs=$delta desired=$desired")
            }
        }
        AlarmCoordinator.scheduleNext(context, schedule, now.plusSeconds(1))
    }
}

