# Culinary Fit

Personal Android app: calories eaten vs. burned, weight and workouts, backed by the Culinary Code API.
Build plan: the "Weight-loss fitness app: Android build plan" doc.

## Download

<!-- latest-release -->
**[Download culinary-fit v0.1.3 (APK)](https://github.com/kalyan-ch/culinary-fit/releases/download/v0.1.3/culinary-fit-v0.1.3.apk)** · [all releases](https://github.com/kalyan-ch/culinary-fit/releases)
<!-- /latest-release -->

## Build

```sh
./gradlew assembleDebug
```

Kotlin + Jetpack Compose, Hilt, Retrofit/OkHttp, DataStore. Java 25, minSdk 29, compileSdk 37.1.

## Server URL

Set on the login screen (or Settings). Default `http://10.0.2.2:8090` is the emulator's alias for
the host; on a phone use the deployed URL or the Tailscale address. Debug builds allow plain HTTP.

## Samsung Health SDK

Not checked in. Download Samsung Health Data SDK v1.1.0 and put the `.aar` in `app/libs/` (Phase 3).

## Releases

Every push to `main` runs `.github/workflows/release.yml`: it builds a signed release APK, publishes
it as GitHub release `v0.1.<run>`, and rewrites the Download link above. Release builds need HTTPS
(only debug builds allow plain HTTP).

The signing key lives in repository secrets. Create it once and keep a backup: losing it means
the next release can't install over the old one.

```sh
keytool -genkeypair -v -keystore culinary-fit.jks -alias culinary-fit -keyalg RSA -keysize 4096 -validity 10000
base64 -i culinary-fit.jks | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD   # then KEY_ALIAS (culinary-fit) and KEY_PASSWORD
```
