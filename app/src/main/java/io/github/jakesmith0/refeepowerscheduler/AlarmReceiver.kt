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
        when (type) {
            TransitionType.ON -> {
                if (desired == DesiredState.ON) PowerExecutor.ensureOn(context, "scheduled ON")
                else log.add("Skipped stale ON because current weekly state is OFF")
            }
            TransitionType.OFF -> {
                val delta = now.toEpochMilli() - planned
                val validWindow = delta in -5_000L..120_000L
                if (validWindow && desired == DesiredState.OFF) {
                    PowerExecutor.ensureOff(context, "scheduled OFF")
                } else {
                    log.add("Skipped missed/stale OFF; deltaMs=$delta desired=$desired")
                }
            }
        }
        AlarmCoordinator.scheduleNext(context, schedule, now.plusSeconds(1))
    }
}

