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
- Local validation: 13 unit tests pass, Android lint reports no issues, debug APK builds successfully.
- GitHub Actions runs unit tests, lint and APK build on every push.
- Package: io.github.jakesmith0.refeepowerscheduler.
- Version: 0.1.0-alpha1 / code 2.
- Pure Kotlin weekly schedule engine implemented.
- 13 unit tests pass, covering DST, fail-ON recovery and stale/missed transition execution policy.
- Refee root LCD power adapter implemented.
- Exact alarm coordinator, bounded OFF execution, sticky watchdog, system-event recovery and background hardening implemented.
- Timed self-test implemented: OFF +30s, ON +90s, verify +100s with hard expiry.
- Commissioning UI implemented with seven day rules, Monday copy shortcuts, diagnostics, self-test, hardening and legacy takeover controls.

## Field validation state

- Debug APK has been installed on a representative Refee x301 Android 9 field display with the weekly schedule left disabled.
- In-app diagnostics confirmed root access, writable LCD power control, panel ON state and exact-alarm availability.
- In-app background hardening was exercised successfully: device-idle exemption and background app-ops were applied.
- Existing signage playback was restored foreground after diagnostics.
- A locally armed 3-second LCD preflight verified panel state 1 → 0 → 1 while Android uptime and signage focus continued uninterrupted.
- Timed app-driven OFF/ON self-test has not yet been run.
- Deployment-specific/private details may be kept in a git-ignored .local/FIELD_STATE.md on the operator Mac and must never be committed.

## Next actions

1. Run the timed panel self-test during an acceptable short interruption window.
2. Verify OFF read-back, ON recovery, continuous uptime and normal signage recovery.
3. Fix any hardware-specific issue and repeat until the self-test is consistently reliable.
4. Only after a passed test, consider disabling the factory Power Alarm app.
5. Obtain the real deployment schedule separately from example documentation.
6. Soak repeated transitions plus app/process restart and unexpected reboot behaviour before declaring v0.1 production-ready.
