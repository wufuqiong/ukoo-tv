# Ukoo TV — Next steps / developer handoff

## 0. Scope and current baseline

This handoff records the Phase 1 and Phase 2 baseline and the owner's retest plan. The owner confirmed basic operation and free playback on Sony Android 9. The current experience is close to the Youku website. The owner requested completing the native TV UI before combined retest. The 0.6.1 final source review supersedes earlier UI iterations. Read [final-review.md](final-review.md) first for fixed issues, remaining risks and the consolidated build/test gate. The next task is build/lint and one real-device acceptance pass, not additional feature development.

- Repository: https://github.com/wufuqiong/ukoo-tv
- Branch: main; prior verified build baseline: 763d11086e03f46ba16f2cbd7bff25d34eebc3a8; UI iteration starts from 7c3bed80e0c3f6ed6253f9b90ba51211586786e8.
- Upstream: VonChange/utao, 99c413ae3e5c5245ac714c32eb5d5c90ab63199b; retain GPL-3.0 and attribution.
- Version: 0.6.2 (versionCode 8); application ID com.ukoo.tv.
- Build root: android/x5; ONLY Gradle module :ukoo is included. The old :app and web/tv-web are upstream reference sources, not shipped in the new APK.
- Java 17, Gradle wrapper 8.7, AGP 8.6.0, min SDK 28 (Android 9), compile/target SDK 34.
- Platform is Android TV / Google TV (Sony), not Apple tvOS. On a Mac use Android SDK + Gradle + ADB; Xcode itself cannot build Android APKs. A coding agent can execute these commands in the local terminal.
- Design: [design-doc.md](design-doc.md); build: [phase-1-build.md](phase-1-build.md); functional test: [phase-2-device-test.md](phase-2-device-test.md).

Gate E and Gate B passed on the Mac mini. The APK installed and launched on the Sony Android 9 TV. The official home page, basic remote controls, and free playback passed. The Android 8 TV rejected installation because it is below the minimum SDK. The historical 0.2.0 test could not find a QR entry; an explicit native QR entry was added later but has not yet been verified on device. Official sign-in, session retention, entitled VIP playback, the invalid-certificate case, and T08–T12 carry over to the post-UI retest. See [test-report.md](test-report.md). Record actual results for each new build.

## 1. Non-negotiable constraints

- Use actual Sony TV for functional acceptance; no emulator requirement.
- Use official Youku website, official account login and official player. Only play content authorized for the actual account and device. Ordinary VIP is not a guarantee of TV playback. No device identity spoofing for entitlement changes, DRM bypass, token extraction or third-party streams.
- Preserve HTTPS validation, navigation restrictions, no broad JavaScript bridge, no remote executable resource updater, no LAN control server, no third-party app-operated service. Do not add permissions, allowlist entries or relax security just to make a test pass.
- Do not access or record the user's password, cookie values, QR codes, full authentication URLs, stream URLs or DRM data. Owner performs real account login on TV. Sanitize diagnostic records; do not commit local.properties, keystores, APKs, credentials or raw logs.
- Scope the TV UI update as its own task. Treat X5 migration, new platform integration, major dependency upgrades, and changes to package identity or signing as separate decisions. Keep build fixes small and commit them to main with clear messages. Review the working tree first and preserve existing user changes.

## 2. ENV-SETUP — macOS workstation

Start in the existing clone if available; otherwise:

```sh
git clone https://github.com/wufuqiong/ukoo-tv.git
cd ukoo-tv
git status --short
git branch --show-current
git log -5 --oneline
# If clean and on main, update without rewriting history:
git pull --ff-only
```

Install JDK 17 (Temurin or another supported distribution), Android SDK command-line tools, Android SDK Platform 34, Build Tools 34.0.0 and Platform Tools. Android Studio's SDK Manager is an alternative. Check existing installs before downloading. Homebrew is optional; on macOS, typical commands are:

