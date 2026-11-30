# Ukoo TV — Final source review (0.6.1)

## Scope and decision

Reviewed main at 30e2c7b9e7741f4e5a5958c5b6e04a7d0158fcb9. Fixes in 9384e4ae4347bf589fa014ac174594df939a15f1 and f5793fb699084883cacd93e19b36da417bb7b1d2. Review covers shipped :ukoo Java sources, TV navigation, catalog and poster pipeline, playback/bookmarks/episode and account adapters, manifest/backup/network config, build configuration, and handoff documents. Legacy utao :app and web code are reference only, not part of this application build; this is not a security audit of every upstream file or the Youku service. Owner requested source/UI work first and one consolidated physical-device test, not incremental installs.

Version 0.6.1 (code 7), same application ID and minSdk 28, Android 9+; system WebView remains. No new dependency, permission, entitlement change, identity spoofing, certificate override or remote executable asset. Fixes focus on correctness rather than new feature expansion.

## Findings and disposition

| ID | Priority | Finding at baseline | Remediation / remaining verification |
|---|---|---|---|
| R01 | P1 | MainActivity allowed callbacks/JS operations on same WebView after navigation; old completion could trigger actions on another episode. | Invalidate generations before explicit navigation, require loaded nonfailed page, guard JS by exact canonical episode path and HTTPS origin at execution, recheck dialog and callback identity. Test rapid navigation/reload and same-document transitions. |
| R02 | P1 | Episode extraction scanned broad page links; next/auto-next could pick an unrelated numbered title. | Restrict to one identifiable current-episode container and numbered links; require unique current and consecutive successor; canonicalize public links. No identifiable group means official fallback. Actual DOM compatibility not verified. |
| R03 | P1 | Bookmark title metadata could become stale if the official website navigated elsewhere. | Explicit selected URL or shared public series ID required before recording; explicit native episode selection updates the expected URL. If provider strips series information and relationship is unclear, stop recording. |
| R04 | P1 | Search was two-step and allowed results from a different search path; search intent was armed after load. | Main search submits official search directly, intent armed before navigation, check decoded expected path and request generation before returning result. Preserve official page fallback. |
| R05 | P1 | WebView.onPause alone cannot guarantee media stops in background; old WebChromeClient could report fullscreen or permission after teardown. | Return to native and destroy player when activity stops; cancel pending login/search/media and playback work on pause; associate callbacks with owning WebView. This intentionally ends playback on Home/app switch, preserving saved local bookmark. |
| R06 | P1 | Overlay focus could escape into underlying WebView; pending episode actions could outlive overlay. | Explicit directional-key focus search scoped to player panel; invalidate episode request on hide/navigation; dismiss stale picker. Physical D-pad, dialog and focus tests still required. |
| R07 | P1 | DiscardOldestPolicy silently dropped queued work without callback; pending posters could remain stuck. | Explicit rejection returns failure callback; queued tasks only cleared at screen generation change. Reject oversized/invalid decoded poster and evict corrupted disk entry. Read timeout plus elapsed read limit. This is not a hard absolute network deadline. |
| R08 | P2 | Poster viewport compared different coordinate systems. | Compare global visible rects; only visible posters requested; release offscreen refs. No speculative prefetch. |
| R09 | P2 | Continue-watching/recent sections could remain stale until reselecting tab. | Compare history signature and refresh relevant native screen when leaving detail/returning. Detail focus preserved normally; if history changed and rebuild is needed, restore tab focus (known trade-off; scroll restoration for rebuilt home/favorites pending UX test). |
| R10 | P2 | Login reset message unclear about local lists and full site data cleanup. | Distinguish cookie/cache/site storage reset from favorites/bookmarks, advise OS clear-app-data if thorough reset needed. Server logout/service worker and actual cookie persistence must be tested. |
| R11 | P2 | Public navigation adapter returned unsanitized URL query to Java. | JS emits canonical public video paths and optional validated series ID, drops other query/fragment; native canonicalization remains. No raw QR/session capture. |
| R12 | P2 | Handoff documents had mixed versions and misleading historical acceptance statements. | Authoritative current baseline and consolidated gate below; retain historical report instead of replacing prior device results. |

Priorities: P1 = important functional/security/lifecycle risk before device testing; P2 = interaction, robustness or documentation. No claim that P0 compilation blockers are absent: Android compilation has not been run.

## Verification executed here

Local JDK and Node were available; Android SDK/Gradle were absent and direct GitHub clone failed DNS resolution. Connector retrieved and committed source; no Mac mini or physical TV connection was available.

