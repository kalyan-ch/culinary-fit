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

Set at build time from `app/config`, like Spring profiles: debug builds use
`application.properties` (`http://10.0.2.2:8090`, the emulator's alias for this machine); release
builds layer `application-prod.properties` on top, whose `server.url=${SERVER_URL}` CI fills from the
`SERVER_URL` repository variable (Settings → Secrets and variables → Actions → Variables; the
Railway backend's URL, not a secret since it ships inside the APK). A local release build needs `SERVER_URL` set
too. The login screen and Settings can still override the URL; debug builds allow plain HTTP.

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
gh secret set KEYSTORE_PASSWORD   # then KEY_ALIAS (culinary-fit), KEY_PASSWORD
```
