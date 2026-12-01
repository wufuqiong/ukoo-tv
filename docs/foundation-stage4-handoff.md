# 0.7.2 — Stage 3 feedback / playback-first developer verification

## Actual Stage 3 evidence

Read [foundation-stage3-results.md](foundation-stage3-results.md) first. Baseline 5d563895f7de28feaa2b3a22618300cb60d97817. Preserve Codex commits a338e7c/e2d1cf7 and the historical results. 0.7.1 built, 27 JUnit passed, lint 0 errors; public free documentary clip played with an audio player started. Real system root 1920x1080, WebView 1920x952, reported viewport 960x1746 CSS px. Actual displayable height approximately 476 CSS px. Initial video 960x540 at top 88 cropped. Codex's measured-container manual fit produced 846x476 at top 0 with full frame/subtitles observed. Official web fullscreen and basic media panel not verified. Restore returned size but not original scroll. Actual listening, native fullscreen and seek/pause effect NOT RUN.

360 sample twice returned HTTP 200, 8 rows, all without youku key. Native catalogue remains historical 403. Official homepage and movie channel each had zero direct video-domain HTTPS links (76 and 74 hrefs respectively); collection returned zero. Official search challenge, official login entry not confirmed. These findings do not prove that every possible query or channel lacks links; they do show current data sources cannot serve as reliable product foundations.

## Code changes, version 0.7.2 / 11

- f620a1e: keep measured geometry fix from Codex; automatic fit only during explicit video navigation / canonical playback or user opens playback controls. Require unique decoded visible top-level HTML video, playing and ready for automatic adjustment. Use measured container rather than claimed CSS height; do not alter already fitting video. Do not interact with verification. Controls no longer incorrectly require v.youku.com for basic media actions: actual HTTPS approved official hostname/path bound at JS execution, unique visible media required for playback, seek, rate and official selectors. Existing resume/episode/DRM identity and permissions unchanged. Generic play returns requested rather than proof of actual play. Physical media keys invoke basic commands. App-owned immersive layout hides app toolbar and fills WebView independent of #webfullscreen-icon; actual official web fullscreen and native fullscreen remain separate explicit options.
- f21e3de: bounded 30 automatic fit attempts per page/layout, one in-flight, cancel on challenge, navigation, pause, failure, restore and native fullscreen; explicit immersive entry refits after layout including paused media. Restore inline styles and saved scroll position. User-entered known official direct link can be named and saved explicitly to local library (no claim of service playability); native search/details/favorites can now be exercised with actual owner/developer-known public title. Remove experimental 360 action from production search UI; keep diagnostic script and parser, do not repeatedly call network. No default catalogue or 360 requests. Existing collection remains optional when real direct links exist.
- 217391a: refit after exiting immersive layout; test actual Java JS expressions in tools/test-playback-dom.js (21 synthetic DOM assertions executed here and passed). Added BasicPlaybackAdapterTest for exact origin, measured viewport, separation from protected media/resume policy. No added runtime dependencies or Android permissions, same package/signing/SDK. No X5 integration. Actual 0.7.2 build/device NOT RUN here.
- Known limits: auto-fit makes one successful attempt per playback/layout and may require manual action for site reflow/quality changes, late starts, cross-origin/independent player, or unsupported geometry. "fit attempted" diagnostic is not visual proof. App immersive layout enlarges web area; it is not provider-native fullscreen and cannot guarantee hiding all site chrome. Browser play request can be rejected by provider/autoplay. No login or entitlement change. Known direct link library is manual, not restored category catalogue or full-site search.

## Developer tasks for Codex (not owner acceptance)

Use existing Mac mini, current main, JDK17/SDK34 and current signing per AGENTS.md. Keep historical device data; do not install X5 or change TV firmware or system WebView. From root:

```sh
git status --short
git fetch origin
git merge --ff-only origin/main
git rev-parse HEAD
node tools/test-public-links.js
node tools/test-playback-dom.js
python3 tools/check-foundations.py --self-test
cd android/x5
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --rerun-tasks --stacktrace --console=plain
```

Use /opt/homebrew/bin/node if necessary. Do not repeat --search or --catalog network probes: existing results already identify absent key and denied directory. Verify final APK signature, SHA-256, package, version 0.7.2/11, merged manifest, permissions, TLS/backup and absence of TBS / legacy components. Fix concrete build and offline test failures and rerun. Do not mark old 0.7.1 tests as new results.

After build/security gates and device-owner permission, install only production candidate with existing debug signature, preserve data. Focus on same known free clip used in Stage 3, not another broad UI test. Codex may use the already-known public title/address locally; no need to collect raw URL/credentials in report. If no valid authorized public clip available, mark playback blocked. Stop on provider challenge or denial.

| ID | Task | Evidence / PASS criterion |
|---|---|---|
| G01 | Launch and source isolation | UI starts; no old directory/360 auto call; no TBS. |
| G02 | Save real known public title | Input known official URL and user-supplied actual title, save to local library. Check invalid URL/name rejection, duplicate merge, persistence across relaunch, local title search and details. Play via saved title, do not create fake film. Keep user data, remove test record only with permission. |
| G03 | Default measured fit | Same free clip; select official play if necessary. No manual fit. Capture numeric decoded/viewport/box/root dimensions and screenshot of complete frame. Compare with Stage 3. Verify no unintended scroll/fit on ordinary browse or challenge. If auto fit timed out or crop remains, record measured result before manual fit. |
| G04 | Basic controls | On actual playback page, open native 播放控制; panel must show pause/±10s. Record visible timeline before/after pause (stops), resume (advances), forward/back (observed delta within seekable range), short clip status and media-key handling. Do not count menu presence/click as effect. Record sanitized page category (canonical player vs other official host), unique video count; avoid full URL. |
| G05 | Immersive vs actual fullscreen | Tap 沉浸播放; app toolbar hidden, web container fills root, fit complete frame with actual dimensions. Verify OK/direction panel, Back exits to normal layout and refits, including paused state. Separately try actual official fullscreen only if available; label native custom-view and official web fullscreen distinctly. Do not claim one mode as another. |
| G06 | Restore/manual fit | Restore original style/scroll, no automatic refit until new explicit action/layout/page as defined. Compare manual fit and restore. Test returning to native, background and rapid page changes; no late mutations or background playback. |
| G07 | Quality/audio | Record actual decoded dimensions and official quality list when offered. Listen only if Codex can observe audio; audio service state alone not listening proof. |
| G08 | Service dependencies | Directory/search/login remain blocked as above; no repeated challenge, no X5. Login/session/VIP NOT RUN unless owner explicitly requests a later authorized official login test. No broader acceptance. |

If G03/G04/G05 fail, prioritize fixing measured native/JS behavior, with fixture regression where possible. Use only visible official control/HTML media APIs, no hidden content, private APIs, session extraction or access circumvention. If no official login can be confirmed or lawful authorized catalogue source established, keep the corresponding feature blocked and discuss scope honestly.

Write docs/foundation-stage4-results.md with actual source SHA, build/test counts, APK hash, device version, individual G01–G08 statuses PASS/FAIL/BLOCKED/NOT RUN and evidence. Append summary to test-report.md. Preserve privacy, existing user data and historical reports. Submit fixes and report to main (normal fast-forward, no force). No owner-led whole-product testing until P0 service and playback foundations are demonstrably usable.
