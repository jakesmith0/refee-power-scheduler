package io.github.jakesmith0.refeepowerscheduler

import java.time.DayOfWeek
import java.time.LocalTime

enum class DayMode { SCHEDULED, ALWAYS_ON, ALWAYS_OFF }
enum class DesiredState { ON, OFF }
enum class TransitionType { ON, OFF }

data class DaySchedule(
    val mode: DayMode = DayMode.ALWAYS_ON,
    val onTime: LocalTime = LocalTime.of(8, 30),
    val offTime: LocalTime = LocalTime.of(18, 0)
) {
    init {
        require(mode != DayMode.SCHEDULED || onTime < offTime) {
            "Scheduled ON time must be before OFF time"
        }
    }
}

data class WeeklySchedule(
    val enabled: Boolean = false,
    val zoneId: String = "Europe/London",
    val days: Map<DayOfWeek, DaySchedule> =
        DayOfWeek.entries.associateWith { DaySchedule() },
    val revision: Long = 1L
)

data class PlannedTransition(
    val type: TransitionType,
    val epochMillis: Long
)
