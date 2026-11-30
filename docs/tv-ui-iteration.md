# TV UI iteration 0.3.0 — scope and retest

Baseline: 7c3bed80e0c3f6ed6253f9b90ba51211586786e8. The previous 0.2.0 APK was built and installed on Sony Android 9 (WebView 66), and official free playback passed. Android 8 remains unsupported by minSdk 28. T05 was blocked because the owner could not locate QR sign-in. This iteration is a small native TV navigation shell, not a native catalogue or player replacement.

## Changes
- Equal-width large focus-highlighted native navigation: Home, Categories, Search, Account / QR, More. Diagnostics, reload, pointer and settings are in More; normal loaded status is hidden to reduce chrome. Back from pointer or browser restores last selected native navigation button.
- Categories open public Youku list pages, e.g. https://www.youku.com/channel/webtv/list and https://www.youku.com/channel/webtv/list?filter=type_%E7%BB%BC%E8%89%BA. Search uses encoded public so.youku.com/search_video/q_ path. These are public web routes, not documented API contracts. Check all categories and search on device; site may redirect or present a challenge, in which case use Home and official navigation.
- Account / QR > Scan to sign in opens the official account page. After page load, a bounded retry activates a visible explicit login label or known upstream avatar selector only when labeled login. If the official modal is visible already, no click. The script runs only on the exact official account page and returns a fixed status; it does not read or copy QR, credentials, cookies or iframe contents. This is best-effort activation, not a verified QR provider or proof of login. Choose official QR tab manually if offered. If no matching entry, use pointer; retry via Account / QR or More > Retry. More > Zoom in/out enlarges the actual official page without extracting the QR. On navigation away or errors, cancel pending attempts.
- Same system WebView, application ID, security controls, DRM, backup exclusions and SDK. No new runtime dependencies or permissions, no X5, no identity change. Fullscreen playback still official.
- Version 0.3.0 (code 3). Keep existing debug signature to upgrade without resetting session.

## Retest
Use the Mac mini environment and commands in next-step.md. Build, unit test, lint, inspect APK, then install over 0.2.0 with same signature. No emulator.
- Repeat T01–T04: home, remote focus, Back, free video, fullscreen/seek/audio. Verify all native navigation buttons on actual 1080p/4K display, visibility of selected focus, return from pointer and dialogs; exercise search keyboard and categories.
- T05: Account / QR -> Scan to sign in. Confirm a visible official QR tab/code (not just a dialog); use More > Zoom as needed, owner scans using official app. Retry when expired using Account / QR again. If site does not offer QR or blocks browser, report precisely as BLOCKED without capturing QR or secret URLs. Verify account state in official account page; do not infer from script result.
- T06–T12 per existing matrix. For T07 use account/device-authorized content only. Verify optional login compatibility remains opt-in and resets on process restart.
- Verify navigation away during QR attempt, renderer failure/retry, reset and Back do not run stale script or trap focus. Check TLS and backup restrictions unchanged.
- Record actual 0.3.0 build/device results separately in test-report.md. Prior 0.2.0 PASS is not a 0.3.0 PASS. Full QR and VIP functionality pending real device verification. Native poster grid, resume/favorites and further playback controls deferred until this iteration is accepted.

## Verification boundary
Source changes and unit tests supplied; full Android build and Sony retest must run on configured Mac mini. Do not claim real-device QR sign-in or VIP playback until owner confirms.

## Executed source-level checks
- Independently reconstructed `NavigationPolicy.java` (`3d7e74c358208aeba017658406d44ed91ef75533`), `TvRoutes.java` (`813fd81076b5719646972d2102cb2c2e6f48ad4b`) and `OfficialLogin.java` (`f60ab8050694638e23c5bed0fb2e141ea21c46e9`) and matched the Git blob hashes. Compiled using javac with UTF-8 and ran 23 assertions covering category/search, URL scope and login status parsing; all passed.
- Extracted the exact compiled login script as UTF-8; Node.js syntax check and 8 mock DOM scenarios passed (visible login label, existing modal, non-login/hidden element, labeled avatar, foreign host, wrong path, HTTP). Mock DOM is not the actual Youku page or Sony Chromium 66.
- Follow-up source review adds per-request cancellation, a 15-second overall timeout, and cancellation on Back. The Android activity itself was not compiled or executed here. Full Gradle, lint, APK and device retest remain pending on the Mac mini. No emulator or real-account access was attempted.
