# Stage 2 — Foundation diagnostics (production remains 0.7.0)

Baseline ff2e979. The 0.6.2 catalogue denial and login failure remain real blockers. Do not request another owner-led test of the production App.

## Engine experiment

Optional module :engineprobe, enabled only by -PengineProbe=true. Two separate diagnostic packages com.ukoo.probe.system and com.ukoo.probe.x5 use identical UI, local HTML and synthetic 160x90 H.264 2s silent clip with four colored corner markers. The X5 flavor uses only the existing upstream 44286 SDK JAR (2023), pinned to Git blob 465ea1be808f34ce2e77aff90794840003b904b3; the JAR ZIP central directory was inspected and includes relevant SDK classes. This verifies presence, not SDK integrity, maintenance or API/runtime compatibility. Verify SDK provenance and privacy/security before installation. No runtime dependency change or new permissions in production. No account state sharing, cookies disabled in probes, no actual account login or protected-media permission. These are diagnostic APKs, not alternate clients for bypassing verification. Official pages only for comparison; stop at challenges. SDK consent dialog before initialization, request no_sensitive_api/clipboard-off settings and no non-Wi-Fi download; these flags do not prove the old SDK honors privacy settings. The SDK may perform network operations or continue its own background download independently. Review current vendor rules https://x5.tencent.com/docs.html and API https://x5.tencent.com/docs/tbsapi/reference/com/tencent/smtt/sdk/QbSdk.html before using. Do not relax permission/TLS restrictions if initialization fails.

Engine status X5_CONFIRMED requires onViewInitFinished(true), nonnull X5 extension and positive core version. False callback, missing extension, timeout or error does not count as X5. System package version displayed separately. No silent fallback comparison. Local fixture checks JS, focus, advertised H264/MSE/EME, and actual decoded dimensions if the local data-URI MP4 works. Data-URI rejection is a fixture limitation, not proof of codec incapability. Local clip has no audio/DRM and does not establish service playback, real quality or account authorization. Probe TLS callbacks cancel all invalid certificates; no identity override. Separate app data and signing from production; no copying cookies or tokens. The experimental code is not fully compiled/audited yet.

### Developer preflight (NOT RUN on Android)
From android/x5, with existing SDK/JDK:
```sh
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug
bash gradlew -PengineProbe=true :engineprobe:verifyTbsJar :engineprobe:testSystemDebugUnitTest :engineprobe:testX5DebugUnitTest :engineprobe:assembleSystemDebug :engineprobe:assembleX5Debug :engineprobe:lintSystemDebug :engineprobe:lintX5Debug
```
Inspect each APK permissions, components, signature and package ID; no unexpected permissions/components. Check inherited binary and native ABI on developer machine. Do not install without these gates and owner consent. If physical-device experiment later authorized, compare system version and X5 status, local clip corner completeness, 160x90 decoded dimensions, focus/OK, then fixed official homepage/search/account pages without entering credentials. Record whether TLS/network/challenge prevents rendering. No automatic retry or verification workarounds. Remove probes after experiment. Production remains system WebView until evidence and review justify integration.

## Data preflight

Run from repository root:
```sh
python3 tools/check-foundations.py --self-test
python3 tools/check-foundations.py --search
# Only explicitly retry the historically denied catalogue if permitted:
python3 tools/check-foundations.py --catalog
```
One 360 sample search; catalogue first two pages per category, stop on first non-PASS including denial. No proxy, credentials, redirected requests, spoofed identity or raw response logs. Output status, HTTP code and canonical unique official title count. PASS means only sampled metadata shape and at least one canonical URL, not actual playability; EMPTY/FAILED/BLOCKED/UNREACHABLE are distinct and return nonzero. The preflight mirrors the current app schema, not Android parser execution. Added Java MetadataSearchTest fixtures for exact upstream string/array links, duplicates, foreign origin, empty/malformed and query bounds; test-only pinned org.json dependency, not production APK code.

## Executed here

- Independent javac ProbePolicy smoke: 14 assertions passed; source blob 52f0db9bcd411fbb214a5d3d7ec75aaecd264ade matches committed Java.
- Python preflight: 10 offline assertions passed; one actual 360 sample request returned UNREACHABLE / URLError (container DNS could not resolve external host; not evidence of provider denial or success). Web retrieval also inaccessible. Did not repeat known refused catalogue.
- Generated synthetic MP4 locally; ffprobe confirms H264, 160x90, 2 seconds. Actual WebView decoding NOT RUN.
- Android SDK/Gradle absent in current container. Both diagnostic APKs and main Gradle/JUnit/lint NOT RUN, X5 API compile/runtime, network/certificate behavior and live provider compatibility NOT RUN. Keep all P0 blockers open. Do not request new owner-led full device acceptance.

### Exact binary API surface check
Read the inherited SDK ZIP central directory and decompressed the actual class files from Git blob 465ea1be808f34ce2e77aff90794840003b904b3. Parsed JVM method descriptors for QbSdk, WebView, WebViewClient, WebChromeClient, WebSettings and CookieManager. All inspected directly referenced TBS methods/callback signatures in the X5 adapter were present, including initX5Environment, getTbsVersion, getX5WebViewExtension, evaluateJavascript, HTTP/error/SSL callbacks, permission callback and cookie methods. This reduces SDK API mismatch risk but is not Android compilation or runtime verification. Verified committed Python script blob 6aeb6256e71e602ae0d708fa24a80c07b7d0f8d3 equals executed local source, and committed synthetic video blob 2d8f1f02f28b1efe446a3270010f164ecc4e00d7 equals ffprobe-verified local binary. No claim of live service or device success.

## Codex execution handoff
The actionable Mac mini build, network preflight, gated Sony developer experiment and result template are in [codex-stage2-handoff.md](codex-stage2-handoff.md). That document supersedes older acceptance instructions. Execution is pending.
