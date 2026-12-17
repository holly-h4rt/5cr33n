# AGENTS.md

## Project

5cr33n is a privacy-first Android browser: Kotlin, Jetpack Compose, WebView, Room,
DataStore. Package `com.screen.browser`. `minSdk 26`, `targetSdk 37`,
`compileSdk 37.2`, `arm64-v8a` and `x86_64` (ChromeOS).

## Build and test

```bash
./gradlew assembleDebug          # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # JVM tests (URL, tracker, HTTPS, grade)
./gradlew lintDebug              # must stay at 0 issues
./gradlew connectedDebugAndroidTest  # needs a device/emulator
```

In this workspace the toolchain is `/workspace/jdk17` and `/workspace/android-sdk`.
Export `JAVA_HOME` and `ANDROID_HOME` before Gradle, and keep `local.properties`
untracked.

## Architecture

- `browser/TabManager` owns tab lifecycle and persistence. WebViews are created lazily
  by `BrowserTab.view` and are hosted by `ui/ScreenAppRoot` through `AndroidView`.
- `BrowserTab` must not name a property `settings`: it shadows `WebView.settings`
  inside `apply` blocks. Use `settingsRepository`.
- `BrowserWebViewClient` blocks third-party tracker requests and upgrades HTTP to HTTPS.
  `shouldInterceptRequest` runs off the main thread: never call WebView methods there.
  Read the page URL from `tab.currentUrl`, and post UI state updates to the main thread.
- `privacy/TrackerBlocker` matches registrable domains and only blocks third-party
  requests. The list is `app/src/main/assets/blocklist.txt`.
- Fire flow: navigate Home first, wait 150 ms so Compose detaches WebViews, then destroy
  tabs and clear storage in `privacy/FireController`.

## Conventions

- App labels and content descriptions used by tests live in `res/values/strings.xml`;
  short Compose chrome labels are inline.
- Colors and type live in `ui/theme`. Use `ScreenTheme` in Compose tests.
- Do not add telemetry, analytics, or remote config. The app must work offline except for
  pages the user visits.
