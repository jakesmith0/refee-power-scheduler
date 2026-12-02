# Refee Power Scheduler

Open-source, reliability-first weekly power scheduling for Refee Android digital-signage displays, including white-label units sold under the Solus Vision brand.

> Status: early alpha. The scheduling core builds and is unit-tested; hardware commissioning is still required before unattended deployment.

## Principles

- Seven-day recurring schedules only; no date-scoped programme.
- Each day is Scheduled, Always on, or Always off.
- Explicit IANA timezone handling; DST is recalculated from local rules.
- Failure and uncertainty default to ON.
- Missed ON transitions may catch up; missed OFF transitions are skipped.
- Unexpected boot never infers an immediate OFF.
- Operation does not depend on Internet access or opening the UI.
- Hardware power methods are adapters behind one schedule engine.
- A built-in timed self-test verifies OFF, ON and continuous Android uptime.
- Factory power-scheduler software can be disabled after a successful self-test without deleting vendor firmware.

## Initial hardware support

Version 0.1 targets rooted Refee/Solus Vision Amlogic displays exposing LCD controls under /sys/class/lcd. The first adapter uses /sys/class/lcd/power while keeping Android, networking and remote-management services alive.

Representative Refee firmware also contains a TCS9563 hardware RTC and vendor RTC extensions. Full shutdown plus RTC wake is a future adapter and is not yet treated as production-ready.

## Build

Use JDK 17 and Android SDK 34, then run: ./gradlew testDebugUnitTest assembleDebug

Debug APK: app/build/outputs/apk/debug/app-debug.apk

See ARCHITECTURE.md, SAFETY_AND_RELIABILITY.md, DEVELOPMENT.md and HANDOFF.md.

## Licence and affiliation

Apache License 2.0. This independent project is not affiliated with, endorsed by or sponsored by Refee or Solus Vision. Product names are used only to describe compatibility. Development and field research have been informed by digital-signage operations at 9Ways Digital Media Ltd; the application itself carries no 9Ways branding.
