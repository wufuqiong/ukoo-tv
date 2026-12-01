# Native TV UI — 0.4.0

Owner requested completion of the TV UI before combined real-device testing. Baseline e07fee9. This iteration replaces the browser-first home with a native Java view hierarchy, not a web skin.

## Screen flow
- Native top navigation (Home, Categories, Search, Favorites, Account, Settings), dark TV theme, large D-pad targets and high-contrast focus.
- Home: recent opened titles + popular TV catalogue, real posters and titles, paged results. Categories: six categories, native cards and pagination. Empty/error state and official web fallback.
- Native detail: poster, title, provider summary, Play / official episodes, local favorite. No invented plot, metadata, episode data or playback rights.
- Search: native input and results over locally loaded catalogue and local lists; full-site results use the official search page, since no verified public search API is available. This is not a native full-site search.
- Favorites and recently opened are local and bounded (60 each). Recent is a clicked title, not playback history or progress. Clear recent explicitly. No data uploaded.
- Account: explicit QR action and official account center, login settings. Official QR UI remains provider-dependent; prior bounded activation retained.
- Settings: login settings, diagnostics, official site fallback.
- Web playback only when selected. Four compact controls: return to native, playback actions, pointer, more. Standard video pause/play/seek commands are attempted only on v.youku.com when user requests them; official controls handle episodes, quality, subtitles, fullscreen and entitlement. Return destroys WebView and retains native page/focus (cookies flushed). No promise of native episode selection, actual resume, or control of iframe-based media.
- UI source in NativeTvView.java, catalog in CatalogSource/TitleItem/CatalogPolicy, local lists in TvLibrary. No new runtime dependencies or permissions. Keep min SDK 28, same applicationId and signing.

## Data and security
Catalogue uses the public category data format from upstream web/tv-web/js/youku/home.js, anonymous HTTPS without cookies/credential headers, identity spoofing or redirects. Endpoint may be unavailable; show failure + retry + official website fallback, not fake content. Catalogue links limited to canonical official v.youku.com v_show/v_nextstage IDs; strip unrelated query/fragment, retain only public series ID. Posters HTTPS only from scoped CDN domains, no redirect, bounded download/decoding and cache. No native requests for authentication or video streams; preserve TLS, WebView navigation policy, media permission, backup exclusions. No upstream remote scripts/services.

## Combined acceptance (deferred by owner)
Build and lint on Mac mini; install with same debug signature; confirm all native screens, focus at 1080p/4K, no clipping, loading/empty/error/retry, pagination, poster loading, search input/official results, detail and local lists, Back/focus restoration, returning from playback stops sound, video controls and official episodes/quality. Then repeat T01–T12 including actual QR login, session retention and authorized VIP playback. Verify old Android 9 WebView 66 and invalid certificate refusal. Do not test on emulator. Prior 0.2.0 device PASS does not prove 0.4.0 works.

## Known limits
Native anonymous directory endpoint and image URLs are based on upstream source, not confirmed current on-device. Native full-site search, native episode data, verified playback progress and auto-resume are not implemented; official page remains fallback. Account QR and VIP remain unverified. Source tests added, not executed by this commit; full Gradle and real-device testing still pending. Do not mark complete acceptance before owner retest.

## UI interaction refinements
- Retain the list view, page and scroll position behind the native detail screen; restore the original poster focus on Back. When removing a favorite from its list, refresh that list. Returning from official playback stops and destroys the WebView and restores the selected native action.
- Category shortcut row on home, focus retained on the selected category, and pagination keeps its loading button until the new page arrives. Old queued catalogue and image work is dropped when switching screens; in-flight operations remain timeout-bounded and generation-guarded.
- Fixed the JavaScript success status comparison; removed the obsolete browser-first menu methods. No test results are claimed for this iteration.

## Native search and episode navigation adapter
A full-site search opens the official search website in the existing visible WebView. On the expected so.youku.com/search_video path, a bounded, cancellable ES5 adapter reads visible public title/poster/play-page links and returns them to the native search grid if available. No cookies, account data or hidden iframe data are read. If results cannot be recognized, the official page stays open; no fabricated results. The playback menu also offers an official episode list from visible, recognizable episode anchors on v.youku.com, validated to canonical playback links. If the current player uses buttons or another structure, the official episode controls remain available. These are best-effort website adapters, not stable APIs; live availability and completeness remain unverified. Existing earlier descriptions of search/episode limitations should be read with this update. Native progress/resume still not implemented.

## 0.5.0 — player overlay, local resume, home shelves
- Native bottom player controls are available in web mode and official fullscreen (Up/Down/OK to open; Back to hide, Back again to exit fullscreen). The official page is still the media engine. Episode list uses existing official public link adapter; official quality/subtitles remain with the provider. No custom DRM, stream extraction or player replacement.
- Local bookmarks are keyed to the exact canonical v_show episode and a validated duration, bounded to 60. After the owner explicitly confirms the current main content via Record progress, the app observes a single unambiguous visible HTML video and periodically saves progress. On navigation, duration change, ambiguous video, end or exit, stop tracking. Short videos, iframe players and other unsupported structures have no local bookmark. Continue watching opens the saved episode; owner must explicitly select Restore progress after official main content has loaded. It requires matching duration and a seekable target. No automatic seek during ads or login. Clear playback progress is separate from clear login. Tracking is best-effort and cannot infer content identity from the webpage alone; owner confirmation is required.
- Home now has Continue watching and four popular category shelves; each uses anonymous catalogue and independent fallback, sequential loading to bound work. Native detail and Favorites display saved progress. Density-independent poster and column sizing extracted to TvLayout. Retain old native focus/scroll restoration. All changes require full build and real-device validation; no interim installation requested.
- Additional pure Java policy tests supplied (ResumePolicyTest). Actual Gradle build and device testing pending.

