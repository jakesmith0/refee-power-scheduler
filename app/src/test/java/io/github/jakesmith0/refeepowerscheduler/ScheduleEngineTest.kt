package io.github.jakesmith0.refeepowerscheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class ScheduleEngineTest {
    private fun weekdaySchedule(): WeeklySchedule {
        val days = DayOfWeek.entries.associateWith { day ->
            if (day.value <= 5) DaySchedule(
                DayMode.SCHEDULED,
                LocalTime.of(8, 30),
                LocalTime.of(18, 0)
            ) else DaySchedule(DayMode.ALWAYS_OFF)
        }
        return WeeklySchedule(enabled = true, zoneId = "Europe/London", days = days)
    }

    @Test
    fun defaultsToOnWhenDisabled() {
        val schedule = WeeklySchedule(enabled = false)
        val now = Instant.parse("2026-12-02T22:00:00Z")
        assertEquals(DesiredState.ON, ScheduleEngine.desiredState(schedule, now))
        assertNull(ScheduleEngine.nextTransition(schedule, now))
    }

    @Test
    fun unexpectedRecoveryNeverInfersOff() {
        val schedule = weekdaySchedule()
        val lateWednesday = Instant.parse("2026-12-02T22:00:00Z")
        assertEquals(DesiredState.OFF, ScheduleEngine.desiredState(schedule, lateWednesday))
        assertNull(ScheduleEngine.safeRecoveryAction(schedule, lateWednesday))
    }

    @Test
    fun recoveryCanCatchUpOn() {
        val schedule = weekdaySchedule()
        val wednesdayMorning = Instant.parse("2026-12-02T10:00:00Z")
        assertEquals(TransitionType.ON, ScheduleEngine.safeRecoveryAction(schedule, wednesdayMorning))
    }

    @Test
    fun nextTransitionIsOffAtClosingTime() {
        val schedule = weekdaySchedule()
        val now = Instant.parse("2026-12-02T10:00:00Z")
        val next = ScheduleEngine.nextTransition(schedule, now)!!
        assertEquals(TransitionType.OFF, next.type)
        assertEquals(Instant.parse("2026-12-02T18:00:00Z").toEpochMilli(), next.epochMillis)
    }

    @Test
    fun weekendAlwaysOffTransitionsAtMidnight() {
        val schedule = weekdaySchedule()
        val friday = Instant.parse("2026-12-04T19:00:00Z")
        val next = ScheduleEngine.nextTransition(schedule, friday)!!
        assertEquals(TransitionType.ON, next.type)
        assertEquals(Instant.parse("2026-12-07T08:30:00Z").toEpochMilli(), next.epochMillis)
    }
    @Test
    fun bstRuleUsesLocalTimeNotFixedSevenDayMilliseconds() {
        val schedule = weekdaySchedule()
        val beforeDstEnd = Instant.parse("2026-10-23T16:00:00Z")
        val first = ScheduleEngine.nextTransition(schedule, beforeDstEnd)!!
        assertEquals(Instant.parse("2026-10-23T17:00:00Z").toEpochMilli(), first.epochMillis)

        val afterDstEnd = Instant.parse("2026-10-26T09:00:00Z")
        val second = ScheduleEngine.nextTransition(schedule, afterDstEnd)!!
        assertEquals(Instant.parse("2026-10-26T18:00:00Z").toEpochMilli(), second.epochMillis)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scheduledWindowRejectsReverseTimes() {
        DaySchedule(
            DayMode.SCHEDULED,
            LocalTime.of(18, 0),
            LocalTime.of(8, 30)
        )
    }
}