- Independent javac UTF-8 smoke harness: 15 new assertions (exact page command binding, forbidden origin, title/series identity, cache remove and rewrite). Re-ran 21 prior episode/rate/cache assertions. All 36 passed.
- Node syntax and execution: 6 cases on generated exact-page guard (matching page/default or HTTPS port, changed episode, HTTP, foreign origin, unexpected port), all passed.
- Local tested Java source hashes matched Git blobs: CatalogPolicy 3240e180744f3eafe026b0bff66f4dded0efbc0e; ResumePolicy d11c959cc7eb05ebfbb96b6676798971219ebb4f; EpisodeOrder ac36ce2b4ec1a2601b62484172459155b560151f; PlaybackRate 1d2851f1b61d67a0decf6d08f04ea6b2677c5621; PosterDiskCache a4611dd4f519fd7358e0ee8a643584b19e0b1f59; PlayerPageGuard 9f14d2d28e5717faa4f2ddc3255b245a7c2836cb. NavigationPolicy, TvRoutes, OfficialLogin and TvLayout also compiled (hashes matched baseline). New PlayerPageGuardTest and cache removal regression added for Gradle.
- NOT RUN: full Gradle/JUnit, lint, Android UI compilation/runtime, actual provider search/episode DOM fixture and live website compatibility, APK signature/merged manifest inspection for 0.6.1, real-device memory/performance, QR login, session persistence, VIP playback. Prior 0.2.0 Android 9 free-playback pass is historical only.

## Unresolved product / integration risks

1. Official QR entry and old WebView (Chromium 66) support are not guaranteed. Official login may require a different approved origin or popup. Do not widen allowlists or bypass TLS as a workaround.
2. Anonymous directory endpoint and public search/episode adapters depend on undocumented website shape. The app can fall back to the official site, but current on-device data availability and completeness are unknown. Native full-site search and native episode grid are best-effort, not complete provider APIs. Strict group detection may deliberately yield no native list.
3. Standard WebView playback requires actual service authorization. Normal VIP entitlement, DRM, quality selection and decoded resolution are unverified; quality and subtitles use official UI. No native quality API. One-shot next and confirmed bookmarks are intentionally not unattended full-series autoplay or auto-seek. Browser HTML metadata cannot reliably identify every main-content/ad transition.
4. No pixel-level rendering review from a running Android TV, no measured startup/memory improvements, no instrumentation test on this environment. Focus may still vary by Sony firmware/remote. Native grid uses bounded view hierarchy (not RecyclerView virtualization).
5. Local session reset is best-effort WebView data cleanup, not provider-wide logout or a guarantee of removing every service-worker/storage artifact. OS Clear app data is stronger and destructive. Catalog fallback may be required if official requests reject anonymous clients. Android 8 remains unsupported.
6. No audit of official service or X5 SDK; the verified baseline uses system WebView. Current old WebView security maintenance and provider compatibility are owner/device constraints.

## Final acceptance (all NOT RUN for 0.6.1)

Use the already configured Mac mini and existing debug signing key. From a clean main checkout:
```sh
cd android/x5
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --stacktrace
```
Inspect test totals, lint, APK manifest (only INTERNET; TV launcher; no legacy services; backup/cleartext off), signature and checksum per next-step.md. Fix concrete build/lint blockers and rerun. No emulator. Only install after build and security gates pass.

Then on Sony Android 9:
- T01–T04: launch native home, safe margins, 6 tabs, focus on 1080p/4K, directory and all 6 category results or explicit fallback, error/retry, scroll/cache, official search one action, correct result mapping, detail/favorites/recent and Back; play free video, sound, pause/seek, fullscreen/exit.
- Player regression: overlay D-pad scope, speed and official quality/subtitle entry, episode grid current focus, missing/duplicate/out-of-order episode fallback, next only on explicit action, one-shot next only after confirmed main content ends, cancel on background/navigation/mismatch; switch rapidly between titles and verify no stale callbacks. Home/app switch stops playback.
- History: confirm main content, save, restart, open exact episode, explicitly restore only matching duration and seekable position, reject other title, clear record independently, verify fresh Continue Watching and completed-entry removal.
- T05–T07: owner uses official QR flow, confirms account, session across process restart/reboot, authorized VIP title (record provider denial as blocked; do not circumvent).
- T08–T12: quality/audio, network interruption/retry, 30–60 minute playback and memory snapshots, clear login, opt-in third-party cookie compatibility, invalid TLS rejected. Do not record account info, QR, full auth or media URLs.
- Record each test PASS/FAIL/BLOCKED/NOT RUN against tested commit and APK in docs/test-report.md. Preserve older results. No acceptance claim until these gates complete.

## Recommendation

Source review and targeted fixes complete; ready to hand off for consolidated build, lint and real-device acceptance. Not a released or fully tested build. Address observed build/device bugs before adding any new product features.