```sh
brew install --cask temurin@17
brew install android-platform-tools
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
java -version
adb version
sdkmanager --version
sdkmanager --list_installed
sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools"
sdkmanager --licenses
```

Adjust ANDROID_HOME and PATH if the SDK was installed elsewhere. Install command-line tools first via Android Studio or Google's official Android developer download if sdkmanager is missing. Review licenses interactively. If local.properties is needed, create it in android/x5 with sdk.dir set to the actual absolute SDK path; do not commit it. No upstream Node bundler, X5 SDK initialization, or release keystore is needed for this debug build. Do not install an emulator.

Gate E: record OS/architecture, JDK version, SDK packages, Gradle version and ADB version. Verify wrapper launches using:
```sh
cd android/x5
bash gradlew --version
bash gradlew projects
```
Confirm :ukoo is the only application module.

## 3. BUILD — compile and inspect

From android/x5:
```sh
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug --stacktrace
bash gradlew :ukoo:lintDebug
```

Expected APK: ukoo/build/outputs/apk/debug/ukoo-debug.apk (relative to android/x5).
JUnit reports: ukoo/build/reports/tests/testDebugUnitTest/index.html. Inspect NavigationPolicyTest and Phase2PolicyTest; record real test totals, failures, skips. Lint findings are triaged rather than suppressed blindly. If compilation fails, identify the actual error and make minimal fixes; rerun build/tests/lint after changes.

```sh
APK=ukoo/build/outputs/apk/debug/ukoo-debug.apk
BT="$ANDROID_HOME/build-tools/34.0.0"
"$BT/aapt" dump badging "$APK"
"$BT/aapt" dump permissions "$APK"
"$BT/apksigner" verify --verbose --print-certs "$APK"
shasum -a 256 "$APK"
```

Inspect merged manifest (locate via find ukoo/build/intermediates -name AndroidManifest.xml; select the debug merged manifest) and APK contents. Verify com.ukoo.tv, 0.6.0 or documented later version, TV launcher, touchscreen optional, no legacy X5 modules, no legacy updater/boot receiver/LAN service, INTERNET as the only explicitly requested app permission, cleartext and backup disabled. Check installed runtime WebView separately on device. GitHub Actions workflow android-build.yml is optional; local build is sufficient. Downloaded CI APKs may have a different debug signing key.

Gate B: build/test results, lint triage, manifest checks, APK signature and SHA-256 recorded. Do not install or use the real account until baseline checks pass.

## 4. TEST — Sony real-device installation

Ask owner for Sony model, region, Android/Google TV version, and whether USB or network ADB is supported. TV and workstation should be on a trusted LAN. Enable developer options and ADB debugging using device-specific UI. Accept debugging authorization on TV.

```sh
# Traditional network ADB only if supported:
adb connect TV_IP:5555
# Or Android wireless debugging: use displayed pairing and debug ports.
# adb pair TV_IP:PAIR_PORT
# adb connect TV_IP:DEBUG_PORT
adb devices -l
# Replace SERIAL with the exact value from adb devices:
adb -s SERIAL shell getprop ro.product.model
adb -s SERIAL shell getprop ro.build.version.release
adb -s SERIAL shell getprop ro.build.version.sdk
adb -s SERIAL shell dumpsys webviewupdate
adb -s SERIAL install -r ukoo/build/outputs/apk/debug/ukoo-debug.apk
adb -s SERIAL shell am start -n com.ukoo.tv/.MainActivity
```

Run from android/x5. Do not assume a particular port or expose ADB to the internet. If the TV cannot connect, owner can sideload APK from a trusted USB file manager where allowed. If signature mismatch, preserve existing data and signing key; do not uninstall or clear data without owner approval. Turn off ADB debugging after testing.

### Test matrix for the post-UI build

