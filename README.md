# Culinary Fit

Personal Android app: calories eaten vs. burned, weight and workouts, backed by the Culinary Code API.
Build plan: the "Weight-loss fitness app: Android build plan" doc.

## Download

<!-- latest-release -->
**[Download culinary-fit v0.2.2 (APK)](https://github.com/kalyan-ch/culinary-fit/releases/download/v0.2.2/culinary-fit-v0.2.2.apk)** · [all releases](https://github.com/kalyan-ch/culinary-fit/releases)
<!-- /latest-release -->

## Build

```sh
./gradlew assembleDebug
```

Kotlin + Jetpack Compose, Hilt, Retrofit/OkHttp, DataStore. Java 25, minSdk 29, compileSdk 37.1.

Fonts: Abhaya Libre Regular (headings) and Lora (text), bundled under the SIL OFL (`licenses/`).

## Server URL

Set at build time from `app/config`, like Spring profiles: debug builds use
`application.properties` (`http://10.0.2.2:8090`, the emulator's alias for this machine); release
builds layer `application-prod.properties` on top (the Railway backend,
`https://culinary-code-production.up.railway.app`). The login screen and Settings can still override
the URL; debug builds allow plain HTTP.

## Samsung Health SDK

Not checked in. Download Samsung Health Data SDK v1.1.0 and put its `.aar` in `app/libs/`. Builds that
have it compile `app/src/samsung` and offer Samsung Health under Settings › Health data; builds
without it, including the CI releases, offer Health Connect only.

The app isn't registered with Samsung, so turn on developer mode on the phone: Samsung Health ›
Settings › About Samsung Health, tap the version about 10 times, then open Developer mode (Samsung
Health Data SDK) and turn on Developer Mode for Data Read. The SDK doesn't run on emulators.

## Releases

Every push to `main` runs `.github/workflows/release.yml`: it builds a signed release APK, publishes
it as GitHub release `v0.2.<n>`, and rewrites the Download link above. Release builds need HTTPS
(only debug builds allow plain HTTP).

The signing key lives in repository secrets. Create it once and keep a backup: losing it means
the next release can't install over the old one.

```sh
keytool -genkeypair -v -keystore culinary-fit.jks -alias culinary-fit -keyalg RSA -keysize 4096 -validity 10000
base64 -i culinary-fit.jks | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD   # then KEY_ALIAS (culinary-fit), KEY_PASSWORD
```
