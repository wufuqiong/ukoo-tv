# Phase 1 — Build and device acceptance

The default Gradle project builds only :ukoo. The upstream :app (X5), remote updater, configuration, bridge, companion control and other platform scripts remain in source for reference but are not linked into the APK. The new module uses Java 17, Android system WebView, no third-party runtime dependencies, min SDK 28, compile/target SDK 34 and package com.ukoo.tv. No PC/phone identity spoofing; website entitlements remain authoritative.

## Local build (macOS/Linux)
Install JDK 17, Android SDK platform 34 and build tools via Android Studio. Set ANDROID_HOME or create android/x5/local.properties with sdk.dir pointing to the local Android SDK.
```sh
git clone https://github.com/wufuqiong/ukoo-tv.git
cd ukoo-tv/android/x5
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug
```
APK: ukoo/build/outputs/apk/debug/ukoo-debug.apk. Standard debug signing requires no private keystore. No Node, remote UI packaging or X5 downloads. The upstream Windows-specific script is no longer part of this build. For distribution, create and protect a release keystore separately; comply with GPL-3.0.

## Sony real device
Enable developer options and ADB debugging, connect or pair using the TV's displayed address. For legacy network ADB:
```sh
adb connect TV_IP:5555
adb install -r ukoo/build/outputs/apk/debug/ukoo-debug.apk
adb shell am start -n com.ukoo.tv/.MainActivity
```
For newer wireless debugging use adb pair with the pairing endpoint and then adb connect with the debugging endpoint. Turn debugging off afterwards.

Use remote directional keys and OK. The toolbar offers Home, cursor mode, and clear login. Cursor mode maps explicit remote input to pointer movement/click; Back leaves it. Back exits fullscreen, restores toolbar focus or navigates back. The site controls available playback and may reject WebView or this device. Do not try a real account until security/build/launch checks pass.

## Acceptance record

- [x] JDK/SDK build and unit tests on the Mac mini.
- [x] Inspect APK and merged manifest for the INTERNET permission, TV entry, cleartext and backup settings, and absence of legacy update and LAN components.
- [x] Install and launch on Sony Android 9 and verify basic D-pad, pointer, Back, retry, and fullscreen operation.
- [x] Load the official HTTPS home page and run the navigation policy unit tests.
- [ ] Verify the invalid-certificate and network error cases on the post-UI build.
- [ ] Run the [Phase 2 retest](phase-2-device-test.md#sony-retest-checklist) after the TV UI update.

See the [test report](test-report.md) for results on both Sony televisions.
