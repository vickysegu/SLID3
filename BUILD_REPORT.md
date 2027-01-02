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
  ./gradlew test lint assembleDebug assembleRelease --no-daemon
```

**Status: SUCCESS (exit code 0).** This run includes local corrections made after ZIP commit `0bd4d80`. Kotlin debug/release compilation, Android lint, APK packaging, R8/minification, and resource shrinking completed successfully. An earlier run exposed invalid Kotlin regex escapes and a minSdk/resource API mismatch; both were fixed before this successful run.

## Tests and Quality Checks
- `node tests/audit-static.test.js`: **11 passed, 0 failed**.
- Demo inline JavaScript syntax check: **3 blocks parsed successfully** (no browser execution).
- Gradle unit tests: task succeeded; no debug or release test sources exist (`NO-SOURCE`).
- Android lint: **14 warnings, 0 errors**. Kotlin compilation also reports one deprecated `Icons.Filled.ViewList` use.
- Device/emulator smoke test: not run; no connected device or emulator was available.

## Verified APK Artifacts

| Variant | Artifact | Package ID | Size | SHA-256 |
|---|---|---|---:|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | `com.vickysegu.slid3.debug` | 16,999,807 bytes | `35c5813e3a2bf4def60ad21c7983e545229682eb0f7ca19d79d77425b4e166b8` |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` | `com.vickysegu.slid3` | 1,495,718 bytes | `b269de59ae5a86273e8823e97c54283d10b2b1191fd789f63a4a777e7005b58c` |

Package IDs were read from both APKs with `aapt dump badging`. `apksigner verify --verbose` verified the debug APK signature. The release artifact is intentionally unsigned by the current project configuration and was not represented as production-signed.

## Release Readiness
**NOT READY for production distribution.** The build artifacts are generated and verified, but release signing must be configured with an owner-controlled keystore, and a device/emulator launch smoke test remains outstanding.
