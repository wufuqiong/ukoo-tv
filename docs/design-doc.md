# Ukoo TV — Design document

## Purpose
An independent Android TV / Google TV application for Sony televisions, derived from VonChange/utao (upstream baseline 99c413ae3e5c5245ac714c32eb5d5c90ab63199b). Preserve upstream GPL-3.0 and attribution. This is an unofficial client, not affiliated with Youku.

Use the official Youku website and its official login/player, with playback limited to entitlements the service grants on the actual device. No device impersonation to obtain additional membership rights, DRM circumvention, token extraction or third-party media sources. A regular VIP account is not a guarantee of television playback.

## Product requirements
- Landscape 10-foot interface with D-pad, OK, and Back. Routine operation requires no companion phone app.
- Make **Scan QR code to sign in** a clearly labeled action in the TV's Account screen, reachable with the remote. Show Youku's official sign-in QR code at a size that can be scanned from a normal viewing distance. The owner scans it with the official Youku mobile app and completes authorization on the phone.
- Dedicated Youku navigation, local history/favorites and resume, search, episode selector and player controls.
- Local-only session storage; no account credentials, cookies, QR codes or viewing history sent to an application-operated server.
- No upstream remote configuration, executable resource updates, LAN remote control, APK auto-updater or unrelated video platforms in the shipped application.
- Sideload debug APK to Sony television; no mandatory emulator test. Real device acceptance is essential.

## Architecture
Phase 1 isolates a minimal TV browser shell using Android system WebView and official website, independent of the original X5 bootstrap and remote UI. This is a deliberate security-first baseline: the inherited application exposes broad native bridges and remote executable resources; those must not be shipped. Keep upstream sources and license for reference, but exclude the old application from the Ukoo TV build. Reuse the useful UI/interaction concepts incrementally, not unsafe bridge code. X5 is a possible later compatibility experiment only after reviewing its SDK and update behavior.

Layers: TV Activity / navigation -> browser adapter (official HTTPS navigation, native focus and fullscreen) -> official website/player. Later add local catalog UI, narrowly typed native repository and playback state. Never expose general native HTTP, evaluation or device control interfaces to remote web content.

## Threat model
Untrusted web pages, compromised network, stale browser engine, remote script updates, arbitrary navigation, sensitive logs and backup leakage. Fail closed on TLS errors. No permissive trust manager, cleartext, file access, native JS bridge, download installer, LAN listeners or remote executable assets. Restrict top-level navigation to verified official HTTPS domains; allow required HTTPS page subresources through standard WebView, not a custom proxy. No credential capture; use native cookie storage and an explicit local session reset. Treat site permissions and popups conservatively. Do not suppress official membership notices. System WebView security updates are a prerequisite.

## Phases
1. Independent safe build: standalone package, TV launcher, official-site entry, D-pad and fullscreen baseline, session reset, no legacy runtime services; portable Gradle build, static policy tests and APK build instructions. Build and Sony install/launch are separate gates.
2. On-device feasibility: official login including QR, persistence after restart, authorized free/VIP playback, sound, fullscreen, resolution, seek, back, memory. Test X5 only if necessary and safe; if site refuses access, report it rather than bypass restrictions.
3. TV UI: dedicated home/categories/search/account, focus restoration and loading/error states. Prefer documented/authorized endpoints; official page fallback.
4. Playback: history, resume, episodes, quality, speed, next episode, recovery; only capabilities exposed by the authorized player.
5. Performance: real-device profiling, caching, startup, long-running playback.

## Phase 1 acceptance
- Build with JDK 17 and Android SDK 34 using Gradle wrapper on macOS/Linux; debug APK has an independent application ID.
- Manifest includes TV launcher, touchscreen optional, internet permission only, no backup or cleartext. No legacy activity/services in APK.
- Navigate only approved official HTTPS top-level origins; SSL failures canceled, no JS bridge, no external installation or LAN listener.
- Local cookie persistence and explicit clear-session action; standard remote navigation and fullscreen exit.
- Tests cover allowed/disallowed URLs; verify merged manifest/APK on build machine. Install on Sony using ADB and verify launcher/start/back before real account use.
- Phase 1 is not considered fully accepted until the APK compiles and runs on the actual TV. Login and playback compatibility belong to Phase 2. No claim of successful VIP playback without evidence.