### Interaction review
Each playback poll now has an independent generation so a previous timeout cannot cancel a newer request. Polling and tracking stop on backgrounding. The official player action releases fullscreen direction/OK keys to the provider; Menu/Info can reopen native controls, or Back exits fullscreen. Native seek is constrained to one identifiable video and the actual seekable range. Detached detail views are no longer retained by playback label callbacks. These are source-level changes; actual overlay layering, focus and official video compatibility need device testing.

### Executed verification for 0.5.0
Independent javac UTF-8 harness compiled three byte-for-byte reconstructed pure-Java sources, with verified Git blob hashes: CatalogPolicy.java `3240e180744f3eafe026b0bff66f4dded0efbc0e`, ResumePolicy.java `d11c959cc7eb05ebfbb96b6676798971219ebb4f`, TvLayout.java `fa83db93be7ab86a17e50037097149fff9dabea4`. All 18 assertions passed (canonical episode identity, invalid origin/URL, valid progress bounds, duration match, time display, 3/6/7-column layout, poster limits). This is not a Gradle/JUnit run or Android UI test. No SDK or Mac mini connectivity in current execution environment. Do not treat the previous 0.2.0 device pass as a 0.5.0 pass.

### Consolidated additional UI checks (NOT RUN)
- Home: each shelf independently loads or shows a usable fallback; navigate to more and return; verify 1080p/4K safe margins and poster focus.
- Player: enter official full screen, open native controls with Up/Down/OK, Back hides; official player action releases direction/OK; Menu/Info or Back recovery. Verify focus across overlay, episode list, permission dialogs and playback return; no orphan sound after leaving.
- Progress: owner confirms main content and starts recording; verify periodic local save, same title and exact episode, stop on navigation/background/media mismatch, clear progress independently. Relaunch and open saved episode; explicit Restore after main content loads; check duration/seekable restrictions, short or iframe media fallback and no automatic seek during ad/login. Verify completed entry is removed; verify no sensitive query values persisted.
- Re-run prior native search/category/QR, session and authorized playback checklist. Full build, lint and Sony test remain pending until owner requests consolidated acceptance.

## 0.6.0 player refinement
Two-row native overlay, episode grid (provider order, current episode focus), fixed playback rate options and next episode. Quality/subtitles still use the official controls rather than guessed DOM labels. Native next requires unique numbered official anchors, exact current episode and consecutive number. Optional one-shot auto-next requires explicitly confirmed main-content tracking and a second owner confirmation; only triggers on actual ended and matching duration/episode, cancels on navigation, background, mismatch or stopping tracking. It opens the official page, never forces autoplay or bypasses provider rights. Re-enable per episode. No native quality API or guarantee that live provider links are recognizable. Full build/device checks pending.

### Catalogue performance and UI consistency (0.6.0)
- 18-page, five-minute in-memory anonymous metadata cache; poster cache uses existing 12 MiB decoded LRU plus 32 MiB disposable on-disk public image cache, seven-day expiry, three MiB entry cap. No authentication material or streams stored. Posters load only in or near the viewport; offscreen image references released; failed poster retries are rate-limited. Native category grid capped at 120 titles per visit, with bounded paging and retry. Catalog source remains anonymous and live compatibility is unverified.
- Removed duplicate section headings, detail-page Back button (remote Back), redundant player hide button and explanatory UI text. Detail actions simplified. Episode grid uses wide dialog and current selection. No actual 1080p/4K rendering has been verified.

### Executed verification (0.6.0)
Independent javac harness executed 21 assertions for next episode ordering/duplicate/missing/current URL rejection, rate bounds, poster cache round trip, replacement, oversized entry rejection, expiry and eviction limits. Five tested sources match Git blobs: CatalogPolicy `3240e180744f3eafe026b0bff66f4dded0efbc0e`, ResumePolicy `d11c959cc7eb05ebfbb96b6676798971219ebb4f`, EpisodeOrder `ac36ce2b4ec1a2601b62484172459155b560151f`, PlaybackRate `1d2851f1b61d67a0decf6d08f04ea6b2677c5621`, PosterDiskCache `c831f3dd8000238c38a16175704960345d0e3767`. All passed. Added JUnit cache tests for later Gradle execution. Source review also fixes repeated retry error blocks, traps D-pad focus inside the visible player panel and clears stale playback state/tracking on poll timeout. No Android SDK available in current environment; build, lint, all native rendering/focus tests and real-device login/playback remain NOT RUN. No actual memory/latency benchmark has been run.

## Final source review (0.6.1)
See [final-review.md](final-review.md), the authoritative current version, review findings, verification and outstanding device gates. Source-level fixes supersede older implementation notes; no claim of device or full Android build success. One consolidated test on Sony Android 9 remains next.

## 0.6.2 device feedback iteration
See [device-fixes-0.6.2.md](device-fixes-0.6.2.md) for the current source fixes and targeted real-device verification. Native directory is provider-blocked in the 0.6.1 test; use explicit normal official browsing/import fallback. Video fit, diagnostics and manual drag remain pending real-device verification.

## 0.7.0 foundation recovery
See [upstream-parity-review.md](upstream-parity-review.md). Native basic playback control no longer depends on bookmark eligibility; upstream official control selectors, theater layout and explicit 360 metadata search restored with security boundaries. Real directory and login remain blocked; do not request full device acceptance.
