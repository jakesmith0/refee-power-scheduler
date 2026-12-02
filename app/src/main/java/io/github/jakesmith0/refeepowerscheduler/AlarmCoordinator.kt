package io.github.jakesmith0.refeepowerscheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant

object AlarmCoordinator {
    private const val PREFS = "alarm_state"
    private const val REQUEST_CODE = 7101
    const val EXTRA_TYPE = "transition_type"
    const val EXTRA_EPOCH = "transition_epoch"
    const val EXTRA_REVISION = "schedule_revision"

    fun canScheduleExactly(context: Context): Boolean {
        val manager = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
    }

    fun scheduleNext(context: Context, schedule: WeeklySchedule, after: Instant = Instant.now()): PlannedTransition? {
        cancel(context)
        val next = ScheduleEngine.nextTransition(schedule, after) ?: return null
        val intent = Intent(context, AlarmReceiver::class.java)
            .putExtra(EXTRA_TYPE, next.type.name)
            .putExtra(EXTRA_EPOCH, next.epochMillis)
            .putExtra(EXTRA_REVISION, schedule.revision)
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(AlarmManager::class.java)
        if (canScheduleExactly(context)) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.epochMillis, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.epochMillis, pending)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(EXTRA_EPOCH, next.epochMillis)
            .putString(EXTRA_TYPE, next.type.name)
            .putLong(EXTRA_REVISION, schedule.revision)
            .apply()
        return next
    }

    fun armedTransition(context: Context, schedule: WeeklySchedule): PlannedTransition? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(EXTRA_REVISION, -1L) != schedule.revision) return null
        val epoch = prefs.getLong(EXTRA_EPOCH, -1L)
        if (epoch <= 0L) return null
        val type = runCatching {
            TransitionType.valueOf(prefs.getString(EXTRA_TYPE, null) ?: return null)
        }.getOrNull() ?: return null
        return PlannedTransition(type, epoch)
    }

    fun repairIfNeeded(context: Context, schedule: WeeklySchedule, now: Instant = Instant.now()) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val plannedEpoch = prefs.getLong(EXTRA_EPOCH, -1L)
        val plannedRevision = prefs.getLong(EXTRA_REVISION, -1L)
        val expired = plannedEpoch <= 0L || now.toEpochMilli() > plannedEpoch + 120_000L
        if (plannedRevision != schedule.revision || expired) {
            scheduleNext(context, schedule, now)
        }
    }

    fun cancel(context: Context) {
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            context.getSystemService(AlarmManager::class.java).cancel(pending)
            pending.cancel()
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