## Open decisions
Android 9 Sony installation, remote navigation, and official free playback have been verified. The owner found the current experience close to the Youku website and chose to run detailed device tests after the TV UI update. Official QR sign-in, session retention, and entitled playback remain open. The initial platform baseline is min SDK 28 (Android 9), compile and target SDK 34, and Java 17, with debug signing for private sideload and release signing to be decided later. See the [test report](test-report.md).

## Phase 2 implementation update (0.2.0)
See [Phase 2 device test](phase-2-device-test.md). System WebView remains the baseline. The build includes an account entry, optional session-only third-party cookies, explicit standard protected-media permission, local diagnostics, retry, and renderer recovery. The dedicated QR sign-in requirement is pending verification on Sony TV. See the [test report](test-report.md) for device results.

### QR sign-in acceptance on Sony TV

- Open Account and select the QR sign-in action using only the TV remote. The official Youku UI displays a scannable code. Provide a remote-accessible way to retry when it expires or fails to load.
- After the owner completes the official flow, confirm the signed-in state on the TV and verify session retention after reopening the app and rebooting the TV. Keep the official QR code, sign-in data, and session within the official WebView flow.
- If Youku does not offer the QR flow on the device, explain that QR sign-in is unavailable and record T05 as blocked. Treat official QR sign-in as validated only after the owner completes a successful scan on the TV.

## TV UI iteration (0.3.0)
See [TV UI iteration and retest](tv-ui-iteration.md). Native focus navigation, category/search public routes, explicit official QR entry and zoom controls are implemented. Native catalogue and further playback features remain deferred. No claim of successful QR or VIP playback until Sony retest.

## Native TV UI (0.4.0)
The owner requested completing the UI before combined testing. See [native UI design and acceptance](native-tv-ui.md). Native browsing and local lists now lead; official WebView handles authorization, playback and full-site search fallback. Native episode data and progress remain open.

The 0.4.0 native UI additionally includes best-effort public search/episode link adapters, with the official page as fallback. See native-tv-ui.md for limitations and consolidated retest.

## Playback and home UI iteration (0.5.0)
Native fullscreen control overlay, multi-category shelves, and bounded owner-confirmed local bookmarks with explicit resume are implemented. See native-tv-ui.md. Preserve official playback and authorization; no intermediate TV retest requested.

## 0.6.0 interaction and performance iteration
Compact player overlay, native episode grid and speed controls, one-shot opt-in next, bounded public metadata/poster caches and viewport poster loading. Official quality/subtitle and fallback remain with provider; no native quality API. See native-tv-ui.md for consolidated verification.

## Final source review (0.6.1)
See [final-review.md](final-review.md) for current review findings and acceptance gate. Exact episode-bound script commands, stale callback guards, safer episode/title identity, direct search, background player teardown, scoped remote focus and cache failure handling. The next stage is consolidated build/lint/device acceptance, not new features.

## 0.6.2 real-device feedback
The 0.6.1 test revealed HTTP 403 directory, provider verification blocks, crop/quality and missing diagnostics. See device-fixes-0.6.2.md for source changes and next targeted verification. Keep actual WebView identity and all security controls.

## 0.7.0 upstream parity and foundation recovery
See [upstream-parity-review.md](upstream-parity-review.md). The official provider control adapter and separate basic media control path address architectural gaps. Independent 360 metadata search is explicitly labeled and unverified live. X5 is a separate feasibility investigation, not an included dependency. Catalogue/login acceptance remain blocked; freeze advanced work.

## 0.7.1 evidence-based foundation route
Keep system WebView (verified local H.264 decode); pause legacy X5. No automatic requests to the historically refused catalogue. Native library contains only explicitly collected public official direct links, not a claimed live catalogue. Explicit third-party metadata experiment; manual official login control and original fullscreen by default. See foundation-stage3-handoff.md for verification gates.

## 0.7.2 playback-first after Stage 3
Use measured Android viewport; bounded automatic fit for user-selected playback, separate app immersive and official fullscreen, exact actual official page guard for basic media controls. Manual named known direct-link library. Stop default catalogue and experimental 360 UI requests; no restored live directory. See foundation-stage4-handoff.md.
