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

**Status: SUCCESS (exit code 0).** The overwrite at commit `f643671` initially failed static checks and lint because category filtering and backup protection regressed and an API 27 theme attribute was in base resources. Those issues and Activity callback retention were corrected; the final serial run completed all tasks. Kotlin debug/release compilation, Android lint, APK packaging, R8/minification, and resource shrinking succeeded.

## Tests and Quality Checks
- `node --test tests/audit-static.test.js`: **11 static checks passed, 0 failed**.
- Gradle unit tests: task succeeded; no debug or release test sources exist (`NO-SOURCE`).
- Android lint: **13 warnings, 0 errors**. Kotlin compilation also reports one deprecated `Icons.Filled.ViewList` use.
- Device/emulator smoke test: not run; `adb` is not installed in this environment.

## Verified APK Artifacts

| Variant | Artifact | Package ID | Size | SHA-256 |
|---|---|---|---:|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | `com.vickysegu.slid3.debug` | 17,238,839 bytes | `b446ac63ecec36a94d4ce5b39003772fbcf34f3dc01db9cd12cad2b28c57f4e1` |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` | `com.vickysegu.slid3` | 1,559,810 bytes | `e3dc58f6591b1556d3c2ad03cb19d1671f6e001c5a3241abf1acbbfa3d249205` |

Package IDs were read from both APKs with `aapt dump badging`. `apksigner verify --verbose` verified the debug APK signature (v2). The release artifact is unsigned; `apksigner` correctly reported that it does not verify.

## Release Readiness
**NOT READY for production distribution.** Build artifacts are generated and verified, but release signing must be configured with an owner-controlled keystore, and a device/emulator launch smoke test remains outstanding.
