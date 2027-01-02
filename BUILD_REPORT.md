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

**Status: SUCCESS (exit code 0).** The command was run after the source fixes. Kotlin debug/release compilation, Android lint, APK packaging, R8/minification, and resource shrinking completed successfully.

## Tests and Quality Checks
- `node tests/audit-static.test.js`: **11 passed, 0 failed**.
- Demo inline JavaScript syntax check: **3 blocks parsed successfully** (no browser execution).
- Gradle unit tests: task succeeded; no debug or release test sources exist (`NO-SOURCE`).
- Android lint: **9 warnings, 0 errors**.
- Device/emulator smoke test: not run; no connected device or emulator was available.

## Verified APK Artifacts

| Variant | Artifact | Package ID | Size | SHA-256 |
|---|---|---|---:|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | `com.vickysegu.slid3.debug` | 16,731,920 bytes | `52989d33a2654299af1da11a913da02b94f5451f818c52caed3d445936b16bd6` |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` | `com.vickysegu.slid3` | 1,269,146 bytes | `f79b3dcf931e4d10871007227c1c18abb97a55d68110030496e9fa357f233154` |

Package IDs were read from both APKs with `aapt dump badging`. `apksigner verify --verbose` verified the debug APK signature. The release artifact is intentionally unsigned by the current project configuration and was not represented as production-signed.

## Release Readiness
**NOT READY for production distribution.** The build artifacts are generated and verified, but release signing must be configured with an owner-controlled keystore, and a device/emulator launch smoke test remains outstanding.
