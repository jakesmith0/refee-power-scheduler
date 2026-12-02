# Architecture

## Policy versus hardware

The scheduler owns policy. Hardware adapters only execute visibility/power operations. A watchdog may recover the scheduler but must never invent scheduling decisions.

WeeklySchedule -> ScheduleEngine -> AlarmCoordinator -> PowerController -> hardware adapter

## Persistent schedule

Configuration stores recurring weekday rules and an IANA timezone only. Absolute timestamps are transient execution details.

Each day is Scheduled, Always on, or Always off. Version 0.1 requires a scheduled ON time before its OFF time on the same local day.

## Transition planning

The engine derives desired state at a given instant and scans timezone-aware local boundaries to find the next real state transition. This avoids fixed seven-day millisecond recurrence and handles DST changes.

## Recovery semantics

- Boot/package/time/timezone recovery may ensure ON when the weekly state is ON.
- Recovery never forces OFF merely because the current weekly state is OFF.
- A scheduled OFF is valid only in its bounded execution window.
- Once that window has passed, the OFF is skipped and the next future transition is planned.

## Self-test

Self-test is a separate temporary transaction. It cancels the normal transition alarm, records uptime, schedules OFF/ON/verify phases, expires automatically, restores ON on interruption, records a result, then replans the weekly schedule.

## Hardware adapters

PowerController exposes capability status, read state, turn on and turn off. The initial Refee adapter uses root plus /sys/class/lcd/power. Future adapters may add backlight-only, vendor APIs, or full shutdown plus hardware RTC wake.
