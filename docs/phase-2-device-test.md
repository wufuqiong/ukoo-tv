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
 
## Sony retest checklist

Free playback and basic controls passed on Sony Android 9. The owner deferred the detailed cases below until the TV UI update. Repeat the basic checks on the updated build before testing the account and entitled playback. See the [test report](test-report.md).
1. Install, launch from TV launcher, inspect WebView version and device info via Diagnostics. Ensure the website is authentic and no certificate errors. Verify Back, retry, cursor and fullscreen.
2. Open an official free video before sign-in. Check sound, pause and resume, seek, fullscreen, and Back. Check the quality menu and record any decoded resolution, media error, or heap values available in Diagnostics.
3. Open Account and use the remote to locate the official QR sign-in flow. The owner scans it with the Youku mobile app if offered. Record a missing entry as blocked. If necessary, try the existing session-only login compatibility mode with the owner's consent.
4. Confirm the official signed-in state. Exit, relaunch, and then reboot to check session retention. Test a title the account and device are entitled to play and record any service restriction separately. With the owner's consent, test local clear-login and re-login.
5. Play for 30–60 minutes; verify recovery after a network interruption, retry, and memory snapshots. Distinguish Java heap from total process memory. Optionally run adb shell dumpsys meminfo com.ukoo.tv while app is running; avoid sharing account info, URLs or logs containing secrets.
6. Record TV model, Android version, WebView version, login result, free playback, authorized VIP playback, actual resolution/audio, fullscreen, seek, session after reboot, issues. If WebView fails, decide whether a separately reviewed X5 compatibility experiment is worthwhile.

## Verification boundary

The Mac mini build and Gradle tests passed. Official QR sign-in is blocked in the current TV UI. Session retention and entitled VIP playback remain unverified. The owner will run detailed checks on the updated TV UI.

## Earlier independent verification
The NavigationPolicy.java source was reconstructed byte-for-byte and checked against Git blob 3d7e74c358208aeba017658406d44ed91ef75533. Compiled with local javac and exercised 30 assertions matching the Phase 1 URL and Phase 2 protected-media policy cases: all passed. This independent Java harness predates the Gradle build and Sony device tests recorded in the [test report](test-report.md).
