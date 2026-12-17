# 5cr33n

A privacy-first Android browser. Search, browse, and burn the trail.

5cr33n is a complete WebView browser built with Kotlin and Jetpack Compose. It has no
account system, no analytics, and no remote configuration. The tracker blocklist ships
inside the APK, and the fire button wipes everything the app stored.

```
5cr33n — private search · no trackers · no trail
```

## Features

- Private search with DuckDuckGo (default), Brave, or Google. The omnibox decides
  between a URL and a search query.
- Tracker blocking from a bundled list of 350+ ad, analytics, and data-broker domains.
  Only third-party requests are blocked, so sites keep working.
- HTTPS upgrade for insecure navigations, with a per-session insecure fallback that
  requires explicit confirmation when a site has no working TLS endpoint.
- Per-page privacy grade (A–D) with a dashboard listing every blocked host and a
  per-site protection switch.
- Fire button: closes tabs and wipes cookies, WebStorage, cache, form data, HTTP auth
  credentials, and history.
- Up to 12 tabs with thumbnails, persisted across process death.
- Bookmarks and history stored locally in Room, with swipe-to-delete.
- Find in page, desktop mode, file uploads, and external app intents.
- Debug builds include Settings controls for WebView remote debugging and an in-app
  debug log. Logs stay in memory by default; optional file capture stays in app-private
  storage until you share or clear it.
- Dark, light, or system theme. Sora for UI, JetBrains Mono for labels.
- HTTPS upgrades by default, third-party cookies disabled, Safe Browsing enabled.

## Build

Requirements: JDK 17 and Android SDK platform 37.2.

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

The app targets `arm64-v8a` and `x86_64` (ChromeOS), with `minSdk 26`, `targetSdk 37`, and `compileSdk 37.2`.

For a local SDK path, create `local.properties` (ignored by git):

```properties
sdk.dir=/path/to/android-sdk
```

## Architecture

```
app/src/main/java/com/screen/browser/
├── MainActivity.kt          edge-to-edge host, intent + file chooser plumbing
├── BrowserViewModel.kt      screen state, settings, tabs, fire orchestration
├── ScreenApp.kt             Application
├── AppLog.kt                debug logcat, in-memory entries, optional file capture
├── browser/
│   ├── BrowserTab.kt        one WebView + its state
│   ├── BrowserWebViewClient.kt   blocking, HTTPS upgrade, external intents
│   ├── BrowserWebChromeClient.kt progress, titles, file chooser
│   ├── TabManager.kt        tab lifecycle, snapshots, JSON persistence
│   ├── ActivityHolder.kt    weak bridge for WebView file chooser
│   ├── TabSnapshot.kt       immutable UI state per tab
│   └── UrlUtils.kt          URL vs query detection
├── data/
│   ├── SettingsRepository.kt  DataStore-backed settings
│   ├── LibraryRepository.kt   bookmarks and history
│   └── db/                    Room entities, DAOs, database
├── privacy/
│   ├── TrackerBlocker.kt    domain matching, third-party check
│   ├── HttpsUpgrader.kt     upgrade + failure memory
│   ├── PrivacyGrade.kt      A–D grading
│   └── FireController.kt    the burn routine
└── ui/
    ├── HomeScreen.kt        brand, omnibox, favorites
    ├── BrowserScreen.kt     omnibox, grade badge, toolbar, find bar
    ├── TabSwitcherScreen.kt thumbnail grid
    ├── PrivacyDashboardSheet.kt
    ├── SettingsScreen.kt
    ├── DebugLogScreen.kt    in-app debug event viewer
    ├── CrashReportsScreen.kt local crash report viewer
    ├── BookmarksScreen.kt / HistoryScreen.kt
    ├── FireOverlay.kt       burn animation
    ├── ScreenAppRoot.kt     navigation + WebView host
    └── theme/               colors, type, shapes
```

The blocklist lives at `app/src/main/assets/blocklist.txt`, one registrable domain per
line. Subdomains match automatically.

## Privacy model

- No telemetry, remote crash reporting, push, or remote config SDKs.
- The only network traffic is the pages and subresources you navigate to.
- Requests to listed tracker domains are blocked when they are third-party to the page.
  First-party requests are never blocked by the list.
- `http://` navigations are rewritten to `https://` when HTTPS-only is on. If TLS fails,
  the app offers an insecure HTTP fallback and only allows that host over HTTP after the
  user explicitly confirms it. Turning HTTPS-only off disables the upgrade and permits
  plain HTTP.
- Third-party cookies are rejected. Cookies, storage, and cache are cleared by the fire
  button or on exit if that setting is enabled.
- History and bookmarks stay in a local SQLite database and are deleted by the fire
  button (bookmarks are intentionally kept).

5cr33n is not anonymity software. Sites still see your IP address and can fingerprint
the WebView engine. It reduces tracking, it does not make you invisible.

## Tests

Unit tests cover URL detection, tracker matching, HTTPS upgrades, cookie clearing,
privacy grading, tab management, debug logging, and crash report storage:

```bash
./gradlew testDebugUnitTest
```

Instrumented Compose tests cover the home screen and the fire flow. They need a device
or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

## CI

`.github/workflows/android.yml` runs unit tests, lint, and a debug build on every push
and pull request, then uploads the APK as an artifact.

`.github/workflows/release-unsigned.yml` builds an unsigned release APK.

`.github/workflows/release-mock-signed.yml` is a manual workflow that builds a release
APK and signs it with an ephemeral key generated during the run. Use it for local
testing only; it is not suitable for distribution or updates.

## License

MIT. See `LICENSE`.

Bundled fonts: Sora and JetBrains Mono, both under the SIL Open Font License. License
texts are in `licenses/`.
