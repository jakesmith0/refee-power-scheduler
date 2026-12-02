# Development

## Requirements

- JDK 17
- Android SDK 34
- ADB for hardware integration testing

## Build

Set JAVA_HOME to JDK 17, then run ./gradlew testDebugUnitTest assembleDebug.

Debug APK: app/build/outputs/apk/debug/app-debug.apk

## Public repository hygiene

Never commit customer/site names, customer schedules, live IP/Tailscale addresses, credentials, tokens, signing keys, proprietary firmware blobs or copied/decompiled vendor source.

Generic independently observed hardware behaviour may be documented.

Before public push, inspect git diff --cached and run a targeted secret/customer-data grep.

## Hardware validation gate

An adapter is not production-ready merely because its command executes. It must pass capability probe, OFF/read-back, ON/read-back, timed self-test, repeated transition soak, process/app restart recovery, time/timezone change tests and unexpected reboot/power-cycle checks.

## Releases

Each release should record semantic version, versionCode, commit SHA, APK SHA-256, supported hardware profiles, completed validation and known limitations.
