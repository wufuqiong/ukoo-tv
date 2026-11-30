# Ukoo TV — Design document

## Purpose
An independent Android TV / Google TV application for Sony televisions, derived from VonChange/utao (upstream baseline 99c413ae3e5c5245ac714c32eb5d5c90ab63199b). Preserve upstream GPL-3.0 and attribution. This is an unofficial client, not affiliated with Youku.

Use the official Youku website and its official login/player, with playback limited to entitlements the service grants on the actual device. No device impersonation to obtain additional membership rights, DRM circumvention, token extraction or third-party media sources. A regular VIP account is not a guarantee of television playback.

## Product requirements
- Landscape 10-foot interface, D-pad/OK/back; no companion phone app for routine operation. Official QR login may require a phone once.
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
Sony model, Android version, WebView implementation and actual Youku browser compatibility unknown. Initial min SDK 28 (Android 9), compile/target 34, Java 17; use debug signing for private sideload, release signing later. UI redesign deferred until playback feasibility is proven.

## Phase 2 implementation update (0.2.0)
See [Phase 2 device test](phase-2-device-test.md). System WebView remains the baseline; account entry, optional session-only third-party cookies, explicit standard protected-media permission, local diagnostics, retry and renderer recovery are implemented. Real-device acceptance remains pending. No X5 migration without device evidence.