| ID | Priority | Scenario | Expected |
|---|---|---|---|
| T01 | P0 | Install and launch via TV launcher | Landscape app opens, no crash |
| T02 | P0 | Home page, HTTPS | Authentic official page loads; invalid certs rejected |
| T03 | P0 | D-pad, OK, cursor, Back, retry | Basic navigation usable without companion app |
| T04 | P0 | Official free video | Playback starts, audio/video present; pause, seek, fullscreen, Back |
| T05 | P0 | Account entry / official QR login | Remote-accessible QR entry and successful sign-in through official Youku UI |
| T06 | P0 | Exit/relaunch/reboot | Official session retained if server permits |
| T07 | P0 | Authorized VIP title | Playback only if account and actual device are entitled; distinguish authorization denial from engine failure |
| T08 | P1 | Quality menu and diagnostics | Official quality selection; decoded resolution recorded where HTML video observable |
| T09 | P1 | Network loss and retry | Controlled failure and recovery |
| T10 | P1 | 30–60 min playback | No repeated crash, unacceptable stutter or memory growth |
| T11 | P1 | Local clear-login | With owner consent, local session is cleared; verify re-login |
| T12 | P1 | Login compatibility mode | Only if needed; default off, explicit consent, resets on process restart |

Execute T01–T04 before real-account login. T05 requires owner participation; never request their credentials. Use one known official free video and one known entitled title; don't assume VIP rights from successful login. Check app's diagnostics and use a sanitised crash trace when needed. Read-only memory measurement:
```sh
adb -s SERIAL shell dumpsys meminfo com.ukoo.tv
adb -s SERIAL logcat -d -b crash
```
Review logs locally; remove any personal information and secrets before saving or sharing. WebView diagnostics show Java heap, not total process memory, and may not see video in an iframe.

## 5. Troubleshooting decision tree

- Environment/build failure: resolve JDK/SDK/Gradle dependency, wrapper or source error; don't change UI or runtime architecture.
- Installation failure: verify API >= 28, APK signature, ADB authorization, actual device serial and storage; no destructive uninstall without consent.
- WebView initialization or page failure: inspect WebView provider/version, trusted network, TLS, official redirects and retry. Update WebView/system through supported channels if available. Never ignore certificate errors.
- Login failure: try official account/home page login; check whether site presents QR. Only if necessary, explicitly enable the existing session-only third-party-cookie compatibility setting and retry. If official auth needs an additional origin or popup, document the exact sanitized origin and reason; review narrowly scoped change and regression tests before implementation. No broad allowlist or generic JS bridge.
- Free video fails: distinguish official unsupported-browser notice, network, protected-media permission, decoder, iframe visibility and player error. Evaluate system WebView capabilities first; propose a separate safe X5 experiment only when justified.
- Free video works but VIP fails: check official account state, title, region, device entitlement and DRM error. If provider denies access, report service limitation; no circumvention.
- The owner deferred detailed tests until the TV UI update. The 0.5.0 code is ready for UI review and combined Android 9 retest when the owner requests. On the updated build, record any P0 failures or blockers with the diagnosis and next step.

## 6. Deliverables / acceptance record

Create docs/test-report.md after execution (no invented results). Include:
- Tested commit SHA, date, environment details, build commands/exit status, test counts and lint summary.
- APK relative path, size, SHA-256, signing identity fingerprint, manifest inspection results.
- Sony model, region, API level, WebView provider/version; no TV serial or account identifiers.
- Per-test result PASS / FAIL / BLOCKED / NOT RUN, sanitized observation, reproduction steps, issue/fix commit.
- Separate outcomes for free playback, official login, persistence and entitled VIP playback.
- Open issues, owner actions still needed, and recommendation for Phase 3 or compatibility investigation.

Report the current baseline and the post-UI results separately. Full Phase 2 acceptance requires on-device verification of official sign-in, session retention, and authorized playback and controls, or a separately agreed scope for any provider or device limitation. Report VIP playback as passed only with owner-confirmed evidence.

## 7. Instructions for the next agent

