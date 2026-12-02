# Safety and reliability invariants

1. ON is the failure/default state.
2. Only a valid, current scheduled OFF event may turn a display off.
3. Missed ON transitions can catch up when the weekly state is ON.
4. Missed OFF transitions are skipped.
5. Unexpected boot never causes an immediate OFF.
6. Missing, corrupt or uncertain state never causes OFF.
7. Time/timezone correction never retrospectively executes an old OFF.
8. Full shutdown, when added, must not occur until a future hardware wake is programmed and independently read back.
9. Scheduling must work without Internet access.
10. Opening the UI is never required for normal operation.
11. Test overrides have a hard expiry and restore ON on interruption.
12. Watchdogs may restart/re-arm the scheduler but never create policy.
13. OFF retries are bounded inside the original execution window.
14. Outside that window, OFF is no longer valid.
15. Customer/site identifiers, addresses, IPs, schedules and secrets never enter public Git history.

## Reachability

LCD/panel power is preferred when supported because Android, networking, ADB/Tailscale and signage software remain alive while the visible panel is dark. Full device shutdown is lower-reachability and therefore requires stronger commissioning evidence.
