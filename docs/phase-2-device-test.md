# Phase 2 — Real device feasibility build (0.2.0)

## Implementation
- Account opens the official Youku user center (https://www.youku.com/ku/usc/index/), with remote pointer mode. Select the site's login and QR option if presented. Do not copy QR codes, credentials or tokens into the app. Official instructions: https://csc.youku.com/feedback-web/helph5/index.html?loreid=1761&style=1.
- Persistent first-party WebView cookies flushed after official page completion and app backgrounding. Clear-login action under Settings destroys browser, clears cookies/cache/site storage and recreates browser. Server-side logout and session expiry remain site-controlled. Use Android Settings > Apps > Ukoo TV > Clear data for a stronger reset.
- Optional, explicitly enabled third-party cookie compatibility mode for the current process only; default off, reset clears it. No allowlist expansion for top-level domains. Cross-origin iframe flows remain controlled by WebView and site. If official login requires a different top-level host or popup, record the blocker (do not share full login URL or QR).
- Official player handles seek, quality, playback, subtitles and membership. Remote cursor or native navigation operates site controls. Standard WebView fullscreen supports Back exit.
- Android protected-media permission only on v.youku.com playback page and requesting origin, with explicit user confirmation; all other or combined permissions denied. Standard DRM licensing and service authorization unchanged. No playback guarantee.
- Diagnostics displays WebView version, API, display size, Java heap, sanitized error category and read-only HTML video state on official player page. No stream URL, account, cookie, QR, license or webpage content collected. If player is inside an iframe, status may be unavailable. Video resolution is decoded frame size, not display size.
- Retry and renderer process recovery; no original X5 core, external update, general native bridge, or local network server.

## Build once for Phase 1 + 2
From repository root: cd android/x5 && bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug
APK: android/x5/ukoo/build/outputs/apk/debug/ukoo-debug.apk (relative to repository root). Install with adb install -r. Keep same debug signing key across upgrades. See phase-1-build.md.
 
## Sony checklist (all pending real device)
1. Install, launch from TV launcher, inspect WebView version and device info via Diagnostics. Ensure the website is authentic and no certificate errors. Verify Back, retry, cursor and fullscreen.
2. Open Account, select official login/QR, scan using Youku mobile app if offered. If it fails, optionally enable Settings > Login compatibility mode and retry; don't change device identity. Record sanitized failure.
3. Confirm official account page shows the intended account and entitlements. Exit, relaunch, then reboot and confirm session persistence. Test local clear-login (and official logout if available).
4. Play an official free video. Verify sound, pause/resume, seek, fullscreen, quality menu, Back. Exit fullscreen then open Diagnostics to observe resolution, media error and heap. Repeat for a video the account is entitled to play on this device. If the site denies ordinary VIP playback, stop and report the service restriction; do not bypass it.
5. Play for 30–60 minutes; verify recovery after a network interruption, retry, and memory snapshots. Distinguish Java heap from total process memory. Optionally run adb shell dumpsys meminfo com.ukoo.tv while app is running; avoid sharing account info, URLs or logs containing secrets.
6. Record TV model, Android version, WebView version, login result, free playback, authorized VIP playback, actual resolution/audio, fullscreen, seek, session after reboot, issues. If WebView fails, decide whether a separately reviewed X5 compatibility experiment is worthwhile.

## Verification boundary
Implementation and policy tests provided; complete Gradle build, Android runtime and real login/playback not yet verified. No emulator required. The phase is development-ready for combined testing, not accepted on device until the checklist passes.

## Executed verification
The NavigationPolicy.java source was reconstructed byte-for-byte and checked against Git blob 3d7e74c358208aeba017658406d44ed91ef75533. Compiled with local javac and exercised 30 assertions matching the Phase 1 URL and Phase 2 protected-media policy cases: all passed. This is an independent Java harness, not a Gradle/JUnit or Android runtime execution. The environment has no Android SDK and cannot clone GitHub over the network; the full APK build and device tests remain pending.
