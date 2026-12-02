package io.github.jakesmith0.refeepowerscheduler

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ScheduleEngine {
    fun desiredState(schedule: WeeklySchedule, instant: Instant): DesiredState {
        if (!schedule.enabled) return DesiredState.ON
        val zone = ZoneId.of(schedule.zoneId)
        val local = instant.atZone(zone)
        val rule = schedule.days[local.dayOfWeek] ?: DaySchedule()
        return when (rule.mode) {
            DayMode.ALWAYS_ON -> DesiredState.ON
            DayMode.ALWAYS_OFF -> DesiredState.OFF
            DayMode.SCHEDULED ->
                if (!local.toLocalTime().isBefore(rule.onTime) &&
                    local.toLocalTime().isBefore(rule.offTime)
                ) DesiredState.ON else DesiredState.OFF
        }
    }

    fun nextTransition(schedule: WeeklySchedule, after: Instant): PlannedTransition? {
        if (!schedule.enabled) return null
        val zone = ZoneId.of(schedule.zoneId)
        val startDate = after.atZone(zone).toLocalDate()
        val candidates = mutableListOf<Instant>()
        for (offset in 0..8L) {
            val date = startDate.plusDays(offset)
            candidates += date.atStartOfDay(zone).toInstant()
            val rule = schedule.days[date.dayOfWeek] ?: continue
            if (rule.mode == DayMode.SCHEDULED) {
                candidates += date.atTime(rule.onTime).atZone(zone).toInstant()
                candidates += date.atTime(rule.offTime).atZone(zone).toInstant()
            }
        }

        return candidates
            .asSequence()
            .filter { it.isAfter(after) }
            .distinct()
            .sorted()
            .mapNotNull { boundary ->
                val before = desiredState(schedule, boundary.minusMillis(1))
                val at = desiredState(schedule, boundary.plusMillis(1))
                if (before == at) null
                else PlannedTransition(
                    if (at == DesiredState.ON) TransitionType.ON else TransitionType.OFF,
                    boundary.toEpochMilli()
                )
            }
            .firstOrNull()
    }

    fun safeRecoveryAction(schedule: WeeklySchedule, now: Instant): TransitionType? =
        if (desiredState(schedule, now) == DesiredState.ON) TransitionType.ON else null

    fun day(schedule: WeeklySchedule, day: DayOfWeek): DaySchedule =
        schedule.days[day] ?: DaySchedule()
}
