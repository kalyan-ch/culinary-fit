# Culinary Fit

Personal Android app: calories eaten vs. burned, weight and workouts, backed by the Culinary Code API.
Build plan: the "Weight-loss fitness app: Android build plan" doc.

## Build

```sh
JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew assembleDebug
```

Kotlin + Jetpack Compose, Hilt, Retrofit/OkHttp, DataStore. Java 25, minSdk 29, compileSdk 37.1.

## Server URL

Set on the login screen (or Settings). Default `http://10.0.2.2:8090` is the emulator's alias for
the host; on a phone use the deployed URL or the Tailscale address. Debug builds allow plain HTTP.

## Samsung Health SDK

Not checked in. Download Samsung Health Data SDK v1.1.0 and put the `.aar` in `app/libs/` (Phase 3).
