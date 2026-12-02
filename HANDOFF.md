# Handoff

This file is the durable continuation record for the project. Update it whenever architecture, hardware findings, release state or next actions materially change.

## Objective

Build Refee Power Scheduler: a public Apache-2.0 Android application for unattended recurring seven-day display on/off scheduling on Refee digital-signage displays, including Solus Vision white-label units.

## Non-negotiable behaviour

- Reliability and remote reachability outrank energy saving.
- Failure or uncertainty defaults to ON.
- Unexpected mains/Android boot remains ON even during a nominal OFF period; wait for the next genuine OFF transition.
- Missed ON may catch up; missed OFF is skipped.
- Weekly rules only; never persist date-scoped schedules.
- Normal operation requires no UI opening and no network.
- Public Git history must contain no customer names, live device addresses, customer schedules, credentials or secrets.

## Initial hardware findings

- Representative Refee Amlogic x301 Android 9 firmware has root through /system/bin/su.
- LCD controls include /sys/class/lcd/power, /sys/class/lcd/enable and /sys/class/aml_bl/power.
- Kernel help documents 0/1 writes to /sys/class/lcd/power as LCD power control.
- External RTC is rtc_tcs9563; vendor framework RTC APIs and the physical RTC IRQ have been verified while Android is running.
- Factory com.wyst.powersetup has flawed timezone/weekly logic; disable it only after our self-test passes, but do not delete it.
- Full powered-off RTC wake remains unproven and is not the v0.1 production mechanism.

## Current implementation state

- Public repository live at https://github.com/jakesmith0/refee-power-scheduler on main.
- Initial public commit: 11b713b (Initial public alpha).
- Android project builds with JDK 17 / SDK 34.
- Local validation: 7 unit tests pass, Android lint reports no issues, debug APK builds successfully.
- GitHub Actions runs unit tests, lint and APK build on every push.
- Package: io.github.jakesmith0.refeepowerscheduler.
- Version: 0.1.0-dev / code 1.
- Pure Kotlin weekly schedule engine implemented.
- 7 unit tests pass, including DST and fail-ON recovery semantics.
- Refee root LCD power adapter implemented.
- Exact alarm coordinator, bounded OFF execution, sticky watchdog, system-event recovery and background hardening implemented.
- Timed self-test implemented: OFF +30s, ON +90s, verify +100s with hard expiry.
- Commissioning UI implemented with seven day rules, Monday copy shortcuts, diagnostics, self-test, hardening and legacy takeover controls.

## Next actions

1. Complete public docs/CI and initialise/push the GitHub repository.
2. Install debug APK on a representative Refee display.
3. Verify diagnostics/root/profile without changing panel state.
4. Run the timed panel self-test and inspect actual sysfs/ADB behaviour.
5. Fix any hardware-specific issues and repeat until reliable.
6. Only after a passed test, consider disabling the factory Power Alarm app.
7. Soak repeated schedule transitions and unexpected reboot behaviour before declaring v0.1 production-ready.