Read this file, the design document, and the current test report first. Review native-tv-ui.md for the current native screens, known gaps and consolidated acceptance plan. Do not request piecemeal real-device tests. For the updated build, verify the environment, build and run unit tests, inspect the APK, and then run the Sony TV checks in order. Ask the owner to operate official sign-in. Record unavailable checks as NOT RUN or BLOCKED and commit the results to main.

## 0.5.0 consolidated UI retest
Read the final sections of native-tv-ui.md for the playback overlay, bookmark, multi-category shelf, remote fallback and focus acceptance cases. Build once after UI review; do not request incremental APK installs. 18 independent pure Java assertions passed, full Android build and all 0.5.0 device checks remain NOT RUN. Use the existing Mac mini toolchain and signing key; preserve the prior baseline report and append new results by tested commit. No emulator.

## 0.6.0 consolidated acceptance
Latest iteration adds compact controls, native numbered episode grid, playback speed, explicit next/one-shot auto-next, bounded poster disk cache, lazy viewport loading, metadata cache and UI simplification. Read native-tv-ui.md latest sections. Build once from latest main and verify all prior cases plus rate, numbered episodes, official quality/subtitles fallback, end-only one-shot next and cancellation, cache size/expiry, category retries, scrolling and focus. No emulator or incremental TV installations. Full build and Sony tests remain pending.

## Current handoff — 0.6.1 final review
[Final source review](final-review.md) supersedes earlier UI iteration instructions. Source fixes and independent regression checks complete (36 Java assertions + 6 JS guard scenarios). Full Gradle/JUnit, lint, APK inspection and Sony device tests remain NOT RUN. Use existing Mac mini, debug key and Android 9 TV. No emulator. Build once after final review; fix only evidence-backed blockers, preserve safe fallback behavior, append verified results to test-report.md. Do not treat prior 0.2.0 test results as evidence for 0.6.1.

## Current handoff — 0.6.2 retest fixes
Read docs/device-fixes-0.6.2.md FIRST. The 0.6.1 Mac mini build and device findings are now in test-report.md; this iteration fixes code paths based on real feedback. Use the existing Mac mini and signing, build and run the focused retest in that document. 16 independent Java assertions passed; no Android build/device result yet for 0.6.2. Provider refusal and verification remain unresolved; no access bypass. Preserve all historical failures and record actual new results.

## Current priority — foundation recovery 0.7.0
[Upstream parity review](upstream-parity-review.md) supersedes the prior retest request. Owner reported 0.6.2 is not suitable for testing. Source fixes are committed; real catalogue and official login are still blockers. No broad device acceptance until the foundation gates in the review are satisfied. Use local build/fixture tests first, then developer-led focused physical-device smoke only when authorized, and retain historical results.

## Stage 2 — foundation diagnostics
Read [foundation-stage2.md](foundation-stage2.md). Optional isolated engine APKs and data preflight now implemented; run developer build and offline/data checks first. Production remains 0.7.0 and is not ready for broad acceptance. Catalogue and login remain blocked; no device tests were run here.

## 当前 Codex 执行任务（优先）
请按 [codex-stage2-handoff.md](codex-stage2-handoff.md) 执行 Stage 2 开发者验证并提交 foundation-stage2-results.md。该任务替代之前的全面复测安排，正式 App 仍为 0.7.0。

## 当前优先任务 — 0.7.1
读 [foundation-stage3-handoff.md](foundation-stage3-handoff.md)，依据 Stage 2 真机结果继续执行本地编译、一次搜索预检、正常官方浏览/收录/播放的开发者验证。不要再次初始化遗留 X5，也不要自动重试目录。

## 当前优先任务 — 0.7.2 playback-first
按 [foundation-stage4-handoff.md](foundation-stage4-handoff.md) 执行；不重复 360/目录网络预检，不测试 X5。优先真机同一免费片的默认适屏、暂停/seek、沉浸及恢复；实际服务阻塞保留。
