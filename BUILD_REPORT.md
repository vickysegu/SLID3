# BUILD REPORT

## Build Environment
- Gradle Wrapper: 8.9
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21
- Java: 17
- Android SDK: `/opt/android-sdk` (platform 35; build-tools 35.0.0)

## Command and Result
```bash
ANDROID_HOME=/opt/android-sdk ANDROID_SDK_ROOT=/opt/android-sdk \
  ./gradlew test lint assembleDebug assembleRelease --no-daemon \
  --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1536m
```

**Status: SUCCESS (exit code 0).** The overwrite at commit `373a322` initially failed Kotlin compilation and static/lint checks. The invalid `AnimatedVisibility` scope, positional media-button arguments, missing list-category selector, backup settings, and API 27 theme resource placement were corrected. The final serial run completed Kotlin debug/release compilation, Android lint, APK packaging, R8/minification, and resource shrinking.

## Tests and Quality Checks
- `node --test tests/audit-static.test.js`: **11 static checks passed, 0 failed**.
- Gradle unit tests: task succeeded; no debug or release test sources exist (`NO-SOURCE`).
- Android lint: **15 warnings, 0 errors**. Kotlin compilation reports deprecated Compose icon usages.
- Device/emulator smoke test: not run; `adb` is not installed in this environment.

## Verified APK Artifacts

| Variant | Artifact | Package ID | Size | SHA-256 |
|---|---|---|---:|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | `com.vickysegu.slid3.debug` | 17,283,888 bytes | `0fb6c7c7a6659f74a1e07c36ec165e54ee0282a1d144550c3874233646e7876d` |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` | `com.vickysegu.slid3` | 1,615,038 bytes | `7be3795157c240a5512d66c934385bfc2579f8fd0a1649e0b418691b34663b14` |

Package IDs were read from both APKs with `aapt dump badging`. `apksigner verify --verbose` verified the debug APK signature (v2). The release artifact is unsigned; `apksigner` correctly reported that it does not verify.

## Release Readiness
**NOT READY for production distribution.** Build artifacts are generated and verified, but release signing must be configured with an owner-controlled keystore, and a device/emulator launch smoke test remains outstanding.
